package de.magynhard.crystal.editor

import com.intellij.codeInsight.editorActions.moveUpDown.LineMover
import com.intellij.codeInsight.editorActions.moveUpDown.LineRange
import com.intellij.openapi.editor.Document
import com.intellij.openapi.editor.Editor
import com.intellij.psi.PsiComment
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.PsiWhiteSpace
import com.intellij.psi.util.PsiTreeUtil
import de.magynhard.crystal.CrystalFile
import de.magynhard.crystal.psi.*

/**
 * Move Statement Up/Down (`Ctrl+Shift+Up` / `Ctrl+Shift+Down`) for Crystal.
 * Moves complete statements, methods, macros, and type/member declarations
 * (including multi-line blocks and attached leading doc comments) cleanly
 * across sibling boundaries without splitting `do ... end` / `def ... end`
 * structures.
 */
class CrystalStatementUpDownMover : LineMover() {

    override fun checkAvailable(editor: Editor, file: PsiFile, info: MoveInfo, down: Boolean): Boolean {
        if (file !is CrystalFile) return false
        if (!super.checkAvailable(editor, file, info, down)) return false

        val document = editor.document
        val startLine = info.toMove.startLine
        val endLine = (info.toMove.endLine - 1).coerceAtLeast(startLine)
        val firstElement = firstNonWhitespaceOnLine(file, document, startLine) ?: return false
        val lastElement = lastNonWhitespaceOnLine(file, document, endLine) ?: return false

        val common = PsiTreeUtil.findCommonParent(firstElement, lastElement) ?: return false
        val container = findMovableContainer(common) ?: return false
        val siblings = movableChildren(container)
        if (siblings.isEmpty()) return false

        val firstIdx = siblings.indexOfFirst { it.textRange.endOffset > firstElement.textRange.startOffset }
        val lastIdx = siblings.indexOfLast { it.textRange.startOffset < lastElement.textRange.endOffset }
        if (firstIdx < 0 || lastIdx < firstIdx) return false

        val targetIdx = if (down) lastIdx + 1 else firstIdx - 1
        if (targetIdx !in siblings.indices) {
            return info.prohibitMove()
        }

        val moveStart = withLeadingCommentsStart(siblings[firstIdx], siblings.getOrNull(firstIdx - 1), document)
        val moveEnd = siblings[lastIdx].textRange.endOffset
        val moveRange = toLineRange(document, moveStart, moveEnd)

        val targetElement = siblings[targetIdx]
        val targetStart = withLeadingCommentsStart(targetElement, siblings.getOrNull(targetIdx - 1), document)
        val targetEnd = targetElement.textRange.endOffset
        val targetRange = toLineRange(document, targetStart, targetEnd)

        // Guard against overlapping ranges (e.g. two statements separated by `;` on the same line).
        if (down && targetRange.startLine < moveRange.endLine) return info.prohibitMove()
        if (!down && moveRange.startLine < targetRange.endLine) return info.prohibitMove()

        info.toMove = moveRange
        info.toMove2 = targetRange
        return true
    }

    private fun findMovableContainer(element: PsiElement): PsiElement? {
        var current: PsiElement? = element
        while (current != null) {
            if (isContainer(current)) return current
            current = current.parent
        }
        return null
    }

    private fun isContainer(element: PsiElement): Boolean = when (element) {
        is CrystalFile,
        is CrystalStatementList,
        is CrystalClassBody,
        is CrystalEnumBody,
        is CrystalLibBody -> true
        else -> false
    }

    private fun movableChildren(container: PsiElement): List<PsiElement> {
        return container.children.filter { child ->
            child !is PsiWhiteSpace &&
                child !is PsiComment &&
                child.node.elementType != CrystalTypes.NEWLINE &&
                child.node.elementType != CrystalTypes.SEMICOLON
        }
    }

    private fun withLeadingCommentsStart(
        element: PsiElement,
        previousMovable: PsiElement?,
        document: Document,
    ): Int {
        var start = element.textRange.startOffset
        var prev = element.prevSibling
        var expectedLine = document.getLineNumber(start) - 1
        while (prev != null && prev !== previousMovable) {
            when {
                prev is PsiWhiteSpace || prev.node.elementType == CrystalTypes.NEWLINE -> {
                    prev = prev.prevSibling
                }
                prev is PsiComment -> {
                    val commentLine = document.getLineNumber(prev.textRange.endOffset)
                    if (commentLine == expectedLine) {
                        start = prev.textRange.startOffset
                        expectedLine = document.getLineNumber(start) - 1
                        prev = prev.prevSibling
                    } else {
                        break
                    }
                }
                else -> break
            }
        }
        return start
    }

    private fun toLineRange(document: Document, startOffset: Int, endOffset: Int): LineRange {
        val safeStart = startOffset.coerceIn(0, document.textLength)
        val safeEnd = (endOffset - 1).coerceIn(safeStart, (document.textLength - 1).coerceAtLeast(0))
        val startLine = document.getLineNumber(safeStart)
        val endLine = document.getLineNumber(safeEnd) + 1
        return LineRange(startLine, endLine)
    }

    private fun firstNonWhitespaceOnLine(file: PsiFile, document: Document, line: Int): PsiElement? {
        if (line !in 0 until document.lineCount) return null
        var offset = document.getLineStartOffset(line)
        val lineEnd = document.getLineEndOffset(line)
        val text = document.charsSequence
        while (offset < lineEnd && (text[offset] == ' ' || text[offset] == '\t')) offset++
        if (offset >= lineEnd) return null
        return file.findElementAt(offset)
    }

    private fun lastNonWhitespaceOnLine(file: PsiFile, document: Document, line: Int): PsiElement? {
        if (line !in 0 until document.lineCount) return null
        val lineStart = document.getLineStartOffset(line)
        var offset = document.getLineEndOffset(line)
        val text = document.charsSequence
        while (offset > lineStart && (text[offset - 1] == ' ' || text[offset - 1] == '\t')) offset--
        if (offset <= lineStart) return null
        return file.findElementAt(offset - 1)
    }
}
