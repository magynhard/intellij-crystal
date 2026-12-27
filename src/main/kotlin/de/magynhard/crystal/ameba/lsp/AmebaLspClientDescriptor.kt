package de.magynhard.crystal.ameba.lsp

import com.intellij.execution.ExecutionException
import com.intellij.execution.configurations.GeneralCommandLine
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.platform.lsp.api.ProjectWideLspClientDescriptor
import com.intellij.platform.lsp.api.customization.LspCallHierarchyDisabled
import com.intellij.platform.lsp.api.customization.LspCodeLensDisabled
import com.intellij.platform.lsp.api.customization.LspCommandsDisabled
import com.intellij.platform.lsp.api.customization.LspCompletionDisabled
import com.intellij.platform.lsp.api.customization.LspCustomization
import com.intellij.platform.lsp.api.customization.LspDocumentColorDisabled
import com.intellij.platform.lsp.api.customization.LspDocumentHighlightsDisabled
import com.intellij.platform.lsp.api.customization.LspDocumentLinkDisabled
import com.intellij.platform.lsp.api.customization.LspDocumentSymbolDisabled
import com.intellij.platform.lsp.api.customization.LspFindReferencesDisabled
import com.intellij.platform.lsp.api.customization.LspFoldingRangeDisabled
import com.intellij.platform.lsp.api.customization.LspFormattingDisabled
import com.intellij.platform.lsp.api.customization.LspGoToDefinitionDisabled
import com.intellij.platform.lsp.api.customization.LspGoToTypeDefinitionDisabled
import com.intellij.platform.lsp.api.customization.LspHoverDisabled
import com.intellij.platform.lsp.api.customization.LspInlayHintDisabled
import com.intellij.platform.lsp.api.customization.LspOnTypeFormattingDisabled
import com.intellij.platform.lsp.api.customization.LspOptimizeImportsDisabled
import com.intellij.platform.lsp.api.customization.LspRenameDisabled
import com.intellij.platform.lsp.api.customization.LspSelectionRangeDisabled
import com.intellij.platform.lsp.api.customization.LspSemanticTokensDisabled
import com.intellij.platform.lsp.api.customization.LspSignatureHelpDisabled
import com.intellij.platform.lsp.api.customization.LspTypeHierarchyDisabled
import com.intellij.platform.lsp.api.customization.LspWorkspaceSymbolDisabled
import de.magynhard.crystal.ameba.AmebaLspEligibility
import de.magynhard.crystal.sdk.AmebaLsBinary
import java.nio.charset.StandardCharsets

/**
 * Configures the IntelliJ Platform LSP client for `ameba-ls --stdio`.
 *
 * Only diagnostics and diagnostic quick fixes are enabled; all other LSP
 * features stay explicitly disabled so the plugin's native PSI stack remains
 * the sole owner of completion, navigation, hover, formatting, and rename.
 */
internal class AmebaLspClientDescriptor(project: Project) :
    ProjectWideLspClientDescriptor(project, "Ameba") {

    override val lspCustomization: LspCustomization = AmebaLspCustomization(project)

    override fun isSupportedFile(file: VirtualFile): Boolean {
        return AmebaLspEligibility.isEligibleForFile(project, file)
    }

    override fun getLanguageId(file: VirtualFile): String {
        return if (file.extension.equals("ecr", ignoreCase = true)) "ecr" else "crystal"
    }

    override fun createCommandLine(): GeneralCommandLine {
        val binary = AmebaLsBinary.resolve(project)
            ?: throw ExecutionException("No usable ameba-ls binary found.")
        return GeneralCommandLine(binary.path, "--stdio")
            .withCharset(StandardCharsets.UTF_8)
            .withWorkDirectory(project.basePath)
    }
}

internal class AmebaLspCustomization(project: Project) : LspCustomization() {
    override val diagnosticsCustomizer = AmebaLspDiagnosticsSupport(project)
    override val codeActionsCustomizer = AmebaLspCodeActionsSupport()

    override val goToDefinitionCustomizer = LspGoToDefinitionDisabled
    override val goToTypeDefinitionCustomizer = LspGoToTypeDefinitionDisabled
    override val hoverCustomizer = LspHoverDisabled
    override val completionCustomizer = LspCompletionDisabled
    override val semanticTokensCustomizer = LspSemanticTokensDisabled
    override val commandsCustomizer = LspCommandsDisabled
    override val formattingCustomizer = LspFormattingDisabled
    override val onTypeFormattingCustomizer = LspOnTypeFormattingDisabled
    override val findReferencesCustomizer = LspFindReferencesDisabled
    override val optimizeImportsCustomizer = LspOptimizeImportsDisabled
    override val documentColorCustomizer = LspDocumentColorDisabled
    override val documentLinkCustomizer = LspDocumentLinkDisabled
    override val foldingRangeCustomizer = LspFoldingRangeDisabled
    override val inlayHintCustomizer = LspInlayHintDisabled
    override val documentHighlightsCustomizer = LspDocumentHighlightsDisabled
    override val signatureHelpCustomizer = LspSignatureHelpDisabled
    override val documentSymbolCustomizer = LspDocumentSymbolDisabled
    override val workspaceSymbolCustomizer = LspWorkspaceSymbolDisabled
    override val callHierarchyCustomizer = LspCallHierarchyDisabled
    override val typeHierarchyCustomizer = LspTypeHierarchyDisabled
    override val selectionRangeCustomizer = LspSelectionRangeDisabled
    override val codeLensCustomizer = LspCodeLensDisabled
    override val renameCustomizer = LspRenameDisabled
}
