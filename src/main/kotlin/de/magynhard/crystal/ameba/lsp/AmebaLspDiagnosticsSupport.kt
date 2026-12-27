package de.magynhard.crystal.ameba.lsp

import com.intellij.codeInsight.daemon.HighlightDisplayKey
import com.intellij.codeInsight.intention.IntentionAction
import com.intellij.lang.annotation.AnnotationHolder
import com.intellij.lang.injection.InjectedLanguageManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.TextRange
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.platform.lsp.api.customization.LspDiagnosticsSupport
import com.intellij.profile.codeInspection.InspectionProjectProfileManager
import com.intellij.psi.PsiDocumentManager
import com.intellij.psi.PsiFile
import de.magynhard.crystal.ameba.AmebaInspection
import de.magynhard.crystal.ameba.AmebaLspEligibility
import de.magynhard.crystal.ameba.EmptyCollectionTypeFix
import de.magynhard.crystal.ameba.SingleQuoteToDoubleQuoteFix
import de.magynhard.crystal.ameba.isLintableAmebaFile
import de.magynhard.crystal.ameba.shouldOfferCollectionFix
import de.magynhard.crystal.ameba.shouldOfferQuoteFix
import de.magynhard.crystal.ecr.EmbeddedCrystalFileType
import de.magynhard.crystal.inspections.CrystalInspectionScope
import org.eclipse.lsp4j.Diagnostic

/**
 * Adapts `ameba-ls` diagnostics to the plugin's annotation contract:
 * - Respects the `Ameba` inspection profile toggle.
 * - Formats messages as `<message> [Ameba: <rule>]` (matching CLI output).
 * - Drops all `ameba-ls` quick fixes on `.ecr` templates (0.2.1 applies edits
 *   unsafely on ECR offsets and would insert `# ameba:disable` into template
 *   output).
 * - Keeps all `ameba-ls` quick fixes (`Fix <Rule>`, `Ignore <Rule>`) on `.cr`
 *   files and appends local `Lint/Syntax` fixes where `ameba-ls` has none.
 * - Never attaches file-wide `AmebaFileFix` or duplicate
 *   `CrystalPrefixUnusedVariableFix`.
 */
internal class AmebaLspDiagnosticsSupport(private val project: Project) : LspDiagnosticsSupport() {

    override fun shouldAskServerForDiagnostics(file: VirtualFile): Boolean {
        return AmebaLspEligibility.isEligibleForFile(project, file) && isAmebaInspectionEnabled(project, null)
    }

    override fun getMessage(diagnostic: Diagnostic): String {
        val ruleName = extractRuleName(diagnostic)
        // Delegate to the platform superclass rather than calling diagnostic.message
        // directly: LSP4J 0.x (262) returns String while LSP4J 1.0 (263+) returns
        // Either<String, MarkupContent>, so a direct invokevirtual causes
        // NoSuchMethodError across IDE builds.
        val message = super.getMessage(diagnostic)
        return if (ruleName.isNotEmpty()) "$message [Ameba: $ruleName]" else message
    }

    override fun getTooltip(diagnostic: Diagnostic): String = getMessage(diagnostic)

    override fun createAnnotation(
        holder: AnnotationHolder,
        diagnostic: Diagnostic,
        textRange: TextRange,
        quickFixes: List<IntentionAction>
    ) {
        val file = holder.currentAnnotationSession.file
        if (!isLintableAmebaFile(file)) return
        if (InjectedLanguageManager.getInstance(project).isInjectedFragment(file)) return
        if (!CrystalInspectionScope.isProjectSource(file)) return
        if (!isAmebaInspectionEnabled(project, file)) return
        val effectiveFixes = buildQuickFixes(file, diagnostic, textRange, quickFixes)
        super.createAnnotation(holder, diagnostic, textRange, effectiveFixes)
    }

    internal fun buildQuickFixes(
        file: PsiFile,
        diagnostic: Diagnostic,
        textRange: TextRange,
        lspQuickFixes: List<IntentionAction>
    ): List<IntentionAction> {
        val ruleName = extractRuleName(diagnostic)
        val document = PsiDocumentManager.getInstance(project).getDocument(file)
        val firstChar = document?.charsSequence?.getOrNull(textRange.startOffset)
        if (file.fileType == EmbeddedCrystalFileType) {
            // ameba-ls 0.2.1 quick fixes and ignore directives are unsafe on ECR templates.
            val localFixes = mutableListOf<IntentionAction>()
            if (shouldOfferQuoteFix(ruleName, firstChar)) {
                localFixes.add(SingleQuoteToDoubleQuoteFix())
            }
            return localFixes
        }
        val effective = lspQuickFixes.toMutableList()
        if (shouldOfferQuoteFix(ruleName, firstChar)) {
            effective.add(SingleQuoteToDoubleQuoteFix())
        }
        if (document != null && shouldOfferCollectionFix(ruleName, file, textRange.startOffset)) {
            effective.add(EmptyCollectionTypeFix())
        }
        return effective
    }

    companion object {
        internal fun extractRuleName(diagnostic: Diagnostic): String {
            val code = diagnostic.code ?: return ""
            return if (code.isLeft) code.left?.trim().orEmpty() else ""
        }

        internal fun isAmebaInspectionEnabled(project: Project, file: PsiFile?): Boolean {
            val key = HighlightDisplayKey.find(AmebaInspection.SHORT_NAME) ?: return true
            return InspectionProjectProfileManager.getInstance(project)
                .currentProfile
                .isToolEnabled(key, file)
        }
    }
}
