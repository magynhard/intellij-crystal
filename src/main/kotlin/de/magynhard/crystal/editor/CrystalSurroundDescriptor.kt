package de.magynhard.crystal.editor

import com.intellij.lang.surroundWith.SurroundDescriptor
import com.intellij.lang.surroundWith.Surrounder
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiDocumentManager
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.PsiWhiteSpace
import com.intellij.psi.util.PsiTreeUtil
import de.magynhard.crystal.intentions.lineIndent
import de.magynhard.crystal.psi.CrystalStatement
import de.magynhard.crystal.psi.CrystalStatementList

/**
 * Surround With (`Ctrl+Alt+T`) support for Crystal statements.
 */
class CrystalSurroundDescriptor : SurroundDescriptor {

    override fun getElementsToSurround(file: PsiFile, startOffset: Int, endOffset: Int): Array<PsiElement> {
        if (startOffset == endOffset) {
            val leaf = file.findElementAt(startOffset) ?: file.findElementAt((startOffset - 1).coerceAtLeast(0))
                ?: return PsiElement.EMPTY_ARRAY
            val stmt = PsiTreeUtil.getParentOfType(leaf, CrystalStatement::class.java, false)
                ?: return PsiElement.EMPTY_ARRAY
            return arrayOf(stmt)
        }

        val text = file.text
        var s = startOffset.coerceIn(0, text.length)
        var e = endOffset.coerceIn(0, text.length)
        while (s < e && text[s].isWhitespace()) s++
        while (e > s && text[e - 1].isWhitespace()) e--
        if (s >= e) return PsiElement.EMPTY_ARRAY

        val firstLeaf = file.findElementAt(s) ?: return PsiElement.EMPTY_ARRAY
        val lastLeaf = file.findElementAt(e - 1) ?: return PsiElement.EMPTY_ARRAY
        val commonParent = PsiTreeUtil.findCommonParent(firstLeaf, lastLeaf) ?: return PsiElement.EMPTY_ARRAY

        // Single statement selected inside itself.
        val singleStmt = if (commonParent is CrystalStatement) commonParent
        else PsiTreeUtil.getParentOfType(commonParent, CrystalStatement::class.java, false)
        if (singleStmt != null && singleStmt.textRange.startOffset <= s && singleStmt.textRange.endOffset >= e) {
            return arrayOf(singleStmt)
        }

        // Multiple sibling statements inside a statement list or file.
        val statements = commonParent.children.filter { child ->
            child !is PsiWhiteSpace &&
                child.textRange.endOffset > s &&
                child.textRange.startOffset < e &&
                (child is CrystalStatement || child.children.any { it is CrystalStatement } || child.parent is CrystalStatementList)
        }
        return if (statements.isNotEmpty()) statements.toTypedArray() else PsiElement.EMPTY_ARRAY
    }

    override fun getSurrounders(): Array<Surrounder> = SURROUNDERS

    override fun isExclusive(): Boolean = false

    private abstract class CrystalBlockSurrounder(
        private val description: String,
    ) : Surrounder {

        override fun getTemplateDescription(): String = description

        override fun isApplicable(elements: Array<out PsiElement>): Boolean = elements.isNotEmpty()

        override fun surroundElements(
            project: Project,
            editor: Editor,
            elements: Array<out PsiElement>,
        ): TextRange? {
            if (elements.isEmpty()) return null
            val file = elements.first().containingFile ?: return null
            val document = PsiDocumentManager.getInstance(project).getDocument(file) ?: return null
            val startOffset = elements.minOf { it.textRange.startOffset }
            val endOffset = elements.maxOf { it.textRange.endOffset }
            val indent = lineIndent(document.charsSequence, startOffset)
            val body = document.charsSequence.subSequence(startOffset, endOffset).toString()
            val indentedBody = indentBody(body, indent)
            val (wrapped, caretRelativeOffset, caretLen) = buildReplacement(indent, indentedBody)
            document.replaceString(startOffset, endOffset, wrapped)
            PsiDocumentManager.getInstance(project).commitDocument(document)
            return TextRange(
                startOffset + caretRelativeOffset,
                startOffset + caretRelativeOffset + caretLen,
            )
        }

        protected abstract fun buildReplacement(indent: String, indentedBody: String): Triple<String, Int, Int>

        private fun indentBody(body: String, baseIndent: String): String {
            val lines = body.lines()
            return lines.mapIndexed { idx, line ->
                when {
                    line.isBlank() -> ""
                    idx == 0 -> "$baseIndent  ${line.trimStart()}"
                    line.startsWith(baseIndent) -> "$baseIndent  ${line.removePrefix(baseIndent)}"
                    else -> "  $line"
                }
            }.joinToString("\n")
        }
    }

    private class KeywordConditionSurrounder(
        private val keyword: String,
    ) : CrystalBlockSurrounder("$keyword ... end") {
        override fun buildReplacement(indent: String, indentedBody: String): Triple<String, Int, Int> {
            val placeholder = "condition"
            val header = "$keyword $placeholder"
            val wrapped = "$header\n$indentedBody\n${indent}end"
            return Triple(wrapped, keyword.length + 1, placeholder.length)
        }
    }

    private class BeginRescueSurrounder : CrystalBlockSurrounder("begin ... rescue ... end") {
        override fun buildReplacement(indent: String, indentedBody: String): Triple<String, Int, Int> {
            val rescueLine = "${indent}rescue ex\n$indent  "
            val prefix = "begin\n$indentedBody\n$rescueLine"
            val wrapped = "$prefix\n${indent}end"
            return Triple(wrapped, prefix.length, 0)
        }
    }

    private class DoEndSurrounder : CrystalBlockSurrounder("do ... end") {
        override fun buildReplacement(indent: String, indentedBody: String): Triple<String, Int, Int> {
            val wrapped = "do\n$indentedBody\n${indent}end"
            return Triple(wrapped, 2, 0)
        }
    }

    companion object {
        private val SURROUNDERS: Array<Surrounder> = arrayOf(
            KeywordConditionSurrounder("if"),
            KeywordConditionSurrounder("unless"),
            BeginRescueSurrounder(),
            KeywordConditionSurrounder("while"),
            DoEndSurrounder(),
        )
    }
}
