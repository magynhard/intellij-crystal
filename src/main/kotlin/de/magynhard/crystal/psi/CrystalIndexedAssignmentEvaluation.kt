package de.magynhard.crystal.psi

import com.intellij.psi.PsiElement
import com.intellij.psi.PsiWhiteSpace
import de.magynhard.crystal.lexer.CrystalTokenTypes

internal data class CrystalIndexedAssignmentEvaluation(
    val targetElements: List<PsiElement>,
    val rhs: PsiElement?,
    val compound: Boolean,
    val shortCircuit: Boolean,
)

internal fun CrystalIndexedAssignment.evaluationComponents(): CrystalIndexedAssignmentEvaluation =
    evaluationComponents(indexedAssignment ?: nestedAssignment ?: expression, postfixModifier)

internal fun CrystalNestedIndexedAssignment.evaluationComponents(): CrystalIndexedAssignmentEvaluation =
    evaluationComponents(indexedAssignment ?: nestedAssignment ?: expression, postfixModifier = null)

private fun PsiElement.evaluationComponents(
    rhs: PsiElement?,
    postfixModifier: CrystalPostfixModifier?,
): CrystalIndexedAssignmentEvaluation {
    val targetElements = node.getChildren(null)
        .asSequence()
        .map { it.psi }
        .takeWhile {
            it !== rhs &&
                it !== postfixModifier &&
                !CrystalTokenTypes.ASSIGN_OPS.contains(it.node.elementType)
        }
        .filterNot {
            it is PsiWhiteSpace ||
                it.node.elementType == CrystalTypes.NEWLINE ||
                it.node.elementType == CrystalTypes.LBRACKET ||
                it.node.elementType == CrystalTypes.RBRACKET
        }
        .toList()
    return CrystalIndexedAssignmentEvaluation(
        targetElements = targetElements,
        rhs = rhs,
        compound = node.findChildByType(CrystalTypes.ASSIGN) == null,
        shortCircuit = node.findChildByType(CrystalTypes.OR_OR_ASSIGN) != null ||
            node.findChildByType(CrystalTypes.AND_AND_ASSIGN) != null,
    )
}
