package de.magynhard.crystal.sdk

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.JsonPrimitive
import com.intellij.codeInsight.daemon.DaemonCodeAnalyzer
import com.intellij.ide.BrowserUtil
import com.intellij.notification.NotificationAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.application.PathManager
import com.intellij.openapi.progress.ProcessCanceledException
import com.intellij.openapi.progress.ProgressIndicator
import com.intellij.openapi.progress.Task
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.SystemInfo
import com.intellij.openapi.util.io.FileUtil
import com.intellij.util.io.Decompressor
import com.intellij.util.io.HttpRequests
import de.magynhard.crystal.ameba.AmebaLspBridge
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Explicit, opt-in downloader for official `crystal-ameba/ameba-ls` release
 * binaries. Never runs automatically; triggered only by clicking
 * "Download ameba-ls" in the Crystal settings.
 *
 * Archives are verified against the GitHub release `sha256:` digest (when
 * published), extracted into a temporary directory, validated with
 * [AmebaLsDetector.validate] and [AmebaLsVersion.meetsMinimum], and only then
 * moved into the IDE-managed directory (`<systemDir>/crystal/ameba-ls/<ver>/`).
 */
object AmebaLsDownload {

    const val RELEASES_API_URL = "https://api.github.com/repos/crystal-ameba/ameba-ls/releases/latest"
    const val ALLOWED_DOWNLOAD_PREFIX = "https://github.com/crystal-ameba/ameba-ls/releases/download/"
    const val DOCS_URL = "https://github.com/crystal-ameba/ameba-ls#installation"

    private const val USER_AGENT = "intellij-crystal"

    private val downloadRunning = AtomicBoolean(false)

    enum class OsFamily { LINUX, MACOS, WINDOWS, OTHER }

    enum class CpuArch { X86_64, AARCH64, OTHER }

    data class ReleaseAsset(
        val name: String,
        val downloadUrl: String,
        val sha256: String?
    )

    data class ReleaseInfo(
        val tagName: String,
        val version: String,
        val assets: List<ReleaseAsset>
    )

    sealed interface InstallResult {
        data class Installed(val binaryPath: String, val version: String) : InstallResult
        data class Failed(val reason: String) : InstallResult
    }

    fun managedInstallRoot(): File =
        PathManager.getSystemDir().resolve("crystal").resolve("ameba-ls").toFile()

    fun isInsideManagedRoot(path: String, root: File = managedInstallRoot()): Boolean {
        if (path.isBlank()) return false
        return try {
            val normalizedPath = File(path).toPath().toAbsolutePath().normalize()
            val normalizedRoot = root.toPath().toAbsolutePath().normalize()
            normalizedPath.startsWith(normalizedRoot)
        } catch (_: Exception) {
            false
        }
    }

    fun currentOsFamily(): OsFamily = when {
        SystemInfo.isLinux -> OsFamily.LINUX
        SystemInfo.isMac -> OsFamily.MACOS
        SystemInfo.isWindows -> OsFamily.WINDOWS
        else -> OsFamily.OTHER
    }

    fun currentCpuArch(rawArch: String = System.getProperty("os.arch").orEmpty()): CpuArch {
        return when (rawArch.trim().lowercase()) {
            "amd64", "x86_64", "x64" -> CpuArch.X86_64
            "aarch64", "arm64" -> CpuArch.AARCH64
            else -> CpuArch.OTHER
        }
    }

    /**
     * Parses a GitHub Releases API JSON payload for `crystal-ameba/ameba-ls`.
     * Returns null when malformed, below [AmebaLsVersion.MINIMUM], or missing
     * valid download assets.
     */
    fun parseReleaseJson(json: String): ReleaseInfo? {
        if (json.isBlank()) return null
        val root = try {
            JsonParser.parseString(json) as? JsonObject
        } catch (_: Exception) {
            null
        } ?: return null
        val tagName = root.str("tag_name")?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val version = tagName.removePrefix("v")
        if (!AmebaLsVersion.meetsMinimum(version)) return null
        val rawAssets = root.get("assets") as? JsonArray ?: return null
        val assets = rawAssets.mapNotNull { entry ->
            val obj = entry as? JsonObject ?: return@mapNotNull null
            val name = obj.str("name")?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val url = obj.str("browser_download_url")?.trim() ?: return@mapNotNull null
            if (!url.startsWith(ALLOWED_DOWNLOAD_PREFIX)) return@mapNotNull null
            val digest = obj.str("digest")?.trim()
                ?.takeIf { it.startsWith("sha256:", ignoreCase = true) }
                ?.substringAfter(':')
                ?.takeIf { it.length == 64 && it.all { c -> c in '0'..'9' || c in 'a'..'f' || c in 'A'..'F' } }
                ?.lowercase()
            ReleaseAsset(name = name, downloadUrl = url, sha256 = digest)
        }
        if (assets.isEmpty()) return null
        return ReleaseInfo(tagName = tagName, version = version, assets = assets)
    }

    fun selectAsset(release: ReleaseInfo, os: OsFamily, arch: CpuArch): ReleaseAsset? {
        val suffix = when (os) {
            OsFamily.LINUX -> when (arch) {
                CpuArch.X86_64 -> "-linux-musl-x86_64.tar.gz"
                CpuArch.AARCH64 -> "-linux-musl-aarch64.tar.gz"
                CpuArch.OTHER -> return null
            }
            OsFamily.MACOS -> when (arch) {
                CpuArch.AARCH64 -> "-darwin-aarch64.tar.gz"
                CpuArch.X86_64 -> "-darwin-x86_64.tar.gz"
                CpuArch.OTHER -> return null
            }
            OsFamily.WINDOWS -> when (arch) {
                // ARM64 Windows runs the x86_64 MSVC static binary via emulation.
                CpuArch.X86_64, CpuArch.AARCH64 -> "-windows-msvc-x86_64.zip"
                CpuArch.OTHER -> return null
            }
            OsFamily.OTHER -> return null
        }
        return release.assets.firstOrNull { it.name.endsWith(suffix) }
    }

    fun verifySha256(file: File, expectedHex: String): Boolean {
        val normalizedExpected = expectedHex.trim().lowercase()
        if (normalizedExpected.length != 64) return false
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().buffered().use { input ->
                val buffer = ByteArray(8192)
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    digest.update(buffer, 0, read)
                }
            }
            val actualHex = digest.digest().joinToString("") { "%02x".format(it) }
            MessageDigest.isEqual(
                actualHex.toByteArray(Charsets.US_ASCII),
                normalizedExpected.toByteArray(Charsets.US_ASCII)
            )
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Extracts [archive] to a temporary directory, locates the `ameba-ls`
     * executable (ignoring `.dwarf`/`.pdb` debug companions), marks it
     * executable, validates it via [validator], and installs it into [targetDir].
     */
    internal fun extractAndInstall(
        archive: File,
        isZip: Boolean,
        targetDir: File,
        executableNames: List<String> = AmebaLsDetector.executableNames(),
        validator: (String) -> String? = AmebaLsDetector::validate
    ): InstallResult {
        val tempDir = try {
            FileUtil.createTempDirectory("ameba-ls-extract-", null)
        } catch (e: Exception) {
            return InstallResult.Failed("Failed to create temporary directory: ${e.message ?: "unknown error"}")
        }
        try {
            val decompressor = if (isZip) {
                Decompressor.Zip(archive.toPath())
            } else {
                Decompressor.Tar(archive.toPath())
            }
            decompressor.extract(tempDir.toPath())

            val extracted = findBinaryInTree(tempDir, executableNames)
                ?: return InstallResult.Failed("Archive did not contain an ameba-ls executable.")
            if (!SystemInfo.isWindows) {
                extracted.setExecutable(true)
            }
            val rawVersion = validator(extracted.absolutePath)
                ?: return InstallResult.Failed("Downloaded ameba-ls binary failed validation.")
            val version = AmebaLsVersion.parse(rawVersion)
            if (version == null || !AmebaLsVersion.meetsMinimum(rawVersion)) {
                return InstallResult.Failed(
                    "Downloaded ameba-ls version (${version ?: rawVersion}) is older than ${AmebaLsVersion.MINIMUM}."
                )
            }
            if (!targetDir.isDirectory && !targetDir.mkdirs()) {
                return InstallResult.Failed("Failed to create directory '${targetDir.absolutePath}'.")
            }
            val dest = File(targetDir, extracted.name)
            moveOrCopyReplacing(extracted, dest)
            if (!SystemInfo.isWindows) {
                dest.setExecutable(true)
            }
            return InstallResult.Installed(dest.absolutePath, version)
        } catch (e: Exception) {
            return InstallResult.Failed("Failed to extract ameba-ls archive: ${e.message ?: "unknown error"}")
        } finally {
            FileUtil.delete(tempDir)
        }
    }

    /**
     * Finds the highest-versioned executable `ameba-ls` under [root] that
     * meets [AmebaLsVersion.MINIMUM]. Pure filesystem check (EDT-safe).
     */
    fun findManagedBinary(
        root: File = managedInstallRoot(),
        executableNames: List<String> = AmebaLsDetector.executableNames()
    ): String? {
        if (!root.isDirectory) return null
        val children = root.listFiles() ?: return null
        val candidates = children.mapNotNull { dir ->
            if (!dir.isDirectory) return@mapNotNull null
            val version = dir.name
            if (!AmebaLsVersion.meetsMinimum(version)) return@mapNotNull null
            val binary = executableNames.asSequence()
                .map { File(dir, it) }
                .firstOrNull { it.isFile && it.canExecute() }
                ?: return@mapNotNull null
            version to binary.absolutePath
        }
        return candidates
            .maxWithOrNull { a, b -> AmebaLsVersion.compare(a.first, b.first) ?: a.first.compareTo(b.first) }
            ?.second
    }

    /**
     * Starts a cancellable background download of the latest official
     * `ameba-ls` release for the current OS and CPU architecture.
     * [onComplete] runs on the EDT with the installed path on success or null
     * on failure/cancellation.
     */
    fun downloadAsync(project: Project, onComplete: ((String?) -> Unit)? = null) {
        if (project.isDisposed) {
            onComplete?.invoke(null)
            return
        }
        if (!downloadRunning.compareAndSet(false, true)) {
            AmebaNotifications.info(
                project,
                "ameba-ls download in progress",
                "An ameba-ls download is already running."
            )
            return
        }
        object : Task.Backgroundable(project, "Downloading ameba-ls", true) {
            override fun run(indicator: ProgressIndicator) {
                var installedPath: String? = null
                try {
                    installedPath = executeDownload(project, indicator)
                } catch (e: ProcessCanceledException) {
                    throw e
                } catch (e: Exception) {
                    notifyFailure(project, "Failed to download ameba-ls: ${e.message ?: "unknown error"}")
                } finally {
                    downloadRunning.set(false)
                    val finalPath = installedPath
                    ApplicationManager.getApplication().invokeLater {
                        if (!project.isDisposed) {
                            if (finalPath != null) {
                                AmebaLsBinary.clearCache(project)
                                AmebaLspBridge.restartIfNeeded(project)
                                DaemonCodeAnalyzer.getInstance(project).restart("ameba-ls downloaded")
                            }
                            onComplete?.invoke(finalPath)
                        }
                    }
                }
            }
        }.queue()
    }

    private fun executeDownload(project: Project, indicator: ProgressIndicator): String? {
        indicator.text = "Checking latest ameba-ls release..."
        indicator.isIndeterminate = true
        val json = HttpRequests.request(RELEASES_API_URL)
            .accept("application/vnd.github+json")
            .userAgent(USER_AGENT)
            .readString(indicator)
        indicator.checkCanceled()

        val release = parseReleaseJson(json)
        if (release == null) {
            notifyFailure(project, "Could not find a compatible ameba-ls release (>= ${AmebaLsVersion.MINIMUM}).")
            return null
        }
        val os = currentOsFamily()
        val arch = currentCpuArch()
        val asset = selectAsset(release, os, arch)
        if (asset == null) {
            notifyFailure(project, "No prebuilt ameba-ls binary is available for $os / $arch.")
            return null
        }

        val targetDir = File(managedInstallRoot(), release.version)
        val existing = AmebaLsDetector.executableNames()
            .asSequence()
            .map { File(targetDir, it) }
            .firstOrNull { it.isFile && it.canExecute() && AmebaLsDetector.validate(it.absolutePath) != null }
        if (existing != null) {
            AmebaNotifications.info(
                project,
                "ameba-ls ${release.version} already installed",
                "Using ${existing.absolutePath}."
            )
            return existing.absolutePath
        }

        val isZip = asset.name.endsWith(".zip", ignoreCase = true)
        val tempArchive = FileUtil.createTempFile("ameba-ls-download-", if (isZip) ".zip" else ".tar.gz", true)
        try {
            indicator.text = "Downloading ${asset.name}..."
            HttpRequests.request(asset.downloadUrl)
                .userAgent(USER_AGENT)
                .saveToFile(tempArchive, indicator)
            indicator.checkCanceled()

            if (asset.sha256 != null) {
                indicator.text = "Verifying checksum..."
                if (!verifySha256(tempArchive, asset.sha256)) {
                    notifyFailure(project, "SHA-256 verification failed for ${asset.name}.")
                    return null
                }
            }

            indicator.text = "Installing ameba-ls ${release.version}..."
            return when (val result = extractAndInstall(tempArchive, isZip, targetDir)) {
                is InstallResult.Installed -> {
                    AmebaNotifications.info(
                        project,
                        "ameba-ls ${result.version} installed",
                        "Installed to ${result.binaryPath}."
                    )
                    result.binaryPath
                }
                is InstallResult.Failed -> {
                    notifyFailure(project, result.reason)
                    null
                }
            }
        } finally {
            FileUtil.delete(tempArchive)
        }
    }

    private fun notifyFailure(project: Project, reason: String) {
        if (project.isDisposed) return
        val docsAction = object : NotificationAction("Manual installation instructions") {
            override fun actionPerformed(event: AnActionEvent, notification: com.intellij.notification.Notification) {
                notification.expire()
                BrowserUtil.browse(DOCS_URL)
            }
        }
        AmebaNotifications.error(
            project,
            "Cannot download ameba-ls",
            reason,
            "You can also install ameba-ls manually (for example via Homebrew or GitHub Releases) and configure its path in Settings.",
            docsAction
        )
    }

    private fun findBinaryInTree(root: File, executableNames: List<String>): File? {
        val allowed = executableNames.toSet()
        return root.walkTopDown()
            .firstOrNull { it.isFile && it.name in allowed }
    }

    private fun moveOrCopyReplacing(source: File, target: File) {
        try {
            Files.move(source.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
        } catch (_: Exception) {
            Files.copy(source.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }

    private fun JsonObject.str(name: String): String? =
        (get(name) as? JsonPrimitive)?.takeIf { it.isString }?.asString
}
