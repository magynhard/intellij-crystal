package de.magynhard.crystal.stubs

import com.intellij.psi.stubs.IStubElementType
import com.intellij.psi.stubs.StubBase
import com.intellij.psi.stubs.StubElement
import de.magynhard.crystal.psi.*

// ==================== Stub Interfaces ====================

interface CrystalNamedStub {
    val name: String?
}

interface CrystalTypeStub : CrystalNamedStub {
    val ancestorNames: List<String>
    val bodyFlags: Int get() = CrystalTypeBodyFlags.ALL
}

/**
 * Compact bitmask summarizing direct body members of a `class`, `module`, or
 * `struct` declaration so index-hot traversals can skip pure namespace
 * reopenings (e.g. `module Noir; module Sub; ...; end; end`) without loading
 * foreign-file ASTs under the global PsiLock.
 */
object CrystalTypeBodyFlags {
    const val HAS_INCLUDE = 1 shl 0
    const val HAS_EXTEND = 1 shl 1
    const val HAS_SUPERCLASS = 1 shl 2
    const val HAS_MACRO_CONTROL = 1 shl 3
    const val HAS_MACRO_DEF = 1 shl 4
    const val HAS_BODY_CALL = 1 shl 5
    const val HAS_INTERPOLATED_DEF = 1 shl 6
    const val HAS_FORGED_INCLUDE = 1 shl 7
    const val ALL = (1 shl 8) - 1

    fun stubFlagsOrNull(element: com.intellij.psi.PsiElement): Int? =
        ((element as? com.intellij.psi.StubBasedPsiElement<*>)?.stub as? CrystalTypeStub)?.bodyFlags

    fun compute(declaration: com.intellij.psi.PsiElement): Int {
        var flags = 0
        if (CrystalPsiUtils.isInsideMacroControlRegion(declaration)) {
            flags = flags or HAS_MACRO_CONTROL
        }
        val superclass = when (declaration) {
            is CrystalClassDefinition -> declaration.superclassClause
            is CrystalStructDefinition -> declaration.superclassClause
            else -> null
        }
        if (superclass != null) flags = flags or HAS_SUPERCLASS

        val body = when (declaration) {
            is CrystalClassDefinition -> declaration.classBody
            is CrystalModuleDefinition -> declaration.classBody
            is CrystalStructDefinition -> declaration.classBody
            else -> null
        } ?: return flags

        fun scan(element: com.intellij.psi.PsiElement) {
            when (element) {
                is CrystalStatement,
                is CrystalExpressionStatement,
                is CrystalExpression,
                is CrystalVisibilityModifier,
                -> element.children.forEach(::scan)
                is CrystalIncludeStatement -> {
                    flags = flags or HAS_INCLUDE
                    if (CrystalPsiUtils.isDeterministicForgedInclude(element)) {
                        flags = flags or HAS_FORGED_INCLUDE
                    }
                }
                is CrystalExtendStatement -> flags = flags or HAS_EXTEND
                is CrystalMacroControl, is CrystalMacroInterpolation -> flags = flags or HAS_MACRO_CONTROL
                is CrystalMacroDefinition -> flags = flags or HAS_MACRO_DEF
                is CrystalMethodDefinition -> {
                    if (element.macroInterpolation != null) {
                        flags = flags or HAS_INTERPOLATED_DEF
                    }
                }
                is CrystalPropertyDeclaration,
                is CrystalMethodCallExpression,
                is CrystalBareMethodCallExpression,
                is CrystalDotCallAccess,
                is CrystalVariableReference,
                -> flags = flags or HAS_BODY_CALL
            }
        }
        body.children.forEach(::scan)
        return flags
    }
}

/** Only statically named record declarations create method-call stubs. */
class CrystalRecordStub(
    parent: StubElement<*>?,
    elementType: IStubElementType<*, *>,
    val qualifiedName: String,
) : StubBase<CrystalMethodCallExpression>(parent, elementType), CrystalNamedStub {
    override val name: String get() = qualifiedName.substringAfterLast("::")
}

// ==================== Class Stub ====================

class CrystalClassDefinitionStub(
    parent: StubElement<*>?,
    elementType: IStubElementType<*, *>,
    override val name: String?,
    /** For qualified names like `class Foo::Bar`, stores the namespace prefix ("Foo"). */
    val enclosingNamespace: String? = null,
    override val ancestorNames: List<String> = emptyList(),
    /**
     * Include/extend module targets written inside a deterministic macro class forge
     * (`{% for name in %w(...) %} class {{name.id}} ... include M ... {% end %}`):
     * one written statement applies to every expanded class, so the stub records
     * which modules this class includes without expanding any macro.
     */
    val forgedIncludes: List<String> = emptyList(),
    override val bodyFlags: Int = CrystalTypeBodyFlags.ALL,
) : StubBase<CrystalClassDefinition>(parent, elementType), CrystalTypeStub

// ==================== Module Stub ====================

class CrystalModuleDefinitionStub(
    parent: StubElement<*>?,
    elementType: IStubElementType<*, *>,
    override val name: String?,
    /** For qualified names like `module Foo::Bar`, stores the namespace prefix ("Foo"). */
    val enclosingNamespace: String? = null,
    override val ancestorNames: List<String> = emptyList(),
    override val bodyFlags: Int = CrystalTypeBodyFlags.ALL,
) : StubBase<CrystalModuleDefinition>(parent, elementType), CrystalTypeStub

// ==================== Struct Stub ====================

class CrystalStructDefinitionStub(
    parent: StubElement<*>?,
    elementType: IStubElementType<*, *>,
    override val name: String?,
    /** For qualified names like `struct Foo::Bar`, stores the namespace prefix ("Foo"). */
    val enclosingNamespace: String? = null,
    override val ancestorNames: List<String> = emptyList(),
    override val bodyFlags: Int = CrystalTypeBodyFlags.ALL,
) : StubBase<CrystalStructDefinition>(parent, elementType), CrystalTypeStub

// ==================== Enum Stub ====================

class CrystalEnumDefinitionStub(
    parent: StubElement<*>?,
    elementType: IStubElementType<*, *>,
    override val name: String?,
    /** For qualified names like `enum Foo::Bar`, stores the namespace prefix ("Foo"). */
    val enclosingNamespace: String? = null,
    override val ancestorNames: List<String> = emptyList(),
) : StubBase<CrystalEnumDefinition>(parent, elementType), CrystalTypeStub

// ==================== Method Stub ====================

class CrystalMethodDefinitionStub(
    parent: StubElement<*>?,
    elementType: IStubElementType<*, *>,
    override val name: String?,
    val isSelfMethod: Boolean,
    /** Explicit receiver (`def Time::Location.new`) or enclosing record; null for plain lexical ownership. */
    val ownerQualifiedName: String? = null,
) : StubBase<CrystalMethodDefinition>(parent, elementType), CrystalNamedStub

// ==================== Macro Stub ====================

class CrystalMacroDefinitionStub(
    parent: StubElement<*>?,
    elementType: IStubElementType<*, *>,
    override val name: String?
) : StubBase<CrystalMacroDefinition>(parent, elementType), CrystalNamedStub

// ==================== Lib Stub ====================

class CrystalLibDefinitionStub(
    parent: StubElement<*>?,
    elementType: IStubElementType<*, *>,
    override val name: String?
) : StubBase<CrystalLibDefinition>(parent, elementType), CrystalNamedStub

// ==================== Fun Stub ====================

class CrystalFunDefinitionStub(
    parent: StubElement<*>?,
    elementType: IStubElementType<*, *>,
    override val name: String?,
    /** Qualified owner library (`LibC`, `Outer::Inner`); null when unresolvable. */
    val ownerQualifiedName: String? = null,
) : StubBase<CrystalFunDefinition>(parent, elementType), CrystalNamedStub

// ==================== Annotation Stub ====================

class CrystalAnnotationDefinitionStub(
    parent: StubElement<*>?,
    elementType: IStubElementType<*, *>,
    override val name: String?
) : StubBase<CrystalAnnotationDefinition>(parent, elementType), CrystalNamedStub

// ==================== Alias Stub ====================

class CrystalAliasDefinitionStub(
    parent: StubElement<*>?,
    elementType: IStubElementType<*, *>,
    override val name: String?
) : StubBase<CrystalAliasDefinition>(parent, elementType), CrystalNamedStub

// ==================== Constant Stub ====================

class CrystalConstantAssignmentStub(
    parent: StubElement<*>?,
    elementType: IStubElementType<*, *>,
    override val name: String?,
    /** Qualified owner (`Foo::Bar`, `LibC`); null for file top-level constants. */
    val ownerQualifiedName: String? = null,
    /** `private`/`protected` constants are file-scoped, exactly like the compiler. */
    val isPrivate: Boolean = false,
) : StubBase<CrystalConstantAssignment>(parent, elementType), CrystalNamedStub
