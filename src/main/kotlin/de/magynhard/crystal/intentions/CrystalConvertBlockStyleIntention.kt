package de.magynhard.crystal.intentions

import com.intellij.codeInsight.intention.PsiElementBaseIntentionAction
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiDocumentManager
import com.intellij.psi.PsiElement
import com.intellij.psi.util.PsiTreeUtil
import de.magynhard.crystal.psi.CrystalBlock
import de.magynhard.crystal.psi.CrystalProcLiteral
import de.magynhard.crystal.psi.CrystalTypes

/**
 * Converts between single-line `{ ... }` call blocks and multi-line
 * `do ... end` blocks.
 */
class CrystalConvertBlockStyleIntention : PsiElementBaseIntentionAction() {

    override fun getFamilyName(): String = "Convert block between '{ ... }' and 'do ... end'"

    override fun isAvailable(project: Project, editor: Editor?, element: PsiElement): Boolean {
        val block = findTargetBlock(element) ?: return false
        return when {
            isBraceBlock(block) -> {
                text = "Convert '{ ... }' block to 'do ... end'"
                true
            }
            isConvertibleDoBlock(block) -> {
                text = "Convert 'do ... end' block to '{ ... }'"
                true
            }
            else -> false
        }
    }

    override fun invoke(project: Project, editor: Editor?, element: PsiElement) {
        val block = findTargetBlock(element) ?: return
        val file = block.containingFile ?: return
        val document = PsiDocumentManager.getInstance(project).getDocument(file) ?: return
        val range = block.textRange
        val replacement = when {
            isBraceBlock(block) -> convertBraceToDo(block, lineIndent(document.charsSequence, range.startOffset))
            isConvertibleDoBlock(block) -> convertDoToBrace(block)
            else -> return
        }
        document.replaceString(range.startOffset, range.endOffset, replacement)
        PsiDocumentManager.getInstance(project).commitDocument(document)
    }

    private fun findTargetBlock(element: PsiElement): CrystalBlock? {
        val block = PsiTreeUtil.getParentOfType(element, CrystalBlock::class.java, false) ?: return null
        if (block.parent is CrystalProcLiteral) return null
        return block
    }

    private fun isBraceBlock(block: CrystalBlock): Boolean {
        return block.node.firstChildNode?.elementType == CrystalTypes.LBRACE &&
            block.node.lastChildNode?.elementType == CrystalTypes.RBRACE
    }

    private fun isConvertibleDoBlock(block: CrystalBlock): Boolean {
        if (block.node.firstChildNode?.elementType != CrystalTypes.DO ||
            block.node.lastChildNode?.elementType != CrystalTypes.END
        ) {
            return false
        }
        if (block.rescueClauseList.isNotEmpty() || block.elseClause != null || block.ensureClause != null) {
            return false
        }
        val statements = block.statementList?.statementList.orEmpty()
        if (statements.size > 1) return false
        val bodyText = block.statementList?.text?.trim().orEmpty()
        if (bodyText.contains('\n') || bodyText.contains('#')) return false
        return true
    }

    private fun convertBraceToDo(block: CrystalBlock, baseIndent: String): String {
        val params = block.parameterList?.text?.trim()
        val header = if (!params.isNullOrEmpty()) "do |$params|" else "do"
        val body = block.statementList?.text?.trim().orEmpty()
        if (body.isEmpty()) {
            return "$header\n${baseIndent}end"
        }
        val innerIndent = "$baseIndent  "
        val formattedBody = body.lines().joinToString("\n") { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) "" else "$innerIndent$trimmed"
        }
        return "$header\n$formattedBody\n${baseIndent}end"
    }

    private fun convertDoToBrace(block: CrystalBlock): String {
        val params = block.parameterList?.text?.trim()
        val body = block.statementList?.text?.trim().orEmpty()
        return when {
            !params.isNullOrEmpty() && body.isNotEmpty() -> "{ |$params| $body }"
            !params.isNullOrEmpty() -> "{ |$params| }"
            body.isNotEmpty() -> "{ $body }"
            else -> "{}"
        }
    }
}

internal fun lineIndent(text: CharSequence, offset: Int): String {
    var lineStart = offset.coerceIn(0, text.length)
    while (lineStart > 0 && text[lineStart - 1] != '\n') {
        lineStart--
    }
    val sb = StringBuilder()
    var i = lineStart
    while (i < text.length && (text[i] == ' ' || text[i] == '\t')) {
        sb.append(text[i])
        i++
    }
    return sb.toString()
}
