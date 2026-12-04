package de.magynhard.crystal

import com.intellij.codeInsight.AutoPopupController
import com.intellij.codeInsight.editorActions.TypedHandlerDelegate
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiFile
import de.magynhard.crystal.psi.CrystalTypes

/**
 * Handles Crystal-specific auto-completion and auto-insertion:
 * - Auto-inserts closing `}` when typing `{` after `#` inside an interpolating
 *   string, heredoc, regex, backtick command, or percent literal.
 * - Triggers auto-completion popup when typing `::` (namespace access) or `@`
 *   (instance/class variable sigil outside strings/comments/literals).
 */
class CrystalTypedHandler : TypedHandlerDelegate() {

    override fun checkAutoPopup(charTyped: Char, project: Project, editor: Editor, file: PsiFile): Result {
        if (file.fileType != CrystalFileType) return Result.CONTINUE

        val offset = editor.caretModel.offset

        // Trigger auto-popup when typing '::' (namespace access)
        if (charTyped == ':') {
            if (offset < 2) return Result.CONTINUE
            if (editor.document.getText(TextRange.create(offset - 1, offset)) != ":") return Result.CONTINUE
            if (isInsideNonCodeToken(editor, offset)) return Result.CONTINUE
            AutoPopupController.getInstance(project).scheduleAutoPopup(editor)
            return Result.STOP
        }

        // Trigger auto-popup when typing '@' (instance/class variable sigil)
        if (charTyped == '@') {
            if (isInsideNonCodeToken(editor, offset)) return Result.CONTINUE
            // Don't trigger for annotation context '@[' — let the annotation provider handle it
            val document = editor.document
            if (offset < document.textLength && document.charsSequence[offset] == '[') return Result.CONTINUE
            AutoPopupController.getInstance(project).scheduleAutoPopup(editor)
            return Result.STOP
        }

        return Result.CONTINUE
    }

    override fun charTyped(c: Char, project: Project, editor: Editor, file: PsiFile): Result {
        if (c != '{') return Result.CONTINUE
        if (file.fileType != CrystalFileType) return Result.CONTINUE

        val offset = editor.caretModel.offset
        if (offset < 2) return Result.CONTINUE

        val document = editor.document
        val chars = document.charsSequence

        // Check that the character before `{` is `#`
        if (chars[offset - 2] != '#') return Result.CONTINUE

        // Verify via the highlighter lexer that `#{` actually opened an interpolation
        if (!isInterpolationStart(editor, offset - 2)) return Result.CONTINUE

        // Don't insert if there's already a `}` right after the cursor
        if (offset < chars.length && chars[offset] == '}') return Result.CONTINUE

        document.insertString(offset, "}")
        return Result.STOP
    }

    internal fun isInterpolationStart(editor: Editor, hashOffset: Int): Boolean {
        if (hashOffset < 0 || hashOffset >= editor.document.textLength) return false
        val iterator = editor.highlighter.createIterator(hashOffset)
        return !iterator.atEnd() &&
            iterator.start == hashOffset &&
            iterator.tokenType == CrystalTypes.STRING_INTERPOLATION_BEGIN
    }

    internal fun isInsideNonCodeToken(editor: Editor, offset: Int): Boolean {
        val length = editor.document.textLength
        if (length == 0) return false
        if (offset < length) {
            val iter = editor.highlighter.createIterator(offset)
            if (!iter.atEnd()) {
                val type = iter.tokenType
                if (iter.start < offset) {
                    return type in NON_CODE_TOKENS
                }
                if (type in LITERAL_CONTINUATION_TOKENS) {
                    return true
                }
                if (type == CrystalTypes.STRING_LITERAL && offset > 0) {
                    val prev = editor.highlighter.createIterator(offset - 1)
                    if (!prev.atEnd() && prev.tokenType in STRING_PART_TOKENS) {
                        return true
                    }
                }
            }
        }
        if (offset > 0) {
            val prev = editor.highlighter.createIterator(offset - 1)
            if (!prev.atEnd()) {
                val type = prev.tokenType
                if (type == CrystalTypes.LINE_COMMENT) return true
                if (type in UNCLOSED_LITERAL_TOKENS) return true
                if (type == CrystalTypes.STRING_LITERAL) {
                    val tokenText = editor.document.charsSequence.subSequence(prev.start, prev.end)
                    if (tokenText != "\"") return true
                    val beforePrev = if (prev.start > 0) editor.highlighter.createIterator(prev.start - 1) else null
                    val closesExistingString =
                        beforePrev != null && !beforePrev.atEnd() && beforePrev.tokenType in STRING_PART_TOKENS
                    if (!closesExistingString) return true
                }
            }
        }
        return false
    }

    private companion object {
        private val NON_CODE_TOKENS = setOf(
            CrystalTypes.STRING_LITERAL,
            CrystalTypes.STRING_ESCAPE,
            CrystalTypes.LINE_COMMENT,
            CrystalTypes.HEREDOC_CONTENT,
            CrystalTypes.REGEX_LITERAL,
            CrystalTypes.COMMAND_LITERAL,
            CrystalTypes.CHAR_LITERAL,
            CrystalTypes.MACRO_BODY_CONTENT,
        )

        private val LITERAL_CONTINUATION_TOKENS = setOf(
            CrystalTypes.STRING_ESCAPE,
            CrystalTypes.HEREDOC_CONTENT,
            CrystalTypes.HEREDOC_END,
            CrystalTypes.REGEX_LITERAL,
            CrystalTypes.REGEX_END,
            CrystalTypes.COMMAND_LITERAL,
            CrystalTypes.COMMAND_END,
            CrystalTypes.PERCENT_LITERAL_END,
            CrystalTypes.PERCENT_WORD_ARRAY_END,
            CrystalTypes.PERCENT_SYMBOL_END,
            CrystalTypes.MACRO_BODY_CONTENT,
        )

        private val STRING_PART_TOKENS = setOf(
            CrystalTypes.STRING_LITERAL,
            CrystalTypes.STRING_ESCAPE,
            CrystalTypes.STRING_INTERPOLATION_END,
        )

        private val UNCLOSED_LITERAL_TOKENS = setOf(
            CrystalTypes.STRING_ESCAPE,
            CrystalTypes.HEREDOC_START,
            CrystalTypes.HEREDOC_CONTENT,
            CrystalTypes.REGEX_BEGIN,
            CrystalTypes.REGEX_LITERAL,
            CrystalTypes.COMMAND_BEGIN,
            CrystalTypes.COMMAND_LITERAL,
            CrystalTypes.PERCENT_LITERAL_BEGIN,
            CrystalTypes.PERCENT_WORD_ARRAY_BEGIN,
            CrystalTypes.PERCENT_SYMBOL_BEGIN,
            CrystalTypes.MACRO_BODY_CONTENT,
        )
    }
}
