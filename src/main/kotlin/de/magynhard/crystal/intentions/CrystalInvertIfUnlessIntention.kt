package de.magynhard.crystal.intentions

import com.intellij.codeInsight.intention.PsiElementBaseIntentionAction
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiDocumentManager
import com.intellij.psi.PsiElement
import com.intellij.psi.util.PsiTreeUtil
import de.magynhard.crystal.psi.*

/**
 * Inverts `if` <-> `unless` conditionals (both block and postfix forms).
 * When an `else` clause is present, swaps the two branches while preserving the
 * condition; without `else`, negates/simplifies the condition expression.
 */
class CrystalInvertIfUnlessIntention : PsiElementBaseIntentionAction() {

    override fun getFamilyName(): String = "Invert 'if' / 'unless' condition"

    override fun isAvailable(project: Project, editor: Editor?, element: PsiElement): Boolean {
        val postfix = findPostfixModifier(element)
        if (postfix != null) {
            val isIf = postfix.node.firstChildNode?.elementType == CrystalTypes.IF
            text = if (isIf) "Replace postfix 'if' with 'unless'" else "Replace postfix 'unless' with 'if'"
            return true
        }
        val cond = findConditionalStatement(element) ?: return false
        text = when (cond) {
            is CrystalIfStatement -> "Replace 'if' with 'unless'"
            is CrystalUnlessStatement -> "Replace 'unless' with 'if'"
            else -> return false
        }
        return true
    }

    override fun invoke(project: Project, editor: Editor?, element: PsiElement) {
        val file = element.containingFile ?: return
        val document = PsiDocumentManager.getInstance(project).getDocument(file) ?: return

        val postfix = findPostfixModifier(element)
        if (postfix != null) {
            val isIf = postfix.node.firstChildNode?.elementType == CrystalTypes.IF
            val oldKw = if (isIf) "if" else "unless"
            val newKw = if (isIf) "unless" else "if"
            val condText = postfix.text.removePrefix(oldKw).trim()
            if (condText.isEmpty()) return
            val inverted = invertConditionText(condText)
            val range = postfix.textRange
            document.replaceString(range.startOffset, range.endOffset, "$newKw $inverted")
            PsiDocumentManager.getInstance(project).commitDocument(document)
            return
        }

        val cond = findConditionalStatement(element) ?: return
        val range = cond.textRange
        val indent = lineIndent(document.charsSequence, range.startOffset)
        val replacement = when (cond) {
            is CrystalIfStatement -> buildInvertedBlock(
                newKeyword = "unless",
                conditionText = cond.condition?.text?.trim().orEmpty(),
                thenBody = cond.statementList?.text,
                elseClause = cond.elseClause,
                indent = indent,
            )
            is CrystalUnlessStatement -> buildInvertedBlock(
                newKeyword = "if",
                conditionText = cond.condition?.text?.trim().orEmpty(),
                thenBody = cond.statementList?.text,
                elseClause = cond.elseClause,
                indent = indent,
            )
            else -> return
        } ?: return

        document.replaceString(range.startOffset, range.endOffset, replacement)
        PsiDocumentManager.getInstance(project).commitDocument(document)
    }

    private fun buildInvertedBlock(
        newKeyword: String,
        conditionText: String,
        thenBody: String?,
        elseClause: CrystalElseClause?,
        indent: String,
    ): String? {
        if (conditionText.isEmpty()) return null
        val innerIndent = "$indent  "
        fun formatBody(raw: String?): String {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return ""
            return trimmed.lines().joinToString("\n") { line ->
                val t = line.trim()
                if (t.isEmpty()) "" else "$innerIndent$t"
            }
        }
        return if (elseClause != null) {
            val firstBranch = formatBody(elseClause.statementList?.text)
            val secondBranch = formatBody(thenBody)
            buildString {
                append("$newKeyword $conditionText\n")
                if (firstBranch.isNotEmpty()) append("$firstBranch\n")
                append("${indent}else\n")
                if (secondBranch.isNotEmpty()) append("$secondBranch\n")
                append("${indent}end")
            }
        } else {
            val inverted = invertConditionText(conditionText)
            val body = formatBody(thenBody)
            buildString {
                append("$newKeyword $inverted\n")
                if (body.isNotEmpty()) append("$body\n")
                append("${indent}end")
            }
        }
    }

    private fun findPostfixModifier(element: PsiElement): CrystalPostfixModifier? {
        val modifier = PsiTreeUtil.getParentOfType(element, CrystalPostfixModifier::class.java, false) ?: return null
        if (modifier.postfixModifier != null) return null
        val first = modifier.node.firstChildNode?.elementType
        if (first != CrystalTypes.IF && first != CrystalTypes.UNLESS) return null
        // Skip assignment-in-condition (`if x = foo`) because inverting changes variable binding.
        if (modifier.postfixConditionAssignment != null) return null
        return modifier
    }

    private fun findConditionalStatement(element: PsiElement): PsiElement? {
        val cond = PsiTreeUtil.getParentOfType(
            element,
            CrystalIfStatement::class.java,
            CrystalUnlessStatement::class.java,
        ) ?: return null
        // Caret should be on the conditional keyword/header, not deeply nested inside another control structure.
        val firstLineEnd = cond.text.indexOf('\n').let {
            if (it < 0) cond.textRange.endOffset else cond.textRange.startOffset + it
        }
        if (element.textRange.startOffset > firstLineEnd) return null
        if (cond is CrystalIfStatement) {
            if (cond.elsifClauseList.isNotEmpty()) return null
            if (cond.condition?.node?.findChildByType(CrystalTypes.ASSIGN) != null) return null
        }
        if (cond is CrystalUnlessStatement) {
            if (cond.condition?.node?.findChildByType(CrystalTypes.ASSIGN) != null) return null
        }
        return cond
    }
}

internal fun invertConditionText(raw: String): String {
    val trimmed = raw.trim()
    // Strip outer `!` on simple or parenthesized negated conditions.
    if (trimmed.startsWith("!") && !trimmed.startsWith("!=")) {
        val inner = trimmed.substring(1).trim()
        if (inner.startsWith("(") && inner.endsWith(")") && isBalancedParens(inner.substring(1, inner.length - 1))) {
            return inner.substring(1, inner.length - 1).trim()
        }
        if (isAtomicCondition(inner)) {
            return inner
        }
    }
    // Invert a single top-level comparison operator.
    findTopLevelComparison(trimmed)?.let { (lhs, op, rhs) ->
        val negatedOp = when (op) {
            "==" -> "!="
            "!=" -> "=="
            "<" -> ">="
            "<=" -> ">"
            ">" -> "<="
            ">=" -> "<"
            else -> null
        }
        if (negatedOp != null) return "$lhs $negatedOp $rhs"
    }
    return if (isAtomicCondition(trimmed)) "!$trimmed" else "!($trimmed)"
}

private fun isBalancedParens(text: String): Boolean {
    var depth = 0
    for (c in text) {
        when (c) {
            '(' -> depth++
            ')' -> {
                depth--
                if (depth < 0) return false
            }
        }
    }
    return depth == 0
}

private fun isAtomicCondition(text: String): Boolean {
    if (text.isEmpty()) return false
    var depth = 0
    var inQuotes = false
    for (c in text) {
        if (c == '"' || c == '\'') inQuotes = !inQuotes
        if (inQuotes) continue
        when (c) {
            '(', '[', '{' -> depth++
            ')', ']', '}' -> depth--
            ' ', '\t' -> if (depth == 0) return false
        }
    }
    return depth == 0
}

private fun findTopLevelComparison(text: String): Triple<String, String, String>? {
    var depth = 0
    var inQuotes = false
    var i = 0
    var foundIndex = -1
    var foundOp = ""
    while (i < text.length) {
        val c = text[i]
        if (c == '"' || c == '\'') {
            inQuotes = !inQuotes
            i++
            continue
        }
        if (inQuotes) {
            i++
            continue
        }
        when (c) {
            '(', '[', '{' -> depth++
            ')', ']', '}' -> depth--
            else -> if (depth == 0) {
                val two = if (i + 1 < text.length) text.substring(i, i + 2) else ""
                if (two == "&&" || two == "||") return null
                val op = when {
                    two == "==" || two == "!=" || two == "<=" || two == ">=" -> two
                    c == '<' || c == '>' -> c.toString()
                    else -> null
                }
                if (op != null) {
                    if (foundIndex >= 0) return null
                    foundIndex = i
                    foundOp = op
                    i += op.length
                    continue
                }
            }
        }
        i++
    }
    if (foundIndex <= 0) return null
    val lhs = text.substring(0, foundIndex).trim()
    val rhs = text.substring(foundIndex + foundOp.length).trim()
    if (lhs.isEmpty() || rhs.isEmpty()) return null
    return Triple(lhs, foundOp, rhs)
}
