package de.magynhard.crystal.sdk

import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Key
import java.io.File

/**
 * Resolves the effective `ameba-ls` executable for a project, caching per
 * project across calls and invalidating whenever settings or candidate file
 * timestamps change.
 *
 * Resolution order:
 * 1. Manual `amebaLsPath` from settings (fails closed when invalid or too old
 *    — no silent fallback, so misconfiguration surfaces).
 * 2. Project-local `<project>/bin/ameba-ls` (no `shard.yml` requirement).
 * 3. System `PATH` and known installation locations ([AmebaLsDetector]).
 * 4. IDE-managed download ([AmebaLsDownload.findManagedBinary]).
 */
object AmebaLsBinary {

    enum class Source { SETTINGS, PROJECT, SYSTEM, MANAGED }

    data class Resolved(val path: String, val version: String, val source: Source)

    sealed interface VersionProblem {
        data class TooOld(val path: String, val version: String) : VersionProblem
        data class Undetermined(val path: String) : VersionProblem
    }

    fun resolve(project: Project): Resolved? =
        resolve(project, detectSystem = { AmebaLsDetector.detect() }, findManaged = { AmebaLsDownload.findManagedBinary() })

    /**
     * Finds the first discoverable `ameba-ls` candidate for the settings
     * Detect action: project-local `bin/ameba-ls`, then system `PATH`/known
     * locations, then the IDE-managed download directory.
     */
    fun detectCandidate(project: Project): Pair<String, Source>? =
        detectCandidate(
            project,
            detectSystem = { AmebaLsDetector.detect() },
            findManaged = { AmebaLsDownload.findManagedBinary() }
        )

    internal fun detectCandidate(
        project: Project,
        detectSystem: () -> String?,
        findManaged: () -> String?
    ): Pair<String, Source>? {
        projectBinaryFile(project)?.takeIf { it.canExecuteFile() }?.let {
            return it.absolutePath to Source.PROJECT
        }
        try {
            detectSystem()
        } catch (_: Exception) {
            null
        }?.let { return it to Source.SYSTEM }
        try {
            findManaged()
        } catch (_: Exception) {
            null
        }?.let { return it to Source.MANAGED }
        return null
    }

    internal fun resolve(
        project: Project,
        detectSystem: () -> String?,
        findManaged: () -> String? = { null },
        validator: (String) -> String? = AmebaLsDetector::validate
    ): Resolved? {
        val signals = signals(project, findManaged)
        cached(project)?.takeIf { it.first == signals }?.let { return it.second }
        val resolved = resolveUncached(project, detectSystem, findManaged, validator)
        project.putUserData(CACHE_KEY, signals to resolved)
        return resolved
    }

    /**
     * Pure cache peek (no process spawned, safe on the EDT for banners).
     */
    fun cachedResolved(project: Project): Resolved? {
        val signals = signals(project) { AmebaLsDownload.findManagedBinary() }
        return cached(project)?.takeIf { it.first == signals }?.second
    }

    fun clearCache(project: Project) {
        project.putUserData(CACHE_KEY, null)
    }

    private fun cached(project: Project): Pair<Signals, Resolved?>? = project.getUserData(CACHE_KEY)

    private fun resolveUncached(
        project: Project,
        detectSystem: () -> String?,
        findManaged: () -> String?,
        validator: (String) -> String?
    ): Resolved? {
        val manual = CrystalSettings.getInstance(project).state.amebaLsPath.trim()
        if (manual.isNotEmpty()) {
            val version = validator(manual) ?: return null
            if (!AmebaLsVersion.meetsMinimum(version)) return null
            return Resolved(manual, version, Source.SETTINGS)
        }
        usableProjectBinary(project, validator)?.let { (path, version) ->
            return Resolved(path, version, Source.PROJECT)
        }
        val detected = try {
            detectSystem()
        } catch (_: Exception) {
            null
        }
        if (detected != null) {
            val version = validator(detected)
            if (version != null && AmebaLsVersion.meetsMinimum(version)) {
                return Resolved(detected, version, Source.SYSTEM)
            }
        }
        val managed = try {
            findManaged()
        } catch (_: Exception) {
            null
        } ?: return null
        val version = validator(managed) ?: return null
        if (!AmebaLsVersion.meetsMinimum(version)) return null
        return Resolved(managed, version, Source.MANAGED)
    }

    /**
     * The version problem behind a null [resolve], or null when a binary
     * resolves (or nothing `ameba-ls`-related was found).
     * Invariant: `resolve() != null` implies `versionProblem() == null`.
     */
    fun versionProblem(project: Project): VersionProblem? =
        versionProblem(project, detectSystem = { AmebaLsDetector.detect() }, findManaged = { AmebaLsDownload.findManagedBinary() })

    internal fun versionProblem(
        project: Project,
        detectSystem: () -> String?,
        findManaged: () -> String? = { null },
        validator: (String) -> String? = AmebaLsDetector::validate
    ): VersionProblem? {
        val manual = CrystalSettings.getInstance(project).state.amebaLsPath.trim()
        if (manual.isNotEmpty()) {
            val raw = validator(manual) ?: return null
            return problemOf(manual, raw)
        }
        var remembered: VersionProblem? = null
        projectBinaryCandidate(project, validator)?.let { (path, raw) ->
            val problem = problemOf(path, raw)
            if (problem == null) return null
            remembered = problem
        }
        val detected = try {
            detectSystem()
        } catch (_: Exception) {
            null
        }
        if (detected != null) {
            val raw = validator(detected)
            if (raw != null) {
                val problem = problemOf(detected, raw)
                if (problem == null) return null
                remembered = remembered ?: problem
            }
        }
        val managed = try {
            findManaged()
        } catch (_: Exception) {
            null
        } ?: return remembered
        val raw = validator(managed) ?: return remembered
        val managedProblem = problemOf(managed, raw) ?: return null
        return remembered ?: managedProblem
    }

    internal fun problemOf(path: String, rawVersion: String): VersionProblem? {
        val parsed = AmebaLsVersion.parse(rawVersion) ?: return VersionProblem.Undetermined(path)
        if (AmebaLsVersion.meetsMinimum(rawVersion)) return null
        return VersionProblem.TooOld(path, parsed)
    }

    private fun usableProjectBinary(
        project: Project,
        validator: (String) -> String?
    ): Pair<String, String>? {
        val (path, raw) = projectBinaryCandidate(project, validator) ?: return null
        if (!AmebaLsVersion.meetsMinimum(raw)) return null
        return path to raw
    }

    private fun projectBinaryCandidate(
        project: Project,
        validator: (String) -> String?
    ): Pair<String, String>? {
        val file = projectBinaryFile(project) ?: return null
        if (!file.canExecuteFile()) return null
        return validator(file.absolutePath)?.let { file.absolutePath to it }
    }

    private fun projectBinaryFile(project: Project): File? {
        val basePath = project.basePath ?: return null
        return AmebaLsDetector.executableNames()
            .asSequence()
            .map { File(basePath, "bin/$it") }
            .firstOrNull { it.canExecuteFile() }
    }

    private fun File.canExecuteFile(): Boolean = isFile && canExecute()

    private data class Signals(
        val settingsPath: String,
        val settingsFileStamp: Long,
        val projectBinaryState: String,
        val managedPath: String,
        val managedFileStamp: Long
    )

    private fun signals(project: Project, findManaged: () -> String?): Signals {
        val settingsPath = CrystalSettings.getInstance(project).state.amebaLsPath.trim()
        val settingsStamp = if (settingsPath.isNotEmpty()) stampOf(File(settingsPath)) else -1L
        val projectFile = projectBinaryFile(project)
        val projectState = if (projectFile != null && projectFile.canExecuteFile()) {
            "${projectFile.absolutePath}@${projectFile.lastModified()}"
        } else {
            "missing"
        }
        val managedPath = try {
            findManaged().orEmpty()
        } catch (_: Exception) {
            ""
        }
        val managedStamp = if (managedPath.isNotEmpty()) stampOf(File(managedPath)) else -1L
        return Signals(settingsPath, settingsStamp, projectState, managedPath, managedStamp)
    }

    private fun stampOf(file: File): Long {
        return try {
            if (file.isFile) file.lastModified() else -1L
        } catch (_: Exception) {
            -1L
        }
    }

    private val CACHE_KEY = Key.create<Pair<Signals, Resolved?>>("crystal.ameba.ls.binary.cache")
}
