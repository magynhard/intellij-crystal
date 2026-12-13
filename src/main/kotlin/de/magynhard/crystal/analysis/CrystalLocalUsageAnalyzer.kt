package de.magynhard.crystal.analysis

import com.intellij.psi.PsiElement
import com.intellij.psi.PsiNameIdentifierOwner
import com.intellij.psi.search.GlobalSearchScope
import com.intellij.psi.util.PsiTreeUtil
import de.magynhard.crystal.CrystalFile
import de.magynhard.crystal.lexer.CrystalTokenTypes
import de.magynhard.crystal.psi.*
import de.magynhard.crystal.stubs.CrystalIndexService
import java.util.IdentityHashMap

/**
 * Tracks concrete local bindings and the assignment definitions that may reach each read.
 * The analysis is deliberately conservative around blocks and macros: unknown execution may
 * suppress a warning, but can never manufacture a dead assignment.
 */
class CrystalLocalUsageAnalyzer(private val root: PsiElement) {
    data class UnusedAssignment(
        val name: String,
        val identifier: PsiElement,
        val hasOtherAssignments: Boolean
    )

    private data class Symbol(
        val id: Int,
        val name: String,
        val frame: Frame,
        val firstOffset: Int
    )

    private data class Definition(
        val id: Int,
        val symbol: Symbol,
        val identifier: PsiElement,
        val reportable: Boolean
    )

    private data class BindingSite(
        val offset: Int,
        val assignment: CrystalAssignment? = null,
        val forStatement: CrystalForStatement? = null,
        val groupedExpression: CrystalGroupedExpression? = null,
        val multiAssignment: CrystalMultiAssignment? = null,
        val multiIdentifier: PsiElement? = null
    )

    private class Frame(
        val owner: PsiElement,
        val parent: Frame?
    ) {
        val symbols = linkedMapOf<String, Symbol>()

        fun lookup(name: String, offset: Int): Symbol? {
            val local = symbols[name]
            if (local != null && local.firstOffset <= offset) return local
            return parent?.lookup(name, offset)
        }
    }

    private data class State(val reaching: Map<Int, Set<Int>> = emptyMap()) {
        fun definitions(symbol: Symbol): Set<Int> = reaching[symbol.id].orEmpty()

        fun write(symbol: Symbol, definition: Definition): State =
            State(reaching + (symbol.id to setOf(definition.id)))

        fun without(symbolIds: Set<Int>): State =
            if (symbolIds.isEmpty()) this else State(reaching.filterKeys { it !in symbolIds })

        companion object {
            fun merge(states: Collection<State>): State {
                if (states.isEmpty()) return State()
                val merged = mutableMapOf<Int, MutableSet<Int>>()
                for (state in states) {
                    for ((symbol, definitions) in state.reaching) {
                        merged.getOrPut(symbol) { linkedSetOf() }.addAll(definitions)
                    }
                }
                return State(merged.mapValues { it.value.toSet() })
            }
        }
    }

    private data class Flow(
        val normal: State?,
        val breaks: List<State> = emptyList(),
        val continues: List<State> = emptyList(),
        val returns: List<State> = emptyList()
    )

    private val frames = IdentityHashMap<PsiElement, Frame>()
    private val activeHeredocBodies = IdentityHashMap<PsiElement, CrystalHeredocLiteral>()
    private val assignmentSymbols = IdentityHashMap<CrystalAssignment, Symbol>()
    private val parameterSymbols = IdentityHashMap<PsiElement, Symbol>()
    private val definitions = mutableListOf<Definition>()
    private val definitionsByAssignment = IdentityHashMap<CrystalAssignment, Definition>()
    private val forSymbols = IdentityHashMap<CrystalForStatement, Symbol>()
    private val definitionsByFor = IdentityHashMap<CrystalForStatement, Definition>()
    private val groupedSymbols = IdentityHashMap<CrystalGroupedExpression, Symbol>()
    private val definitionsByGrouped = IdentityHashMap<CrystalGroupedExpression, Definition>()
    private val definitionsByMultiTarget = IdentityHashMap<PsiElement, Definition>()
    private val usedDefinitions = linkedSetOf<Int>()
    private val reachedDefinitions = linkedSetOf<Int>()
    private val escapedReads = mutableListOf<Pair<Int, Int>>()
    private val visibleMacroCalls = mutableMapOf<String, Boolean>()
    private var nextSymbolId = 0

    fun analyze(): List<UnusedAssignment> {
        val rootFrame = prepareFrame(root, null)
        flowChildren(root, rootFrame, State())

        for ((symbolId, blockEnd) in escapedReads) {
            definitions.asSequence()
                .filter { it.symbol.id == symbolId && it.identifier.textOffset >= blockEnd }
                .forEach { usedDefinitions.add(it.id) }
        }

        val assignmentCounts = definitions.groupingBy { it.symbol.id }.eachCount()
        return definitions.asSequence()
            .filter { it.reportable && it.id in reachedDefinitions && it.id !in usedDefinitions }
            .map {
                UnusedAssignment(
                    it.symbol.name,
                    it.identifier,
                    assignmentCounts.getValue(it.symbol.id) > 1
                )
            }
            .toList()
    }

    private fun prepareFrame(owner: PsiElement, parent: Frame?): Frame {
        val frame = Frame(owner, parent)
        frames[owner] = frame
        introduceParameters(owner, frame)

        val assignments = mutableListOf<CrystalAssignment>()
        collectFrameAssignments(owner, assignments, isRoot = true)
        val forStatements = mutableListOf<CrystalForStatement>()
        collectFrameForStatements(owner, forStatements, isRoot = true)
        val groupedAssignments = mutableListOf<CrystalGroupedExpression>()
        collectFrameGroupedAssignments(owner, groupedAssignments, isRoot = true)
        val multiAssignments = mutableListOf<CrystalMultiAssignment>()
        collectFrameMultiAssignments(owner, multiAssignments, isRoot = true)
        val bindingSites = assignments.map { BindingSite(it.textOffset, assignment = it) } +
            forStatements.mapNotNull { statement ->
                forIdentifier(statement)?.let { BindingSite(it.textOffset, forStatement = statement) }
            } + groupedAssignments.mapNotNull { grouped ->
                groupedAssignmentIdentifier(grouped)?.let {
                    BindingSite(it.textOffset, groupedExpression = grouped)
                }
            } + multiAssignments.flatMap { multi ->
                multiAssignTargetIdentifiers(multi).map {
                    BindingSite(it.textOffset, multiAssignment = multi, multiIdentifier = it)
                }
            }
        for (site in bindingSites.sortedBy { it.offset }) {
            val assignment = site.assignment
            val identifier = assignment?.let(::localAssignmentIdentifier)
                ?: site.forStatement?.let(::forIdentifier)
                ?: site.groupedExpression?.let(::groupedAssignmentIdentifier)
                ?: site.multiIdentifier
                ?: continue
            val name = identifier.text
            val symbol = frame.symbols[name]?.takeIf { it.firstOffset <= identifier.textOffset }
                ?: parent?.lookup(name, owner.textOffset)
                ?: createSymbol(frame, name, identifier.textOffset)
            if (assignment != null) assignmentSymbols[assignment] = symbol
            val definition = Definition(
                definitions.size,
                symbol,
                identifier,
                assignment?.node?.findChildByType(CrystalTypes.ASSIGN) != null ||
                    site.groupedExpression?.node?.findChildByType(CrystalTypes.ASSIGN) != null ||
                    site.multiAssignment?.node?.findChildByType(CrystalTypes.ASSIGN) != null
            )
            definitions.add(definition)
            if (assignment != null) {
                definitionsByAssignment[assignment] = definition
            } else if (site.forStatement != null) {
                forSymbols[site.forStatement] = symbol
                definitionsByFor[site.forStatement] = definition
            } else if (site.groupedExpression != null) {
                groupedSymbols[site.groupedExpression] = symbol
                definitionsByGrouped[site.groupedExpression] = definition
            } else if (site.multiAssignment != null && site.multiIdentifier != null) {
                definitionsByMultiTarget[site.multiIdentifier] = definition
            }
        }

        prepareNestedFrames(owner, frame, isRoot = true)
        return frame
    }

    private fun introduceParameters(owner: PsiElement, frame: Frame) {
        val parameters = when (owner) {
            is CrystalMethodDefinition -> owner.parameterList?.parameterList.orEmpty()
            is CrystalMacroDefinition -> owner.parameterList?.parameterList.orEmpty()
            is CrystalBlock -> owner.parameterList?.parameterList.orEmpty()
            else -> emptyList()
        }
        for (parameter in parameters) {
            val names = parameter.localBindingNames()
            val identifiers = parameter.node.getChildren(null)
                .filter {
                    it.elementType == CrystalTypes.IDENTIFIER ||
                        CrystalTokenTypes.KEYWORD_VARIABLES.contains(it.elementType)
                }
                .associateBy { it.text }
            for (name in names) {
                val identifier = identifiers[name]?.psi
                    ?: (parameter as? PsiNameIdentifierOwner)?.nameIdentifier
                    ?: continue
                val symbol = createSymbol(frame, name, Int.MIN_VALUE)
                parameterSymbols[identifier] = symbol
                if (names.size == 1) parameterSymbols[parameter] = symbol
            }
        }
        if (owner is CrystalRescueClause) {
            val identifier = owner.node.findChildByType(CrystalTypes.IDENTIFIER)?.psi ?: return
            parameterSymbols[identifier] = createSymbol(frame, identifier.text, Int.MIN_VALUE)
        }
    }

    private fun createSymbol(frame: Frame, name: String, firstOffset: Int): Symbol {
        val symbol = Symbol(nextSymbolId++, name, frame, firstOffset)
        frame.symbols[name] = symbol
        return symbol
    }

    private fun collectFrameAssignments(
        element: PsiElement,
        result: MutableList<CrystalAssignment>,
        isRoot: Boolean = false
    ) {
        if (!isRoot && isHardBoundary(element)) return
        if (!isRoot && element is CrystalBlock) return
        if (!isRoot && element is CrystalRescueClause) return
        if (element is CrystalAssignment && localAssignmentIdentifier(element) != null) {
            if (!isInsideDeclarationMacroArgument(element)) {
                result.add(element)
            }
        }
        for (child in element.children) collectFrameAssignments(child, result)
    }

    private fun collectFrameForStatements(
        element: PsiElement,
        result: MutableList<CrystalForStatement>,
        isRoot: Boolean = false
    ) {
        if (!isRoot && isHardBoundary(element)) return
        if (!isRoot && element is CrystalBlock) return
        if (!isRoot && element is CrystalRescueClause) return
        if (element is CrystalForStatement) result.add(element)
        for (child in element.children) collectFrameForStatements(child, result)
    }

    private fun collectFrameGroupedAssignments(
        element: PsiElement,
        result: MutableList<CrystalGroupedExpression>,
        isRoot: Boolean = false
    ) {
        if (!isRoot && isHardBoundary(element)) return
        if (!isRoot && element is CrystalBlock) return
        if (!isRoot && element is CrystalRescueClause) return
        if (element is CrystalGroupedExpression && groupedAssignmentIdentifier(element) != null) result.add(element)
        for (child in element.children) collectFrameGroupedAssignments(child, result)
    }

    private fun collectFrameMultiAssignments(
        element: PsiElement,
        result: MutableList<CrystalMultiAssignment>,
        isRoot: Boolean = false
    ) {
        if (!isRoot && isHardBoundary(element)) return
        if (!isRoot && element is CrystalBlock) return
        if (!isRoot && element is CrystalRescueClause) return
        if (element is CrystalMultiAssignment && multiAssignTargetIdentifiers(element).isNotEmpty()) {
            result.add(element)
        }
        for (child in element.children) collectFrameMultiAssignments(child, result)
    }

    private fun multiAssignTargetIdentifiers(multi: CrystalMultiAssignment): List<PsiElement> =
        multi.multiAssignTargetList.mapNotNull { CrystalPsiUtils.multiAssignTargetLocal(it)?.first }

    private fun multiAssignTargetIdentifier(target: CrystalMultiAssignTarget): PsiElement? =
        CrystalPsiUtils.multiAssignTargetLocal(target)?.first

    /**
     * Arguments of declaration macros bind the default-value form through the
     * `bare_argument ::= ... | assignment` alternative, so the unused-variable
     * analysis would treat every declaration as a plain local assignment whose
     * generated methods never run as PSI and report "Variable '…' is never
     * used". Two declaration families are macro data, never runtime
     * assignments:
     *
     * - accessor macros (`property autocorrect = false`, `property? enabled`,
     *   `getter foo : String`, … — the whole family from
     *   [CrystalAccessorCoupling]): the declaration is API surface — Crystal
     *   itself never warns for it, one is declared precisely so that OTHERS
     *   (instances, subclasses, other files) may consume it, and tracking that
     *   consumption would require full-program receiver analysis.
     * - `record` declarations: every field argument is a FIELD DECLARATION —
     *   `record Result, sources = [] of Source, metadata = Metadata.new` — the
     *   name is a struct field consumed through the generated methods/deserial
     *   or by other files, never a local variable read.
     *
     * The declaration argument is macro data, not a runtime assignment.
     */
    private fun isInsideDeclarationMacroArgument(element: CrystalAssignment): Boolean {
        val call = PsiTreeUtil.getParentOfType(
            element,
            CrystalMethodCallExpression::class.java,
            CrystalBareMethodCallExpression::class.java,
        ) ?: return false
        return de.magynhard.crystal.navigation.CrystalAccessorCoupling.isAccessorMacroCall(call) ||
            isRecordDeclarationCall(call)
    }

    /** `record Name, field-args …` macro-call declarations (see CrystalPsiUtils.recordDeclaredName). */
    private fun isRecordDeclarationCall(call: PsiElement): Boolean {
        if (call !is CrystalMethodCallExpression) return false
        if (call.firstChild?.text != "record") return false
        val candidate = CrystalPsiUtils.recordArguments(call).firstOrNull()?.text
            ?.filterNot(Char::isWhitespace) ?: return false
        return RECORD_DECLARATION_NAME.matches(candidate)
    }

    private val RECORD_DECLARATION_NAME = Regex("(?:::)?[A-Z][A-Za-z0-9_]*(?:::[A-Z][A-Za-z0-9_]*)*")

    private fun prepareNestedFrames(element: PsiElement, frame: Frame, isRoot: Boolean = false) {
        if (!isRoot && isHardBoundary(element)) return
        if (!isRoot && (element is CrystalBlock || element is CrystalRescueClause)) {
            prepareFrame(element, frame)
            return
        }
        for (child in element.children) prepareNestedFrames(child, frame)
    }

    private fun flowElement(element: PsiElement, frame: Frame, incoming: State): Flow {
        if (element !== root && isHardBoundary(element)) return Flow(incoming)
        activeHeredocBodies[element]?.let { return flowElement(it, frame, incoming) }
        return when (element) {
            is CrystalAssignment -> flowAssignment(element, frame, incoming)
            is CrystalIndexedAssignment -> flowIndexedAssignment(
                element,
                element.evaluationComponents(),
                element.postfixModifier,
                frame,
                incoming,
            )
            is CrystalNestedIndexedAssignment -> flowIndexedAssignment(
                element,
                element.evaluationComponents(),
                postfix = null,
                frame,
                incoming,
            )
            is CrystalMultiAssignment -> flowMultiAssignment(element, frame, incoming)
            is CrystalGroupedExpression -> flowGroupedAssignment(element, frame, incoming)
            is CrystalMethodBody -> flowProtected(
                element.statementList,
                element.rescueClauseList,
                element.elseClause,
                element.ensureClause,
                frame,
                incoming
            )
            is CrystalIfStatement -> flowIf(element, frame, incoming)
            is CrystalUnlessStatement -> flowUnless(element, frame, incoming)
            is CrystalWhileStatement -> flowLoop(element.condition, element.statementList, frame, incoming)
            is CrystalUntilStatement -> flowLoop(element.condition, element.statementList, frame, incoming)
            is CrystalForStatement -> flowFor(element, frame, incoming)
            is CrystalCaseStatement -> flowCase(element, frame, incoming)
            is CrystalSelectStatement -> flowSelect(element, frame, incoming)
            is CrystalBeginStatement -> flowBegin(element, frame, incoming)
            is CrystalBlock -> flowBlock(element, incoming)
            is CrystalReturnStatement -> flowAbrupt(
                element,
                element.postfixModifier,
                frame,
                incoming,
                AbruptKind.RETURN
            )
            is CrystalBreakStatement -> flowAbrupt(
                element,
                element.postfixModifier,
                frame,
                incoming,
                AbruptKind.BREAK
            )
            is CrystalNextStatement -> flowAbrupt(
                element,
                element.postfixModifier,
                frame,
                incoming,
                AbruptKind.NEXT
            )
            is CrystalExpression -> flowExpression(element, frame, incoming)
            else -> flowRegularElement(element, frame, incoming)
        }
    }

    private fun flowRegularElement(element: PsiElement, frame: Frame, incoming: State): Flow {
        var state = incoming
        val elementType = element.node.elementType
        val isIndexedReceiverKeyword =
            (element.parent is CrystalIndexedAssignment || element.parent is CrystalNestedIndexedAssignment) &&
                CrystalTokenTypes.KEYWORD_VARIABLES.contains(elementType)
        if ((elementType == CrystalTypes.IDENTIFIER || isIndexedReceiverKeyword) &&
            isLocalReadIdentifier(element)
        ) {
            frame.lookup(element.text, element.textOffset)?.let { read(it, state, frame) }
        }
        when (element) {
            is CrystalVariableReference -> {
                frame.lookup(localReferenceName(element) ?: "", element.textOffset)?.let {
                    read(it, state, frame)
                }
            }
            is CrystalMethodCallExpression,
            is CrystalBareMethodCallExpression -> {
                // `assignmentSymbols` and `parameterSymbols` only hold bindings already
                // registered in `frame` (or an ancestor frame). Skip the expensive PSI
                // reference walk when the callee name has no local binding in scope.
                val callName = element.node.findChildByType(CrystalTypes.IDENTIFIER)?.text
                    ?: element.node.getChildren(null)
                        .firstOrNull { CrystalTokenTypes.KEYWORD_VARIABLES.contains(it.elementType) }
                        ?.text
                if (callName != null && frame.lookup(callName, element.textOffset) != null) {
                    val reference = element.reference as? CrystalReference
                    when (val target = reference?.resolveLocalDeclaration()) {
                        is CrystalAssignment -> assignmentSymbols[target]?.let { read(it, state, frame) }
                        is PsiNameIdentifierOwner -> parameterSymbols[target]?.let { read(it, state, frame) }
                        is PsiElement -> parameterSymbols[target]?.let { read(it, state, frame) }
                    }
                }
                if (isVisibleMacroCall(element)) {
                    markVisibleDefinitionsUsed(state)
                }
            }
        }
        return flowChildren(element, frame, state)
    }

    private fun flowExpression(expression: CrystalExpression, frame: Frame, incoming: State): Flow {
        val children = expression.node.getChildren(null).map { it.psi }
        val question = children.indexOfFirst { it.node.elementType == CrystalTypes.QUESTION }
        val colon = children.indexOfFirst { it.node.elementType == CrystalTypes.COLON }
        if (question >= 0 && colon > question) {
            val condition = flowElements(children.subList(0, question), frame, incoming)
            val branchInput = condition.normal ?: return condition
            val whenTrue = flowElements(children.subList(question + 1, colon), frame, branchInput)
            val whenFalse = flowElements(children.subList(colon + 1, children.size), frame, branchInput)
            return mergeFlows(listOf(whenTrue, whenFalse), condition)
        }
        return flowLogicalExpression(expression, children, frame, incoming)
    }

    private fun flowLogicalExpression(
        expression: CrystalExpression,
        children: List<PsiElement>,
        frame: Frame,
        incoming: State
    ): Flow {
        val segments = mutableListOf<MutableList<PsiElement>>(mutableListOf())
        for (child in children) {
            if (child.node.elementType == CrystalTypes.OR_OR || child.node.elementType == CrystalTypes.AND_AND) {
                segments.add(mutableListOf())
            } else {
                segments.last().add(child)
            }
        }
        if (segments.size == 1) {
            val firstType = segments.first().firstOrNull { !it.text.isBlank() }?.node?.elementType
            return if (firstType == CrystalTypes.RETURN || firstType == CrystalTypes.BREAK ||
                firstType == CrystalTypes.NEXT) {
                flowSegment(segments.first(), frame, incoming)
            } else {
                flowRegularElement(expression, frame, incoming)
            }
        }

        var flow = flowSegment(segments.first(), frame, incoming)
        for (segment in segments.drop(1)) {
            val skipState = flow.normal ?: break
            val rhs = flowSegment(segment, frame, skipState)
            flow = Flow(
                State.merge(listOfNotNull(skipState, rhs.normal)),
                flow.breaks + rhs.breaks,
                flow.continues + rhs.continues,
                flow.returns + rhs.returns
            )
        }
        return flow
    }

    private fun flowSegment(elements: List<PsiElement>, frame: Frame, incoming: State): Flow {
        val significant = elements.filterNot { it.text.isBlank() }
        val abruptType = significant.firstOrNull()?.node?.elementType
        val kind = when (abruptType) {
            CrystalTypes.RETURN -> AbruptKind.RETURN
            CrystalTypes.BREAK -> AbruptKind.BREAK
            CrystalTypes.NEXT -> AbruptKind.NEXT
            else -> null
        }
        if (kind != null) {
            val values = significant.drop(1).filter { it is CrystalAssignment || it is CrystalExpression }
            val postfix = significant.filterIsInstance<CrystalPostfixModifier>().singleOrNull()
            return flowAbruptValues(values, postfix, frame, incoming, kind)
        }
        return flowElements(elements, frame, incoming)
    }

    private fun flowElements(elements: List<PsiElement>, frame: Frame, incoming: State): Flow {
        var normal: State? = incoming
        val breaks = mutableListOf<State>()
        val continues = mutableListOf<State>()
        val returns = mutableListOf<State>()
        for (element in elements) {
            val state = normal ?: break
            val flow = flowElement(element, frames[element] ?: frame, state)
            normal = flow.normal
            breaks.addAll(flow.breaks)
            continues.addAll(flow.continues)
            returns.addAll(flow.returns)
        }
        return Flow(normal, breaks, continues, returns)
    }

    private fun flowChildren(element: PsiElement, frame: Frame, incoming: State): Flow {
        var normal: State? = incoming
        val breaks = mutableListOf<State>()
        val continues = mutableListOf<State>()
        val returns = mutableListOf<State>()
        for (childNode in element.node.getChildren(null)) {
            val child = childNode.psi
            val state = normal ?: break
            val childFrame = frames[child] ?: frame
            val flow = flowElement(child, childFrame, state)
            normal = flow.normal
            breaks.addAll(flow.breaks)
            continues.addAll(flow.continues)
            returns.addAll(flow.returns)
        }
        return Flow(normal, breaks, continues, returns)
    }

    private fun flowAssignment(assignment: CrystalAssignment, frame: Frame, incoming: State): Flow {
        val rhs = assignment.assignment ?: assignment.nestedIndexedAssignment ?: assignment.expression
        val heredocBindings = heredocBodyBindings(listOfNotNull(rhs), assignment.heredocBodies)
        heredocBindings.forEach { (header, body) -> activeHeredocBodies[header] = body }
        try {
            return flowAssignmentWithBoundHeredocs(assignment, rhs, frame, incoming)
        } finally {
            heredocBindings.forEach { (header) -> activeHeredocBodies.remove(header) }
        }
    }

    private fun flowAssignmentWithBoundHeredocs(
        assignment: CrystalAssignment,
        rhs: PsiElement?,
        frame: Frame,
        incoming: State,
    ): Flow {
        val postfix = assignment.postfixModifier
        if (postfix == null) return flowAssignmentCore(assignment, frame, incoming)
        if (postfix.node.findChildByType(CrystalTypes.RESCUE) != null) {
            val body = flowAssignmentCore(assignment, frame, incoming)
            if (assignment.node.findChildByType(CrystalTypes.ASSIGN) != null &&
                rhs != null && !mayRaise(rhs)
            ) return body
            return mergeFlows(
                listOf(
                    body,
                    flowElement(
                        postfix.conditionElement(),
                        frame,
                        exceptionalEntry(listOfNotNull(rhs, assignment.heredocBodies), incoming),
                    ),
                )
            )
        }
        val conditionFlow = flowElement(postfix.conditionElement(), frame, incoming)
        val base = conditionFlow.normal ?: return conditionFlow
        val assignmentFlow = flowAssignmentCore(assignment, frame, base)
        val resultNormal = State.merge(listOfNotNull(base, assignmentFlow.normal))
        return Flow(
            resultNormal,
            conditionFlow.breaks + assignmentFlow.breaks,
            conditionFlow.continues + assignmentFlow.continues,
            conditionFlow.returns + assignmentFlow.returns
        )
    }

    private fun flowIndexedAssignment(
        assignment: PsiElement,
        evaluation: CrystalIndexedAssignmentEvaluation,
        postfix: CrystalPostfixModifier?,
        frame: Frame,
        incoming: State,
    ): Flow {
        val rhs = evaluation.rhs
        fun flowAssignment(base: State): Flow {
            val target = flowElements(evaluation.targetElements, frame, base)
            val targetState = target.normal ?: return target
            val value = rhs?.let { flowElement(it, frame, targetState) } ?: Flow(targetState)
            return if (evaluation.shortCircuit) {
                mergeFlows(listOf(Flow(targetState), value), target.copy(normal = null))
            } else {
                mergeFlows(listOf(value), target.copy(normal = null))
            }
        }
        if (postfix?.node?.findChildByType(CrystalTypes.RESCUE) != null) {
            val body = flowAssignment(incoming)
            return mergeFlows(
                listOf(
                    body,
                    flowElement(postfix.conditionElement(), frame, exceptionalEntry(assignment, incoming)),
                )
            )
        }
        val conditionFlow = postfix?.let { flowElement(it.conditionElement(), frame, incoming) }
        val base = if (conditionFlow == null) incoming else conditionFlow.normal ?: return conditionFlow
        val assignmentFlow = flowAssignment(base)
        return Flow(
            if (postfix == null) assignmentFlow.normal else {
                State.merge(listOfNotNull(base, assignmentFlow.normal))
            },
            conditionFlow?.breaks.orEmpty() + assignmentFlow.breaks,
            conditionFlow?.continues.orEmpty() + assignmentFlow.continues,
            conditionFlow?.returns.orEmpty() + assignmentFlow.returns,
        )
    }

    private fun flowAssignmentCore(assignment: CrystalAssignment, frame: Frame, incoming: State): Flow {
        val symbol = assignmentSymbols[assignment] ?: return flowChildren(assignment, frame, incoming)
        var rhsState = incoming
        val compound = assignment.node.findChildByType(CrystalTypes.ASSIGN) == null
        if (compound) read(symbol, rhsState, frame)
        val rhs = assignment.assignment ?: assignment.nestedIndexedAssignment ?: assignment.expression
        val rhsFlow = rhs?.let { flowElement(it, frame, rhsState) } ?: Flow(rhsState)
        val normal = rhsFlow.normal
        val definition = definitionsByAssignment[assignment]
        val assigned = if (normal != null && definition != null) {
            reachedDefinitions.add(definition.id)
            normal.write(symbol, definition)
        } else {
            null
        }
        return Flow(
            assigned,
            rhsFlow.breaks,
            rhsFlow.continues,
            rhsFlow.returns
        )
    }

    private fun flowGroupedAssignment(grouped: CrystalGroupedExpression, frame: Frame, incoming: State): Flow {
        val symbol = groupedSymbols[grouped] ?: return flowRegularElement(grouped, frame, incoming)
        val expressions = grouped.expressionList
        val rhs = expressions.getOrNull(1) ?: return flowRegularElement(grouped, frame, incoming)
        if (grouped.node.findChildByType(CrystalTypes.ASSIGN) == null) read(symbol, incoming, frame)
        val rhsFlow = flowElement(rhs, frame, incoming)
        val definition = definitionsByGrouped[grouped]
        val normal = rhsFlow.normal
        val assigned = if (normal != null && definition != null) {
            reachedDefinitions.add(definition.id)
            normal.write(symbol, definition)
        } else {
            null
        }
        return Flow(assigned, rhsFlow.breaks, rhsFlow.continues, rhsFlow.returns)
    }

    /**
     * Destructuring assignments (`x, y = [1, 2]`) evaluate every right-hand
     * value first and then write each local target in order — mirroring
     * [flowAssignmentCore] with one definition per target. Only the target
     * identifiers collected by [multiAssignTargetIdentifiers] participate;
     * indexed/member/macro targets keep flowing generically through the
     * values and receivers.
     */
    private fun flowMultiAssignment(multi: CrystalMultiAssignment, frame: Frame, incoming: State): Flow {
        val heredocBindings = heredocBodyBindings(multi.expressionList, multi.heredocBodies)
        heredocBindings.forEach { (header, body) -> activeHeredocBodies[header] = body }
        try {
            return flowMultiAssignmentWithPostfix(multi, frame, incoming)
        } finally {
            heredocBindings.forEach { (header) -> activeHeredocBodies.remove(header) }
        }
    }

    private fun flowMultiAssignmentWithPostfix(
        multi: CrystalMultiAssignment,
        frame: Frame,
        incoming: State,
    ): Flow {
        val postfix = multi.postfixModifier
        if (postfix == null) return flowMultiAssignmentPlain(multi, frame, incoming)
        if (postfix.node.findChildByType(CrystalTypes.RESCUE) != null) {
            val body = flowMultiAssignmentPlain(multi, frame, incoming)
            if (multi.node.findChildByType(CrystalTypes.ASSIGN) != null &&
                multi.expressionList.none(::mayRaise)
            ) return body
            return mergeFlows(
                listOf(
                    body,
                    flowElement(
                        postfix.conditionElement(),
                        frame,
                        exceptionalEntry(multi.expressionList + listOfNotNull(multi.heredocBodies), incoming),
                    ),
                )
            )
        }
        val conditionFlow = flowElement(postfix.conditionElement(), frame, incoming)
        val base = conditionFlow.normal ?: return conditionFlow
        val assignmentFlow = flowMultiAssignmentPlain(multi, frame, base)
        val resultNormal = State.merge(listOfNotNull(base, assignmentFlow.normal))
        return Flow(
            resultNormal,
            conditionFlow.breaks + assignmentFlow.breaks,
            conditionFlow.continues + assignmentFlow.continues,
            conditionFlow.returns + assignmentFlow.returns
        )
    }

    private fun flowMultiAssignmentPlain(multi: CrystalMultiAssignment, frame: Frame, incoming: State): Flow {
        val valuesFlow = flowSequence(multi.expressionList, frame, incoming)
        var assigned = valuesFlow.normal
        for (target in multi.multiAssignTargetList) {
            val identifier = multiAssignTargetIdentifier(target) ?: continue
            val definition = definitionsByMultiTarget[identifier] ?: continue
            if (assigned != null) {
                reachedDefinitions.add(definition.id)
                assigned = assigned.write(definition.symbol, definition)
            }
        }
        return Flow(
            assigned,
            valuesFlow.breaks,
            valuesFlow.continues,
            valuesFlow.returns
        )
    }

    private fun flowIf(statement: CrystalIfStatement, frame: Frame, incoming: State): Flow {
        val condition = statement.condition?.let { flowElement(it, frame, incoming) } ?: Flow(incoming)
        val branchInput = condition.normal ?: return condition
        val branches = mutableListOf<Flow>()
        val guardAbrupt = mutableListOf(condition.copy(normal = null))
        branches.add(flowStatementList(statement.statementList, frame, branchInput))
        var remaining = branchInput
        for (elsif in statement.elsifClauseList) {
            val elsifCondition = flowElement(elsif.condition, frame, remaining)
            guardAbrupt.add(elsifCondition.copy(normal = null))
            val elsifInput = elsifCondition.normal ?: break
            branches.add(flowStatementList(elsif.statementList, frame, elsifInput))
            remaining = elsifInput
        }
        statement.elseClause?.statementList?.let {
            branches.add(flowStatementList(it, frame, remaining))
        } ?: branches.add(Flow(remaining))
        return mergeFlows(branches + guardAbrupt)
    }

    private fun flowUnless(statement: CrystalUnlessStatement, frame: Frame, incoming: State): Flow {
        val condition = statement.condition?.let { flowElement(it, frame, incoming) } ?: Flow(incoming)
        val branchInput = condition.normal ?: return condition
        val branches = mutableListOf(flowStatementList(statement.statementList, frame, branchInput))
        statement.elseClause?.statementList?.let {
            branches.add(flowStatementList(it, frame, branchInput))
        } ?: branches.add(Flow(branchInput))
        return mergeFlows(branches, condition)
    }

    private fun flowCase(statement: CrystalCaseStatement, frame: Frame, incoming: State): Flow {
        val subject = statement.assignment ?: statement.expression ?: statement.multiAssignment
        val subjectFlow = subject?.let { flowElement(it, frame, incoming) } ?: Flow(incoming)
        val branchInput = subjectFlow.normal ?: return subjectFlow
        val branches = mutableListOf<Flow>()
        val guardAbrupt = mutableListOf(subjectFlow.copy(normal = null))
        var remaining = branchInput
        for (clause in statement.whenClauseList) {
            val guards = flowCaseGuards(clause.expressionList, frame, remaining)
            guardAbrupt.add(guards.flow.copy(normal = null))
            guards.matches?.let { branches.add(flowStatementList(clause.statementList, frame, it)) }
            remaining = guards.fallthrough ?: break
        }
        for (clause in statement.inClauseList) {
            val guard = flowInClause(clause, frame, remaining)
            guardAbrupt.add(guard.copy(normal = null))
            val state = guard.normal ?: break
            branches.add(flowStatementList(clause.statementList, frame, state))
            remaining = state
        }
        statement.elseClause?.statementList?.let {
            branches.add(flowStatementList(it, frame, remaining))
        } ?: branches.add(Flow(remaining))
        return mergeFlows(branches + guardAbrupt)
    }

    private data class CaseGuards(
        val matches: State?,
        val fallthrough: State?,
        val flow: Flow
    )

    /**
     * `in` patterns are exhaustiveness positions, not value positions. A
     * top-level bare identifier binds nothing and reads nothing (the
     * compiler rejects bare, tuple, pin, and `_` patterns outright), so it
     * is skipped unvisited instead of marking an unrelated outer local as
     * read. Every other pattern element flows as an ordinary expression,
     * and the (grammar-only) guard condition flows as a read position so
     * guard-only reads are not lost.
     */
    private fun flowInClause(clause: CrystalInClause, frame: Frame, incoming: State): Flow {
        val patterns = clause.expressionList.children.filterNot(CrystalPsiUtils::isBareIdentifier)
        return flowSequence(patterns + listOfNotNull(clause.condition), frame, incoming)
    }

    private fun flowCaseGuards(elements: List<PsiElement>, frame: Frame, incoming: State): CaseGuards {
        var fallthrough: State? = incoming
        val matches = mutableListOf<State>()
        val abrupt = mutableListOf<Flow>()
        for (element in elements) {
            val state = fallthrough ?: break
            val guard = flowElement(element, frame, state)
            guard.normal?.let(matches::add)
            fallthrough = guard.normal
            abrupt.add(guard.copy(normal = null))
        }
        return CaseGuards(
            matches.takeIf { it.isNotEmpty() }?.let(State::merge),
            fallthrough,
            mergeFlows(abrupt)
        )
    }

    private fun flowSelect(statement: CrystalSelectStatement, frame: Frame, incoming: State): Flow {
        val branches = statement.selectWhenClauseList.map { clause ->
            val guard = flowElement(clause.statement, frame, incoming)
            guard.normal?.let { flowStatementList(clause.statementList, frame, it) } ?: guard
        }.toMutableList()
        statement.elseClause?.statementList?.let {
            branches.add(flowStatementList(it, frame, incoming))
        } ?: branches.add(Flow(incoming))
        return mergeFlows(branches)
    }

    private fun flowBegin(statement: CrystalBeginStatement, frame: Frame, incoming: State): Flow {
        return flowProtected(
            statement.statementList,
            statement.rescueClauseList,
            statement.elseClause,
            statement.ensureClause,
            frame,
            incoming
        )
    }

    private fun flowProtected(
        bodyElement: CrystalStatementList?,
        rescueClauses: List<CrystalRescueClause>,
        elseClause: CrystalElseClause?,
        ensureClause: CrystalEnsureClause?,
        frame: Frame,
        incoming: State
    ): Flow {
        val body = flowStatementList(bodyElement, frame, incoming)
        val successfulBody = elseClause?.statementList?.let { elseBody ->
            body.normal?.let {
                mergeFlows(listOf(flowStatementList(elseBody, frame, it)), body.copy(normal = null))
            } ?: body
        } ?: body

        val protectedFlows = mutableListOf(successfulBody)
        if (rescueClauses.isNotEmpty() && bodyElement?.let(::mayRaise) == true) {
            val rescueInput = exceptionalEntry(bodyElement, incoming)
            rescueClauses.mapTo(protectedFlows) {
                flowStatementList(it.statementList, frames[it] ?: frame, rescueInput)
            }
        }
        val protected = mergeFlows(protectedFlows)
        return ensureClause?.statementList?.let { applyEnsure(protected, it, frame) } ?: protected
    }

    private fun exceptionalEntry(body: PsiElement?, incoming: State): State {
        return exceptionalEntry(listOfNotNull(body), incoming)
    }

    private fun exceptionalEntry(bodyElements: Collection<PsiElement>, incoming: State): State {
        if (bodyElements.isEmpty()) return incoming
        val reaching = incoming.reaching.mapValuesTo(mutableMapOf()) { it.value.toMutableSet() }
        val failurePoints = bodyElements.flatMap(::potentialFailurePoints)
        val bodyDefinitions = definitions.asSequence()
            .filter { definition ->
                definition.id in reachedDefinitions &&
                    bodyElements.any { PsiTreeUtil.isAncestor(it, definition.identifier, false) }
            }
            .groupBy { it.symbol.id }

        for ((symbolId, symbolDefinitions) in bodyDefinitions) {
            val ordered = symbolDefinitions.sortedBy(::definitionCompletionOffset)
            val candidates = linkedSetOf<Int>()
            for (failure in failurePoints) {
                val completed = ordered.filter { definition ->
                    val completion = definitionCompletionOffset(definition)
                    completion < failure.textRange.endOffset ||
                        completion == failure.textRange.endOffset &&
                        PsiTreeUtil.isAncestor(failure, definition.identifier, false)
                }
                val unconditional = completed.lastOrNull { conditionalContainers(it, bodyElements).isEmpty() }
                val baseOffset = unconditional?.let(::definitionCompletionOffset) ?: Int.MIN_VALUE
                val conditional = completed.filter {
                    definitionCompletionOffset(it) > baseOffset &&
                        conditionalContainers(it, bodyElements).isNotEmpty()
                }
                val dominating = conditional.lastOrNull { definition ->
                    conditionalContainers(definition, bodyElements).all {
                        PsiTreeUtil.isAncestor(it, failure, false)
                    }
                }
                if (dominating != null) {
                    candidates.add(dominating.id)
                } else {
                    if (unconditional != null) {
                        candidates.add(unconditional.id)
                    } else {
                        candidates.addAll(incoming.definitions(ordered.first().symbol))
                    }
                    candidates.addAll(conditional.map { it.id })
                }
            }
            if (candidates.isEmpty()) reaching.remove(symbolId) else reaching[symbolId] = candidates
        }
        return State(reaching.mapValues { it.value.toSet() })
    }

    private fun definitionCompletionOffset(definition: Definition): Int {
        var current = definition.identifier.parent
        while (current != null) {
            if (current is CrystalAssignment && definitionsByAssignment[current]?.id == definition.id) {
                return current.textRange.endOffset
            }
            if (current is CrystalGroupedExpression && definitionsByGrouped[current]?.id == definition.id) {
                return current.textRange.endOffset
            }
            if (current is CrystalMultiAssignment && definitionsByMultiTarget[definition.identifier]?.id == definition.id) {
                return current.textRange.endOffset
            }
            current = current.parent
        }
        return definition.identifier.textRange.endOffset
    }

    private fun conditionalContainers(
        definition: Definition,
        bodyElements: Collection<PsiElement>,
    ): List<PsiElement> {
        val containers = mutableListOf<PsiElement>()
        var current = definition.identifier.parent
        while (current != null && bodyElements.none { it === current }) {
            if (current is CrystalStatementList) {
                val conditionalOwner = generateSequence(current.parent) { it.parent }
                    .takeWhile { candidate -> bodyElements.none { it === candidate } }
                    .any { candidate ->
                        candidate.node.elementType in setOf(
                            CrystalTypes.BLOCK,
                            CrystalTypes.CASE_STATEMENT,
                            CrystalTypes.FOR_STATEMENT,
                            CrystalTypes.IF_STATEMENT,
                            CrystalTypes.SELECT_STATEMENT,
                            CrystalTypes.UNLESS_STATEMENT,
                            CrystalTypes.UNTIL_STATEMENT,
                            CrystalTypes.WHILE_STATEMENT,
                        )
                    }
                if (conditionalOwner) containers.add(current)
            }
            if (current is CrystalAssignment && current.postfixModifier != null) containers.add(current)
            if (current is CrystalMultiAssignment && current.postfixModifier != null) containers.add(current)
            current = current.parent
        }
        return containers
    }

    private fun potentialFailurePoints(element: PsiElement): List<PsiElement> {
        activeHeredocBodies[element]?.let { return potentialFailurePoints(it) }
        if (element is CrystalAssignment) {
            val points = (element.assignment ?: element.nestedIndexedAssignment ?: element.expression)
                ?.let(::potentialFailurePoints).orEmpty().toMutableList()
            if (element.node.findChildByType(CrystalTypes.ASSIGN) == null) points.add(element)
            return points
        }
        if (element is CrystalGroupedExpression && definitionsByGrouped.containsKey(element)) {
            return element.expressionList.getOrNull(1)?.let(::potentialFailurePoints).orEmpty()
        }
        val points = element.node.getChildren(null).flatMap { potentialFailurePoints(it.psi) }.toMutableList()
        if (isPotentiallyRaisingOperation(element)) points.add(element)
        return points
    }

    private fun mayRaise(element: PsiElement): Boolean {
        activeHeredocBodies[element]?.let { return mayRaise(it) }
        if (element.node.elementType in setOf(
                CrystalTypes.INTEGER_LITERAL,
                CrystalTypes.FLOAT_LITERAL,
                CrystalTypes.CHAR_LITERAL,
                CrystalTypes.SYMBOL_LITERAL,
                CrystalTypes.TRUE,
                CrystalTypes.FALSE,
                CrystalTypes.NIL,
            )) return false
        if (element is CrystalStringExpression && element.expressionList.isEmpty()) return false
        if (element is CrystalSymbolStringExpression && element.expressionList.isEmpty()) return false
        if (element is CrystalOperatorSymbol) return false
        if (element is CrystalHeredocLiteral && element.expressionList.isEmpty()) return false
        if (element.node.elementType == CrystalTypes.HEREDOC_START && element.text.startsWith("<<-")) {
            return heredocBodyForHeader(element)?.let(::mayRaise) ?: true
        }
        if (element is CrystalGroupedExpression && definitionsByGrouped[element] == null) {
            return element.expressionList.any(::mayRaise)
        }
        val children = element.node.getChildren(null)
        if (children.isEmpty()) return false
        return isPotentiallyRaisingOperation(element) ||
            children.any { mayRaise(it.psi) }
    }

    private fun isPotentiallyRaisingOperation(element: PsiElement): Boolean {
        if (element is CrystalVariableReference) {
            val name = element.node.findChildByType(CrystalTypes.IDENTIFIER)?.text ?: return true
            val frame = generateSequence(element as PsiElement) { it.parent }
                .mapNotNull { frames[it] }
                .firstOrNull()
            return frame?.lookup(name, element.textOffset) == null
        }
        if (element is CrystalMethodCallExpression || element is CrystalBareMethodCallExpression ||
            element is CrystalDotCallAccess || element is CrystalIndexedAssignment ||
            element is CrystalNestedIndexedAssignment
        ) return true
        return element.node.getChildren(null).any {
            CrystalTokenTypes.OPERATORS.contains(it.elementType) &&
                it.elementType !in setOf(
                    CrystalTypes.ASSIGN,
                    CrystalTypes.AND_AND,
                    CrystalTypes.OR_OR,
                    CrystalTypes.QUESTION,
                    CrystalTypes.COLON,
                    CrystalTypes.DOT,
                    CrystalTypes.DOUBLE_COLON,
                    CrystalTypes.ARROW,
                    CrystalTypes.DOUBLE_ARROW,
                )
        }
    }

    private fun heredocBodyForHeader(header: PsiElement): CrystalHeredocLiteral? {
        var owner = header.parent
        while (owner != null) {
            val bodies = owner.children.filterIsInstance<CrystalHeredocBodies>().firstOrNull()
            if (bodies != null) {
                val headers = mutableListOf<PsiElement>()
                fun collect(node: com.intellij.lang.ASTNode) {
                    if (node.elementType == CrystalTypes.HEREDOC_BODIES) return
                    if (node.elementType == CrystalTypes.HEREDOC_START && node.text.startsWith("<<-")) {
                        headers.add(node.psi)
                        return
                    }
                    node.getChildren(null).forEach(::collect)
                }
                collect(owner.node)
                val index = headers.indexOf(header)
                return bodies.heredocLiteralList.getOrNull(index)
            }
            owner = owner.parent
        }
        return null
    }

    private fun applyEnsure(protected: Flow, body: CrystalStatementList, frame: Frame): Flow {
        var normal: State? = null
        val breaks = mutableListOf<State>()
        val continues = mutableListOf<State>()
        val returns = mutableListOf<State>()

        fun apply(state: State, continuation: MutableList<State>?) {
            val ensured = flowStatementList(body, frame, state)
            if (continuation == null) {
                normal = ensured.normal?.let { State.merge(listOfNotNull(normal, it)) } ?: normal
            } else {
                ensured.normal?.let(continuation::add)
            }
            breaks.addAll(ensured.breaks)
            continues.addAll(ensured.continues)
            returns.addAll(ensured.returns)
        }

        protected.normal?.let { apply(it, null) }
        protected.breaks.forEach { apply(it, breaks) }
        protected.continues.forEach { apply(it, continues) }
        protected.returns.forEach { apply(it, returns) }
        return Flow(normal, breaks, continues, returns)
    }

    private fun flowLoop(
        condition: PsiElement?,
        body: CrystalStatementList?,
        frame: Frame,
        incoming: State
    ): Flow {
        var entry = incoming
        var latest = Flow(incoming)
        val limit = definitions.size + 2
        repeat(limit) {
            val conditionFlow = condition?.let { flowElement(it, frame, entry) } ?: Flow(entry)
            val bodyFlow = conditionFlow.normal?.let { flowStatementList(body, frame, it) } ?: conditionFlow
            val nextEntry = State.merge(listOf(incoming) + listOfNotNull(bodyFlow.normal) + bodyFlow.continues)
            latest = mergeFlows(listOf(Flow(conditionFlow.normal), Flow(null, breaks = bodyFlow.breaks,
                returns = bodyFlow.returns)), conditionFlow.copy(normal = null))
            if (nextEntry == entry) return Flow(
                State.merge(listOfNotNull(conditionFlow.normal, incoming) + bodyFlow.breaks),
                returns = conditionFlow.returns + bodyFlow.returns
            )
            entry = nextEntry
        }
        return latest
    }

    private fun flowFor(statement: CrystalForStatement, frame: Frame, incoming: State): Flow {
        val iterable = statement.expression?.let { flowElement(it, frame, incoming) } ?: Flow(incoming)
        val iterableState = iterable.normal ?: return iterable
        val symbol = forSymbols[statement] ?: return flowLoop(null, statement.statementList, frame, iterableState)
        val definition = definitionsByFor[statement] ?: return flowLoop(null, statement.statementList, frame, iterableState)
        var entry = iterableState
        var bodyFlow = Flow(iterableState)
        val limit = definitions.size + 2
        repeat(limit) {
            reachedDefinitions.add(definition.id)
            val iteration = entry.write(symbol, definition)
            bodyFlow = flowStatementList(statement.statementList, frame, iteration)
            val nextEntry = State.merge(listOf(iterableState) + listOfNotNull(bodyFlow.normal) + bodyFlow.continues)
            if (nextEntry == entry) {
                return Flow(
                    State.merge(listOf(iterableState) + listOfNotNull(bodyFlow.normal) + bodyFlow.breaks),
                    returns = iterable.returns + bodyFlow.returns
                )
            }
            entry = nextEntry
        }
        return Flow(entry, returns = iterable.returns + bodyFlow.returns)
    }

    private fun flowBlock(block: CrystalBlock, incoming: State): Flow {
        val blockFrame = frames[block] ?: return Flow(incoming)
        var entry = incoming
        var bodyFlow = Flow(incoming)
        val limit = definitions.size + 2
        repeat(limit) {
            bodyFlow = flowProtected(
                block.statementList,
                block.rescueClauseList,
                block.elseClause,
                block.ensureClause,
                blockFrame,
                entry
            )
            val repeated = State.merge(listOf(incoming) + listOfNotNull(bodyFlow.normal) +
                bodyFlow.continues + bodyFlow.breaks)
            if (repeated == entry) {
                val locals = blockFrame.symbols.values.mapTo(mutableSetOf()) { it.id }
                return Flow(
                    repeated.without(locals),
                    returns = bodyFlow.returns
                )
            }
            entry = repeated
        }
        return Flow(entry, returns = bodyFlow.returns)
    }

    private fun flowAbrupt(
        statement: CrystalAbruptStatement,
        postfix: CrystalPostfixModifier?,
        frame: Frame,
        incoming: State,
        kind: AbruptKind
    ): Flow {
        val bindings = statement.heredocBodyBindings()
        bindings.forEach { (header, body) -> activeHeredocBodies[header] = body }
        return try {
            flowAbruptValues(statement.valueElements(), postfix, frame, incoming, kind)
        } finally {
            bindings.forEach { (header) -> activeHeredocBodies.remove(header) }
        }
    }

    private fun flowAbruptValues(
        values: List<PsiElement>,
        postfix: CrystalPostfixModifier?,
        frame: Frame,
        incoming: State,
        kind: AbruptKind,
    ): Flow {
        if (postfix?.node?.findChildByType(CrystalTypes.RESCUE) != null) {
            val value = flowSequence(values, frame, incoming)
            val rescue = flowElement(postfix.conditionElement(), frame, exceptionalEntry(values, incoming))
            val abruptStates = listOfNotNull(value.normal, rescue.normal)
            return Flow(
                normal = null,
                breaks = value.breaks + rescue.breaks +
                    if (kind == AbruptKind.BREAK) abruptStates else emptyList(),
                continues = value.continues + rescue.continues +
                    if (kind == AbruptKind.NEXT) abruptStates else emptyList(),
                returns = value.returns + rescue.returns +
                    if (kind == AbruptKind.RETURN) abruptStates else emptyList(),
            )
        }
        val condition = postfix?.let { flowElement(it.conditionElement(), frame, incoming) }
        val base = if (condition == null) incoming else condition.normal ?: return condition
        val value = flowSequence(values, frame, base)
        val abruptStates = listOfNotNull(value.normal)
        return Flow(
            normal = if (postfix == null) null else base,
            breaks = condition?.breaks.orEmpty() + value.breaks +
                if (kind == AbruptKind.BREAK) abruptStates else emptyList(),
            continues = condition?.continues.orEmpty() + value.continues +
                if (kind == AbruptKind.NEXT) abruptStates else emptyList(),
            returns = condition?.returns.orEmpty() + value.returns +
                if (kind == AbruptKind.RETURN) abruptStates else emptyList()
        )
    }

    private enum class AbruptKind { RETURN, BREAK, NEXT }

    private fun flowStatementList(list: CrystalStatementList?, frame: Frame, incoming: State): Flow =
        list?.let { flowChildren(it, frame, incoming) } ?: Flow(incoming)

    private fun flowSequence(elements: List<PsiElement>, frame: Frame, incoming: State): Flow {
        var flow = Flow(incoming)
        for (element in elements) {
            val state = flow.normal ?: break
            flow = mergeFlows(listOf(flowElement(element, frame, state)), flow.copy(normal = null))
        }
        return flow
    }

    private fun mergeFlows(flows: List<Flow>, prior: Flow? = null): Flow {
        val all = if (prior == null) flows else flows + prior.copy(normal = null)
        return Flow(
            all.mapNotNull { it.normal }.takeIf { it.isNotEmpty() }?.let(State::merge),
            all.flatMap { it.breaks },
            all.flatMap { it.continues },
            all.flatMap { it.returns }
        )
    }

    private fun read(symbol: Symbol, state: State, frame: Frame) {
        usedDefinitions.addAll(state.definitions(symbol))
        if (symbol.frame !== frame) escapedReads.add(symbol.id to frame.owner.textRange.endOffset)
    }

    private fun markVisibleDefinitionsUsed(state: State) {
        state.reaching.values.forEach(usedDefinitions::addAll)
    }

    private fun isVisibleMacroCall(call: PsiElement): Boolean {
        val name = call.node.findChildByType(CrystalTypes.IDENTIFIER)?.text ?: return false
        return visibleMacroCalls.getOrPut(name) {
            val macros = CrystalIndexService.findMacros(name, call.project, GlobalSearchScope.allScope(call.project))
            if (macros.isEmpty()) return@getOrPut false
            val sources = CrystalRequireGraphService.getInstance(call.project).effectiveSources(call)
            macros.any { it.containingFile == call.containingFile || sources.contains(it) }
        }
    }

    private fun localAssignmentIdentifier(assignment: CrystalAssignment): PsiElement? {
        if (assignment.instanceVarAccess != null || assignment.classVarAccess != null) return null
        val identifier = (assignment as? PsiNameIdentifierOwner)?.nameIdentifier
            ?: assignment.node.findChildByType(CrystalTypes.IDENTIFIER)?.psi
        // Macro fresh variables (`%var{key.id} = nil` in {% begin %} bodies)
        // are macro-internal bindings materialized at expansion time; their
        // name never becomes an ordinary symbol, so the unused-variable flow
        // keeps neither bindings nor reads for them (crystal itself emits no
        // warning for MacroVar; flagging it reported `…fresh var 'value' is
        // never used` noise on every generated binding).
        if (identifier?.node?.elementType == CrystalTypes.MACRO_FRESH_VAR) return null
        return identifier
    }

    private fun localReferenceName(reference: CrystalVariableReference): String? =
        (reference as? PsiNameIdentifierOwner)?.name

    private fun forIdentifier(statement: CrystalForStatement): PsiElement? =
        statement.node.findChildByType(CrystalTypes.IDENTIFIER)?.psi

    private fun groupedAssignmentIdentifier(grouped: CrystalGroupedExpression): PsiElement? {
        if (grouped.expressionList.size < 2) return null
        val reference = grouped.expressionList.first().children.singleOrNull() as? CrystalVariableReference
            ?: return null
        return reference.node.findChildByType(CrystalTypes.IDENTIFIER)?.psi
    }

    private fun isLocalReadIdentifier(identifier: PsiElement): Boolean {
        val parent = identifier.parent
        if ((parent as? PsiNameIdentifierOwner)?.nameIdentifier === identifier) return false
        if (parameterSymbols.containsKey(identifier)) return false

        val previous = generateSequence(identifier.prevSibling) { it.prevSibling }
            .firstOrNull { it.textLength > 0 && !it.text.isBlank() }
        if (previous?.node?.elementType == CrystalTypes.DOT ||
            previous?.node?.elementType == CrystalTypes.DOUBLE_COLON) return false

        val next = generateSequence(identifier.nextSibling) { it.nextSibling }
            .firstOrNull { it.textLength > 0 && !it.text.isBlank() }
        if (next?.node?.elementType == CrystalTypes.COLON) return false

        if (parent is CrystalMethodCallExpression || parent is CrystalBareMethodCallExpression) {
            val callee = parent.node.findChildByType(CrystalTypes.IDENTIFIER)?.psi
            if (callee === identifier) {
                val local = (parent.reference as? CrystalReference)?.resolveLocalDeclaration()
                return local != null
            }
        }
        return true
    }

    private fun isHardBoundary(element: PsiElement): Boolean =
        element is CrystalMethodDefinition || element is CrystalMacroDefinition ||
            CrystalPsiUtils.isTypeDefinition(element) || element is CrystalFile
}
