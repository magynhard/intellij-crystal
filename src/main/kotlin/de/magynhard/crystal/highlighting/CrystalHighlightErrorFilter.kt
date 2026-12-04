package de.magynhard.crystal.highlighting

import com.intellij.codeInsight.highlighting.HighlightErrorFilter
import com.intellij.psi.PsiErrorElement
import de.magynhard.crystal.lexer.CrystalTokenTypes
import de.magynhard.crystal.psi.CrystalTypes

/**
 * Suppresses generic parser error highlights when our own annotations/inspections
 * already provide a user-friendly error message for the same issue.
 *
 * This prevents double errors:
 * - Single-quote strings: BAD_CHARACTER inspection shows the good message,
 *   parser shows "<expression> or NEWLINE expected" → we suppress the parser error
 * - Incomplete heredocs: annotator shows "Missing heredoc end delimiter",
 *   parser shows generic syntax error → we suppress the parser error
 *
 * For all other parser errors, the original highlight is preserved.
 */
class CrystalHighlightErrorFilter : HighlightErrorFilter() {

    override fun shouldHighlightErrorElement(element: PsiErrorElement): Boolean {
        // Suppress parser errors caused by invalid single-quote strings (BAD_CHARACTER)
        if (isCausedByBadCharacter(element)) return false

        // Suppress parser errors caused by missing heredoc end delimiters
        if (isCausedByMissingHeredocEnd(element)) return false

        // Suppress Crystal parser errors in ECR-injected code.
        // In ECR templates, Crystal code is split across multiple <% %> tags and injected
        // as a virtual Crystal file. The parser sees incomplete snippets (e.g. `if` without
        // `end`) and reports errors. These errors are in the virtual (injected) file, not
        // in the actual ECR file on disk — so we suppress them.
        val file = element.containingFile
        if (file !is de.magynhard.crystal.ecr.EmbeddedCrystalFile) {
            val vf = file.virtualFile
            if (vf != null && !vf.isInLocalFileSystem) {
                return false
            }
        }

        // Keep all other parser errors visible
        return true
    }

    /**
     * Check if this PsiErrorElement is caused by a BAD_CHARACTER token directly
     * inside it or nearby. Recovery error elements wrap the offending
     * BAD_CHARACTER token as their own child, while pinned sibling elements
     * (e.g. `e = 'hello'`) record an error right before that recovery element.
     */
    private fun isCausedByBadCharacter(element: PsiErrorElement): Boolean {
        if (containsBadCharacter(element)) return true
        var current: com.intellij.psi.PsiElement? = element
        // Traverse up to 3 levels looking for BAD_CHARACTER siblings or sibling
        // recovery error elements wrapping a BAD_CHARACTER token.
        repeat(3) {
            val parent = current?.parent ?: return false
            current = parent
            var sibling = parent.firstChild
            while (sibling != null) {
                if (
                    sibling.node?.elementType == CrystalTokenTypes.BAD_CHARACTER ||
                    (sibling is PsiErrorElement && containsBadCharacter(sibling))
                ) {
                    return true
                }
                sibling = sibling.nextSibling
            }
        }
        return false
    }

    private fun containsBadCharacter(element: com.intellij.psi.PsiElement): Boolean {
        var child = element.firstChild
        while (child != null) {
            if (child.node?.elementType == CrystalTokenTypes.BAD_CHARACTER) return true
            child = child.nextSibling
        }
        return false
    }

    /**
     * Check if this PsiErrorElement is caused by a HEREDOC_START without matching HEREDOC_END.
     * We look for HEREDOC_START in siblings where there's no HEREDOC_END.
     */
    private fun isCausedByMissingHeredocEnd(element: PsiErrorElement): Boolean {
        val parent = element.parent ?: return false
        var hasHeredocStart = false
        var hasHeredocEnd = false

        var sibling = parent.firstChild
        while (sibling != null) {
            val type = sibling.node?.elementType
            if (type == CrystalTypes.HEREDOC_START) hasHeredocStart = true
            if (type == CrystalTypes.HEREDOC_END) hasHeredocEnd = true
            sibling = sibling.nextSibling
        }

        return hasHeredocStart && !hasHeredocEnd
    }
}
