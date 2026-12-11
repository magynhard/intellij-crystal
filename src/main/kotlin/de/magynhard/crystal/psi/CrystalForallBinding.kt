package de.magynhard.crystal.psi

import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.PsiWhiteSpace
import com.intellij.psi.util.PsiTreeUtil
import de.magynhard.crystal.analysis.CrystalTypeSetResolver

/**
 * Type parameter binding for `forall` method parameters, enclosing generic
 * type parameters (`class Box(T)`, `struct Hexfloat(F, U)`,
 * `module Converter(C)`), and explicit-receiver method definitions
 * (`def Array.from_json`, `def Hash.from_json`, `def Iterator(T).from_json`).
 */
internal object CrystalForallBinding {
    fun findPathRootDeclaration(path: String, context: PsiElement): PsiElement? =
        if (path.startsWith("::")) null else findDeclaration(path.substringBefore("::"), context)

    fun findDeclaration(name: String, context: PsiElement): PsiElement? {
        if (name.contains("::")) return null
        var current: PsiElement? = context
        while (current != null && current !is PsiFile) {
            if (current is CrystalMethodDefinition) {
                findInForallClause(current, name)?.let { return it }
                findInExplicitMethodReceiver(current, name)?.let { return it }
                // An explicit-receiver def (`def Array.from_json`) belongs to the
                // receiver type, never to a lexically enclosing generic type.
                if (CrystalPsiUtils.explicitMethodReceiverQualifiedName(current) != null) return null
            }
            if (current is CrystalClassDefinition ||
                current is CrystalStructDefinition ||
                current is CrystalModuleDefinition
            ) {
                findInTypeParameters(current, name)?.let { return it }
                // A nested type must not capture an outer type's type parameter.
                return null
            }
            if (current is CrystalMethodCallExpression &&
                CrystalPsiUtils.recordDeclaredName(current.node) != null
            ) {
                findInRecordTypeParameters(current, name)?.let { return it }
                // A record declaration is a type boundary and must not capture
                // an outer type's type parameter.
                return null
            }
            // A nested declaration must not capture an outer scope's type parameter.
            if (current is CrystalMacroDefinition ||
                CrystalPsiUtils.isTypeDefinition(current) ||
                current is CrystalLibDefinition
            ) {
                return null
            }
            current = current.parent
        }
        return null
    }

    private fun findInForallClause(method: CrystalMethodDefinition, name: String): PsiElement? {
        var token = method.node.findChildByType(CrystalTypes.FORALL)?.treeNext
        while (token != null) {
            when {
                token.elementType == CrystalTypes.CONSTANT -> if (token.text == name) return token.psi
                token.elementType == CrystalTypes.COMMA || token.psi is PsiWhiteSpace -> Unit
                else -> return null
            }
            token = token.treeNext
        }
        return null
    }

    private fun findInExplicitMethodReceiver(method: CrystalMethodDefinition, name: String): PsiElement? {
        findInReceiverHeaderTypeArgs(method, name)?.let { return it }
        val receiverName = CrystalPsiUtils.explicitMethodReceiverQualifiedName(method) ?: return null
        val session = CrystalTypeSetResolver.session(method)
        val identity = session.resolveType(receiverName, method) ?: return null
        val declarations = session.findExactTypeDeclarations(identity)
        for (declaration in declarations) {
            findInTypeParameters(declaration, name)?.let { return it }
        }
        if (name == "T" && identity.qualifiedName in INTRINSIC_T_TYPES) {
            return declarations.firstOrNull()
        }
        return null
    }

    private fun findInReceiverHeaderTypeArgs(method: CrystalMethodDefinition, name: String): PsiElement? {
        var sawDef = false
        var parenDepth = 0
        var candidate: PsiElement? = null
        var child = method.node.firstChildNode
        while (child != null) {
            val type = child.elementType
            if (!sawDef) {
                if (type == CrystalTypes.DEF) sawDef = true
                child = child.treeNext
                continue
            }
            when (type) {
                CrystalTypes.METHOD_BODY, CrystalTypes.COLON -> return null
                CrystalTypes.DOT -> return candidate
                CrystalTypes.LPAREN -> parenDepth++
                CrystalTypes.RPAREN -> parenDepth = (parenDepth - 1).coerceAtLeast(0)
                CrystalTypes.CONSTANT -> if (parenDepth > 0 && child.text == name && candidate == null) {
                    candidate = child.psi
                }
            }
            child = child.treeNext
        }
        return null
    }

    private fun findInTypeParameters(declaration: PsiElement, name: String): PsiElement? {
        val typeParameters = declaration.node.findChildByType(CrystalTypes.TYPE_PARAMETERS) ?: return null
        var child = typeParameters.firstChildNode
        while (child != null) {
            if (child.elementType == CrystalTypes.CONSTANT && child.text == name) {
                return child.psi
            }
            child = child.treeNext
        }
        return null
    }

    private fun findInRecordTypeParameters(recordCall: CrystalMethodCallExpression, name: String): PsiElement? {
        val firstArg = recordCall.bareArgumentList?.bareArgumentList?.firstOrNull()
            ?: recordCall.callArgs?.argumentList?.argumentList?.firstOrNull()
            ?: return null
        val callArgs = PsiTreeUtil.findChildOfType(firstArg, CrystalCallArgs::class.java) ?: return null
        val argList = callArgs.argumentList ?: return null
        for (arg in argList.argumentList) {
            val constant = extractRecordTypeParamConstant(arg) ?: continue
            if (constant.text == name) return constant
        }
        return null
    }

    private fun extractRecordTypeParamConstant(arg: CrystalArgument): PsiElement? {
        var sawStar = false
        var child = arg.node.firstChildNode
        while (child != null) {
            val type = child.elementType
            when {
                child.psi is PsiWhiteSpace || type == CrystalTypes.NEWLINE -> Unit
                type == CrystalTypes.STAR && !sawStar -> sawStar = true
                type == CrystalTypes.EXPRESSION -> {
                    val expr = child.psi as? CrystalExpression ?: return null
                    val varRef = expr.children.singleOrNull() as? CrystalVariableReference ?: return null
                    return varRef.node.findChildByType(CrystalTypes.CONSTANT)?.psi
                }
                else -> return null
            }
            child = child.treeNext
        }
        return null
    }

    private val INTRINSIC_T_TYPES = setOf("Tuple", "NamedTuple", "Union")
}
