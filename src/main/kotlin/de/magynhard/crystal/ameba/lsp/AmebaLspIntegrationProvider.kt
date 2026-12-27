package de.magynhard.crystal.ameba.lsp

import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.platform.lsp.api.LspClient
import com.intellij.platform.lsp.api.LspIntegrationProvider
import com.intellij.platform.lsp.api.lsWidget.LspClientWidgetItem
import de.magynhard.crystal.CrystalIcons
import de.magynhard.crystal.ameba.AmebaLspEligibility
import de.magynhard.crystal.sdk.CrystalSettingsConfigurable

/**
 * Starts `ameba-ls` when a lintable Crystal or ECR project source file opens
 * and [AmebaLspEligibility] selects the language server backend.
 */
internal class AmebaLspIntegrationProvider : LspIntegrationProvider {

    override fun fileOpened(
        project: Project,
        file: VirtualFile,
        clientStarter: LspIntegrationProvider.LspClientStarter
    ) {
        if (AmebaLspEligibility.isEligibleForFile(project, file)) {
            clientStarter.ensureClientStarted(AmebaLspClientDescriptor(project))
        }
    }

    override fun createWidgetItem(
        lspClient: LspClient,
        currentFile: VirtualFile?
    ): LspClientWidgetItem {
        return LspClientWidgetItem(
            lspClient,
            currentFile,
            CrystalIcons.FILE,
            CrystalSettingsConfigurable::class.java
        )
    }
}
