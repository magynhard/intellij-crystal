package de.magynhard.crystal.inspections

import com.intellij.codeInspection.*
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiElementVisitor
import com.intellij.psi.PsiWhiteSpace
import com.intellij.psi.search.GlobalSearchScope
import com.intellij.psi.util.PsiTreeUtil
import de.magynhard.crystal.analysis.CrystalConstructorResolution
import de.magynhard.crystal.analysis.CrystalRequireVisibility
import de.magynhard.crystal.analysis.CrystalTypeIdentity
import de.magynhard.crystal.analysis.CrystalTypeSetResolver
import de.magynhard.crystal.analysis.CrystalTypeText
import de.magynhard.crystal.completion.CrystalCompletionHelper
import de.magynhard.crystal.psi.*
import de.magynhard.crystal.stubs.CrystalIndexService

/**
 * Inspection that validates argument types against parameter type annotations
 * in Crystal method calls. Reports type mismatches as errors.
 *
 * Handles:
 * - Parenthesized calls: foo(arg1, arg2)
 * - Bare calls: foo arg1, arg2
 * - Named arguments: foo(name: value)
 * - Multiple overloads (only reports error if ALL overloads are incompatible)
 * - Numeric autocasting (Crystal's lossless widening rules)
 * - Union types and nilable types
 * - Splat parameters (skipped)
 * - Default parameter values (no error for missing args)
 */
class CrystalTypeCheckInspection : LocalInspectionTool() {

    // The plugin.xml registration, audit profiles, and user suppressions all
    // use "CrystalTypeMismatch"; without this override the effective short
    // name would fall back to the class-name default ("CrystalTypeCheck"),
    // silently detaching the tool from its description, profile entries, and
    // suppressions.
    override fun getShortName(): String = "CrystalTypeMismatch"

    // Wires the inspectionDescriptions/<shortName>.html resource into the
    // platform's description loading; without it the Inspect Code results
    // view crashes when a result node is selected.
    override fun getDescriptionFileName(): String = "$shortName.html"

    override fun buildVisitor(holder: ProblemsHolder, isOnTheFly: Boolean): PsiElementVisitor {
        if (!CrystalInspectionScope.isProjectSource(holder.file)) return PsiElementVisitor.EMPTY_VISITOR
        return object : PsiElementVisitor() {
            override fun visitElement(element: PsiElement) {
                // Macro context: {{ … }} interpolations, macro bodies, and
                // macro-invocation block bodies hold AST arguments consumed by
                // macros as data — ordinary argument diagnostics do not apply
                // (v13).
                if (CrystalMacroContext.isInMacroContext(element) ||
                    CrystalMacroContext.isInsideMacroCallBlock(element)) {
                    return
                }
                when (element) {
                    is CrystalMethodCallExpression -> {
                        checkMethodCall(element, holder)
                    }
                    is CrystalBareMethodCallExpression -> {
                        checkMethodCall(element, holder)
                    }
                    is CrystalBracketCallAccess -> {
                        checkBracketCall(element, holder)
                    }
                    is CrystalCallArgs, is CrystalBareArgumentList -> {
                        findOwningDotCall(element)?.let { checkDotCall(it, holder) }
                    }
                }
            }
        }
    }

    private fun checkMethodCall(callExpr: PsiElement, holder: ProblemsHolder) {
        val methodName = CrystalCallExtractor.extractMethodName(callExpr)
        if (methodName == null) {
            return
        }

        // Skip if method name is actually a local variable/parameter (binary operator ambiguity)
        // e.g. "text * times" parsed as bare call "text(*times)" but actually is binary "text * times"
        if (isLocalVariableOrParameter(callExpr, methodName)) {
            return
        }

        val arguments = extractArguments(callExpr)
        if (arguments.isEmpty()) {
            return
        }

        // Find all overloads of this method
        val project = callExpr.project
        // Include synthetic-library candidates before applying require visibility.
        val scope = GlobalSearchScope.allScope(project)
        // Require-graph visibility: methods from files this call cannot see must
        // not participate in the overload set.
        var methods = CrystalRequireVisibility.callableUnqualified(
            CrystalRequireVisibility.visibleMethods(
                CrystalIndexService.findMethods(methodName, project, scope).toList(), callExpr
            ),
            callExpr,
        )

        // Check record definition first — if `record Config, ...` exists in the
        // current file, its parameters take priority over any `class Config`
        // defined elsewhere (which might have a different `initialize`).
        if (methods.isEmpty() && methodName == "new") {
            val className = CrystalCallExtractor.findClassNameBeforeNew(callExpr)
            if (className != null) {
                val recordParams = extractRecordParamInfo(className, callExpr)
                if (recordParams != null) {
                    checkRecordTypeArgs(recordParams, arguments, holder)
                    return
                }
            }
        }

        // No record found — try regular class initialize
        if (methods.isEmpty() && methodName == "new") {
            val className = CrystalCallExtractor.findClassNameBeforeNew(callExpr)
            if (className != null) {
                val initMethod = CrystalCompletionHelper.getInitializeMethod(className, project, callExpr.containingFile)
                if (initMethod != null) {
                    methods = listOf(initMethod)
                }
            }
        }

        // A receiver-less `new` inside a type's class context resolves through
        // the shared exact constructor pool — explicit `def self.new` overloads
        // plus implicit initializer forwarders — exactly like the DOT-call path
        // and the argument-count inspection. The plain method index only
        // contains written `new` definitions, so `new [name], global` (ast.cr)
        // was measured against `(name : String, ...)` alone and falsely
        // reported `Array(String)` vs `String`. When the pool is not
        // authoritative (incomplete hierarchy, unresolvable superclass,
        // abstract or non-instantiable type), the inspection stays silent
        // instead of guessing from project-wide name matches: argument
        // diagnostics require exact resolution.
        if (methodName == "new" && isBareNewInSelfContext(callExpr)) {
            val qualifiedName = CrystalPsiUtils.callSiteOwnerQualifiedName(callExpr)
            if (qualifiedName != null) {
                // Polymorphic bare `new` inside `def Object.*` dispatches to the concrete
                // subclass at runtime (`Int32.new`, `Array.new`, ...), never `Object.new`.
                if (qualifiedName == "Object") return
                val identity = CrystalTypeIdentity(
                    qualifiedName.substringAfterLast("::"),
                    qualifiedName,
                )
                when (val resolution = CrystalTypeSetResolver.session(callExpr).resolveConstructor(identity)) {
                    is CrystalConstructorResolution.Methods -> {
                        checkOverloadTypes(resolution.methods, arguments, holder, callExpr)
                        return
                    }
                    is CrystalConstructorResolution.Record -> {
                        val fieldArguments = CrystalPsiUtils.recordFieldArguments(resolution.recordDefinition)
                        if (fieldArguments.isNotEmpty()) {
                            checkRecordTypeArgs(recordParamsFrom(fieldArguments), arguments, holder)
                        }
                        return
                    }
                    else -> return
                }
            }
        }

        if (methods.isEmpty()) {
            return
        }

        if (sameTypePoolRejectsArity(callExpr, methods)) return

        // Evaluate overloads as complete calls (with splat expansion) so one
        // overload must accept arity, names, and every resolved argument type.
        checkExpandedOverloadTypes(methods, arguments, holder, callExpr)
    }

    /**
     * Whether [callExpr] is a receiver-less `new` in class context (`def self.*`
     * or class body): the shape whose target is the enclosing type's implicit
     * constructor. Calls with an explicit receiver (`X.new`, `foo.new`) keep
     * their established paths; instance-method bodies reject bare `new` in the
     * compiler, so their diagnostics stay untouched.
     */
    private fun isBareNewInSelfContext(callExpr: PsiElement): Boolean {
        var child = callExpr.firstChild
        while (child != null) {
            val type = child.node?.elementType
            if (type == CrystalTypes.DOT) return false
            if ((type == CrystalTypes.IDENTIFIER || type == CrystalTypes.CONSTANT) && child.text == "new") break
            child = child.nextSibling
        }
        val enclosingMethod = PsiTreeUtil.getParentOfType(
            callExpr,
            CrystalMethodDefinition::class.java,
            true,
            CrystalClassDefinition::class.java,
            CrystalStructDefinition::class.java,
            CrystalModuleDefinition::class.java,
            CrystalEnumDefinition::class.java,
        )
        if (enclosingMethod != null && !CrystalPsiUtils.isSelfMethod(enclosingMethod)) return false
        return CrystalPsiUtils.callSiteOwnerQualifiedName(callExpr) != null
    }

    /**
     * Type-checks a DOT-call (e.g. Apfel.kurz "lol") by extracting args from the args element.
     */
    private fun findOwningDotCall(argumentHolder: PsiElement): CrystalDotCallAccess? {
        return generateSequence(argumentHolder.parent) { it.parent }
            .filterIsInstance<CrystalDotCallAccess>()
            .firstOrNull {
                it.callArgs === argumentHolder || it.bareArgumentList === argumentHolder
            }
    }

    /**
     * True when no visible overload accepts the call by arity while same-type
     * overloads may hide outside the effective sources (file opened in
     * isolation, lazily grown requirer union): per-slot type verdicts would
     * blame a partial pool, so the whole call stays silent. Arity-accepting
     * pools keep their slot diagnostics; splats make the shape unknowable
     * and skip the gate. Mirrors the argument-count gate.
     */
    private fun sameTypePoolRejectsArity(
        callExpr: PsiElement,
        methods: List<CrystalMethodDefinition>
    ): Boolean {
        val holder: PsiElement? = when (callExpr) {
            is CrystalMethodCallExpression -> callExpr.callArgs ?: callExpr.bareArgumentList
            is CrystalBareMethodCallExpression -> callExpr.callArgs ?: callExpr.bareArgumentList
            else -> null
        } ?: return false
        val counts = countCallArguments(holder) ?: return false
        return rejectsAll(methods.map { methodAritySignature(it.parameterList) }, counts) &&
            sameTypePoolMayBePartial(callExpr)
    }

    /**
     * Type-checks a DOT-call against the shared authoritative resolver.
     * Only exact receiver resolutions are checked — unknown, suppressed, and
     * ambiguous receivers stay silent (no name-only fallback), so stdlib methods
     * sharing the callee name can never leak into the overload set
     * (e.g. handler.call(*args) no longer collides with HTTP handler #call).
     */
    private fun checkDotCall(access: CrystalDotCallAccess, holder: ProblemsHolder) {
        val resolution = CrystalDotCallTargetResolver.resolve(access)
        when (resolution) {
            is DotCallResolution.Methods -> {
                val arguments = extractDotCallArguments(resolution.call.argumentHolder)
                if (arguments.isEmpty()) return
                checkOverloadTypes(resolution.methods, arguments, holder, access)
            }
            // Accessor methods have no call-shape beyond their
            // macro-generated reader/setter shape — no type diagnostics.
            is DotCallResolution.Accessor -> return
            is DotCallResolution.RecordFallback -> {
                val arguments = extractDotCallArguments(resolution.call.argumentHolder)
                if (arguments.isEmpty()) return
                val fieldArguments = CrystalPsiUtils.recordFieldArguments(resolution.recordDefinition)
                if (fieldArguments.isEmpty()) return
                checkRecordTypeArgs(recordParamsFrom(fieldArguments), arguments, holder)
            }
            is DotCallResolution.LibFunctions -> {
                val arguments = extractDotCallArguments(resolution.call.argumentHolder)
                if (arguments.isEmpty()) return
                checkFunOverloadTypes(resolution, arguments, holder, access)
            }
            is DotCallResolution.ImplicitConstructor,
            DotCallResolution.Suppressed,
            DotCallResolution.Unresolved -> return
        }
    }

    /**
     * Type-checks a `[]` call with an exact static target (`Foo["a"]` against
     * `def self.[](x : Int)`). Only exact receiver resolutions are checked —
     * unknown, suppressed, macro-backed (`Int64[]`), and ambiguous receivers
     * stay silent, like DOT-calls.
     */
    private fun checkBracketCall(access: CrystalBracketCallAccess, holder: ProblemsHolder) {
        val methods = CrystalBracketCallResolver.resolveMethods(access)
        if (methods.isEmpty()) return
        val args = access.argumentList?.argumentList.orEmpty()
        val arguments = args.mapNotNull(::extractArgumentInfo)
        if (arguments.isEmpty()) return
        checkOverloadTypes(methods, arguments, holder, access)
    }

    /**
     * Type-checks a `lib fun` call against its resolved declaration. The
     * signature model carries named, unnamed, and variadic parameters;
     * untyped positions stay unchecked, and FFI-only implicit conversions
     * (`String` to C-char pointers, `nil` to any pointer) apply on top of the
     * shared compatibility rules.
     */
    private fun checkFunOverloadTypes(
        resolution: DotCallResolution.LibFunctions,
        arguments: List<ArgumentInfo>,
        holder: ProblemsHolder,
        context: PsiElement,
    ) {
        if (resolution.funs.size != 1) return
        val signature = signatureOf(resolution.funs.single()) ?: return
        val slots = materializeEffectiveSlots(arguments) ?: return
        for ((index, slot) in slots.withIndex()) {
            val verdict = evaluateFunExpandedSlot(signature, slots, index, context, resolution.funs)
            if (verdict.accepted) continue
            if (!verdict.compared || verdict.expectedType == null) continue
            holder.registerProblem(
                slot.highlight,
                "Type mismatch: expected '${verdict.expectedType}', got '${slot.typeName}'",
                ProblemHighlightType.GENERIC_ERROR
            )
        }
    }

    /**
     * Sequential parameter walker over one lib-fun signature. Mirrors
     * [evaluateExpandedSlot]: positional slots consume parameters in order
     * (named and unnamed alike), named slots match by name, and a trailing
     * `...` absorbs the rest unchecked. Unknown named keys and untyped
     * positions stay unchecked conservatively.
     */
    private fun evaluateFunExpandedSlot(
        signature: LibFunSignature,
        slots: List<EffectiveSlot>,
        targetIndex: Int,
        context: PsiElement,
        funs: List<CrystalFunDefinition>,
    ): ExpandedSlotVerdict {
        var paramIdx = 0
        val params = signature.parameters
        fun nextPositionalParam(): LibFunParameter? {
            while (paramIdx < params.size) {
                val param = params[paramIdx]
                paramIdx++
                return param
            }
            return null
        }

        for ((index, slot) in slots.withIndex()) {
            val isTarget = index == targetIndex
            when (slot) {
                is EffectiveSlot.Named -> {
                    val param = params.firstOrNull { it.name == slot.name }
                        ?: return if (isTarget) ExpandedSlotVerdict.SKIPPED else continue
                    if (!isTarget) continue
                    val typeText = param.typeText ?: return ExpandedSlotVerdict.SKIPPED
                    val argTypeName = slot.typeName ?: return ExpandedSlotVerdict.SKIPPED
                    return ExpandedSlotVerdict(
                        accepted = funSlotAccepted(
                            context,
                            argTypeName,
                            typeText,
                            funs,
                            isUnsuffixedNumericLiteral = false,
                        ),
                        compared = true,
                        expectedType = typeText,
                    )
                }
                is EffectiveSlot.Positional -> {
                    if (signature.isVariadic && paramIdx >= params.size) continue
                    val param = nextPositionalParam() ?: run {
                        // Arity overflow is the argument-count inspection's domain.
                        return if (isTarget) ExpandedSlotVerdict.SKIPPED else continue
                    }
                    if (!isTarget) continue
                    val typeText = param.typeText ?: return ExpandedSlotVerdict.SKIPPED
                    val argTypeName = slot.typeName ?: return ExpandedSlotVerdict.SKIPPED
                    return ExpandedSlotVerdict(
                        accepted = funSlotAccepted(
                            context,
                            argTypeName,
                            typeText,
                            funs,
                            slot.isUnsuffixedNumericLiteral,
                        ),
                        compared = true,
                        expectedType = typeText,
                    )
                }
            }
        }
        return ExpandedSlotVerdict.SKIPPED
    }

    /**
     * Acceptance for one `lib fun` slot. A `String` argument reaches a
     * pointer parameter only through the FFI conversion (`LibC.getenv("x")`
     * with `alias Char = UInt8`): the shared rules treat the `Char*`
     * spelling as an unknown type and would wave it through silently, which
     * would also mask a missing char alias. Every other shape keeps the
     * shared rules (plus the FFI conversions) unchanged.
     */
    private fun funSlotAccepted(
        context: PsiElement,
        argTypeName: String,
        typeText: String,
        funs: List<CrystalFunDefinition>,
        isUnsuffixedNumericLiteral: Boolean = false,
    ): Boolean {
        val resolvedTypeText = resolveLibFunParameterType(typeText, context, funs)
        if (argTypeName == "String" && pointerPointee(resolvedTypeText) != null) {
            return isLibFunImplicitConversion(argTypeName, resolvedTypeText, context, funs)
        }
        return argumentCompatible(context, argTypeName, resolvedTypeText, isUnsuffixedNumericLiteral) ||
            isLibFunImplicitConversion(argTypeName, resolvedTypeText, context, funs)
    }

    private fun extractDotCallArguments(argsElement: PsiElement?): List<ArgumentInfo> {
        if (argsElement == null) return emptyList()
        val result = mutableListOf<ArgumentInfo>()
        for (element in CrystalPsiCallArguments.argumentElements(argsElement)) {
            when (element) {
                is CrystalArgument -> extractArgumentInfo(element)?.let { result.add(it) }
                is CrystalBareArgument -> result.add(extractBareArgumentInfo(element))
                // The leading array literal of the array-comma bare shape
                // (`obj [a], b`): a positional argument.
                else -> result.add(ArgumentInfo(element))
            }
        }
        if (argsElement is CrystalCallArgs) {
            // The trailing bare tail of the `call_args COMMA
            // bare_argument_list` shape lives outside `call_args`.
            for (bare in CrystalPsiCallArguments.trailingBareArguments(argsElement)) {
                result.add(extractBareArgumentInfo(bare))
            }
        }
        return result
    }

    /**
     * Argument compatibility with the hierarchy-aware fallback: beyond the
     * string-level rules, a generic argument may reach the parameter's generic
     * base through transitive include edges (`Array(TestHeaderHandler)` is an
     * `Enumerable(HTTP::Handler)` because Array's include chain substitutes
     * the includer's type parameter). Union parameters are split and any
     * member may accept the argument.
     */
    private fun argumentCompatible(
        context: PsiElement,
        argType: String,
        paramType: String,
        isUnsuffixedNumericLiteral: Boolean = false,
    ): Boolean {
        val argMembers = CrystalTypeCompatibility.splitTopLevelUnion(argType)
        if (argMembers.size > 1) {
            return argMembers.all { argumentCompatible(context, it, paramType, isUnsuffixedNumericLiteral) }
        }
        if (CrystalTypeCompatibility.isCompatible(argType, paramType, isUnsuffixedNumericLiteral)) return true
        for (member in CrystalTypeCompatibility.splitTopLevelUnion(paramType)) {
            if (CrystalTypeCompatibility.isCompatible(argType, member, isUnsuffixedNumericLiteral)) continue
            if (de.magynhard.crystal.analysis.CrystalGenericIncludeCompat.includeEdgeCompatible(argType, member, context) == true) {
                return true
            }
        }
        return false
    }

    private fun checkOverloadTypes(
        methods: List<CrystalMethodDefinition>,
        arguments: List<ArgumentInfo>,
        holder: ProblemsHolder,
        context: PsiElement,
    ) {
        checkExpandedOverloadTypes(methods, arguments, holder, context)
    }

    /**
     * Type-checks arguments against overloads as complete calls with full splat
     * expansion: one arity-applicable overload must accept every resolved
     * argument slot, preventing split-overload false negatives such as
     * `Deque(Int32).new([1], 2)`. Unresolvable splat expansions leave the whole
     * call unchecked.
     */
    private fun checkExpandedOverloadTypes(
        methods: List<CrystalMethodDefinition>,
        arguments: List<ArgumentInfo>,
        holder: ProblemsHolder,
        context: PsiElement,
    ) {
        val slots = materializeEffectiveSlots(arguments) ?: return
        if (slots.isEmpty()) return

        val positionalCount = slots.count { it is EffectiveSlot.Positional }
        val namedNames = slots.filterIsInstance<EffectiveSlot.Named>().map { it.name }.toSet()
        val arityApplicable = methods.filter { method ->
            evaluateOverload(
                methodAritySignature(method.parameterList),
                slots.size,
                positionalCount,
                namedNames,
            ).isValid
        }
        // When no overload is arity-applicable, fall back to evaluating all
        // candidates only if they have matching slots (preserves diagnostics on
        // partially written calls when arity inspection is disabled or bypassed).
        val candidates = if (arityApplicable.isNotEmpty()) arityApplicable else methods

        val evaluations = candidates.map { method ->
            slots.indices.map { index -> evaluateExpandedSlot(method, slots, index, context) }
        }

        // Complete-call acceptance: at least one candidate accepts every slot.
        if (evaluations.any { verdicts -> verdicts.all { it.accepted } }) return

        // Crystal multidispatch: a union argument (A | B) succeeds when every member
        // combination is accepted by at least one arity-applicable overload.
        if (unionOverloadsAcceptAllMembers(arityApplicable, slots, context)) return

        // Pick the closest candidate(s): fewest rejected slots, breaking ties by
        // the longest matching prefix (largest first failing index).
        val scored = evaluations.mapNotNull { verdicts ->
            val failingIndices = verdicts.indices.filter { !verdicts[it].accepted && verdicts[it].expectedType != null }
            if (failingIndices.isEmpty()) return@mapNotNull null
            Triple(verdicts, failingIndices.size, failingIndices.first())
        }
        if (scored.isEmpty()) return

        val minFailures = scored.minOf { it.second }
        val fewestFailureCandidates = scored.filter { it.second == minFailures }
        val bestFirstFailure = fewestFailureCandidates.maxOf { it.third }
        val bestCandidates = fewestFailureCandidates
            .filter { it.third == bestFirstFailure }
            .map { it.first }

        for ((index, slot) in slots.withIndex()) {
            if (bestCandidates.any { it[index].accepted }) continue
            val expectedTypes = bestCandidates.mapNotNull { it[index].expectedType }
            if (expectedTypes.isEmpty()) continue
            val expectedDesc = if (expectedTypes.size == 1) {
                "'${expectedTypes.first()}'"
            } else {
                expectedTypes.distinct().joinToString(" or ") { "'$it'" }
            }
            holder.registerProblem(
                slot.highlight,
                "Type mismatch: expected $expectedDesc, got '${slot.typeName}'",
                ProblemHighlightType.GENERIC_ERROR,
            )
        }
    }

    private fun unionOverloadsAcceptAllMembers(
        arityApplicable: List<CrystalMethodDefinition>,
        slots: List<EffectiveSlot>,
        context: PsiElement,
    ): Boolean {
        if (arityApplicable.isEmpty()) return false
        val slotMembers = slots.map { slot ->
            val members = slot.typeName?.let(CrystalTypeCompatibility::splitTopLevelUnion).orEmpty()
            if (members.size > 1) members else listOf(slot.typeName)
        }
        if (slotMembers.all { it.size <= 1 }) return false

        fun withMember(slot: EffectiveSlot, memberType: String?, preserveLiteral: Boolean): EffectiveSlot =
            when (slot) {
                is EffectiveSlot.Positional -> slot.copy(
                    typeName = memberType,
                    isUnsuffixedNumericLiteral = if (preserveLiteral) slot.isUnsuffixedNumericLiteral else false,
                )
                is EffectiveSlot.Named -> slot.copy(typeName = memberType)
            }

        val product = slotMembers.fold(1L) { acc, list -> (acc * list.size).coerceAtMost(65L) }
        if (product <= 64L) {
            val chosen = arrayOfNulls<String?>(slots.size)
            fun checkCombinations(slotIndex: Int): Boolean {
                if (slotIndex == slots.size) {
                    val comboSlots = slots.mapIndexed { idx, slot ->
                        withMember(slot, chosen[idx], slotMembers[idx].size <= 1)
                    }
                    return arityApplicable.any { method ->
                        comboSlots.indices.all { idx ->
                            evaluateExpandedSlot(method, comboSlots, idx, context).accepted
                        }
                    }
                }
                for (member in slotMembers[slotIndex]) {
                    chosen[slotIndex] = member
                    if (!checkCombinations(slotIndex + 1)) return false
                }
                return true
            }
            return checkCombinations(0)
        }

        // Large union cross-product fallback: every member of each union slot must
        // match at least one arity-applicable overload whose non-union slots also accept.
        return slotMembers.indices.all { unionIdx ->
            if (slotMembers[unionIdx].size <= 1) return@all true
            slotMembers[unionIdx].all { member ->
                val overriddenSlots = slots.mapIndexed { idx, slot ->
                    if (idx == unionIdx) withMember(slot, member, preserveLiteral = false) else slot
                }
                arityApplicable.any { method ->
                    overriddenSlots.indices.all { idx ->
                        if (idx == unionIdx || slotMembers[idx].size <= 1) {
                            evaluateExpandedSlot(method, overriddenSlots, idx, context).accepted
                        } else {
                            true
                        }
                    }
                }
            }
        }
    }

    private sealed interface EffectiveSlot {
        val highlight: PsiElement
        /** Null means the type could not be resolved — the slot consumes its position unchecked. */
        val typeName: String?

        data class Positional(
            override val typeName: String?,
            override val highlight: PsiElement,
            val isUnsuffixedNumericLiteral: Boolean = false,
        ) : EffectiveSlot

        data class Named(
            val name: String,
            override val typeName: String?,
            override val highlight: PsiElement,
        ) : EffectiveSlot
    }

    /**
     * Materializes argument infos into effective slots. Returns null when a splat
     * or double splat cannot be resolved to tuple elements / named-tuple entries —
     * in that case the call stays unchecked.
     */
    private fun materializeEffectiveSlots(arguments: List<ArgumentInfo>): List<EffectiveSlot>? {
        val slots = mutableListOf<EffectiveSlot>()
        for (argInfo in arguments) {
            when {
                argInfo.isDoubleSplat -> {
                    val typeName = CrystalExpressionTypeResolver.resolveType(argInfo.expression)?.typeName
                        ?: return null
                    val entries = CrystalTypeText.namedTupleEntries(typeName) ?: return null
                    for ((name, entryType) in entries) {
                        slots.add(EffectiveSlot.Named(name, entryType, argInfo.expression))
                    }
                }
                argInfo.isSplat -> {
                    val typeName = CrystalExpressionTypeResolver.resolveType(argInfo.expression)?.typeName
                        ?: return null
                    val elements = CrystalTypeText.tupleElements(typeName) ?: return null
                    for (element in elements) {
                        slots.add(EffectiveSlot.Positional(element, argInfo.expression))
                    }
                }
                else -> {
                    val resolved = CrystalExpressionTypeResolver.resolveType(argInfo.expression)
                    val highlight = findHighlightTarget(argInfo.expression)
                    slots.add(if (argInfo.name != null) {
                        EffectiveSlot.Named(argInfo.name, resolved?.typeName, highlight)
                    } else {
                        EffectiveSlot.Positional(
                            resolved?.typeName,
                            highlight,
                            resolved?.isUnsuffixedNumericLiteral ?: false,
                        )
                    })
                }
            }
        }
        return slots
    }

    private data class ExpandedSlotVerdict(
        val accepted: Boolean,
        val compared: Boolean,
        val expectedType: String?,
    ) {
        companion object {
            val SKIPPED = ExpandedSlotVerdict(true, false, null)
        }
    }

    /**
     * Sequential parameter walker over one overload. Simulates all [slots] up to
     * and including [targetIndex]; only the target's type compatibility is judged.
     * A rest parameter (`*y`) absorbs every remaining positional slot; unknown
     * named keys are out of scope here and skipped conservatively.
     */
    private fun evaluateExpandedSlot(
        method: CrystalMethodDefinition,
        slots: List<EffectiveSlot>,
        targetIndex: Int,
        context: PsiElement,
    ): ExpandedSlotVerdict {
        val params = method.parameterList?.parameterList
            ?: return ExpandedSlotVerdict.SKIPPED
        val hasDoubleSplatParam = params.any {
            it.node.findChildByType(CrystalTypes.DOUBLE_STAR) != null
        }

        var paramIdx = 0
        var restAbsorbed = false

        fun nextPositionalParam(): CrystalParameter? {
            while (paramIdx < params.size) {
                val param = params[paramIdx]
                if (isSplatParameter(param)) {
                    restAbsorbed = true
                    return param
                }
                paramIdx++
                return param
            }
            return null
        }

        for ((index, slot) in slots.withIndex()) {
            val isTarget = index == targetIndex
            when (slot) {
                is EffectiveSlot.Named -> {
                    val param = params.firstOrNull {
                        it.parameterNameInfo().callSiteName == slot.name
                    } ?: return if (isTarget) ExpandedSlotVerdict.SKIPPED else continue
                    // Named parameters do not consume positional positions.
                    if (!isTarget) continue
                    val typeRef = param.typeReference ?: return ExpandedSlotVerdict.SKIPPED
                    return ExpandedSlotVerdict(
                        accepted = argumentCompatible(context, slot.typeName ?: return ExpandedSlotVerdict.SKIPPED, typeRef.text),
                        compared = true,
                        expectedType = typeRef.text,
                    )
                }
                is EffectiveSlot.Positional -> {
                    if (restAbsorbed) continue
                    val param = nextPositionalParam() ?: run {
                        // Arity overflow is the argument-count inspection's domain.
                        return if (isTarget) ExpandedSlotVerdict.SKIPPED else continue
                    }
                    if (!isTarget) continue
                    if (isSplatParameter(param)) return ExpandedSlotVerdict.SKIPPED
                    val typeRef = param.typeReference ?: return ExpandedSlotVerdict.SKIPPED
                    val argTypeName = slot.typeName ?: return ExpandedSlotVerdict.SKIPPED
                    return ExpandedSlotVerdict(
                        accepted = argumentCompatible(
                            context, argTypeName, typeRef.text, slot.isUnsuffixedNumericLiteral
                        ),
                        compared = true,
                        expectedType = typeRef.text,
                    )
                }
            }
        }
        return ExpandedSlotVerdict.SKIPPED
    }

    /**
     * Finds the best PSI element to highlight for an error.
     * Unwraps wrapper elements (CrystalBareArgument, CrystalArgument) to get the actual literal/expression.
     */
    private fun findHighlightTarget(element: PsiElement): PsiElement {
        if (element is CrystalBareArgument || element is CrystalArgument) {
            val colon = element.node.findChildByType(CrystalTypes.COLON)?.psi
            var child = colon?.nextSibling ?: element.firstChild
            while (child != null) {
                val type = child.node?.elementType
                if (type != CrystalTypes.STAR && type != CrystalTypes.DOUBLE_STAR && child !is PsiWhiteSpace) {
                    return child
                }
                child = child.nextSibling
            }
        }
        return element
    }

    // ==================== Argument Extraction ====================

    data class ArgumentInfo(
        val expression: PsiElement,
        val name: String? = null, // Named argument label, or null for positional
        val isSplat: Boolean = false, // *expr — expands to N positional values
        val isDoubleSplat: Boolean = false // **expr — expands to named key/value pairs
    )

    private fun extractArguments(callExpr: PsiElement): List<ArgumentInfo> {
        val result = mutableListOf<ArgumentInfo>()

        when (callExpr) {
            is CrystalMethodCallExpression -> {
                // Try call_args (parenthesized; helper covers closeless heredoc shape too)
                val callArgs = callExpr.callArgs
                if (callArgs != null) {
                    for (arg in CrystalPsiCallArguments.getArguments(callArgs)) {
                        extractArgumentInfo(arg)?.let { result.add(it) }
                    }
                    // Trailing bare tail of the `call_args COMMA
                    // bare_argument_list` shape (same blind spot as the
                    // argument-count inspection).
                    for (bare in CrystalPsiCallArguments.trailingBareArguments(callArgs)) {
                        result.add(extractBareArgumentInfo(bare))
                    }
                    return result
                }
                // Try bare_argument_list
                val bareArgList = callExpr.bareArgumentList
                if (bareArgList != null) {
                    for (element in CrystalPsiCallArguments.argumentElements(bareArgList)) {
                        when (element) {
                            is CrystalBareArgument -> result.add(extractBareArgumentInfo(element))
                            // The leading array literal of the array-comma shape.
                            else -> result.add(ArgumentInfo(element))
                        }
                    }
                }
            }
            is CrystalBareMethodCallExpression -> {
                val callArgs = callExpr.callArgs
                if (callArgs != null) {
                    for (arg in CrystalPsiCallArguments.getArguments(callArgs)) {
                        extractArgumentInfo(arg)?.let { result.add(it) }
                    }
                    // No grammar shape puts a bare tail here today; kept for
                    // parity so a future one cannot silently drop arguments.
                    for (bare in CrystalPsiCallArguments.trailingBareArguments(callArgs)) {
                        result.add(extractBareArgumentInfo(bare))
                    }
                }
            }
        }

        return result
    }

    private fun extractArgumentInfo(arg: CrystalArgument): ArgumentInfo? {
        val children = arg.node.getChildren(null)
        val namedLabel = CrystalPsiCallArguments.getNamedLabel(arg)

        // Splat arguments (* or **) and out arguments
        val firstChildType = children.firstOrNull()?.elementType
        val isSplat = firstChildType == CrystalTypes.STAR
        val isDoubleSplat = firstChildType == CrystalTypes.DOUBLE_STAR
        if (firstChildType == CrystalTypes.OUT) {
            // `out var` / `out @ivar` has no CrystalExpression child, but still
            // occupies its positional slot so subsequent arguments stay aligned.
            return ArgumentInfo(arg.expression ?: arg, namedLabel)
        }
        if (isSplat || isDoubleSplat) {
            val expr = arg.expression ?: return null
            return ArgumentInfo(expr, namedLabel, isSplat, isDoubleSplat)
        }

        val expr = arg.expression ?: return null
        return ArgumentInfo(expr, namedLabel)
    }

    private fun extractBareArgumentInfo(bareArg: CrystalBareArgument): ArgumentInfo {
        val children = bareArg.node.getChildren(null)
        val namedLabel = CrystalPsiCallArguments.getNamedLabel(bareArg)

        // The expression is the first significant PSI child that is not the named label
        // For bare_argument, the content is spread as direct children
        // Use the bare_argument element itself as the expression to resolve type from
        val firstType = children.firstOrNull()?.elementType
        val isSplat = firstType == CrystalTypes.STAR
        val isDoubleSplat = firstType == CrystalTypes.DOUBLE_STAR
        return ArgumentInfo(bareArg as PsiElement, namedLabel, isSplat, isDoubleSplat)
    }

    // ==================== Parameter Matching ====================

    private fun findMatchingParameter(
        params: List<CrystalParameter>,
        argIndex: Int,
        argName: String?
    ): CrystalParameter? {
        // Named argument: find parameter by name
        if (argName != null) {
            for (param in params) {
                val paramName = param.parameterNameInfo().callSiteName
                if (paramName == argName) return param
            }
            return null
        }

        // Positional: find by index, skipping splat parameters for counting
        var positionalIndex = 0
        for (param in params) {
            if (isSplatParameter(param)) {
                // Splat absorbs all remaining positional args
                return param
            }
            if (positionalIndex == argIndex) return param
            positionalIndex++
        }
        return null
    }

    private fun isSplatParameter(param: CrystalParameter): Boolean {
        return param.node.findChildByType(CrystalTypes.STAR) != null ||
            param.node.findChildByType(CrystalTypes.DOUBLE_STAR) != null ||
            param.node.findChildByType(CrystalTypes.AMPERSAND) != null
    }

    // ==================== Method Name Extraction ====================

    /**
     * Checks if the given name is a local variable or method parameter in the enclosing scope.
     * This helps disambiguate "text * times" (binary op) from "text(*times)" (bare call with splat).
     */
    private fun isLocalVariableOrParameter(callExpr: PsiElement, name: String): Boolean {
        // Walk up to find enclosing method definition
        var parent = callExpr.parent
        while (parent != null) {
            if (parent is CrystalMethodDefinition) {
                // Check parameters
                val params = parent.parameterList?.parameterList ?: emptyList()
                for (param in params) {
                    if (name in param.localBindingNames()) return true
                }
                break
            }
            parent = parent.parent
        }

        // Check local variable assignments before this expression
        var sibling = callExpr.parent?.prevSibling
        while (sibling != null) {
            if (sibling is CrystalStatement) {
                val assignment = sibling.firstChild as? CrystalAssignment
                if (assignment != null) {
                    val varName = assignment.firstChild?.text
                    if (varName == name) return true
                }
            }
            sibling = sibling.prevSibling
        }

        return false
    }

    // ==================== Record Macro Support ====================

    data class RecordParamInfo(val name: String, val typeText: String?, val hasDefault: Boolean)

    /**
     * Extracts parameter info from a `record` macro call for type checking.
     * Returns list of (name, typeText, hasDefault) or null if not a record.
     */
    private fun extractRecordParamInfo(className: String, contextElement: PsiElement): List<RecordParamInfo>? {
        val file = contextElement.containingFile ?: return null
        val recordDef = CrystalCompletionHelper.findRecordDefinition(className, file) ?: return null
        val fieldArguments = CrystalPsiUtils.recordFieldArguments(recordDef)
        if (fieldArguments.isEmpty()) return emptyList()
        return recordParamsFrom(fieldArguments)
    }

    /** Extracts name/type/default triples from a record definition's field arguments. */
    private fun recordParamsFrom(fieldArguments: List<PsiElement>): List<RecordParamInfo> {
        val params = mutableListOf<RecordParamInfo>()
        for (arg in fieldArguments) {
            val field = CrystalPsiUtils.recordFieldInfo(arg)
            val name = field.name ?: continue
            params.add(RecordParamInfo(name, field.typeText, field.hasDefault))
        }
        return params
    }

    /**
     * Type-checks arguments against record parameters.
     */
    private fun checkRecordTypeArgs(
        recordParams: List<RecordParamInfo>,
        arguments: List<ArgumentInfo>,
        holder: ProblemsHolder
    ) {
        for ((argIndex, argInfo) in arguments.withIndex()) {
            // Splat expansion against record fields is not modeled — stay silent.
            if (argInfo.isSplat || argInfo.isDoubleSplat) continue
            val resolvedType = CrystalExpressionTypeResolver.resolveType(argInfo.expression) ?: continue

            // Find matching record param by name (named) or position (positional)
            val recordParam = if (argInfo.name != null) {
                recordParams.find { it.name == argInfo.name }
            } else {
                recordParams.getOrNull(argIndex)
            }

            if (recordParam == null) continue
            val paramType = recordParam.typeText ?: continue

            if (!CrystalTypeCompatibility.isCompatible(
                    resolvedType.typeName, paramType, resolvedType.isUnsuffixedNumericLiteral
                )) {
                val highlightElement = findHighlightTarget(argInfo.expression)
                holder.registerProblem(
                    highlightElement,
                    "Type mismatch: expected '$paramType', got '${resolvedType.typeName}'",
                    ProblemHighlightType.GENERIC_ERROR
                )
            }
        }
    }
}
