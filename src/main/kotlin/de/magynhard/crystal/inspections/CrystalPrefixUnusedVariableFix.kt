package de.magynhard.crystal.inspections

import com.intellij.codeInsight.intention.IntentionAction
import com.intellij.codeInspection.LocalQuickFix
import com.intellij.codeInspection.ProblemDescriptor
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiDocumentManager
import com.intellij.psi.PsiFile
import de.magynhard.crystal.ameba.AmebaIssue

private val LOWERCASE_IDENT = Regex("[a-z][A-Za-z0-9_]*")

private val CRYSTAL_KEYWORD_NAMES = setOf(
    "abstract", "alias", "annotation", "as", "as?", "asm", "begin", "break",
    "case", "class", "def", "do", "else", "elsif", "end", "ensure", "enum",
    "extend", "false", "for", "fun", "if", "in", "include", "instance_alignof",
    "instance_sizeof", "is_a?", "lib", "macro", "module", "next", "nil",
    "nil?", "of", "offsetof", "out", "pointerof", "private", "protected",
    "require", "rescue", "responds_to?", "return", "select", "self", "sizeof",
    "struct", "super", "then", "true", "type", "typeof", "uninitialized",
    "union", "unless", "until", "verbatim", "when", "while", "with", "yield",
    "alignof",
)

private val UNUSED_AMEBA_RULES = setOf(
    "uselessassign",
    "unusedargument",
    "unusedblockargument",
)

/**
 * True when [name] is a plain lowercase Crystal local/parameter identifier
 * that does not already start with `_`.
 */
internal fun isPrefixableUnusedIdentifier(name: String): Boolean {
    return LOWERCASE_IDENT.matches(name) && name !in CRYSTAL_KEYWORD_NAMES
}

/**
 * True when an Ameba finding reports an unused local/argument whose exact
 * highlighted range is a prefixable lowercase identifier.
 */
internal fun shouldOfferUnusedPrefixFix(
    issue: AmebaIssue,
    text: CharSequence,
    range: TextRange,
): Boolean {
    val shortRule = issue.ruleName.substringAfterLast('/').lowercase()
    if (shortRule !in UNUSED_AMEBA_RULES) return false
    if (range.startOffset < 0 || range.endOffset > text.length || range.isEmpty) return false
    val slice = text.subSequence(range.startOffset, range.endOffset).toString()
    return isPrefixableUnusedIdentifier(slice)
}

/**
 * Local single-site quick fix that prefixes an unused variable or argument
 * with `_` (e.g. `result` → `_result`) without touching any other line in the
 * file. Used on both [CrystalUnusedVariableInspection] and Ameba's
 * `Lint/UselessAssign` / `Lint/UnusedArgument` / `Lint/UnusedBlockArgument`
 * diagnostics so users get the exact same local fix with or without Ameba.
 */
class CrystalPrefixUnusedVariableFix(
    private val variableName: String,
    private val targetRange: TextRange? = null,
) : LocalQuickFix, IntentionAction {

    override fun getName(): String = "Prefix '$variableName' with '_'"

    override fun getFamilyName(): String = "Prefix unused variable with '_'"

    override fun getText(): String = name

    override fun startInWriteAction(): Boolean = true

    override fun isAvailable(project: Project, editor: Editor?, file: PsiFile): Boolean {
        return isPrefixableUnusedIdentifier(variableName)
    }

    override fun invoke(project: Project, editor: Editor?, file: PsiFile) {
        val document = PsiDocumentManager.getInstance(project).getDocument(file) ?: return
        val range = targetRange ?: return
        applyAtRange(project, document, range)
    }

    override fun applyFix(project: Project, descriptor: ProblemDescriptor) {
        val element = descriptor.psiElement ?: return
        val file = element.containingFile ?: return
        val document = PsiDocumentManager.getInstance(project).getDocument(file) ?: return
        val range = targetRange ?: run {
            val base = element.textRange ?: return
            val inElement = descriptor.textRangeInElement
            if (inElement != null) {
                TextRange(base.startOffset + inElement.startOffset, base.startOffset + inElement.endOffset)
            } else {
                base
            }
        }
        applyAtRange(project, document, range)
    }

    private fun applyAtRange(
        project: Project,
        document: com.intellij.openapi.editor.Document,
        range: TextRange,
    ) {
        val text = document.charsSequence
        if (range.startOffset < 0 || range.endOffset > text.length) return
        if (text.subSequence(range.startOffset, range.endOffset).toString() != variableName) return
        document.insertString(range.startOffset, "_")
        PsiDocumentManager.getInstance(project).commitDocument(document)
    }
}
