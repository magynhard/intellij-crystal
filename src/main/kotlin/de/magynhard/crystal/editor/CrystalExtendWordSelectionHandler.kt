package de.magynhard.crystal.editor

import com.intellij.codeInsight.editorActions.ExtendWordSelectionHandlerBase
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiElement
import de.magynhard.crystal.psi.*

/**
 * Semantic Extend/Shrink Selection (`Ctrl+W` / `Alt+Up`) for Crystal:
 * expands from inner delimiter contents (strings, interpolations, call
 * arguments, collections, blocks, and compound bodies) before selecting the
 * surrounding delimiters or full declaration.
 */
class CrystalExtendWordSelectionHandler : ExtendWordSelectionHandlerBase() {

    override fun canSelect(e: PsiElement): Boolean = when (e) {
        is CrystalStringExpression,
        is CrystalRegexExpression,
        is CrystalCommandExpression,
        is CrystalPercentLiteral,
        is CrystalMacroInterpolation,
        is CrystalBlock,
        is CrystalCallArgs,
        is CrystalGroupedExpression,
        is CrystalArrayLiteral,
        is CrystalHashLiteral,
        is CrystalTupleLiteral,
        is CrystalMethodDefinition,
        is CrystalMacroDefinition,
        is CrystalClassDefinition,
        is CrystalModuleDefinition,
        is CrystalStructDefinition,
        is CrystalEnumDefinition,
        is CrystalIfStatement,
        is CrystalUnlessStatement,
        is CrystalWhileStatement,
        is CrystalUntilStatement,
        is CrystalBeginStatement -> true
        else -> false
    }

    override fun select(
        e: PsiElement,
        editorText: CharSequence,
        cursorOffset: Int,
        editor: Editor,
    ): List<TextRange> {
        val result = mutableListOf<TextRange>()
        val full = e.textRange
        when (e) {
            is CrystalStringExpression,
            is CrystalRegexExpression,
            is CrystalCommandExpression -> {
                addDelimitedInnerRange(full, 1, 1, result)
            }
            is CrystalMacroInterpolation -> {
                // `{{ expr }}` -> select `expr` first, then full `{{ expr }}`
                addTrimmedRange(editorText, full.startOffset + 2, full.endOffset - 2, result)
            }
            is CrystalPercentLiteral -> {
                val text = e.text
                val openIdx = text.indexOfFirst { it == '(' || it == '[' || it == '{' || it == '<' || it == '|' }
                if (openIdx >= 0 && full.length > openIdx + 2) {
                    addTrimmedRange(editorText, full.startOffset + openIdx + 1, full.endOffset - 1, result)
                }
            }
            is CrystalCallArgs,
            is CrystalGroupedExpression,
            is CrystalArrayLiteral,
            is CrystalHashLiteral,
            is CrystalTupleLiteral -> {
                addTrimmedRange(editorText, full.startOffset + 1, full.endOffset - 1, result)
            }
            is CrystalBlock -> {
                e.statementList?.textRange?.let { addTrimmedRange(editorText, it.startOffset, it.endOffset, result) }
            }
            is CrystalMethodDefinition -> {
                e.methodBody?.textRange?.let { addTrimmedRange(editorText, it.startOffset, it.endOffset, result) }
            }
            is CrystalMacroDefinition -> {
                e.macroBody?.textRange?.let { addTrimmedRange(editorText, it.startOffset, it.endOffset, result) }
            }
            is CrystalClassDefinition -> {
                e.classBody?.textRange?.let { addTrimmedRange(editorText, it.startOffset, it.endOffset, result) }
            }
            is CrystalModuleDefinition -> {
                e.classBody?.textRange?.let { addTrimmedRange(editorText, it.startOffset, it.endOffset, result) }
            }
            is CrystalStructDefinition -> {
                e.classBody?.textRange?.let { addTrimmedRange(editorText, it.startOffset, it.endOffset, result) }
            }
            is CrystalEnumDefinition -> {
                e.enumBody?.textRange?.let { addTrimmedRange(editorText, it.startOffset, it.endOffset, result) }
            }
            is CrystalIfStatement -> {
                e.statementList?.textRange?.let { addTrimmedRange(editorText, it.startOffset, it.endOffset, result) }
            }
            is CrystalUnlessStatement -> {
                e.statementList?.textRange?.let { addTrimmedRange(editorText, it.startOffset, it.endOffset, result) }
            }
            is CrystalWhileStatement -> {
                e.statementList?.textRange?.let { addTrimmedRange(editorText, it.startOffset, it.endOffset, result) }
            }
            is CrystalUntilStatement -> {
                e.statementList?.textRange?.let { addTrimmedRange(editorText, it.startOffset, it.endOffset, result) }
            }
            is CrystalBeginStatement -> {
                e.statementList?.textRange?.let { addTrimmedRange(editorText, it.startOffset, it.endOffset, result) }
            }
        }
        result.add(full)
        return result.distinct()
    }

    private fun addDelimitedInnerRange(
        full: TextRange,
        openLen: Int,
        closeLen: Int,
        out: MutableList<TextRange>,
    ) {
        val start = full.startOffset + openLen
        val end = full.endOffset - closeLen
        if (start < end) {
            out.add(TextRange(start, end))
        }
    }

    private fun addTrimmedRange(
        editorText: CharSequence,
        rawStart: Int,
        rawEnd: Int,
        out: MutableList<TextRange>,
    ) {
        var start = rawStart.coerceIn(0, editorText.length)
        var end = rawEnd.coerceIn(0, editorText.length)
        while (start < end && editorText[start].isWhitespace()) start++
        while (end > start && editorText[end - 1].isWhitespace()) end--
        if (start < end) {
            out.add(TextRange(start, end))
        }
    }
}
