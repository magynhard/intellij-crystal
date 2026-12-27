package de.magynhard.crystal.ameba.lsp

import com.intellij.codeInsight.daemon.HighlightDisplayKey
import com.intellij.codeInsight.intention.IntentionAction
import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.TextRange
import com.intellij.platform.lsp.api.customization.LspCallHierarchyDisabled
import com.intellij.platform.lsp.api.customization.LspCodeLensDisabled
import com.intellij.platform.lsp.api.customization.LspCommandsDisabled
import com.intellij.platform.lsp.api.customization.LspCompletionDisabled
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
import com.intellij.profile.codeInspection.InspectionProjectProfileManager
import com.intellij.psi.PsiFile
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import de.magynhard.crystal.ameba.AmebaFileFix
import de.magynhard.crystal.ameba.AmebaInspection
import de.magynhard.crystal.ameba.AmebaLspBridge
import de.magynhard.crystal.ameba.AmebaLspEligibility
import de.magynhard.crystal.ameba.EmptyCollectionTypeFix
import de.magynhard.crystal.ameba.SingleQuoteToDoubleQuoteFix
import de.magynhard.crystal.inspections.CrystalPrefixUnusedVariableFix
import de.magynhard.crystal.sdk.AmebaLsBinary
import de.magynhard.crystal.sdk.CrystalSettings
import org.eclipse.lsp4j.Diagnostic
import org.eclipse.lsp4j.DiagnosticSeverity
import org.eclipse.lsp4j.Position
import org.eclipse.lsp4j.Range
import org.eclipse.lsp4j.jsonrpc.messages.Either

class AmebaLspIntegrationTest : BasePlatformTestCase() {

    private val resolvedLs = AmebaLsBinary.Resolved("/usr/local/bin/ameba-ls", "0.2.1", AmebaLsBinary.Source.SYSTEM)

    fun testLspPlatformBridgeLoadsIn262Runtime() {
        assertTrue(
            "crystal-ameba-lsp.xml must load in the 262 test platform so AmebaLspBridge is registered",
            AmebaLspBridge.isLspPlatformAvailable()
        )
    }

    fun testEligibilityMatrix() {
        assertNull(
            AmebaLspEligibility.fallbackReason(
                amebaEnabled = true,
                useLanguageServer = true,
                lspAvailable = true,
                configPath = "",
                cliPath = "",
                lsPath = "",
                resolveLs = { resolvedLs }
            )
        )
        assertEquals(
            AmebaLspEligibility.FallbackReason.DISABLED_IN_SETTINGS,
            AmebaLspEligibility.fallbackReason(false, true, true, "", "", "") { resolvedLs }
        )
        assertEquals(
            AmebaLspEligibility.FallbackReason.DISABLED_IN_SETTINGS,
            AmebaLspEligibility.fallbackReason(true, false, true, "", "", "") { resolvedLs }
        )
        assertEquals(
            AmebaLspEligibility.FallbackReason.LSP_UNAVAILABLE,
            AmebaLspEligibility.fallbackReason(true, true, false, "", "", "") { resolvedLs }
        )
        assertEquals(
            AmebaLspEligibility.FallbackReason.CUSTOM_CONFIG_SET,
            AmebaLspEligibility.fallbackReason(true, true, true, "/custom/.ameba.yml", "", "") { resolvedLs }
        )
        assertEquals(
            AmebaLspEligibility.FallbackReason.EXPLICIT_CLI_PATH,
            AmebaLspEligibility.fallbackReason(true, true, true, "", "/custom/ameba", "") { resolvedLs }
        )
        assertNull(
            "Explicit ameba-ls path must win even when CLI path is also set",
            AmebaLspEligibility.fallbackReason(true, true, true, "", "/custom/ameba", "/custom/ameba-ls") { resolvedLs }
        )
        assertEquals(
            AmebaLspEligibility.FallbackReason.NO_BINARY,
            AmebaLspEligibility.fallbackReason(true, true, true, "", "", "") { null }
        )
    }

    fun testDiagnosticsSupportMessageAndSeverity() {
        val support = AmebaLspDiagnosticsSupport(project)
        val diag = diagnostic("Style/VerboseBlock", DiagnosticSeverity.Information, "Use short block notation.")
        assertEquals("Use short block notation. [Ameba: Style/VerboseBlock]", support.getMessage(diag))
        assertEquals("Use short block notation. [Ameba: Style/VerboseBlock]", support.getTooltip(diag))
        assertEquals(
            "Plain message",
            support.getMessage(Diagnostic(Range(Position(0, 0), Position(0, 1)), "Plain message", DiagnosticSeverity.Warning, "ameba"))
        )
        assertEquals(HighlightSeverity.WEAK_WARNING, support.getHighlightSeverity(diag))
        assertEquals(
            HighlightSeverity.WARNING,
            support.getHighlightSeverity(diagnostic("Lint/UselessAssign", DiagnosticSeverity.Warning, "msg"))
        )
        assertEquals(
            HighlightSeverity.ERROR,
            support.getHighlightSeverity(diagnostic("Lint/Syntax", DiagnosticSeverity.Error, "msg"))
        )
    }

    fun testCrQuickFixesPreserveLspActionsAndAddLocalSyntaxFixesWithoutDuplicates() {
        val support = AmebaLspDiagnosticsSupport(project)
        val lspFix = fakeAction("Fix Lint/UselessAssign")
        val lspIgnore = fakeAction("Ignore Lint/UselessAssign")

        val unusedFile = myFixture.configureByText("unused.cr", "x = 1\n")
        val unusedFixes = support.buildQuickFixes(
            unusedFile,
            diagnostic("Lint/UselessAssign", DiagnosticSeverity.Warning, "Useless assignment"),
            TextRange(0, 1),
            listOf(lspFix, lspIgnore)
        )
        assertEquals(listOf("Fix Lint/UselessAssign", "Ignore Lint/UselessAssign"), unusedFixes.map { it.text })
        assertTrue(unusedFixes.none { it is AmebaFileFix || it is CrystalPrefixUnusedVariableFix })

        val quoteFile = myFixture.configureByText("quote.cr", "s = 'hello'\n")
        val quoteStart = quoteFile.text.indexOf('\'')
        val quoteFixes = support.buildQuickFixes(
            quoteFile,
            diagnostic("Lint/Syntax", DiagnosticSeverity.Error, "char literal error"),
            TextRange(quoteStart, quoteStart + 1),
            listOf(lspIgnore)
        )
        assertTrue(quoteFixes.any { it.text == "Ignore Lint/UselessAssign" })
        assertTrue(quoteFixes.any { it is SingleQuoteToDoubleQuoteFix })

        val emptyFile = myFixture.configureByText("empty.cr", "a = []\n")
        val bracketStart = emptyFile.text.indexOf('[')
        val emptyFixes = support.buildQuickFixes(
            emptyFile,
            diagnostic("Lint/Syntax", DiagnosticSeverity.Error, "empty array"),
            TextRange(bracketStart, bracketStart + 1),
            emptyList()
        )
        assertTrue(emptyFixes.any { it is EmptyCollectionTypeFix })
    }

    fun testEcrQuickFixesDropAllLspFixesAndKeepOnlyLocalQuoteFix() {
        val support = AmebaLspDiagnosticsSupport(project)
        val lspFix = fakeAction("Fix Lint/UselessAssign")
        val lspIgnore = fakeAction("Ignore Lint/UselessAssign")

        val ecrFile = myFixture.configureByText("page.ecr", "<% x = 1 %>\n")
        val fixes = support.buildQuickFixes(
            ecrFile,
            diagnostic("Lint/UselessAssign", DiagnosticSeverity.Warning, "Useless assignment"),
            TextRange(3, 4),
            listOf(lspFix, lspIgnore)
        )
        assertTrue("Expected all ameba-ls quick fixes dropped on .ecr, got: ${fixes.map { it.text }}", fixes.isEmpty())

        val ecrQuoteFile = myFixture.configureByText("quote.ecr", "<% s = 'hello' %>\n")
        val quoteStart = ecrQuoteFile.text.indexOf('\'')
        val quoteFixes = support.buildQuickFixes(
            ecrQuoteFile,
            diagnostic("Lint/Syntax", DiagnosticSeverity.Error, "char literal error"),
            TextRange(quoteStart, quoteStart + 1),
            listOf(lspFix, lspIgnore)
        )
        assertEquals(1, quoteFixes.size)
        assertTrue(quoteFixes.single() is SingleQuoteToDoubleQuoteFix)
    }

    fun testCustomizationDisablesAllNonDiagnosticFeatures() {
        val customization: com.intellij.platform.lsp.api.customization.LspCustomization =
            AmebaLspCustomization(project)
        assertTrue(customization.diagnosticsCustomizer is AmebaLspDiagnosticsSupport)
        assertTrue(customization.codeActionsCustomizer is AmebaLspCodeActionsSupport)
        val codeActions = customization.codeActionsCustomizer as AmebaLspCodeActionsSupport
        assertTrue(codeActions.quickFixesSupport)
        assertFalse(codeActions.intentionActionsSupport)

        assertSame(LspGoToDefinitionDisabled, customization.goToDefinitionCustomizer)
        assertSame(LspGoToTypeDefinitionDisabled, customization.goToTypeDefinitionCustomizer)
        assertSame(LspHoverDisabled, customization.hoverCustomizer)
        assertSame(LspCompletionDisabled, customization.completionCustomizer)
        assertSame(LspSemanticTokensDisabled, customization.semanticTokensCustomizer)
        assertSame(LspCommandsDisabled, customization.commandsCustomizer)
        assertSame(LspFormattingDisabled, customization.formattingCustomizer)
        assertSame(LspOnTypeFormattingDisabled, customization.onTypeFormattingCustomizer)
        assertSame(LspFindReferencesDisabled, customization.findReferencesCustomizer)
        assertSame(LspOptimizeImportsDisabled, customization.optimizeImportsCustomizer)
        assertSame(LspDocumentColorDisabled, customization.documentColorCustomizer)
        assertSame(LspDocumentLinkDisabled, customization.documentLinkCustomizer)
        assertSame(LspFoldingRangeDisabled, customization.foldingRangeCustomizer)
        assertSame(LspInlayHintDisabled, customization.inlayHintCustomizer)
        assertSame(LspDocumentHighlightsDisabled, customization.documentHighlightsCustomizer)
        assertSame(LspSignatureHelpDisabled, customization.signatureHelpCustomizer)
        assertSame(LspDocumentSymbolDisabled, customization.documentSymbolCustomizer)
        assertSame(LspWorkspaceSymbolDisabled, customization.workspaceSymbolCustomizer)
        assertSame(LspCallHierarchyDisabled, customization.callHierarchyCustomizer)
        assertSame(LspTypeHierarchyDisabled, customization.typeHierarchyCustomizer)
        assertSame(LspSelectionRangeDisabled, customization.selectionRangeCustomizer)
        assertSame(LspCodeLensDisabled, customization.codeLensCustomizer)
        assertSame(LspRenameDisabled, customization.renameCustomizer)
    }

    fun testRespectsAmebaInspectionProfileToggle() {
        val file = myFixture.configureByText("app.cr", "puts 1\n")
        val key = HighlightDisplayKey.find(AmebaInspection.SHORT_NAME) ?: return
        val profile = InspectionProjectProfileManager.getInstance(project).currentProfile
        val saved = profile.isToolEnabled(key, file)
        val state = CrystalSettings.getInstance(project).state
        val savedEnabled = state.amebaEnabled
        val savedUseLs = state.amebaUseLanguageServer
        try {
            state.amebaEnabled = true
            state.amebaUseLanguageServer = true
            profile.setToolEnabled(AmebaInspection.SHORT_NAME, false)
            assertFalse(AmebaLspDiagnosticsSupport.isAmebaInspectionEnabled(project, file))
            profile.setToolEnabled(AmebaInspection.SHORT_NAME, true)
            assertTrue(AmebaLspDiagnosticsSupport.isAmebaInspectionEnabled(project, file))
        } finally {
            profile.setToolEnabled(AmebaInspection.SHORT_NAME, saved)
            state.amebaEnabled = savedEnabled
            state.amebaUseLanguageServer = savedUseLs
        }
    }

    private fun diagnostic(rule: String, severity: DiagnosticSeverity, message: String): Diagnostic {
        return Diagnostic(Range(Position(0, 0), Position(0, 1)), message, severity, "ameba", rule).apply {
            code = Either.forLeft(rule)
        }
    }

    private fun fakeAction(title: String): IntentionAction = object : IntentionAction {
        override fun getText(): String = title
        override fun getFamilyName(): String = "Ameba"
        override fun isAvailable(project: Project, editor: Editor?, file: PsiFile?): Boolean = true
        override fun invoke(project: Project, editor: Editor?, file: PsiFile?) {}
        override fun startInWriteAction(): Boolean = false
    }
}
