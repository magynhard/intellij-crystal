package de.magynhard.crystal.sdk

/**
 * Minimum supported `ameba-ls` version for the LSP integration.
 *
 * 0.2.1 bundles Ameba 1.7.1, accepts `--stdio`, honors top-level `Globs` and
 * `Excluded`, and refuses stale quick fixes after document edits. Older
 * binaries resolve to nothing so the CLI pipeline stays the fallback.
 */
object AmebaLsVersion {

    const val MINIMUM = "0.2.1"

    private val versionPattern = Regex("""\d+(?:\.\d+)*(?:-[0-9A-Za-z.]+)?""")

    /**
     * Extracts the version number from `ameba-ls --version` output
     * (`"0.2.1"` or `"ameba-ls 0.2.1"` -> `"0.2.1"`). Null when absent.
     */
    fun parse(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        return versionPattern.find(raw)?.value
    }

    /**
     * True when [raw] parses and meets [MINIMUM]. Pre-releases sort below
     * their release (`0.2.1-dev` < `0.2.1`) and are rejected; unparsable
     * output fails closed.
     */
    fun meetsMinimum(raw: String?): Boolean {
        val version = parse(raw) ?: return false
        return CrystalVersionRequirement.satisfies(">= $MINIMUM", version) == true
    }

    /**
     * Compares two version strings numerically using shard SemVer rules.
     * Returns null when either side cannot be parsed.
     */
    fun compare(left: String, right: String): Int? {
        val normalizedLeft = parse(left)?.takeIf { it == left.trim() } ?: return null
        val normalizedRight = parse(right)?.takeIf { it == right.trim() } ?: return null
        return CrystalVersionRequirement.compare(normalizedLeft, normalizedRight)
    }

    /**
     * User-facing one-liner for a [AmebaLsBinary.VersionProblem], shared by
     * balloons and the settings status label.
     */
    fun warningText(problem: AmebaLsBinary.VersionProblem): String {
        return when (problem) {
            is AmebaLsBinary.VersionProblem.TooOld ->
                "ameba-ls ${problem.version} is older than the required $MINIMUM — using CLI fallback."
            is AmebaLsBinary.VersionProblem.Undetermined ->
                "Could not determine the ameba-ls version at ${problem.path} — using CLI fallback."
        }
    }

    /**
     * Warning text for a raw `--version` output, or null when fine (or blank).
     */
    fun warningForRawVersion(path: String, raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val problem = AmebaLsBinary.problemOf(path, raw) ?: return null
        return warningText(problem)
    }
}
