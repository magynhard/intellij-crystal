package de.magynhard.crystal.psi.impl

import com.intellij.extapi.psi.ASTWrapperPsiElement
import com.intellij.lang.ASTNode
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiNameIdentifierOwner
import com.intellij.psi.PsiReference
import com.intellij.extapi.psi.StubBasedPsiElementBase
import com.intellij.psi.stubs.IStubElementType
import de.magynhard.crystal.stubs.CrystalRecordStub
import de.magynhard.crystal.lexer.CrystalTokenTypes
import de.magynhard.crystal.psi.*

/**
 * Mixin classes for PSI elements that need Go to Definition support.
 * These override getReference() to provide CrystalReference instances
 * that resolve identifiers to their definitions via StubIndex.
 */

private fun createCrystalReference(element: PsiElement): CrystalReference? {
    if (CrystalMacroContext.isInterpolatedName(element)) return null
    // Skip if part of a definition name (constant/expression value RHS inside
    // CrystalConstantAssignment still needs a reference, e.g. `UTC = new("UTC")`).
    val parent = element.parent
    if (parent is CrystalNamedElement) return null
    val grandParent = parent?.parent
    if (grandParent is CrystalNamedElement && parent !is CrystalExpression) return null

    val identNode = element.node.findChildByType(CrystalTypes.IDENTIFIER)
        ?: element.node.findChildByType(CrystalTypes.CONSTANT)
        ?: element.node.getChildren(null)
            .firstOrNull { CrystalTokenTypes.KEYWORD_VARIABLES.contains(it.elementType) }
        ?: return null

    val name = identNode.text
    if (name.isBlank()) return null

    val startOffset = identNode.startOffset - element.node.startOffset
    return CrystalReference(element, name, startOffset, identNode.textLength)
}

/**
 * Mixin for variable_reference PSI elements.
 *
 * Implements PsiNameIdentifierOwner so that CrystalReference.resolve() returns
 * a PsiNameIdentifierOwner composite (not just the IDENTIFIER leaf). This enables
 * IntelliJ's TargetElementUtil to resolve PSI_ELEMENT to a renameable element.
 * Without this, resolve() returns IDENTIFIER leaves which are NOT PsiNameIdentifierOwner,
 * causing MemberInplaceRenameHandler to fail its `element instanceof PsiNameIdentifierOwner`
 * check — and TokenInplaceRenameHandler steps aside because a custom renamePsiElementProcessor
 * is registered — leaving rename completely grayed out.
 *
 * getNameIdentifier() returns the identifier, constant, or contextual keyword
 * variable leaf child.
 */
abstract class CrystalVariableReferenceMixin(node: ASTNode) : ASTWrapperPsiElement(node), PsiNameIdentifierOwner {
    override fun getReference(): PsiReference? = createCrystalReference(this)
    override fun getReferences(): Array<PsiReference> = reference?.let { arrayOf(it) } ?: PsiReference.EMPTY_ARRAY

    override fun getNameIdentifier(): PsiElement? {
        return node.findChildByType(CrystalTypes.IDENTIFIER)?.psi
            ?: node.findChildByType(CrystalTypes.CONSTANT)?.psi
            ?: node.getChildren(null)
                .firstOrNull { CrystalTokenTypes.KEYWORD_VARIABLES.contains(it.elementType) }
                ?.psi
    }

    override fun getName(): String? = nameIdentifier?.text

    override fun setName(name: String): PsiElement {
        val ident = nameIdentifier ?: return this
        val tokenType = ident.node.elementType
        val bareName = name.removePrefix("@").removePrefix("@")
        val fixedName = when (tokenType) {
            CrystalTypes.INSTANCE_VAR -> "@$bareName"
            CrystalTypes.CLASS_VAR -> "@@$bareName"
            else -> bareName
        }
        val targetType = if (CrystalTokenTypes.KEYWORD_VARIABLES.contains(tokenType)) CrystalTypes.IDENTIFIER else tokenType
        val newNode = de.magynhard.crystal.psi.createLeafFromText(project, fixedName, targetType) ?: return this
        ident.node.treeParent.replaceChild(ident.node, newNode)
        return this
    }
}

abstract class CrystalMethodCallExpressionMixin : StubBasedPsiElementBase<CrystalRecordStub> {
    constructor(node: ASTNode) : super(node)
    constructor(stub: CrystalRecordStub, nodeType: IStubElementType<*, *>) : super(stub, nodeType)

    // Retain the AST-backed call's descriptive debug label for both representations.
    override fun toString(): String = "${javaClass.simpleName}(CrystalElementType.METHOD_CALL_EXPRESSION)"

    override fun getReference(): PsiReference? = createCrystalReference(this)
    override fun getReferences(): Array<PsiReference> = reference?.let { arrayOf(it) } ?: PsiReference.EMPTY_ARRAY
}

abstract class CrystalBareMethodCallExpressionMixin(node: ASTNode) : ASTWrapperPsiElement(node) {
    override fun getReference(): PsiReference? = createCrystalReference(this)
    override fun getReferences(): Array<PsiReference> = reference?.let { arrayOf(it) } ?: PsiReference.EMPTY_ARRAY
}

abstract class CrystalTypePathMixin(node: ASTNode) : ASTWrapperPsiElement(node) {
    override fun getReference(): PsiReference? = references.lastOrNull()
    override fun getReferences(): Array<PsiReference> =
        if (parent is CrystalAnnotationUsage) arrayOf(CrystalAnnotationReference(this as CrystalTypePath))
        else CrystalTypePathReference.create(this as CrystalTypePath)
}
