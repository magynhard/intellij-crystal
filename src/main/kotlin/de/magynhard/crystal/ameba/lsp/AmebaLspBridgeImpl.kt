package de.magynhard.crystal.ameba.lsp

import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.platform.lsp.api.LspClientManager
import de.magynhard.crystal.ameba.AmebaLspBridge
import de.magynhard.crystal.ameba.AmebaLspEligibility

/**
 * Extension implementation registered only when `com.intellij.modules.lsp` is
 * present (`META-INF/crystal-ameba-lsp.xml`).
 */
internal class AmebaLspBridgeImpl : AmebaLspBridge {

    override fun isActiveForProject(project: Project): Boolean {
        return AmebaLspEligibility.isEligibleForProject(project)
    }

    override fun isActiveForFile(project: Project, file: VirtualFile): Boolean {
        return AmebaLspEligibility.isEligibleForFile(project, file)
    }

    override fun restartIfNeeded(project: Project) {
        if (project.isDisposed) return
        LspClientManager.getInstance(project)
            .stopAndRestartClientsIfNeeded(AmebaLspIntegrationProvider::class.java)
    }
}
