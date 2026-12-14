package de.magynhard.crystal.stubs

import com.intellij.lang.ASTNode
import com.intellij.psi.PsiElement
import com.intellij.psi.TokenType
import com.intellij.psi.stubs.*
import com.intellij.psi.tree.IFileElementType
import de.magynhard.crystal.CrystalLanguage
import de.magynhard.crystal.lexer.CrystalTokenTypes
import de.magynhard.crystal.psi.*
import de.magynhard.crystal.psi.impl.*

class CrystalRecordElementType(debugName: String) :
    IStubElementType<CrystalRecordStub, CrystalMethodCallExpression>(debugName, CrystalLanguage) {
    override fun getExternalId(): String = "crystal.METHOD_CALL_EXPRESSION"

    override fun serialize(stub: CrystalRecordStub, dataStream: StubOutputStream) {
        dataStream.writeName(stub.qualifiedName)
    }

    override fun deserialize(dataStream: StubInputStream, parentStub: StubElement<*>?): CrystalRecordStub =
        CrystalRecordStub(parentStub, this, requireNotNull(dataStream.readNameString()))

    override fun createStub(psi: CrystalMethodCallExpression, parentStub: StubElement<out PsiElement>?): CrystalRecordStub =
        CrystalRecordStub(parentStub, this, requireNotNull(CrystalPsiUtils.buildQualifiedName(psi)))

    override fun createPsi(stub: CrystalRecordStub): CrystalMethodCallExpression = CrystalMethodCallExpressionImpl(stub, this)

    override fun indexStub(stub: CrystalRecordStub, sink: IndexSink) {
        sink.occurrence(CrystalRecordIndex.KEY, stub.name)
    }

    override fun shouldCreateStub(node: ASTNode?): Boolean {
        node ?: return false
        if (CrystalPsiUtils.recordDeclaredName(node) == null || CrystalPsiUtils.isInsideMacroControlRegion(node)) return false
        var parent = node.treeParent
        while (when (parent?.elementType) {
                CrystalTypes.STATEMENT, CrystalTypes.EXPRESSION_STATEMENT,
                CrystalTypes.EXPRESSION, CrystalTypes.VISIBILITY_MODIFIER -> true
                else -> false
            }) parent = parent?.treeParent
        if (parent?.elementType !is IFileElementType && parent?.elementType != CrystalTypes.CLASS_BODY) return false
        return generateSequence(node.treeParent) { it.treeParent }.none {
            when (it.elementType) {
                CrystalTypes.METHOD_DEFINITION, CrystalTypes.MACRO_DEFINITION,
                CrystalTypes.BLOCK, CrystalTypes.PROC_LITERAL, CrystalTypes.MACRO_INTERPOLATION -> true
                else -> false
            }
        }
    }
}

class CrystalClassDefinitionElementType(debugName: String) :
    IStubElementType<CrystalClassDefinitionStub, CrystalClassDefinition>(debugName, CrystalLanguage) {

    override fun getExternalId(): String = "crystal.CLASS_DEFINITION"

    override fun serialize(stub: CrystalClassDefinitionStub, dataStream: StubOutputStream) {
        dataStream.writeName(stub.name)
        dataStream.writeName(stub.enclosingNamespace)
        writeAncestors(stub, dataStream)
        dataStream.writeInt(stub.forgedIncludes.size)
        stub.forgedIncludes.forEach(dataStream::writeName)
        dataStream.writeVarInt(stub.bodyFlags)
    }

    override fun deserialize(dataStream: StubInputStream, parentStub: StubElement<*>?): CrystalClassDefinitionStub {
        val name = dataStream.readNameString()
        val enclosingNamespace = if (dataStream.available() > 0) dataStream.readNameString() else null
        val ancestors = readAncestors(dataStream)
        val forgedIncludes = if (dataStream.available() > 0) {
            List(dataStream.readInt()) { dataStream.readNameString().orEmpty() }
        } else emptyList()
        val bodyFlags = if (dataStream.available() > 0) dataStream.readVarInt() else CrystalTypeBodyFlags.ALL
        return CrystalClassDefinitionStub(parentStub, this, name, enclosingNamespace, ancestors, forgedIncludes, bodyFlags)
    }

    override fun createStub(psi: CrystalClassDefinition, parentStub: StubElement<out PsiElement>?): CrystalClassDefinitionStub {
        return CrystalClassDefinitionStub(
            parentStub,
            this,
            psi.name,
            extractEnclosingNamespace(psi),
            CrystalDeclaredAncestors.names(psi),
            CrystalPsiUtils.forgedClassIncludeNames(psi),
            CrystalTypeBodyFlags.compute(psi),
        )
    }

    override fun createPsi(stub: CrystalClassDefinitionStub): CrystalClassDefinition {
        return CrystalClassDefinitionImpl(stub, this)
    }

    override fun indexStub(stub: CrystalClassDefinitionStub, sink: IndexSink) {
        stub.name?.let { sink.occurrence(CrystalClassIndex.KEY, it) }
        indexAncestors(stub, sink)
        stub.forgedIncludes.forEach { sink.occurrence(CrystalForgedClassIndex.KEY, it) }

        // Index by enclosing type/library name for hierarchical completion.
        // Two sources: (1) parent stub tree (nested classes), (2) qualified type_name prefix (Foo::Bar).
        val enclosingName = findEnclosingParentName(stub) ?: stub.enclosingNamespace
        enclosingName?.let { sink.occurrence(CrystalClassByEnclosingIndex.KEY, it) }
    }

    override fun shouldCreateStub(node: ASTNode?): Boolean = true
}

class CrystalModuleDefinitionElementType(debugName: String) :
    IStubElementType<CrystalModuleDefinitionStub, CrystalModuleDefinition>(debugName, CrystalLanguage) {

    override fun getExternalId(): String = "crystal.MODULE_DEFINITION"

    override fun serialize(stub: CrystalModuleDefinitionStub, dataStream: StubOutputStream) {
        dataStream.writeName(stub.name)
        dataStream.writeName(stub.enclosingNamespace)
        writeAncestors(stub, dataStream)
        dataStream.writeVarInt(stub.bodyFlags)
    }

    override fun deserialize(dataStream: StubInputStream, parentStub: StubElement<*>?): CrystalModuleDefinitionStub {
        val name = dataStream.readNameString()
        val enclosingNamespace = if (dataStream.available() > 0) dataStream.readNameString() else null
        val ancestors = readAncestors(dataStream)
        val bodyFlags = if (dataStream.available() > 0) dataStream.readVarInt() else CrystalTypeBodyFlags.ALL
        return CrystalModuleDefinitionStub(parentStub, this, name, enclosingNamespace, ancestors, bodyFlags)
    }

    override fun createStub(psi: CrystalModuleDefinition, parentStub: StubElement<out PsiElement>?): CrystalModuleDefinitionStub {
        return CrystalModuleDefinitionStub(
            parentStub,
            this,
            psi.name,
            extractEnclosingNamespace(psi),
            CrystalDeclaredAncestors.names(psi),
            CrystalTypeBodyFlags.compute(psi),
        )
    }

    override fun createPsi(stub: CrystalModuleDefinitionStub): CrystalModuleDefinition {
        return CrystalModuleDefinitionImpl(stub, this)
    }

    override fun indexStub(stub: CrystalModuleDefinitionStub, sink: IndexSink) {
        stub.name?.let { sink.occurrence(CrystalClassIndex.KEY, it) }
        indexAncestors(stub, sink)

        val enclosingName = findEnclosingParentName(stub) ?: stub.enclosingNamespace
        enclosingName?.let { sink.occurrence(CrystalClassByEnclosingIndex.KEY, it) }
    }

    override fun shouldCreateStub(node: ASTNode?): Boolean = true
}

class CrystalStructDefinitionElementType(debugName: String) :
    IStubElementType<CrystalStructDefinitionStub, CrystalStructDefinition>(debugName, CrystalLanguage) {

    override fun getExternalId(): String = "crystal.STRUCT_DEFINITION"

    override fun serialize(stub: CrystalStructDefinitionStub, dataStream: StubOutputStream) {
        dataStream.writeName(stub.name)
        dataStream.writeName(stub.enclosingNamespace)
        writeAncestors(stub, dataStream)
        dataStream.writeVarInt(stub.bodyFlags)
    }

    override fun deserialize(dataStream: StubInputStream, parentStub: StubElement<*>?): CrystalStructDefinitionStub {
        val name = dataStream.readNameString()
        val enclosingNamespace = if (dataStream.available() > 0) dataStream.readNameString() else null
        val ancestors = readAncestors(dataStream)
        val bodyFlags = if (dataStream.available() > 0) dataStream.readVarInt() else CrystalTypeBodyFlags.ALL
        return CrystalStructDefinitionStub(parentStub, this, name, enclosingNamespace, ancestors, bodyFlags)
    }

    override fun createStub(psi: CrystalStructDefinition, parentStub: StubElement<out PsiElement>?): CrystalStructDefinitionStub {
        return CrystalStructDefinitionStub(
            parentStub,
            this,
            psi.name,
            extractEnclosingNamespace(psi),
            CrystalDeclaredAncestors.names(psi),
            CrystalTypeBodyFlags.compute(psi),
        )
    }

    override fun createPsi(stub: CrystalStructDefinitionStub): CrystalStructDefinition {
        return CrystalStructDefinitionImpl(stub, this)
    }

    override fun indexStub(stub: CrystalStructDefinitionStub, sink: IndexSink) {
        stub.name?.let { sink.occurrence(CrystalClassIndex.KEY, it) }
        indexAncestors(stub, sink)

        val enclosingName = findEnclosingParentName(stub) ?: stub.enclosingNamespace
        enclosingName?.let { sink.occurrence(CrystalClassByEnclosingIndex.KEY, it) }
    }

    override fun shouldCreateStub(node: ASTNode?): Boolean = true
}

class CrystalEnumDefinitionElementType(debugName: String) :
    IStubElementType<CrystalEnumDefinitionStub, CrystalEnumDefinition>(debugName, CrystalLanguage) {

    override fun getExternalId(): String = "crystal.ENUM_DEFINITION"

    override fun serialize(stub: CrystalEnumDefinitionStub, dataStream: StubOutputStream) {
        dataStream.writeName(stub.name)
        dataStream.writeName(stub.enclosingNamespace)
        writeAncestors(stub, dataStream)
    }

    override fun deserialize(dataStream: StubInputStream, parentStub: StubElement<*>?): CrystalEnumDefinitionStub {
        val name = dataStream.readNameString()
        val enclosingNamespace = if (dataStream.available() > 0) dataStream.readNameString() else null
        return CrystalEnumDefinitionStub(parentStub, this, name, enclosingNamespace, readAncestors(dataStream))
    }

    override fun createStub(psi: CrystalEnumDefinition, parentStub: StubElement<out PsiElement>?): CrystalEnumDefinitionStub {
        return CrystalEnumDefinitionStub(parentStub, this, psi.name, extractEnclosingNamespace(psi), CrystalDeclaredAncestors.names(psi))
    }

    override fun createPsi(stub: CrystalEnumDefinitionStub): CrystalEnumDefinition {
        return CrystalEnumDefinitionImpl(stub, this)
    }

    override fun indexStub(stub: CrystalEnumDefinitionStub, sink: IndexSink) {
        stub.name?.let { sink.occurrence(CrystalClassIndex.KEY, it) }
        indexAncestors(stub, sink)

        val enclosingName = findEnclosingParentName(stub) ?: stub.enclosingNamespace
        enclosingName?.let { sink.occurrence(CrystalClassByEnclosingIndex.KEY, it) }
    }

    override fun shouldCreateStub(node: ASTNode?): Boolean = true
}

class CrystalMethodDefinitionElementType(debugName: String) :
    IStubElementType<CrystalMethodDefinitionStub, CrystalMethodDefinition>(debugName, CrystalLanguage) {

    override fun getExternalId(): String = "crystal.METHOD_DEFINITION"

    override fun serialize(stub: CrystalMethodDefinitionStub, dataStream: StubOutputStream) {
        dataStream.writeName(stub.name)
        dataStream.writeBoolean(stub.isSelfMethod)
        dataStream.writeName(stub.ownerQualifiedName)
    }

    override fun deserialize(dataStream: StubInputStream, parentStub: StubElement<*>?): CrystalMethodDefinitionStub {
        val name = dataStream.readNameString()
        val isSelfMethod = dataStream.readBoolean()
        val ownerQualifiedName = dataStream.readNameString()
        return CrystalMethodDefinitionStub(parentStub, this, name, isSelfMethod, ownerQualifiedName)
    }

    override fun createStub(psi: CrystalMethodDefinition, parentStub: StubElement<out PsiElement>?): CrystalMethodDefinitionStub {
        // An explicit header receiver (`def Time::Location.new`) owns the
        // method even at file top level or inside an unrelated type; only
        // without one does the enclosing record contribute ownership.
        val ownerQualifiedName = CrystalPsiUtils.explicitMethodReceiverQualifiedName(psi)
            ?: CrystalPsiUtils.getEnclosingType(psi)
                ?.takeIf { it is CrystalMethodCallExpression }
                ?.let(CrystalPsiUtils::buildQualifiedName)
        return CrystalMethodDefinitionStub(
            parentStub,
            this,
            psi.name,
            CrystalPsiUtils.isSelfMethod(psi),
            ownerQualifiedName,
        )
    }

    override fun createPsi(stub: CrystalMethodDefinitionStub): CrystalMethodDefinition {
        return CrystalMethodDefinitionImpl(stub, this)
    }

    override fun indexStub(stub: CrystalMethodDefinitionStub, sink: IndexSink) {
        val name = stub.name
        if (name != null) sink.occurrence(CrystalMethodIndex.KEY, name)

        // Index by enclosing class/module/struct/enum name for O(1) class→methods lookups.
        // Top-level defs (no enclosing type) go into a dedicated index so free-text
        // completion can retrieve them without scanning all methods.
        val className = stub.ownerQualifiedName?.substringAfterLast("::")
            ?: findEnclosingParentName(stub)
        if (className != null) {
            sink.occurrence(CrystalMethodByClassIndex.KEY, className)
        } else if (name != null && !stub.isSelfMethod) {
            sink.occurrence(CrystalTopLevelMethodIndex.KEY, name)
        }
    }

    override fun shouldCreateStub(node: ASTNode?): Boolean {
        node ?: return false
        // A call block may be macro input (`Enum.number ... do def to_json ...`).
        // Its methods have no proven owner in the surrounding namespace. A real
        // type/record body still owns its methods, even inside an outer block.
        var parent = node.treeParent
        while (parent != null) {
            when (parent.elementType) {
                CrystalTypes.BLOCK -> return false
                CrystalTypes.CLASS_BODY, CrystalTypes.ENUM_BODY, CrystalTypes.LIB_BODY -> return true
            }
            parent = parent.treeParent
        }
        return true
    }
}

class CrystalMacroDefinitionElementType(debugName: String) :
    IStubElementType<CrystalMacroDefinitionStub, CrystalMacroDefinition>(debugName, CrystalLanguage) {

    override fun getExternalId(): String = "crystal.MACRO_DEFINITION"

    override fun serialize(stub: CrystalMacroDefinitionStub, dataStream: StubOutputStream) {
        dataStream.writeName(stub.name)
    }

    override fun deserialize(dataStream: StubInputStream, parentStub: StubElement<*>?): CrystalMacroDefinitionStub {
        val name = dataStream.readNameString()
        return CrystalMacroDefinitionStub(parentStub, this, name)
    }

    override fun createStub(psi: CrystalMacroDefinition, parentStub: StubElement<out PsiElement>?): CrystalMacroDefinitionStub {
        return CrystalMacroDefinitionStub(parentStub, this, psi.name)
    }

    override fun createPsi(stub: CrystalMacroDefinitionStub): CrystalMacroDefinition {
        return CrystalMacroDefinitionImpl(stub, this)
    }

    override fun indexStub(stub: CrystalMacroDefinitionStub, sink: IndexSink) {
        stub.name?.let { sink.occurrence(CrystalMacroIndex.KEY, it) }
    }

    override fun shouldCreateStub(node: ASTNode?): Boolean = true
}

class CrystalLibDefinitionElementType(debugName: String) :
    IStubElementType<CrystalLibDefinitionStub, CrystalLibDefinition>(debugName, CrystalLanguage) {

    override fun getExternalId(): String = "crystal.LIB_DEFINITION"

    override fun serialize(stub: CrystalLibDefinitionStub, dataStream: StubOutputStream) {
        dataStream.writeName(stub.name)
    }

    override fun deserialize(dataStream: StubInputStream, parentStub: StubElement<*>?): CrystalLibDefinitionStub {
        return CrystalLibDefinitionStub(parentStub, this, dataStream.readNameString())
    }

    override fun createStub(psi: CrystalLibDefinition, parentStub: StubElement<out PsiElement>?): CrystalLibDefinitionStub {
        return CrystalLibDefinitionStub(parentStub, this, psi.name)
    }

    override fun createPsi(stub: CrystalLibDefinitionStub): CrystalLibDefinition {
        return CrystalLibDefinitionImpl(stub, this)
    }

    override fun indexStub(stub: CrystalLibDefinitionStub, sink: IndexSink) {
        stub.name?.let { sink.occurrence(CrystalLibIndex.KEY, it) }
    }

    override fun shouldCreateStub(node: ASTNode?): Boolean = true
}

class CrystalFunDefinitionElementType(debugName: String) :
    IStubElementType<CrystalFunDefinitionStub, CrystalFunDefinition>(debugName, CrystalLanguage) {

    override fun getExternalId(): String = "crystal.FUN_DEFINITION"

    override fun serialize(stub: CrystalFunDefinitionStub, dataStream: StubOutputStream) {
        dataStream.writeName(stub.name)
        dataStream.writeName(stub.ownerQualifiedName)
    }

    override fun deserialize(dataStream: StubInputStream, parentStub: StubElement<*>?): CrystalFunDefinitionStub {
        val name = dataStream.readNameString()
        val ownerQualifiedName = dataStream.readNameString()
        return CrystalFunDefinitionStub(parentStub, this, name, ownerQualifiedName)
    }

    override fun createStub(psi: CrystalFunDefinition, parentStub: StubElement<out PsiElement>?): CrystalFunDefinitionStub {
        return CrystalFunDefinitionStub(
            parentStub,
            this,
            funDefinitionName(psi),
            CrystalPsiUtils.libOwnerQualifiedName(psi),
        )
    }

    override fun createPsi(stub: CrystalFunDefinitionStub): CrystalFunDefinition {
        return CrystalFunDefinitionImpl(stub, this)
    }

    override fun indexStub(stub: CrystalFunDefinitionStub, sink: IndexSink) {
        stub.name?.let { sink.occurrence(CrystalLibFunIndex.KEY, it) }
    }

    override fun shouldCreateStub(node: ASTNode?): Boolean = true
}

/**
 * The declaration name of a `fun` (`fun exit`, `fun iconv = libiconv`):
 * the first name-like leaf after `FUN`, stopping at `=`, `(` or `:`.
 * Macro-spliced names (`fun {{name}}`) are dynamic — never indexable.
 */
private fun funDefinitionName(psi: CrystalFunDefinition): String? {
    var seenFun = false
    for (child in psi.node.getChildren(null)) {
        val type = child.elementType
        if (!seenFun) {
            if (type == CrystalTypes.FUN) seenFun = true
            continue
        }
        if (type == TokenType.WHITE_SPACE || type == CrystalTypes.NEWLINE) continue
        if (type == CrystalTypes.ASSIGN || type == CrystalTypes.LPAREN || type == CrystalTypes.COLON) break
        if (type == CrystalTypes.MACRO_INTERPOLATION_BEGIN) return null
        if (type == CrystalTypes.IDENTIFIER || type == CrystalTypes.CONSTANT ||
            CrystalTokenTypes.KEYWORDS.contains(type)
        ) {
            return child.text.takeIf { it.isNotBlank() }
        }
        return null
    }
    return null
}

class CrystalAnnotationDefinitionElementType(debugName: String) :
    IStubElementType<CrystalAnnotationDefinitionStub, CrystalAnnotationDefinition>(debugName, CrystalLanguage) {

    override fun getExternalId(): String = "crystal.ANNOTATION_DEFINITION"

    override fun serialize(stub: CrystalAnnotationDefinitionStub, dataStream: StubOutputStream) {
        dataStream.writeName(stub.name)
    }

    override fun deserialize(dataStream: StubInputStream, parentStub: StubElement<*>?): CrystalAnnotationDefinitionStub {
        return CrystalAnnotationDefinitionStub(parentStub, this, dataStream.readNameString())
    }

    override fun createStub(psi: CrystalAnnotationDefinition, parentStub: StubElement<out PsiElement>?): CrystalAnnotationDefinitionStub {
        return CrystalAnnotationDefinitionStub(parentStub, this, psi.name)
    }

    override fun createPsi(stub: CrystalAnnotationDefinitionStub): CrystalAnnotationDefinition {
        return CrystalAnnotationDefinitionImpl(stub, this)
    }

    override fun indexStub(stub: CrystalAnnotationDefinitionStub, sink: IndexSink) {
        stub.name?.let { sink.occurrence(CrystalAnnotationIndex.KEY, it) }
    }

    override fun shouldCreateStub(node: ASTNode?): Boolean = true
}

class CrystalAliasDefinitionElementType(debugName: String) :
    IStubElementType<CrystalAliasDefinitionStub, CrystalAliasDefinition>(debugName, CrystalLanguage) {

    override fun getExternalId(): String = "crystal.ALIAS_DEFINITION"

    override fun serialize(stub: CrystalAliasDefinitionStub, dataStream: StubOutputStream) {
        dataStream.writeName(stub.name)
    }

    override fun deserialize(dataStream: StubInputStream, parentStub: StubElement<*>?): CrystalAliasDefinitionStub {
        return CrystalAliasDefinitionStub(parentStub, this, dataStream.readNameString())
    }

    override fun createStub(psi: CrystalAliasDefinition, parentStub: StubElement<out PsiElement>?): CrystalAliasDefinitionStub {
        return CrystalAliasDefinitionStub(parentStub, this, psi.name)
    }

    override fun createPsi(stub: CrystalAliasDefinitionStub): CrystalAliasDefinition {
        return CrystalAliasDefinitionImpl(stub, this)
    }

    override fun indexStub(stub: CrystalAliasDefinitionStub, sink: IndexSink) {
        stub.name?.let { sink.occurrence(CrystalAliasIndex.KEY, it) }
    }

    override fun shouldCreateStub(node: ASTNode?): Boolean = true
}

class CrystalConstantAssignmentElementType(debugName: String) :
    IStubElementType<CrystalConstantAssignmentStub, CrystalConstantAssignment>(debugName, CrystalLanguage) {

    override fun getExternalId(): String = "crystal.CONSTANT_ASSIGNMENT"

    override fun serialize(stub: CrystalConstantAssignmentStub, dataStream: StubOutputStream) {
        dataStream.writeName(stub.name)
        dataStream.writeName(stub.ownerQualifiedName)
        dataStream.writeBoolean(stub.isPrivate)
    }

    override fun deserialize(dataStream: StubInputStream, parentStub: StubElement<*>?): CrystalConstantAssignmentStub {
        val name = dataStream.readNameString()
        val ownerQualifiedName = dataStream.readNameString()
        val isPrivate = dataStream.readBoolean()
        return CrystalConstantAssignmentStub(parentStub, this, name, ownerQualifiedName, isPrivate)
    }

    override fun createStub(psi: CrystalConstantAssignment, parentStub: StubElement<out PsiElement>?): CrystalConstantAssignmentStub {
        return CrystalConstantAssignmentStub(
            parentStub,
            this,
            psi.name,
            CrystalPsiUtils.constantOwnerQualifiedName(psi),
            CrystalPsiUtils.isPrivateConstant(psi),
        )
    }

    override fun createPsi(stub: CrystalConstantAssignmentStub): CrystalConstantAssignment {
        return CrystalConstantAssignmentImpl(stub, this)
    }

    override fun indexStub(stub: CrystalConstantAssignmentStub, sink: IndexSink) {
        val name = stub.name ?: return
        sink.occurrence(CrystalConstantIndex.KEY, name)
        // Member lookup is keyed by the full qualified owner (`Foo::Bar` for
        // `BAR` in `class Foo::Bar`), so reopenings merge and nested owners
        // never collide. Top-level constants (no owner) live in the name
        // index only.
        stub.ownerQualifiedName?.let { sink.occurrence(CrystalConstantByOwnerIndex.KEY, it) }
    }

    override fun shouldCreateStub(node: ASTNode?): Boolean {
        // Declaration positions only: file top level and member bodies parse
        // as file/class_body/lib_body/visibility_modifier > [statement] >
        // constant_assignment. Anything nested deeper (method and macro
        // bodies, blocks, control flow, case subjects, macro regions) is a
        // statement-context assignment and stays out of the index — the
        // compiler rejects dynamic constant assignment there anyway.
        var parent = node?.treeParent
        while (parent?.elementType == CrystalTypes.STATEMENT) parent = parent.treeParent
        val parentType = parent?.elementType ?: return false
        return parentType is IFileElementType ||
            parentType == CrystalTypes.CLASS_BODY ||
            parentType == CrystalTypes.LIB_BODY ||
            parentType == CrystalTypes.VISIBILITY_MODIFIER
    }
}

private fun writeAncestors(stub: CrystalTypeStub, stream: StubOutputStream) {
    stream.writeInt(stub.ancestorNames.size)
    stub.ancestorNames.forEach(stream::writeName)
}

private fun readAncestors(stream: StubInputStream): List<String> =
    List(stream.readInt()) { stream.readNameString() }.filterNotNull()

private fun indexAncestors(stub: CrystalTypeStub, sink: IndexSink) {
    stub.ancestorNames.forEach { sink.occurrence(CrystalTypeInheritorIndex.KEY, it) }
}

/**
 * Walks up the stub tree from [stub] to find the name of the immediate enclosing
 * class/module/struct/enum. Returns `null` if no enclosing type is found.
 *
 * Used for indexing: methods and nested types are indexed by their enclosing
 * type or library name for hierarchical lookups.
 */
private fun findEnclosingParentName(stub: StubElement<*>): String? {
    var parent = stub.parentStub
    while (parent != null) {
        if (parent is com.intellij.psi.stubs.PsiFileStub<*>) break
        val name = (parent as? CrystalNamedStub)?.name
        if (name != null && parent is CrystalClassDefinitionStub) return name
        if (name != null && parent is CrystalModuleDefinitionStub) return name
        if (name != null && parent is CrystalStructDefinitionStub) return name
        if (name != null && parent is CrystalEnumDefinitionStub) return name
        if (name != null && parent is CrystalLibDefinitionStub) return name
        parent = parent.parentStub
    }
    return null
}

/**
 * Extracts the enclosing namespace prefix from a type definition's qualified name.
 * For `class Foo::Bar`, returns "Foo". For `class Baz`, returns null.
 *
 * Works by scanning the PSI children for CONSTANT tokens (type_name is inlined as
 * direct children of the definition node) and returning the first CONSTANT if there
 * are multiple (separated by DOUBLE_COLON).
 */
private fun extractEnclosingNamespace(element: PsiElement): String? {
    val constants = mutableListOf<String>()
    var child = element.node.firstChildNode
    while (child != null) {
        if (child.elementType == CrystalTypes.CONSTANT) {
            constants.add(child.text)
        }
        // Stop at class_body — CONSTANTS inside the body are not part of the type_name
        if (child.elementType == CrystalTypes.CLASS_BODY) break
        child = child.treeNext
    }
    // If there are multiple CONSTANTS (e.g. Foo::Bar), the first is the enclosing namespace
    return if (constants.size >= 2) constants.first() else null
}
