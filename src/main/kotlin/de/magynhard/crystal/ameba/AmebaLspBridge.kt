package de.magynhard.crystal.ameba

import com.intellij.openapi.extensions.ExtensionPointName
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import de.magynhard.crystal.inspections.CrystalInspectionScope
import de.magynhard.crystal.sdk.AmebaLsBinary
import de.magynhard.crystal.sdk.CrystalSettings

/**
 * Decouples core Ameba code from the optional `com.intellij.modules.lsp`
 * integration fragment (`crystal-ameba-lsp.xml`). Core packages never import
 * `com.intellij.platform.lsp.*` or `org.eclipse.lsp4j.*`.
 */
interface AmebaLspBridge {
    fun isActiveForProject(project: Project): Boolean
    fun isActiveForFile(project: Project, file: VirtualFile): Boolean
    fun restartIfNeeded(project: Project)

    companion object {
        val EP_NAME: ExtensionPointName<AmebaLspBridge> =
            ExtensionPointName.create("de.magynhard.crystal.amebaLspBridge")

        fun isLspPlatformAvailable(): Boolean = EP_NAME.extensionList.isNotEmpty()

        fun isActiveForProject(project: Project): Boolean {
            if (project.isDisposed) return false
            return EP_NAME.extensionList.any { it.isActiveForProject(project) }
        }

        fun isActiveForFile(project: Project, file: VirtualFile): Boolean {
            if (project.isDisposed) return false
            return EP_NAME.extensionList.any { it.isActiveForFile(project, file) }
        }

        fun restartIfNeeded(project: Project) {
            if (project.isDisposed) return
            EP_NAME.extensionList.forEach { it.restartIfNeeded(project) }
        }
    }
}

/**
 * Shared eligibility and fallback rules deciding whether `ameba-ls` handles
 * live linting for a project or file. Pure core logic (no LSP imports).
 */
object AmebaLspEligibility {

    enum class FallbackReason {
        DISABLED_IN_SETTINGS,
        LSP_UNAVAILABLE,
        CUSTOM_CONFIG_SET,
        EXPLICIT_CLI_PATH,
        NO_BINARY
    }

    /**
     * Returns null when `ameba-ls` is eligible to handle live diagnostics for
     * [project], or the specific [FallbackReason] why the CLI pipeline stays
     * active instead.
     */
    fun fallbackReason(project: Project): FallbackReason? {
        val state = CrystalSettings.getInstance(project).state
        return fallbackReason(
            amebaEnabled = state.amebaEnabled,
            useLanguageServer = state.amebaUseLanguageServer,
            lspAvailable = AmebaLspBridge.isLspPlatformAvailable(),
            configPath = state.amebaConfigPath,
            cliPath = state.amebaPath,
            lsPath = state.amebaLsPath,
            resolveLs = { AmebaLsBinary.resolve(project) }
        )
    }

    internal fun fallbackReason(
        amebaEnabled: Boolean,
        useLanguageServer: Boolean,
        lspAvailable: Boolean,
        configPath: String,
        cliPath: String,
        lsPath: String,
        resolveLs: () -> AmebaLsBinary.Resolved?
    ): FallbackReason? {
        if (!amebaEnabled || !useLanguageServer) return FallbackReason.DISABLED_IN_SETTINGS
        if (!lspAvailable) return FallbackReason.LSP_UNAVAILABLE
        // ameba-ls 0.2.1 has no --config flag and always auto-discovers .ameba.yml.
        if (configPath.isNotBlank()) return FallbackReason.CUSTOM_CONFIG_SET
        // Respect an explicit CLI binary override unless ameba-ls is also pinned explicitly.
        if (cliPath.isNotBlank() && lsPath.isBlank()) return FallbackReason.EXPLICIT_CLI_PATH
        if (resolveLs() == null) return FallbackReason.NO_BINARY
        return null
    }

    fun isEligibleForProject(project: Project): Boolean =
        !project.isDisposed && fallbackReason(project) == null

    fun isEligibleForFile(project: Project, file: VirtualFile): Boolean {
        if (!isEligibleForProject(project)) return false
        return isLintableLocalFile(project, file)
    }

    internal fun isLintableLocalFile(project: Project, file: VirtualFile): Boolean {
        if (!file.isInLocalFileSystem || file.isDirectory) return false
        val ext = file.extension?.lowercase() ?: return false
        if (ext != "cr" && ext != "ecr") return false
        return CrystalInspectionScope.isProjectSource(project, file)
    }
}
