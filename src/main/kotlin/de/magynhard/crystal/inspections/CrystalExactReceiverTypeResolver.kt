package de.magynhard.crystal.inspections

import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.PsiNameIdentifierOwner
import com.intellij.psi.PsiWhiteSpace
import de.magynhard.crystal.analysis.CrystalTypeIdentity
import de.magynhard.crystal.analysis.CrystalTypeResolution
import de.magynhard.crystal.analysis.CrystalTypeResolutionSession
import de.magynhard.crystal.psi.*

data class ExactReceiverType(
    val simpleName: String,
    val qualifiedName: String
)

internal object CrystalExactReceiverTypeResolver {

    fun resolve(
        receiver: PsiElement,
        call: CrystalDotCallAccess,
        session: CrystalTypeResolutionSession,
    ): ExactReceiverType? {
        val receiverElement = CrystalReceiverExpression.normalize(receiver)
        return when (receiverElement) {
            is CrystalVariableReference -> resolveLocal(receiverElement, call, session)
            is CrystalInstanceVarAccess -> resolveInstanceVariable(receiverElement, call, session)
            is CrystalClassVarAccess -> resolveClassVariable(receiverElement, call, session)
            else -> {
                if (isDirectlyTypedReceiver(receiverElement)) {
                    resolveLiteralReceiver(receiverElement, call, session)
                } else {
                    null
                }
            }
        }
    }

    /**
     * Receivers whose type comes straight from a literal or from a conditional over
     * literals. Operator composites ((a || b), (a + b)), multi-statement groups and
     * other opaque shapes are excluded on purpose: inference over them does not yield
     * a single trustworthy receiver root, and DOT-calls on such receivers must remain
     * suppressed per the neutral receiver contract (CrystalReceiverExpression;
     * testGroupedCompositeReceiversRemainSuppressed).
     */
    private fun isDirectlyTypedReceiver(receiver: PsiElement): Boolean = when (receiver) {
        is CrystalArrayLiteral,
        is CrystalHashLiteral,
        is CrystalTupleLiteral,
        is CrystalPercentLiteral,
        is CrystalStringExpression,
        is CrystalSymbolStringExpression,
        is CrystalOperatorSymbol,
        is CrystalHeredocLiteral,
        is CrystalCommandExpression,
        is CrystalRegexExpression -> true
        else -> when {
            receiver.node.elementType == CrystalTypes.INTEGER_LITERAL ||
                receiver.node.elementType == CrystalTypes.FLOAT_LITERAL ||
                receiver.node.elementType == CrystalTypes.CHAR_LITERAL ||
                receiver.node.elementType == CrystalTypes.SYMBOL_LITERAL ||
                receiver.node.elementType == CrystalTypes.TRUE ||
                receiver.node.elementType == CrystalTypes.FALSE ||
                receiver.node.elementType == CrystalTypes.NIL -> true
            // Conditional expressions parse as a flat Expression composite with ?/: children.
            receiver is CrystalExpression &&
                receiver.node.findChildByType(CrystalTypes.QUESTION) != null &&
                receiver.node.findChildByType(CrystalTypes.COLON) != null -> true
            else -> false
        }
    }

    /**
     * Literal receivers ([1, 2].max, %w[a b].first, "abc".size, {a: 1}.keys, 42.to_s)
     * are fully typed by neutral inference. The bare type name is extracted from the
     * inferred name (generic arguments stripped), and every inferred branch must agree
     * on the same class: [1, "a"] infers one Array root regardless of its element union,
     * and branches like cond ? [1, 2] : ["a"] share the bare name Array. Top-level class
     * unions (cond ? [1] : {1 => 2}) stay unresolved until control-flow narrowing lands —
     * intersecting method sets across distinct classes here would risk false positives in
     * inspections that rely on single-exact receiver semantics.
     */
    private fun resolveLiteralReceiver(
        receiver: PsiElement,
        call: CrystalDotCallAccess,
        session: CrystalTypeResolutionSession,
    ): ExactReceiverType? {
        val known = session.resolve(receiver) as? CrystalTypeResolution.Known ?: return null
        val bareName = known.types.map { it.name.substringBefore('(').trim() }
            .distinct()
            .singleOrNull() ?: return null
        if (bareName.isEmpty() || !bareName[0].isUpperCase()) return null
        return resolveTypeIdentity(bareName, call, session)
    }

    private fun resolveLocal(
        receiver: CrystalVariableReference,
        call: CrystalDotCallAccess,
        session: CrystalTypeResolutionSession,
    ): ExactReceiverType? {
        val nameNode = receiver.node.findChildByType(CrystalTypes.IDENTIFIER) ?: return null
        // The type at the use site can be narrower than an exact declaration:
        // `case message; when Request` refines a Message parameter to Request,
        // including reads captured by a block inside that branch.
        val flowType = session.resolve(receiver)
        if (flowType is CrystalTypeResolution.Known) {
            // A named guard type may have no indexed declaration (macro finished).
            // Such a result, or a union, must not fall back to stale base evidence.
            return narrowedReceiverType(flowType, call, session)
        }
        val evidence = findLocalEvidence(receiver, nameNode.text, call, session)
        if (evidence.found && evidence.type != null) return evidence.type
        return null
    }

    /**
     * Use-site flow evidence for locals and parameters (including guard-refined
     * branches): a single known non-nil type with an exact identity resolves;
     * known unions, nil-only results and unindexed identities stay suppressed.
     */
    private fun narrowedReceiverType(
        known: CrystalTypeResolution.Known,
        call: CrystalDotCallAccess,
        session: CrystalTypeResolutionSession,
    ): ExactReceiverType? {
        if (known.types.size != 1) return null
        val single = known.types.single()
        if (single.name == "Nil") return null
        val identity = session.resolveType(single.name, call) ?: return null
        return ExactReceiverType(identity.simpleName, identity.qualifiedName)
    }

    private fun findLocalEvidence(
        receiver: PsiElement,
        name: String,
        call: CrystalDotCallAccess,
        session: CrystalTypeResolutionSession,
    ): ResolutionEvidence {
        val assignment = findLinearAssignmentEvidence(receiver, name, call, session)
        if (assignment.found) return assignment
        return findEnclosingParameterEvidence(receiver, name, call, session)
    }

    private fun findParameterEvidence(
        parameters: List<CrystalParameter>,
        name: String,
        call: CrystalDotCallAccess,
        session: CrystalTypeResolutionSession,
    ): ResolutionEvidence {
        val parameter = parameters.firstOrNull {
            name in it.localBindingNames()
        } ?: return ResolutionEvidence.NONE
        val type = parameter.typeReference?.let { resolveExactTypeReference(it, call, session) }
        return ResolutionEvidence(true, type)
    }

    private fun findLinearAssignmentEvidence(
        receiver: PsiElement,
        name: String,
        call: CrystalDotCallAccess,
        session: CrystalTypeResolutionSession,
    ): ResolutionEvidence {
        var statement = findEnclosingStatement(receiver) ?: return ResolutionEvidence.NONE

        while (true) {
            val container = statement.parent ?: return ResolutionEvidence.NONE
            if (!isLinearSequence(container)) {
                val nonlinearRoot = findNonlinearRoot(container)
                if (nonlinearRoot != null && containsAssignment(nonlinearRoot, nonlinearRoot, name)) {
                    return ResolutionEvidence.UNKNOWN
                }
                return if (hasPrecedingAssignmentOutside(nonlinearRoot ?: container, name)) {
                    ResolutionEvidence.UNKNOWN
                } else {
                    ResolutionEvidence.NONE
                }
            }

            val preceding = container.children.filterIsInstance<CrystalStatement>()
                .takeWhile { it !== statement }
            val evidence = scanLinearStatements(preceding, name, call, session)
            if (evidence.found) return evidence

            val begin = container.parent as? CrystalBeginStatement ?: return ResolutionEvidence.NONE
            if (!isPlainBegin(begin)) return ResolutionEvidence.NONE
            statement = findEnclosingStatement(begin) ?: return ResolutionEvidence.NONE
        }
    }

    private fun scanLinearStatements(
        statements: List<CrystalStatement>,
        name: String,
        call: CrystalDotCallAccess,
        session: CrystalTypeResolutionSession,
    ): ResolutionEvidence {
        var nearest = ResolutionEvidence.NONE
        for (statement in statements) {
            val directAssignment = statement.assignment
            if (directAssignment != null && assignmentName(directAssignment) == name) {
                if (directAssignment.postfixModifier != null) return ResolutionEvidence.UNKNOWN
                nearest = ResolutionEvidence(true, resolveAssignment(directAssignment, call, session))
                continue
            }

            val begin = statement.beginStatement
            if (begin != null && containsAssignment(begin, begin, name)) {
                if (!isPlainBegin(begin)) return ResolutionEvidence.UNKNOWN
                val nested = scanLinearStatements(
                    begin.statementList?.statementList.orEmpty(),
                    name,
                    call,
                    session,
                )
                if (nested.found) {
                    if (nested.type == null) return ResolutionEvidence.UNKNOWN
                    nearest = nested
                }
                continue
            }

            if (containsAssignment(statement, statement, name)) return ResolutionEvidence.UNKNOWN
        }
        return nearest
    }

    private fun findEnclosingParameterEvidence(
        receiver: PsiElement,
        name: String,
        call: CrystalDotCallAccess,
        session: CrystalTypeResolutionSession,
    ): ResolutionEvidence {
        var current: PsiElement? = receiver.parent
        while (current != null && current !is PsiFile) {
            when (current) {
                is CrystalBlock -> {
                    val parameter = findParameterEvidence(
                        current.parameterList?.parameterList.orEmpty(),
                        name,
                        call,
                        session,
                    )
                    if (parameter.found) return parameter
                }
                is CrystalMethodDefinition ->
                    return findParameterEvidence(current.parameterList?.parameterList.orEmpty(), name, call, session)
                is CrystalMacroDefinition,
                is CrystalClassDefinition,
                is CrystalModuleDefinition,
                is CrystalStructDefinition,
                is CrystalEnumDefinition -> return ResolutionEvidence.NONE
            }
            current = current.parent
        }
        return ResolutionEvidence.NONE
    }

    private fun isLinearSequence(container: PsiElement): Boolean {
        if (container is PsiFile) return true
        val statementList = container as? CrystalStatementList ?: return false
        return when (val owner = statementList.parent) {
            is CrystalBeginStatement -> isPlainBegin(owner) && owner.statementList === statementList
            is CrystalMethodBody -> owner.rescueClauseList.isEmpty() &&
                owner.elseClause == null && owner.ensureClause == null
            else -> false
        }
    }

    private fun isPlainBegin(begin: CrystalBeginStatement): Boolean =
        begin.rescueClauseList.isEmpty() && begin.elseClause == null && begin.ensureClause == null

    private fun findNonlinearRoot(element: PsiElement): PsiElement? {
        var current: PsiElement? = element
        while (current != null && current !is PsiFile) {
            if (current is CrystalIfStatement || current is CrystalUnlessStatement ||
                current is CrystalCaseStatement || current is CrystalSelectStatement ||
                current is CrystalWhileStatement || current is CrystalUntilStatement ||
                current is CrystalForStatement || current is CrystalBlock ||
                current is CrystalBeginStatement && !isPlainBegin(current) ||
                current is CrystalMethodBody && (current.rescueClauseList.isNotEmpty() ||
                    current.elseClause != null || current.ensureClause != null)) {
                return current
            }
            if (current is CrystalMethodDefinition || isTypeBoundary(current)) return null
            current = current.parent
        }
        return null
    }

    private fun hasPrecedingAssignmentOutside(element: PsiElement, name: String): Boolean {
        var current: PsiElement? = element
        while (current != null && current !is PsiFile) {
            val statement = findEnclosingStatement(current)
            if (statement != null) {
                var sibling = statement.prevSibling
                while (sibling != null) {
                    if (containsAssignment(sibling, sibling, name)) return true
                    sibling = sibling.prevSibling
                }
                current = statement.parent
            } else {
                if (current is CrystalMethodDefinition || isTypeBoundary(current)) return false
                current = current.parent
            }
        }
        return false
    }

    private fun containsAssignment(element: PsiElement, root: PsiElement, name: String): Boolean {
        if (element !== root && (element is PsiFile || element is CrystalMethodDefinition ||
                element is CrystalMacroDefinition || isTypeBoundary(element))) {
            return false
        }
        if (element is CrystalAssignment && assignmentName(element) == name) return true
        return element.children.any { containsAssignment(it, root, name) }
    }

    private fun assignmentName(assignment: CrystalAssignment): String? =
        (assignment as PsiNameIdentifierOwner).name

    private fun findEnclosingStatement(element: PsiElement): CrystalStatement? {
        var current: PsiElement? = element
        while (current != null && current !is PsiFile) {
            if (current is CrystalStatement) return current
            if (current is CrystalMethodDefinition || current is CrystalMacroDefinition ||
                isTypeBoundary(current)) return null
            current = current.parent
        }
        return null
    }

    private fun resolveInstanceVariable(
        receiver: CrystalInstanceVarAccess,
        call: CrystalDotCallAccess,
        session: CrystalTypeResolutionSession,
    ): ExactReceiverType? {
        val name = receiver.name ?: return null
        val enclosingType = CrystalPsiUtils.getEnclosingType(call) ?: return null
        val localDeclarations = mutableListOf<CrystalTypeReference>()
        val localAssignments = mutableListOf<CrystalAssignment>()
        var localMacroControlled = false
        collectInstanceVariableEvidence(
            enclosingType,
            enclosingType,
            name,
            localDeclarations,
            localAssignments,
            onMacroControlled = { localMacroControlled = true },
        )
        if (localMacroControlled) return null

        val enclosingQualifiedName = CrystalPsiUtils.buildQualifiedName(enclosingType)
        val ancestors = enclosingQualifiedName?.let { qualified ->
            session.collectInstanceAncestorDeclarations(
                CrystalTypeIdentity(qualified.substringAfterLast("::"), qualified)
            )
        }

        if (localDeclarations.isNotEmpty()) {
            val localType = resolveConsistentTypes(
                localDeclarations.map { resolveExactTypeReference(it, it, session) }
            ) ?: return null
            if (ancestors != null && ancestors.complete) {
                val inheritedDeclarations = mutableListOf<CrystalTypeReference>()
                val inheritedAssignments = mutableListOf<CrystalAssignment>()
                var inheritedMacroControlled = false
                for (ancestor in ancestors.declarations) {
                    if (ancestor === enclosingType) continue
                    collectInstanceVariableEvidence(
                        ancestor,
                        ancestor,
                        name,
                        inheritedDeclarations,
                        inheritedAssignments,
                        onMacroControlled = { inheritedMacroControlled = true },
                    )
                }
                if (inheritedMacroControlled) return null
                if (inheritedDeclarations.isNotEmpty()) {
                    val inheritedType = resolveConsistentTypes(
                        inheritedDeclarations.map { resolveExactTypeReference(it, it, session) }
                    ) ?: return null
                    if (inheritedType != localType) return null
                }
            }
            return localType
        }

        if (ancestors != null && ancestors.complete) {
            val allDeclarations = mutableListOf<CrystalTypeReference>()
            val allAssignments = mutableListOf<CrystalAssignment>()
            var macroControlled = false
            for (declaration in ancestors.declarations) {
                collectInstanceVariableEvidence(
                    declaration,
                    declaration,
                    name,
                    allDeclarations,
                    allAssignments,
                    onMacroControlled = { macroControlled = true },
                )
            }
            if (macroControlled) return null
            if (allDeclarations.isNotEmpty()) {
                val declaredType = resolveConsistentTypes(
                    allDeclarations.map { resolveExactTypeReference(it, it, session) }
                ) ?: return null
                // If local subclass writes explicitly resolve to a conflicting exact type, suppress.
                if (localAssignments.any { assignment ->
                        val assigned = resolveAssignment(assignment, call, session)
                        assigned != null && assigned != declaredType
                    }) {
                    return null
                }
                return declaredType
            }
            if (allAssignments.isEmpty()) return null
            return resolveConsistentTypes(allAssignments.map { resolveAssignment(it, call, session) })
        }

        // Incomplete hierarchy (e.g. unresolved superclass/include or cross-file reopening):
        // suppress when explicit ancestor edges exist that could also write `@name`.
        if (hasExplicitAncestorEdges(enclosingType)) return null
        if (localAssignments.isEmpty()) return null
        return resolveConsistentTypes(localAssignments.map { resolveAssignment(it, call, session) })
    }

    private fun hasExplicitAncestorEdges(type: PsiElement): Boolean = when (type) {
        is CrystalClassDefinition -> type.superclassClause != null ||
            type.classBody?.includeStatementList.orEmpty().isNotEmpty()
        is CrystalStructDefinition -> type.superclassClause != null ||
            type.classBody?.includeStatementList.orEmpty().isNotEmpty()
        is CrystalModuleDefinition -> type.classBody?.includeStatementList.orEmpty().isNotEmpty()
        else -> false
    }

    private fun collectInstanceVariableEvidence(
        element: PsiElement,
        rootType: PsiElement,
        name: String,
        declarations: MutableList<CrystalTypeReference>,
        assignments: MutableList<CrystalAssignment>,
        onMacroControlled: () -> Unit = {},
    ) {
        if (element !== rootType && isTypeBoundary(element)) return

        when (element) {
            is CrystalPropertyDeclaration -> {
                if (element.instanceVarAccess?.name == name) {
                    if (CrystalPsiUtils.isInsideMacroControlRegion(element)) {
                        onMacroControlled()
                        return
                    }
                    declarations.add(element.typeReference)
                }
            }
            is CrystalParameter -> {
                if (element.instanceVarAccess?.name == name && element.typeReference != null) {
                    if (CrystalPsiUtils.isInsideMacroControlRegion(element)) {
                        onMacroControlled()
                        return
                    }
                    declarations.add(element.typeReference!!)
                }
            }
            is CrystalAssignment -> {
                if (element.instanceVarAccess?.name == name) {
                    if (CrystalPsiUtils.isInsideMacroControlRegion(element)) {
                        onMacroControlled()
                        return
                    }
                    assignments.add(element)
                }
            }
        }
        element.children.forEach {
            collectInstanceVariableEvidence(it, rootType, name, declarations, assignments, onMacroControlled)
        }
    }

    private fun resolveClassVariable(
        receiver: CrystalClassVarAccess,
        call: CrystalDotCallAccess,
        session: CrystalTypeResolutionSession,
    ): ExactReceiverType? {
        val name = receiver.name ?: return null
        val enclosingType = CrystalPsiUtils.getEnclosingType(call) ?: return null
        val declarations = mutableListOf<CrystalTypeReference>()
        val assignments = mutableListOf<CrystalAssignment>()
        var macroControlled = false
        collectClassVariableEvidence(
            enclosingType,
            enclosingType,
            name,
            declarations,
            assignments,
            onMacroControlled = { macroControlled = true },
        )
        if (macroControlled) return null
        if (declarations.isEmpty() && assignments.isEmpty()) return null

        val evidence = buildList {
            declarations.forEach { add(resolveExactTypeReference(it, it, session)) }
            assignments.forEach { add(resolveAssignment(it, call, session)) }
        }
        return resolveConsistentTypes(evidence)
    }

    private fun collectClassVariableEvidence(
        element: PsiElement,
        rootType: PsiElement,
        name: String,
        declarations: MutableList<CrystalTypeReference>,
        assignments: MutableList<CrystalAssignment>,
        onMacroControlled: () -> Unit,
    ) {
        if (element !== rootType && isTypeBoundary(element)) return

        when (element) {
            is CrystalPropertyDeclaration -> {
                if (element.classVarAccess?.name == name) {
                    if (CrystalPsiUtils.isInsideMacroControlRegion(element)) {
                        onMacroControlled()
                        return
                    }
                    declarations.add(element.typeReference)
                }
            }
            is CrystalParameter -> {
                if (element.classVarAccess?.name == name && element.typeReference != null) {
                    if (CrystalPsiUtils.isInsideMacroControlRegion(element)) {
                        onMacroControlled()
                        return
                    }
                    declarations.add(element.typeReference!!)
                }
            }
            is CrystalAssignment -> {
                if (element.classVarAccess?.name == name) {
                    if (CrystalPsiUtils.isInsideMacroControlRegion(element)) {
                        onMacroControlled()
                        return
                    }
                    assignments.add(element)
                }
            }
        }
        element.children.forEach {
            collectClassVariableEvidence(it, rootType, name, declarations, assignments, onMacroControlled)
        }
    }

    private fun resolveAssignment(
        assignment: CrystalAssignment,
        call: CrystalDotCallAccess,
        session: CrystalTypeResolutionSession,
    ): ExactReceiverType? {
        if (assignment.node.findChildByType(CrystalTypes.ASSIGN) == null) return null
        val expression = assignment.expression ?: return null
        val constructorRoot = CrystalReceiverExpression.unwrapTransparent(expression) as? CrystalExpression ?: return null
        val significantChildren = directSignificantChildren(constructorRoot)
        val constructor = significantChildren.lastOrNull() as? CrystalDotCallAccess ?: return null
        if (significantChildren.count { it is CrystalDotCallAccess } != 1) return null
        if (CrystalCallExtractor.extractMethodName(constructor) != "new") return null
        val typeName = CrystalReceiverExpression.extractExactConstantTypeRoot(significantChildren.dropLast(1))
            ?: return null
        val result = session.resolveConstructorCall(typeName, constructor) as? CrystalTypeResolution.Known ?: return null
        return narrowedReceiverType(result, call, session)
    }

    private fun resolveExactTypeReference(
        typeReference: CrystalTypeReference,
        context: PsiElement,
        session: CrystalTypeResolutionSession,
    ): ExactReceiverType? {
        val exactReference = unwrapParenthesizedTypeReference(typeReference) ?: return null
        val typePath = exactReference.typePathList.singleOrNull() ?: return null
        if (exactReference.typeArgumentsList.size > 1 || exactReference.expressionList.isNotEmpty() ||
            exactReference.typeReferenceList.isNotEmpty()) return null
        val significantChildren = directSignificantChildren(exactReference)
        if (significantChildren.count { it is CrystalTypePath } != 1) return null
        val hasTrailingStar = significantChildren.lastOrNull()?.node?.elementType == CrystalTypes.STAR &&
            significantChildren.dropLast(1).all { it is CrystalTypePath || it is CrystalTypeArguments }
        if (hasTrailingStar) {
            // Pointer shorthand `T*` (e.g., `UInt8*`, `UC*`, `T*`) resolves to `Pointer`.
            return resolveTypeIdentity("Pointer", context, session)
        }
        if (significantChildren.any { it !is CrystalTypePath && it !is CrystalTypeArguments }) return null
        return resolveTypeIdentity(typePath.text.filterNot(Char::isWhitespace), context, session)
    }

    private fun unwrapParenthesizedTypeReference(typeReference: CrystalTypeReference): CrystalTypeReference? {
        var current = typeReference
        while (current.typePathList.isEmpty()) {
            val nested = current.typeReferenceList.singleOrNull() ?: return null
            val normalized = current.text.filterNot(Char::isWhitespace)
            val nestedText = nested.text.filterNot(Char::isWhitespace)
            if (normalized != "($nestedText)") return null
            current = nested
        }
        return current
    }

    private fun resolveTypeIdentity(
        typeName: String,
        context: PsiElement,
        session: CrystalTypeResolutionSession,
    ): ExactReceiverType? = session.resolveType(typeName, context)?.let {
        ExactReceiverType(it.simpleName, it.qualifiedName)
    }

    private fun resolveConsistentTypes(types: List<ExactReceiverType?>): ExactReceiverType? {
        if (types.any { it == null }) return null
        return types.filterNotNull().distinct().singleOrNull()
    }

    private fun previousSignificantSibling(element: PsiElement): PsiElement? {
        var sibling = element.prevSibling
        while (sibling is PsiWhiteSpace || sibling?.node?.elementType == CrystalTypes.NEWLINE) {
            sibling = sibling.prevSibling
        }
        return sibling
    }

    private fun isTrivia(element: PsiElement): Boolean =
        element is PsiWhiteSpace || element.node.elementType == CrystalTypes.NEWLINE

    private fun directSignificantChildren(element: PsiElement): List<PsiElement> =
        element.node.getChildren(null).map { it.psi }.filterNot(::isTrivia)

    private fun isTypeBoundary(element: PsiElement): Boolean =
        CrystalPsiUtils.isTypeDefinition(element)

    private data class ResolutionEvidence(
        val found: Boolean,
        val type: ExactReceiverType?
    ) {
        companion object {
            val NONE = ResolutionEvidence(false, null)
            val UNKNOWN = ResolutionEvidence(true, null)
        }
    }
}
