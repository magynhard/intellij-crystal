package de.magynhard.crystal.sdk

import com.intellij.openapi.util.SystemInfo
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Locates and validates the `ameba-ls` language server executable.
 *
 * Unlike the `ameba` CLI, `ameba-ls --version` prints only the bare version
 * string (e.g. `0.2.1`) without naming the binary. Validation therefore checks
 * `--version` for a parseable version and confirms identity via `--help`
 * containing `"ameba"` when the version output does not already mention it.
 */
object AmebaLsDetector {

    private const val PROCESS_TIMEOUT_SECONDS = 10L

    /**
     * Attempts to find the `ameba-ls` executable automatically.
     * Checks PATH first, then known installation locations.
     */
    fun detect(pathLookup: (String) -> File? = ::findOnPath): String? {
        for (name in executableNames()) {
            try {
                pathLookup(name)?.takeIf { it.isFile && it.canExecute() }?.let { return it.absolutePath }
            } catch (_: Exception) {
                // A broken PATH entry must not abort detection.
            }
        }
        return knownLocations().firstOrNull { File(it).let { file -> file.isFile && file.canExecute() } }
    }

    /**
     * Validates that [path] is a working `ameba-ls` executable and returns its
     * `--version` output on success, or null on failure. Never throws.
     */
    fun validate(path: String): String? = validate(path, ::runCommand)

    internal fun validate(path: String, runner: (List<String>) -> String?): String? {
        if (path.isBlank()) return null
        val versionOutput = runner(listOf(path, "--version")) ?: return null
        if (versionOutput.isBlank()) return null
        if (AmebaLsVersion.parse(versionOutput) == null) return null
        if (versionOutput.contains("ameba", ignoreCase = true)) return versionOutput
        val helpOutput = runner(listOf(path, "--help")) ?: return null
        return if (helpOutput.contains("ameba", ignoreCase = true)) versionOutput else null
    }

    internal fun executableNames(): List<String> =
        if (SystemInfo.isWindows) listOf("ameba-ls.exe", "ameba-ls") else listOf("ameba-ls")

    internal fun knownLocations(
        home: String = System.getProperty("user.home"),
        isWindows: Boolean = SystemInfo.isWindows,
        localAppData: String? = System.getenv("LOCALAPPDATA")
    ): List<String> {
        val locations = mutableListOf(
            "/opt/homebrew/bin/ameba-ls",
            "/usr/local/bin/ameba-ls",
            "/usr/bin/ameba-ls",
            "$home/.local/bin/ameba-ls",
            "$home/bin/ameba-ls",
            "$home/.shards/bin/ameba-ls"
        )
        if (isWindows) {
            locations.add("C:\\Program Files\\Ameba\\ameba-ls.exe")
            if (!localAppData.isNullOrBlank()) {
                locations.add("$localAppData\\ameba-ls\\ameba-ls.exe")
            }
        }
        return locations
    }

    private fun findOnPath(name: String): File? {
        val cmd = if (SystemInfo.isWindows) arrayOf("where", name) else arrayOf("which", name)
        val process = ProcessBuilder(*cmd)
            .redirectErrorStream(true)
            .start()
        val output = process.inputStream.bufferedReader().readText().trim()
        if (process.waitFor() != 0 || output.isBlank()) return null
        return File(output.lines().first().trim()).takeIf { it.canExecute() }
    }

    private fun runCommand(command: List<String>): String? {
        return try {
            val process = ProcessBuilder(command)
                .redirectErrorStream(true)
                .start()
            // Close STDIN first so wrapper scripts never block waiting for input.
            try {
                process.outputStream.close()
            } catch (_: Exception) {
                // Already closed by the child process.
            }
            val finished = process.waitFor(PROCESS_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                return null
            }
            val output = try {
                process.inputStream.bufferedReader().readText().trim()
            } catch (_: Exception) {
                return null
            }
            if (process.exitValue() != 0) null else output
        } catch (_: Exception) {
            null
        }
    }
}
