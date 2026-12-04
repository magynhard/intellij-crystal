package de.magynhard.crystal.intentions

import com.intellij.codeInsight.intention.PsiElementBaseIntentionAction
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiDocumentManager
import com.intellij.psi.PsiElement
import com.intellij.psi.util.PsiTreeUtil
import de.magynhard.crystal.psi.*

/**
 * Converts between postfix `if`/`unless` modifiers and single-statement
 * `if ... end` / `unless ... end` blocks.
 */
class CrystalConvertPostfixIfIntention : PsiElementBaseIntentionAction() {

    override fun getFamilyName(): String = "Convert between postfix and block 'if'/'unless'"

    override fun isAvailable(project: Project, editor: Editor?, element: PsiElement): Boolean {
        val postfixTarget = findPostfixTarget(element)
        if (postfixTarget != null) {
            val kw = postfixTarget.keyword
            text = "Convert postfix '$kw' to '$kw ... end' block"
            return true
        }
        val blockTarget = findBlockTarget(element)
        if (blockTarget != null) {
            val kw = blockTarget.keyword
            text = "Convert '$kw ... end' block to postfix '$kw'"
            return true
        }
        return false
    }

    override fun invoke(project: Project, editor: Editor?, element: PsiElement) {
        val file = element.containingFile ?: return
        val document = PsiDocumentManager.getInstance(project).getDocument(file) ?: return
        val postfixTarget = findPostfixTarget(element)
        if (postfixTarget != null) {
            val range = postfixTarget.owner.textRange
            val indent = lineIndent(document.charsSequence, range.startOffset)
            val replacement = "${postfixTarget.keyword} ${postfixTarget.condition}\n" +
                "$indent  ${postfixTarget.body}\n" +
                "${indent}end"
            document.replaceString(range.startOffset, range.endOffset, replacement)
            PsiDocumentManager.getInstance(project).commitDocument(document)
            return
        }
        val blockTarget = findBlockTarget(element) ?: return
        val range = blockTarget.statement.textRange
        val replacement = "${blockTarget.body} ${blockTarget.keyword} ${blockTarget.condition}"
        document.replaceString(range.startOffset, range.endOffset, replacement)
        PsiDocumentManager.getInstance(project).commitDocument(document)
    }

    private data class PostfixTarget(
        val owner: PsiElement,
        val keyword: String,
        val body: String,
        val condition: String,
    )

    private data class BlockTarget(
        val statement: PsiElement,
        val keyword: String,
        val body: String,
        val condition: String,
    )

    private fun findPostfixTarget(element: PsiElement): PostfixTarget? {
        val modifier = PsiTreeUtil.getParentOfType(element, CrystalPostfixModifier::class.java, false) ?: return null
        if (modifier.postfixModifier != null) return null
        val firstType = modifier.node.firstChildNode?.elementType
        val keyword = when (firstType) {
            CrystalTypes.IF -> "if"
            CrystalTypes.UNLESS -> "unless"
            else -> return null
        }
        val owner = modifier.parent ?: return null
        if (owner !is CrystalExpressionStatement &&
            owner !is CrystalAssignment &&
            owner !is CrystalIndexedAssignment &&
            owner !is CrystalMultiAssignment &&
            owner !is CrystalReturnStatement &&
            owner !is CrystalBreakStatement &&
            owner !is CrystalNextStatement &&
            owner !is CrystalYieldStatement
        ) {
            return null
        }
        if (owner.parent !is CrystalStatement) return null
        val ownerText = owner.text
        val modifierRelStart = modifier.textRange.startOffset - owner.textRange.startOffset
        if (modifierRelStart <= 0 || modifierRelStart >= ownerText.length) return null
        val body = ownerText.substring(0, modifierRelStart).trim()
        val condition = modifier.text.removePrefix(keyword).trim()
        if (body.isEmpty() || condition.isEmpty()) return null
        return PostfixTarget(owner, keyword, body, condition)
    }

    private fun findBlockTarget(element: PsiElement): BlockTarget? {
        val condStmt = PsiTreeUtil.getParentOfType(
            element,
            CrystalIfStatement::class.java,
            CrystalUnlessStatement::class.java,
        ) ?: return null
        // Only at statement position, never when used as an expression value (`x = if ...`).
        if (condStmt.parent !is CrystalStatement) return null
        val (keyword, condition, bodyList) = when (condStmt) {
            is CrystalIfStatement -> {
                if (condStmt.elsifClauseList.isNotEmpty() || condStmt.elseClause != null) return null
                Triple("if", condStmt.condition?.text?.trim().orEmpty(), condStmt.statementList)
            }
            is CrystalUnlessStatement -> {
                if (condStmt.elseClause != null) return null
                Triple("unless", condStmt.condition?.text?.trim().orEmpty(), condStmt.statementList)
            }
            else -> return null
        }
        if (condition.isEmpty() || condition.contains('\n')) return null
        val statements = bodyList?.statementList.orEmpty()
        if (statements.size != 1) return null
        val single = statements.single()
        if (!isSimplePostfixEligibleBody(single)) return null
        val bodyText = single.text.trim()
        if (bodyText.isEmpty() || bodyText.contains('\n') || bodyText.contains('#')) return null
        return BlockTarget(condStmt, keyword, bodyText, condition)
    }

    private fun isSimplePostfixEligibleBody(stmt: CrystalStatement): Boolean {
        if (PsiTreeUtil.findChildOfType(stmt, CrystalPostfixModifier::class.java) != null) return false
        if (PsiTreeUtil.findChildOfType(stmt, CrystalCaseStatement::class.java) != null) return false
        return stmt.expressionStatement != null ||
            stmt.assignment != null ||
            stmt.indexedAssignment != null ||
            stmt.multiAssignment != null ||
            stmt.returnStatement != null ||
            stmt.breakStatement != null ||
            stmt.nextStatement != null ||
            stmt.yieldStatement != null
    }
}
