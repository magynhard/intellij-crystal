package de.magynhard.crystal.analysis

import com.intellij.openapi.project.Project
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiErrorElement
import com.intellij.openapi.progress.ProgressManager
import com.intellij.psi.PsiFile
import com.intellij.psi.PsiManager
import com.intellij.psi.PsiNameIdentifierOwner
import com.intellij.psi.PsiWhiteSpace
import com.intellij.psi.search.GlobalSearchScope
import com.intellij.psi.tree.IElementType
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.psi.util.CachedValueProvider
import com.intellij.psi.util.CachedValuesManager
import de.magynhard.crystal.psi.*
import de.magynhard.crystal.stubs.CrystalIndexService
import de.magynhard.crystal.stubs.CrystalDeclaredAncestors
import java.lang.ref.WeakReference
import java.util.IdentityHashMap
import java.util.concurrent.atomic.AtomicLong

internal object CrystalTypeSetResolver {
    private const val MAX_THREAD_CACHED_FILES = 8

    private class ThreadSessionBucket(
        var projectRef: WeakReference<Project>? = null,
        var psiModCount: Long = -1L,
        var requireEpoch: Long = -1L,
        var resolverEpoch: Long = -1L,
        val sessions: LinkedHashMap<PsiFile, CrystalTypeResolutionSession> =
            object : LinkedHashMap<PsiFile, CrystalTypeResolutionSession>(16, 0.75f, true) {
                override fun removeEldestEntry(
                    eldest: MutableMap.MutableEntry<PsiFile, CrystalTypeResolutionSession>,
                ): Boolean = size > MAX_THREAD_CACHED_FILES
            },
    )

    private val THREAD_BUCKET = ThreadLocal.withInitial { ThreadSessionBucket() }
    private val RESOLVER_EPOCH = AtomicLong()

    fun resolve(element: PsiElement): CrystalTypeResolution =
        session(element).resolve(element)

    fun session(context: PsiElement): CrystalTypeResolutionSession {
        val file = context.containingFile
        if (file == null || !file.isValid || CrystalStaticDeclarations.sourceFile(context) !== file) {
            return CrystalTypeResolutionSession(context)
        }
        val project = file.project
        val psiModCount = PsiManager.getInstance(project).modificationTracker.modificationCount
        val requireEpoch = CrystalRequireGraphService.getInstance(project).sessionCacheEpoch()
        val resolverEpoch = RESOLVER_EPOCH.get()
        val bucket = THREAD_BUCKET.get()
        if (bucket.projectRef?.get() !== project ||
            bucket.psiModCount != psiModCount ||
            bucket.requireEpoch != requireEpoch ||
            bucket.resolverEpoch != resolverEpoch
        ) {
            bucket.sessions.clear()
            bucket.projectRef = WeakReference(project)
            bucket.psiModCount = psiModCount
            bucket.requireEpoch = requireEpoch
            bucket.resolverEpoch = resolverEpoch
        }
        bucket.sessions[file]?.let {
            it.resetTransientExpressionMemo()
            return it
        }
        val fresh = CrystalTypeResolutionSession(file)
        bucket.sessions[file] = fresh
        return fresh
    }

    internal fun sessionConstructionCount(): Long = CrystalTypeResolutionSession.constructionCount()

    internal fun resetSessionConstructionCount() {
        RESOLVER_EPOCH.incrementAndGet()
        THREAD_BUCKET.remove()
        CrystalTypeResolutionSession.resetConstructionCount()
    }
}

internal class CrystalTypeResolutionSession(private val context: PsiElement) {
    init {
        CONSTRUCTION_COUNT.incrementAndGet()
    }

    val effectiveSources = CrystalRequireGraphService.getInstance(context.project).effectiveSources(context)
    private val finishedTypes by lazy { CrystalStaticDeclarations.finishedTypes(context, effectiveSources) }
    private val memo = IdentityHashMap<PsiElement, CrystalTypeResolution>()
    private val activeHeredocBodies = IdentityHashMap<PsiElement, CrystalHeredocLiteral>()
    private val resolving = java.util.Collections.newSetFromMap(IdentityHashMap<PsiElement, Boolean>())
    private val resolvingMethods = java.util.Collections.newSetFromMap(IdentityHashMap<CrystalMethodDefinition, Boolean>())
    private val methodReturnMemo = IdentityHashMap<CrystalMethodDefinition, CrystalTypeResolution>()
    // Variable-flow results keyed by (name, read site): flow analysis
    // re-derives the same variables per scope without memoization, which is
    // exponential on interdependent locals. Same stability contract as `memo`.
    private val variableFlowMemo = IdentityHashMap<PsiElement, MutableMap<String, VariableState>>()
    private val containerFlowCache = IdentityHashMap<PsiElement, MutableMap<String, ContainerFlowCursor>>()
    // Reentrancy guard for the mayRaise ↔ resolveVariableValue ↔ flow cycle:
    // mutually dependent reads would otherwise recurse without bound (no
    // other guard covers this path). A nested re-entry is genuinely
    // unknowable, exactly like the existing Unknown-on-cycle verdicts.
    private val resolvingVariables = IdentityHashMap<PsiElement, MutableSet<String>>()
    private val wideningBlocks = IdentityHashMap<CrystalBlock, MutableSet<String>>()
    private val typeCache = mutableMapOf<String, List<CrystalNamedElement>>()
    private val recordCache = mutableMapOf<String, List<CrystalPsiUtils.RecordDefinition>>()
    private val currentFileRecords by lazy {
        val file = context.containingFile?.takeIf { effectiveSources.contains(context) }
        file?.let { PsiTreeUtil.findChildrenOfType(it, CrystalMethodCallExpression::class.java) }.orEmpty()
            .mapNotNull { call ->
                if (CrystalPsiUtils.recordName(call) == null) return@mapNotNull null
                CrystalPsiUtils.stubAwareQualifiedName(call)?.let { CrystalPsiUtils.RecordDefinition(it, call) }
            }.groupBy { it.qualifiedName.substringAfterLast("::") }
    }
    private val methodCache = mutableMapOf<String, List<CrystalMethodDefinition>>()
    private val methodsByTypeCache = mutableMapOf<String, List<CrystalMethodDefinition>>()
    private val constructorCache = mutableMapOf<CrystalTypeIdentity, CrystalConstructorResolution>()
    private val constructorSelfResults = mutableMapOf<CrystalTypeIdentity, Set<CrystalMethodDefinition>>()
    private val hierarchy = CrystalMethodHierarchy(context, ::types, ::classMethods, ::findExactRecordDeclarations)

    companion object {
        private val CONSTRUCTION_COUNT = AtomicLong()

        /** Guard against alias definition cycles (`alias A = B` both ways). */
        private const val ALIAS_UNWRAP_LIMIT = 5
        private val METHOD_SYMBOL = Regex(":([A-Za-z_][A-Za-z0-9_]*[!?=]?)")
        private val TYPE_SEGMENT = Regex("[\\p{Lu}][\\p{L}\\p{N}_]*")
        private const val MAX_GUARDED_NAVIGATION_TYPES = 256

        internal fun constructionCount(): Long = CONSTRUCTION_COUNT.get()

        internal fun resetConstructionCount() = CONSTRUCTION_COUNT.set(0)
    }

    /**
     * Clears the per-query expression memo when no resolution is active,
     * keeping all file-level caches (`hierarchy`, `typeCache`, `methodsByTypeCache`,
     * `constructorCache`, `methodReturnMemo`, `variableFlowMemo`, `containerFlowCache`)
     * intact across calls on the same file.
     */
    internal fun resetTransientExpressionMemo() {
        if (resolving.isEmpty()) {
            memo.clear()
        }
    }

    fun resolve(element: PsiElement): CrystalTypeResolution {
        val target = promote(element)
        memo[target]?.let { return it }
        if (!resolving.add(target)) return CrystalTypeResolution.Unknown
        val result = resolveUncached(target)
        resolving.remove(target)
        memo[target] = result
        return result
    }

    fun resolveExpressionPrefix(expression: CrystalExpression, beforeOffset: Int): CrystalTypeResolution =
        resolveExpressionChildren(
            significantChildren(expression).filter { it.textRange.endOffset <= beforeOffset },
            expression
        )

    fun resolveVariable(name: String, position: PsiElement): CrystalTypeResolution =
        resolveVariableWithProvenance(name, position).resolution

    fun resolveVariableWithProvenance(name: String, position: PsiElement): CrystalVariableResolution =
        resolveVariableValue(name, position).toPublic()

    internal fun ownerTypeBindings(
        receiver: CrystalTypeIdentity,
        arguments: List<String>,
        owner: String,
    ): Map<String, String>? = hierarchy.ownerTypeBindings(receiver, arguments, owner)

    internal fun collectInstanceAncestorDeclarations(
        receiver: CrystalTypeIdentity,
    ): CrystalInstanceAncestorDeclarations = hierarchy.collectInstanceAncestorDeclarations(receiver)

    /** A responds_to? guard proves availability, not a concrete implementation. */
    fun isMethodGuaranteed(receiver: PsiElement, methodName: String): Boolean {
        val local = CrystalReceiverExpression.normalize(receiver) as? CrystalVariableReference ?: return false
        val name = local.node.findChildByType(CrystalTypes.IDENTIFIER)?.text ?: return false
        val scope = guardBindingScope(local, name) ?: return false
        return methodName in resolveVariableValue(name, local).guaranteedMethods[scope].orEmpty()
    }

    /** Known compatible declarations for navigation only, never a dispatch/arity pool. */
    fun guardedMemberTargets(receiver: PsiElement, methodName: String): List<PsiElement> {
        if (CrystalMacroContext.isInMacroContext(receiver)) return emptyList()
        if (!isMethodGuaranteed(receiver, methodName)) return emptyList()
        val local = CrystalReceiverExpression.normalize(receiver) as? CrystalVariableReference ?: return emptyList()
        val known = resolveVariableValue(local.text, local).result as? CrystalTypeResolution.Known ?: return emptyList()
        val typeName = known.types.singleOrNull()?.name ?: return emptyList()
        val root = resolveType(typeName, local) ?: return emptyList()
        val pending = ArrayDeque<CrystalTypeIdentity>()
        pending.add(root)
        val seen = mutableSetOf(root)
        val targets = linkedSetOf<PsiElement>()
        while (pending.isNotEmpty()) {
            ProgressManager.checkCanceled()
            val parent = pending.removeFirst()
            val indexed = CrystalIndexService.findTypeInheritors(
                parent.simpleName, context.project, GlobalSearchScope.allScope(context.project),
            ).filter(effectiveSources::contains)
            val projected = finishedTypes.filter { parent.simpleName in CrystalDeclaredAncestors.names(it) }
            for (declaration in indexed + projected) {
                ProgressManager.checkCanceled()
                val qualified = CrystalPsiUtils.stubAwareQualifiedName(declaration) ?: continue
                if (qualified.split("::").any { !TYPE_SEGMENT.matches(it) }) continue
                val candidate = CrystalTypeIdentity(qualified.substringAfterLast("::"), qualified)
                if (!seen.add(candidate)) continue
                // Discard partial results instead of turning a broad root into
                // an unbounded PSI walk or an arbitrary first-target jump.
                if (seen.size > MAX_GUARDED_NAVIGATION_TYPES) return emptyList()
                if (!hierarchy.provesInstanceAncestor(candidate, root)) continue
                pending.add(candidate)
                val methods = collectNamedMethods(candidate, CrystalReceiverMode.INSTANCE, methodName)
                if (!methods.complete) continue
                if (methods.methods.isNotEmpty()) {
                    targets.addAll(methods.methods.map { CrystalStaticDeclarations.accessorOrigin(it) ?: it })
                } else {
                    targets.addAll(accessorArguments(candidate, CrystalReceiverMode.INSTANCE, methodName))
                }
            }
        }
        return targets.sortedWith(compareBy<PsiElement>(
            { CrystalStaticDeclarations.sourceFile(it)?.virtualFile?.path.orEmpty() },
            { CrystalStaticDeclarations.sourceOffset(it) },
        ))
    }

    /** Captured reads share a binding; same-named shadow declarations do not. */
    private fun guardBindingScope(position: PsiElement, name: String): PsiElement? {
        for (parent in generateSequence(position.parent) { it.parent }) {
            val parameters = when (parent) {
                is CrystalBlock -> parent.parameterList?.parameterList.orEmpty()
                is CrystalProcLiteral -> parent.parameterList?.parameterList.orEmpty()
                else -> emptyList()
            }
            if (parameters.any { name in it.localBindingNames() }) return parent
            if (parent is CrystalRescueClause &&
                parent.node.findChildByType(CrystalTypes.IDENTIFIER)?.text == name &&
                PsiTreeUtil.isAncestor(parent.statementList, position, false)) return parent
            if (parent is CrystalForStatement &&
                parent.node.findChildByType(CrystalTypes.IDENTIFIER)?.text == name &&
                PsiTreeUtil.isAncestor(parent.statementList, position, false)) return parent
            if (parent is CrystalMethodDefinition || parent is CrystalMacroDefinition ||
                parent is PsiFile || isTypeBoundary(parent)) return parent
        }
        return null
    }

    private fun guaranteesAfterWrite(state: VariableState, position: PsiElement, name: String): Map<PsiElement, Set<String>> {
        if (state.guaranteedMethods.isEmpty()) return emptyMap()
        val scope = guardBindingScope(position, name) ?: return emptyMap()
        return state.guaranteedMethods - scope
    }

    fun resolveCall(
        receiverTypeNames: List<String>,
        methodName: String,
        isStatic: Boolean,
        callContext: PsiElement
    ): CrystalTypeResolution {
        val results = mutableListOf<CrystalTypeResolution>()
        for (typeName in receiverTypeNames) {
            val identity = resolveType(typeName, callContext) ?: return CrystalTypeResolution.Unknown
            val collection = hierarchy.collectNamedMethods(
                identity,
                if (isStatic) CrystalReceiverMode.STATIC else CrystalReceiverMode.INSTANCE,
                methodName
            )
            if (!collection.complete || collection.methods.isEmpty()) return CrystalTypeResolution.Unknown
            val candidates = withoutRequiredBlockOverloads(collection.methods, callContext)
            if (candidates.isEmpty()) return CrystalTypeResolution.Unknown
            // Multiple overloads may still agree on their return type: every
            // String#gsub overload declares `: String`, so the chain's type is
            // determinable even though the argument shapes differ. Diverging
            // or missing annotations stay Unknown (honest).
            if (candidates.size > 1 && candidates.any { it.typeReference == null }) {
                return CrystalTypeResolution.Unknown
            }
            val returns = candidates.map { method ->
                val declared = method.typeReference?.text
                val owner = method.stub?.ownerQualifiedName ?: CrystalPsiUtils.methodOwnerQualifiedName(method)
                val generic = CrystalTypeText.genericBaseAndArguments(typeName)
                val declaredTrimmed = declared?.trim()
                if (declaredTrimmed == "self") {
                    knownType(if (isStatic) identity.qualifiedName else typeName)
                } else if (declaredTrimmed == "self?") {
                    parseTypeSet("${if (isStatic) identity.qualifiedName else typeName} | Nil")
                } else if (!isStatic && declared != null && generic?.second?.isNotEmpty() == true && owner != null) {
                    if (method.node.findChildByType(CrystalTypes.FORALL) != null) return CrystalTypeResolution.Unknown
                    val bindings = hierarchy.ownerTypeBindings(identity, generic.second, owner)
                        ?: return CrystalTypeResolution.Unknown
                    parseTypeSet(CrystalTypeText.substituteParameters(declared, bindings))
                } else if (!isStatic && declared != null && owner != null && owner != identity.qualifiedName) {
                    if (method.node.findChildByType(CrystalTypes.FORALL) != null) return CrystalTypeResolution.Unknown
                    val bindings = hierarchy.ownerTypeBindings(identity, emptyList(), owner)
                    if (!bindings.isNullOrEmpty()) {
                        parseTypeSet(CrystalTypeText.substituteParameters(declared, bindings))
                    } else resolveMethodReturn(method)
                } else resolveMethodReturn(method)
            }
            if (returns.distinct().size != 1) return CrystalTypeResolution.Unknown
            results.add(returns.first())
        }
        return mergeKnown(results)
    }

    /** Only exclude definitely required block signatures from definitely block-free DOT calls. */
    private fun withoutRequiredBlockOverloads(
        methods: List<CrystalMethodDefinition>,
        callContext: PsiElement,
    ): List<CrystalMethodDefinition> {
        val access = callContext as? CrystalDotCallAccess ?: return methods
        val container = PsiTreeUtil.getParentOfType(access, CrystalExpression::class.java, CrystalBareArgument::class.java)
            ?: return methods
        if (PsiTreeUtil.findChildOfType(container, CrystalBlock::class.java) != null) return methods
        val holder = access.callArgs ?: access.bareArgumentList
        if (CrystalPsiCallArguments.argumentElements(holder).any {
                it.node.findChildByType(CrystalTypes.AMPERSAND) != null
            }) return methods
        val hasNoArguments = access.callArgs == null && access.bareArgumentList == null
        val filtered = methods.filterNot { method ->
            method.parameterList?.parameterList.orEmpty().any { parameter ->
                val isBlock = parameter.node.findChildByType(CrystalTypes.AMPERSAND) != null
                if (isBlock) {
                    val type = parameter.typeReference?.text.orEmpty()
                    parameter.expression == null && type.contains("->") &&
                        !type.trim().endsWith('?') && !Regex("\\bNil\\b").containsMatchIn(type)
                } else if (hasNoArguments) {
                    val isSplat = parameter.node.findChildByType(CrystalTypes.STAR) != null ||
                        parameter.node.findChildByType(CrystalTypes.DOUBLE_STAR) != null
                    parameter.expression == null && !isSplat && parameter.text.trim() != "*"
                } else {
                    false
                }
            }
        }
        return filtered.ifEmpty { methods }
    }

    fun resolveType(typeName: String, element: PsiElement): CrystalTypeIdentity? =
        resolveTypeIdentity(typeName, element)?.toShared()
            ?: resolveAliasType(typeName, element)?.toShared()

    fun findExactRecordDeclarations(type: CrystalTypeIdentity): List<CrystalMethodCallExpression> =
        records(type.simpleName).filter { it.qualifiedName == type.qualifiedName }.map { it.call }

    private fun records(name: String): List<CrystalPsiUtils.RecordDefinition> = recordCache.getOrPut(name) {
        val currentFile = context.containingFile?.takeIf { effectiveSources.contains(context) }
        CrystalIndexService.findRecords(name, context.project, GlobalSearchScope.allScope(context.project))
            .filter(effectiveSources::contains)
            .filter { it.containingFile.originalFile != currentFile?.originalFile }
            .mapNotNull { call -> CrystalPsiUtils.stubAwareQualifiedName(call)?.let { CrystalPsiUtils.RecordDefinition(it, call) } }
            .toList() + currentFileRecords[name].orEmpty()
    }

    fun accessorArguments(type: CrystalTypeIdentity, mode: CrystalReceiverMode, methodName: String): List<PsiElement> =
        hierarchy.collectAccessorArguments(type, mode, methodName)

    /**
     * Resolves the element type of an indexed read on an already-resolved
     * receiver (`arr[i]` after a completed call chain). Completion walks postfix
     * chains outside the expression PSI, so it seeds the receiver from the same
     * element mapping the expression resolver uses.
     */
    fun resolveIndexedElement(
        container: CrystalTypeResolution,
        arguments: CrystalArgumentList,
    ): CrystalTypeResolution =
        indexedElementResolution(container, arguments) ?: CrystalTypeResolution.Unknown

    /** The exact type declarations backing [identity] (accessor coupling). */
    fun findExactTypeDeclarations(identity: CrystalTypeIdentity): List<CrystalNamedElement> =
        hierarchy.findExactTypeDeclarations(identity)

    fun reachesConstantOwner(identity: CrystalTypeIdentity, owner: String): Boolean =
        hierarchy.reachesConstantOwner(identity, owner)

    fun collectMethods(
        receiverType: CrystalTypeIdentity,
        mode: CrystalReceiverMode
    ): CrystalAllMethodCollection = hierarchy.collectMethods(receiverType, mode)

    fun collectNamedMethods(
        receiverType: CrystalTypeIdentity,
        mode: CrystalReceiverMode,
        methodName: String,
        actualSelf: Boolean? = null,
        includeModuleEdges: Boolean = true
    ): CrystalMethodCollection = hierarchy.collectNamedMethods(
        receiverType,
        mode,
        methodName,
        actualSelf,
        includeModuleEdges
    )

    fun resolveConstructor(typeName: String, element: PsiElement): CrystalConstructorResolution {
        val root = normalizeExactTypeRoot(typeName) ?: typeName.removePrefix("::")
        val simpleName = root.substringAfterLast("::")
        val fallbackIdentity = CrystalTypeIdentity(simpleName, root)
        // Nonphysical injected PSI has no load context and must not use the same-file record shortcut.
        val recordCandidatesByName = if (effectiveSources.contains(element)) {
            val currentFile = element.containingFile
            // Completion's source copy replaces its indexed original, rather
            // than adding a second declaration of every same-file record.
            (records(simpleName).filter { it.call.containingFile.originalFile != currentFile?.originalFile } +
                currentFile?.let { CrystalPsiUtils.findRecordDefinitions(simpleName, it) }
                .orEmpty()).distinctBy { it.call }.groupBy { it.qualifiedName }
        } else {
            emptyMap()
        }
        for (candidate in typeIdentityCandidates(root, typeName.startsWith("::"), element)) {
            val recordCandidates = recordCandidatesByName[candidate].orEmpty()
            if (recordCandidates.any { CrystalPsiUtils.isInsideMacroControlRegion(it.call) } ||
                recordCandidates.size > 1) {
                return CrystalConstructorResolution.Incomplete(CrystalTypeIdentity(simpleName, candidate))
            }
            recordCandidates.singleOrNull()?.let {
                val identity = CrystalTypeIdentity(simpleName, candidate)
                return if (it.call.containingFile === context.containingFile ||
                    findExactRecordDeclarations(identity) == listOf(it.call)
                ) {
                    resolveConstructor(identity)
                } else {
                    resolveConstructorUncached(identity, listOf(it.call))
                }
            }
            val identities = exactTypeIdentities(simpleName, candidate)
            if (identities.size > 1) return CrystalConstructorResolution.Incomplete(fallbackIdentity)
            identities.singleOrNull()?.let { return resolveConstructor(it) }
        }
        resolveAliasType(typeName, element)?.let { return resolveConstructor(it.toShared()) }
        return CrystalConstructorResolution.Unavailable(fallbackIdentity)
    }

    fun resolveConstructor(identity: CrystalTypeIdentity): CrystalConstructorResolution =
        constructorCache.getOrPut(identity) { resolveConstructorUncached(identity) }

    private fun resolveConstructorUncached(
        identity: CrystalTypeIdentity,
        overrideRecords: List<CrystalMethodCallExpression>? = null,
    ): CrystalConstructorResolution {
        val records = overrideRecords ?: findExactRecordDeclarations(identity)
        val declarations = hierarchy.findExactTypeDeclarations(identity)
        if (records.isNotEmpty()) {
            val recordCall = records.singleOrNull()
                ?: return CrystalConstructorResolution.Incomplete(identity)
            if (recordConstructor(identity, recordCall) !is CrystalConstructorResolution.Record ||
                !CrystalStaticDeclarations.recordIsComplete(recordCall)
            ) {
                return CrystalConstructorResolution.Incomplete(identity)
            }
            // A record expands to a struct; a colliding non-struct declaration (such as
            // `class Config` with its own `def initialize`) never overrides `record`.
            if (declarations.any { it !is CrystalStructDefinition }) {
                return CrystalConstructorResolution.Record(identity, recordCall)
            }
            if (declarations.any(CrystalPsiUtils::isInsideMacroControlRegion)) {
                return CrystalConstructorResolution.Incomplete(identity)
            }
            val selfNew = hierarchy.collectNamedMethods(
                identity,
                CrystalReceiverMode.STATIC,
                "new",
                actualSelf = true,
                includeModuleEdges = false,
            )
            if (!selfNew.complete) return CrystalConstructorResolution.Incomplete(identity)
            val initializers = hierarchy.collectConstructorInitializers(identity)
            if (!initializers.complete) return CrystalConstructorResolution.Incomplete(identity)
            val hooks = constructorHooks(identity) ?: return CrystalConstructorResolution.Incomplete(identity)
            if (hooks.isNotEmpty() && declarations.any { hasUnmodeledConstructorInput(it) }) {
                return CrystalConstructorResolution.Incomplete(identity)
            }
            val templates = hooks.flatMap { hook ->
                CrystalStaticDeclarations.constructorHookMethods(hook)
                    ?: return CrystalConstructorResolution.Incomplete(identity)
            }
            if (selfNew.methods.isEmpty() && initializers.methods.isEmpty() && hooks.isEmpty()) {
                return CrystalConstructorResolution.Record(identity, recordCall)
            }
            val recordInit = CrystalStaticDeclarations.recordInitialize(recordCall)
                ?: return CrystalConstructorResolution.Incomplete(identity)
            val newMethods = selfNew.methods + templates.filter { it.name == "new" && CrystalPsiUtils.isSelfMethod(it) }
            val explicitInitializers = initializers.methods + templates.filter {
                it.name == "initialize" && !CrystalPsiUtils.isSelfMethod(it)
            }
            if (newMethods.groupBy(hierarchy::canonicalSignature).values.any { it.size > 1 } ||
                explicitInitializers.groupBy(hierarchy::canonicalSignature).values.any { it.size > 1 }) {
                return CrystalConstructorResolution.Incomplete(identity)
            }
            val initializerMethods = (explicitInitializers + recordInit)
                .distinctBy(hierarchy::canonicalSignature)
            constructorSelfResults[identity] = newMethods.filter { method ->
                CrystalConstructorAllocation.dependencies(method, templates)?.all { name ->
                    val written = hierarchy.collectNamedMethods(
                        identity, CrystalReceiverMode.STATIC, name, actualSelf = true, includeModuleEdges = false,
                    )
                    written.complete && written.methods.isEmpty() &&
                        (name != "allocate" || templates.none { it.name == name && CrystalPsiUtils.isSelfMethod(it) })
                } == true
            }.toSet()
            val explicitSignatures = if (newMethods.isEmpty()) emptySet() else {
                newMethods.flatMapTo(linkedSetOf(), hierarchy::constructorDispatchSignatures)
            }
            val forwardedInitializers = if (explicitSignatures.isEmpty()) initializerMethods else {
                initializerMethods.filter { initializer ->
                    val optionalCount = initializer.parameterList?.parameterList.orEmpty().count { it.expression != null }
                    if (optionalCount > 12) true
                    else hierarchy.constructorDispatchSignatures(initializer).none(explicitSignatures::contains)
                }
            }
            val methods = newMethods + forwardedInitializers
            if (methods.isEmpty()) {
                return CrystalConstructorResolution.Incomplete(identity)
            }
            return if (hooks.isNotEmpty()) CrystalConstructorResolution.Incomplete(identity, methods)
            else CrystalConstructorResolution.Methods(identity, methods)
        }
        if (declarations.isEmpty() || declarations.any(CrystalPsiUtils::isInsideMacroControlRegion)) {
            return CrystalConstructorResolution.Incomplete(identity)
        }
        if (declarations.any { it.node.findChildByType(CrystalTypes.ABSTRACT) != null }) {
            return CrystalConstructorResolution.Abstract(identity)
        }
        // `Enum.new(value)` is compiler-provided and has no indexed declaration, so an enum
        // constructor can never be proven absent.
        if (declarations.any { it is CrystalEnumDefinition }) {
            return CrystalConstructorResolution.Incomplete(identity)
        }
        if (declarations.any { it !is CrystalClassDefinition && it !is CrystalStructDefinition }) {
            return CrystalConstructorResolution.Unavailable(identity)
        }
        val selfNew = hierarchy.collectNamedMethods(
            identity,
            CrystalReceiverMode.STATIC,
            "new",
            actualSelf = true,
            includeModuleEdges = false
        )
        if (!selfNew.complete) return CrystalConstructorResolution.Incomplete(identity)
        val initializers = hierarchy.collectNamedMethods(
            identity,
            CrystalReceiverMode.INSTANCE,
            "initialize",
            actualSelf = false
        )
        if (!initializers.complete) return CrystalConstructorResolution.Incomplete(identity)
        val hooks = constructorHooks(identity) ?: return CrystalConstructorResolution.Incomplete(identity)
        if (hooks.isNotEmpty() && declarations.any { hasUnmodeledConstructorInput(it) }) {
            return CrystalConstructorResolution.Incomplete(identity)
        }
        val templates = hooks.flatMap { hook ->
            CrystalStaticDeclarations.constructorHookMethods(hook)
                ?: return CrystalConstructorResolution.Incomplete(identity)
        }
        val newMethods = selfNew.methods + templates.filter { it.name == "new" && CrystalPsiUtils.isSelfMethod(it) }
        val initializerMethods = initializers.methods + templates.filter {
            it.name == "initialize" && !CrystalPsiUtils.isSelfMethod(it)
        }
        if (newMethods.groupBy(hierarchy::canonicalSignature).values.any { it.size > 1 } ||
            initializerMethods.groupBy(hierarchy::canonicalSignature).values.any { it.size > 1 }) {
            return CrystalConstructorResolution.Incomplete(identity)
        }
        constructorSelfResults[identity] = newMethods.filter { method ->
            CrystalConstructorAllocation.dependencies(method, templates)?.all { name ->
                val written = hierarchy.collectNamedMethods(
                    identity, CrystalReceiverMode.STATIC, name, actualSelf = true, includeModuleEdges = false,
                )
                written.complete && written.methods.isEmpty() &&
                    (name != "allocate" || templates.none { it.name == name && CrystalPsiUtils.isSelfMethod(it) })
            } == true
        }.toSet()
        val explicitSignatures = newMethods
            .flatMapTo(linkedSetOf(), hierarchy::constructorDispatchSignatures)
        val forwardedInitializers = initializerMethods.filter { initializer ->
            hierarchy.constructorDispatchSignatures(initializer).none(explicitSignatures::contains)
        }
        val methods = newMethods + forwardedInitializers
        if (methods.isEmpty()) {
            // A macro hook in the ancestry can generate `initialize` /
            // `self.new` invisibly (stdlib LSP `Initializer` defines
            // `self.new(**args)` for every includer through `macro included`):
            // the zero-argument fallback would be a false verdict there, so
            // the call stays suppressed instead.
            return if (hooks.isNotEmpty()) {
                CrystalConstructorResolution.Incomplete(identity)
            } else {
                CrystalConstructorResolution.Implicit(identity)
            }
        }
        // Fixed hook headers and allocation results do not expand generated
        // initializer fields or certify the complete argument-checking pool.
        return if (hooks.isNotEmpty()) CrystalConstructorResolution.Incomplete(identity, methods)
            else CrystalConstructorResolution.Methods(identity, methods)
    }

    /** Proven field-key suggestions do not certify a complete macro-generated signature. */
    fun constructorFieldKeys(identity: CrystalTypeIdentity): List<CrystalInitializerKey> {
        val constructor = resolveConstructor(identity) as? CrystalConstructorResolution.Incomplete ?: return emptyList()
        val hooks = constructorHooks(identity) ?: return emptyList()
        val hook = hooks.singleOrNull(CrystalInitializerKeys::recognizes) ?: return emptyList()
        if (hooks.any { it != hook && CrystalInitializerKeys.mayReplacePositionalInitializer(it) }) return emptyList()
        val generated = CrystalStaticDeclarations.constructorHookMethods(hook).orEmpty()
            .singleOrNull { it.name == "new" } ?: return emptyList()
        if (generated !in constructor.knownMethods || generated !in constructorSelfResults[identity].orEmpty()) return emptyList()
        val initializers = hierarchy.collectNamedMethods(identity, CrystalReceiverMode.INSTANCE, "initialize")
        if (!initializers.complete || initializers.methods.isNotEmpty()) return emptyList()
        // Do not claim the forwarding contract when a written factory replaces it.
        if (constructor.knownMethods.any { !CrystalStaticDeclarations.isConstructorHookMethod(it) && it.name == "new" }) {
            return emptyList()
        }
        return hierarchy.findExactTypeDeclarations(identity).flatMap(CrystalInitializerKeys::fields)
            .groupBy { it.name }.mapNotNull { (_, fields) -> fields.distinct().singleOrNull() }
    }

    /** Constructor results are shared by hover, assignments, and completed-call chains. */
    fun resolveConstructorCall(typeName: String, call: PsiElement): CrystalTypeResolution {
        val identity = resolveType(typeName, call) ?: return CrystalTypeResolution.Unknown
        val result = resolveConstructor(identity)
        return when (result) {
            is CrystalConstructorResolution.Implicit, is CrystalConstructorResolution.Record ->
                knownType(constructedTypeName(identity, typeName))
            is CrystalConstructorResolution.Methods, is CrystalConstructorResolution.Incomplete -> {
                val methods = when (result) {
                    is CrystalConstructorResolution.Methods -> result.methods
                    is CrystalConstructorResolution.Incomplete -> result.knownMethods
                }
                if (methods.isEmpty()) return CrystalTypeResolution.Unknown
                val returns = methods.map { resolveConstructorMethodReturn(it, identity, typeName) }
                if (returns.distinct().size == 1) returns.first() else CrystalTypeResolution.Unknown
            }
            else -> CrystalTypeResolution.Unknown
        }
    }

    fun resolveConstructorMethodReturn(
        method: CrystalMethodDefinition,
        identity: CrystalTypeIdentity,
        typeName: String,
    ): CrystalTypeResolution = if (method.name == "initialize" || method.typeReference?.text == "self" ||
        method in constructorSelfResults[identity].orEmpty()) {
        knownType(constructedTypeName(identity, typeName))
    } else if (CrystalStaticDeclarations.isConstructorHookMethod(method)) {
        resolveHookConstructorReturn(method, identity)
    } else resolveMethodReturn(method)

    private fun resolveHookConstructorReturn(
        method: CrystalMethodDefinition,
        identity: CrystalTypeIdentity,
    ): CrystalTypeResolution {
        // A hook expands in the receiver's lexical context. Do not infer
        // arbitrary calls or relative type names from its unbound template.
        val declared = method.typeReference?.text
        return if (declared != null) {
            val receiver = hierarchy.findExactTypeDeclarations(identity).firstOrNull()
                ?: return CrystalTypeResolution.Unknown
            val parameters = receiver.node.findChildByType(CrystalTypes.TYPE_PARAMETERS)?.getChildren(null)
                .orEmpty().filter { it.elementType == CrystalTypes.CONSTANT }.map { it.text }
            if (parameters.any { Regex("\\b${Regex.escape(it)}\\b").containsMatchIn(declared) }) {
                return CrystalTypeResolution.Unknown
            }
            val parsed = parseTypeSet(declared) as? CrystalTypeResolution.Known ?: return CrystalTypeResolution.Unknown
            val qualified = parsed.types.map { type ->
                val resolved = resolveType(type.name, receiver)
                if (resolved == null && type.name !in setOf("Nil", "String", "Bool", "Char", "Symbol",
                        "Int8", "Int16", "Int32", "Int64", "Int128", "UInt8", "UInt16", "UInt32", "UInt64", "UInt128",
                        "Float32", "Float64")) return CrystalTypeResolution.Unknown
                type.copy(name = resolved?.let { constructedTypeName(it, type.name) } ?: type.name)
            }
            CrystalTypeResolution.Known(qualified)
        } else {
            val body = method.methodBody ?: return CrystalTypeResolution.Unknown
            if (PsiTreeUtil.findChildOfAnyType(body, CrystalReturnStatement::class.java, CrystalBreakStatement::class.java,
                    CrystalNextStatement::class.java, CrystalYieldStatement::class.java, CrystalMacroControl::class.java,
                    CrystalMacroInterpolation::class.java, CrystalBlock::class.java, CrystalProcLiteral::class.java) != null) {
                return CrystalTypeResolution.Unknown
            }
            val expression = body.statementList.children.filterIsInstance<CrystalStatement>()
                .singleOrNull()?.expressionStatement?.expressionList?.singleOrNull()
            val value = expression?.children?.singleOrNull() ?: return CrystalTypeResolution.Unknown
            if (value is CrystalStringExpression || value.node.elementType in setOf(
                    CrystalTypes.TRUE, CrystalTypes.FALSE, CrystalTypes.NIL, CrystalTypes.INTEGER_LITERAL,
                    CrystalTypes.FLOAT_LITERAL, CrystalTypes.CHAR_LITERAL, CrystalTypes.SYMBOL_LITERAL,
                )) resolve(value) else CrystalTypeResolution.Unknown
        }
    }

    private fun constructedTypeName(identity: CrystalTypeIdentity, typeName: String): String =
        identity.qualifiedName + typeName.indexOf('(').takeIf { it >= 0 }?.let { typeName.substring(it) }.orEmpty()

    private fun hasUnmodeledConstructorInput(declaration: CrystalNamedElement): Boolean {
        val stubFlags = de.magynhard.crystal.stubs.CrystalTypeBodyFlags.stubFlagsOrNull(declaration)
        if (stubFlags != null && (stubFlags and (
                de.magynhard.crystal.stubs.CrystalTypeBodyFlags.HAS_BODY_CALL or
                    de.magynhard.crystal.stubs.CrystalTypeBodyFlags.HAS_MACRO_CONTROL
                )) == 0
        ) {
            return false
        }
        val body = when (declaration) {
            is CrystalClassDefinition -> declaration.classBody
            is CrystalStructDefinition -> declaration.classBody
            else -> return true
        } ?: return false
        fun unsupported(element: PsiElement): Boolean = when (element) {
            is CrystalMethodDefinition, is CrystalMacroDefinition -> false
            is CrystalClassDefinition, is CrystalStructDefinition, is CrystalModuleDefinition, is CrystalEnumDefinition -> false
            is CrystalMethodCallExpression, is CrystalBareMethodCallExpression ->
                !de.magynhard.crystal.navigation.CrystalAccessorCoupling.isAccessorMacroCall(element)
            is CrystalVariableReference -> element.node.findChildByType(CrystalTypes.IDENTIFIER) != null
            is CrystalMacroControl, is CrystalMacroInterpolation -> true
            else -> element.children.any(::unsupported)
        }
        return body.children.any(::unsupported)
    }

    private fun recordConstructor(
        identity: CrystalTypeIdentity,
        call: CrystalMethodCallExpression,
    ): CrystalConstructorResolution {
        val file = call.containingFile ?: return CrystalConstructorResolution.Incomplete(identity)
        // A recovered prefix still declares its type name, but cannot prove
        // that later record fields or defaults were parsed completely.
        val parsedCleanly = CachedValuesManager.getCachedValue(file) {
            CachedValueProvider.Result.create(PsiTreeUtil.findChildOfType(file, PsiErrorElement::class.java) == null, file)
        }
        return if (parsedCleanly) CrystalConstructorResolution.Record(identity, call)
            else CrystalConstructorResolution.Incomplete(identity)
    }

    /**
     * Collects non-empty `macro included` / `macro inherited` hooks
     * wherever they fire for [identity]: `macro included` in a directly or
     * transitively included module, or `macro inherited` in a superclass.
     * Such hooks run at type-definition time and can generate constructors
     * that stub indexing never sees, so the implicit zero-argument
     * constructor must not apply. Hooks in the type's own declarations never
     * fire for itself and don't count; `property` and other
     * constructor-less macros never trigger this either.
     */
    private fun constructorHooks(identity: CrystalTypeIdentity): List<CrystalMacroDefinition>? {
        val hooks = mutableListOf<CrystalMacroDefinition>()
        val visited = mutableSetOf<Triple<CrystalTypeIdentity, Boolean, Boolean>>()
        val queue = ArrayDeque<Triple<CrystalTypeIdentity, Boolean, Boolean>>()
        queue.add(Triple(identity, false, false))
        while (queue.isNotEmpty()) {
            val exposure = queue.removeFirst()
            val (current, viaInclude, inheritedExposure) = exposure
            if (!visited.add(exposure)) continue
            for (declaration in hierarchy.findExactTypeDeclarations(current)) {
                val stubFlags = de.magynhard.crystal.stubs.CrystalTypeBodyFlags.stubFlagsOrNull(declaration)
                if (stubFlags != null && (stubFlags and (
                        de.magynhard.crystal.stubs.CrystalTypeBodyFlags.HAS_INCLUDE or
                            de.magynhard.crystal.stubs.CrystalTypeBodyFlags.HAS_SUPERCLASS or
                            de.magynhard.crystal.stubs.CrystalTypeBodyFlags.HAS_MACRO_DEF
                        )) == 0
                ) {
                    continue
                }
                val body = when (declaration) {
                    is CrystalClassDefinition -> declaration.classBody
                    is CrystalStructDefinition -> declaration.classBody
                    is CrystalModuleDefinition -> declaration.classBody
                    else -> null
                } ?: continue
                // Own hooks never fire for the type itself — only inherited
                // hooks (superclass chain) and included hooks (include edges).
                val relevantHookNames = if (viaInclude) {
                    setOf("included")
                } else if (current != identity) {
                    setOf("inherited")
                } else {
                    emptySet()
                }
                val relevantHooks = body.macroDefinitionList.filter { macro ->
                    macro.name in relevantHookNames && !macro.macroBody?.text.isNullOrBlank()
                }
                // An included hook can itself install a later inherited hook.
                // Do not replay its original constructors for that subclass.
                if (inheritedExposure && relevantHooks.any {
                        Regex("\\bmacro\\s+inherited\\b").containsMatchIn(it.macroBody?.text.orEmpty())
                    }) return null
                hooks.addAll(relevantHooks)
                if (!viaInclude) {
                    val superclass = when (declaration) {
                        is CrystalClassDefinition -> declaration.superclassClause?.typeReference
                        is CrystalStructDefinition -> declaration.superclassClause?.typeReference
                        else -> null
                    }?.text?.trim()?.takeIf { it.isNotEmpty() }?.let { resolveType(it, declaration) }
                    if (superclass != null) queue.add(Triple(superclass, false, true))
                }
                for (include in body.includeStatementList) {
                    val target = include.typeReference?.text?.trim()?.takeIf { it.isNotEmpty() }?.let {
                        resolveType(it, include)
                    } ?: continue
                    queue.add(Triple(target, true, inheritedExposure))
                }
            }
        }
        return hooks.distinct()
    }

    private fun resolveUncached(element: PsiElement): CrystalTypeResolution {
        if (element is CrystalBareArgument) {
            val valueChildren = bareArgumentTernaryChildren(element)
            val ternary = findTernaryIndices(valueChildren)
            if (ternary != null &&
                ternary.second - ternary.first == 2 &&
                valueChildren.lastIndex - ternary.second == 1 &&
                valueChildren.subList(0, ternary.first).none { it.node.elementType == CrystalTypes.ASSIGN }
            ) {
                val trueExpression = valueChildren[ternary.first + 1]
                val falseExpression = valueChildren[ternary.second + 1]
                return mergeKnown(listOf(resolve(trueExpression), resolve(falseExpression)))
            }
            if (valueChildren.size > 1 &&
                valueChildren.first().node.elementType !in setOf(CrystalTypes.STAR, CrystalTypes.DOUBLE_STAR, CrystalTypes.AMPERSAND) &&
                valueChildren.none { it.node.elementType == CrystalTypes.ASSIGN || it.node.elementType == CrystalTypes.COLON }
            ) {
                return resolveExpressionChildren(valueChildren, element)
            }
            return firstExpressionChild(element)?.let(::resolve) ?: CrystalTypeResolution.Unknown
        }
        if (element is CrystalStatement) return resolveStatement(element)
        if (element is CrystalExpressionStatement) {
            return element.nestedAssignment?.let(::resolve)
                ?: element.nestedIndexedAssignment?.let(::resolve)
                ?: element.expressionList.lastOrNull()?.let(::resolve)
                ?: knownType("Nil")
        }
        if (element is CrystalAssignment) return resolve(assignmentRhs(element)
            ?: return CrystalTypeResolution.Unknown)
        if (element is CrystalIndexedAssignment) return resolveIndexedAssignmentValue(element)
        if (element is CrystalNestedIndexedAssignment) return resolveNestedIndexedAssignmentValue(element)
        if (element is CrystalMultiAssignment) return resolveMultiAssignmentValue(element)
        if (element is CrystalReturnStatement) return resolveAbruptValues(element.valueElements())

        when (element.node?.elementType) {
            CrystalTypes.INTEGER_LITERAL -> return resolveInteger(element.text)
            CrystalTypes.FLOAT_LITERAL -> return resolveFloat(element.text)
            CrystalTypes.STRING_LITERAL -> return knownType("String")
            // v12 heredoc header marker: the in-list argument expression is the
            // raw opener token; the string body lives in the trailing bodies node.
            CrystalTypes.HEREDOC_START -> return knownType("String")
            CrystalTypes.CHAR_LITERAL -> return knownType("Char")
            CrystalTypes.SYMBOL_LITERAL -> return knownType("Symbol")
            CrystalTypes.TRUE, CrystalTypes.FALSE -> return knownType("Bool")
            CrystalTypes.NIL -> return knownType("Nil")
        }

        return when (element) {
            is CrystalStringExpression, is CrystalHeredocLiteral, is CrystalCommandExpression -> knownType("String")
            is CrystalOperatorSymbol -> knownType("Symbol")
            is CrystalRegexExpression -> knownType("Regex")
            is CrystalSymbolStringExpression -> knownType("Symbol")
            is CrystalSizeofExpression, is CrystalInstanceSizeofExpression,
            is CrystalAlignofExpression, is CrystalInstanceAlignofExpression,
            is CrystalOffsetofExpression -> knownType("Int32")
            is CrystalArrayLiteral -> resolveArray(element)
            is CrystalHashLiteral -> resolveHash(element)
            is CrystalTupleLiteral -> resolveTuple(element)
            is CrystalPercentLiteral -> resolvePercentLiteral(element)
            is CrystalIfStatement -> resolveIf(element)
            is CrystalUnlessStatement -> resolveUnless(element)
            is CrystalCaseStatement -> resolveCase(element)
            is CrystalBeginStatement -> resolveBegin(element)
            is CrystalVariableReference -> {
                val variable = resolveVariableValue(element.text, element)
                if (variable is VariableState.Bound || isLocalVariableOrParameter(element)) {
                    variable.result
                } else {
                    resolveUnqualifiedCall(element.text, element)
                }
            }
            is CrystalInstanceVarAccess, is CrystalClassVarAccess -> resolveVariableValue(element.text, element).result
            is CrystalMethodCallExpression -> resolveUnqualifiedCall(methodName(element), element)
            is CrystalBareMethodCallExpression -> resolveUnqualifiedCall(methodName(element), element)
            is CrystalGroupedExpression -> resolveGroupedExpression(element)
            is CrystalExpression -> resolveExpression(element)
            else -> CrystalTypeResolution.Unknown
        }
    }

    private fun resolveStatement(statement: CrystalStatement): CrystalTypeResolution = when {
        statement.assignment != null -> resolve(statement.assignment!!)
        statement.indexedAssignment != null -> resolveIndexedAssignmentValue(statement.indexedAssignment!!)
        statement.multiAssignment != null -> resolve(statement.multiAssignment!!)
        statement.expressionStatement != null -> resolve(statement.expressionStatement!!)
        statement.ifStatement != null -> resolve(statement.ifStatement!!)
        statement.unlessStatement != null -> resolve(statement.unlessStatement!!)
        statement.beginStatement != null -> resolveBegin(statement.beginStatement!!)
        statement.returnStatement != null -> resolve(statement.returnStatement!!)
        statement.yieldStatement != null || statement.withYieldStatement != null -> CrystalTypeResolution.Unknown
        else -> knownType("Nil")
    }

    private fun resolveGroupedExpression(element: CrystalGroupedExpression): CrystalTypeResolution {
        if (element.node.findChildByType(CrystalTypes.SEMICOLON) != null) return CrystalTypeResolution.Unknown
        val expressions = element.expressionList
        if (expressions.size == 1 && element.node.findChildByType(CrystalTypes.ASSIGN) == null) {
            return applyPostfixModifier(resolve(expressions.single()), element.postfixModifier)
        }
        if (expressions.size == 2) {
            val assignOp = element.node.getChildren(null).singleOrNull { it.elementType in COMPOUND_ASSIGN_OPERATOR_TYPES }
                ?: return CrystalTypeResolution.Unknown
            val lhsType = resolve(expressions[0]) as? CrystalTypeResolution.Known
                ?: return CrystalTypeResolution.Unknown
            val compound = resolveCompoundOperatorValue(lhsType, expressions[1], assignOp.elementType)
            return applyPostfixModifier(compound, element.postfixModifier)
        }
        return CrystalTypeResolution.Unknown
    }

    private fun applyPostfixModifier(
        value: CrystalTypeResolution,
        postfix: CrystalPostfixModifier?,
    ): CrystalTypeResolution {
        if (value !is CrystalTypeResolution.Known) return CrystalTypeResolution.Unknown
        if (postfix == null) return value
        return if (postfix.node.findChildByType(CrystalTypes.RESCUE) != null) {
            mergeKnown(listOf(value, resolve(postfix.conditionElement())))
        } else {
            mergeKnown(listOf(value, knownType("Nil")))
        }
    }

    private fun resolveIndexedAssignmentValue(assignment: CrystalIndexedAssignment): CrystalTypeResolution {
        val evaluation = assignment.evaluationComponents()
        val value = if (evaluation.compound) {
            resolveCompoundIndexedNodeValue(assignment, evaluation.rhs)
        } else {
            evaluation.rhs?.let(::resolve) ?: CrystalTypeResolution.Unknown
        }
        return applyPostfixModifier(value, assignment.postfixModifier)
    }

    private fun resolveNestedIndexedAssignmentValue(assignment: CrystalNestedIndexedAssignment): CrystalTypeResolution {
        val rhs: PsiElement? = assignment.indexedAssignment ?: assignment.nestedAssignment ?: assignment.expression
        val isPlainAssign = assignment.node.findChildByType(CrystalTypes.ASSIGN) != null
        return if (isPlainAssign) {
            rhs?.let(::resolve) ?: CrystalTypeResolution.Unknown
        } else {
            resolveCompoundIndexedNodeValue(assignment, rhs)
        }
    }

    private fun resolveCompoundIndexedNodeValue(
        assignment: PsiElement,
        rhs: PsiElement?,
    ): CrystalTypeResolution {
        if (rhs == null) return CrystalTypeResolution.Unknown
        val children = significantChildren(assignment)
        val assignOpIndex = children.indexOfFirst { it.node.elementType in COMPOUND_ASSIGN_OPERATOR_TYPES }
        if (assignOpIndex <= 0) return CrystalTypeResolution.Unknown
        val targetChildren = children.take(assignOpIndex)
        val elementType = indexedReadResolution(targetChildren) as? CrystalTypeResolution.Known
            ?: return CrystalTypeResolution.Unknown
        return resolveCompoundOperatorValue(elementType, rhs, children[assignOpIndex].node.elementType)
    }

    private fun resolveCompoundOperatorValue(
        elementType: CrystalTypeResolution.Known,
        rhs: PsiElement,
        operatorType: IElementType,
    ): CrystalTypeResolution {
        val rhsType = resolve(rhs) as? CrystalTypeResolution.Known ?: return CrystalTypeResolution.Unknown
        if (operatorType == CrystalTypes.OR_OR_ASSIGN) {
            // `target[i] ||= rhs` expands to `target[i]? || (target[i] = rhs)`.
            val nonNilElement = elementType.types.filterNot { it.name == "Nil" }
            if (nonNilElement.isEmpty()) return rhsType
            return mergeKnown(listOf(CrystalTypeResolution.Known(nonNilElement), rhsType))
        }
        if (operatorType == CrystalTypes.AND_AND_ASSIGN) {
            // `target[i] &&= rhs` uses `target[i]?`, so missing/falsy yields `Nil`
            // (or `Bool` when the element can be `Bool`). Keep `Nil` last to match
            // Crystal's canonical `T | Nil` union order.
            val parts = mutableListOf<CrystalTypeResolution>(rhsType)
            if (elementType.types.any { it.name == "Bool" }) {
                parts.add(knownType("Bool"))
            }
            parts.add(knownType("Nil"))
            return mergeKnown(parts)
        }
        val opMethod = compoundAssignOperatorMethodName(operatorType) ?: return CrystalTypeResolution.Unknown
        val dispatched = dispatchBinaryOperator(elementType, rhsType, opMethod, rhs)
        if (dispatched is CrystalTypeResolution.Known) return dispatched
        if (opMethod == "+" &&
            elementType.types.singleOrNull()?.name == "String" &&
            rhsType.types.singleOrNull()?.name == "String"
        ) {
            return knownType("String")
        }
        return CrystalTypeResolution.Unknown
    }

    private fun compoundAssignOperatorMethodName(operatorType: IElementType): String? = when (operatorType) {
        CrystalTypes.PLUS_ASSIGN -> "+"
        CrystalTypes.MINUS_ASSIGN -> "-"
        CrystalTypes.STAR_ASSIGN -> "*"
        CrystalTypes.SLASH_ASSIGN -> "/"
        CrystalTypes.DOUBLE_SLASH_ASSIGN -> "//"
        CrystalTypes.PERCENT_ASSIGN -> "%"
        CrystalTypes.DOUBLE_STAR_ASSIGN -> "**"
        CrystalTypes.WRAP_PLUS_ASSIGN -> "&+"
        CrystalTypes.WRAP_MINUS_ASSIGN -> "&-"
        CrystalTypes.WRAP_STAR_ASSIGN -> "&*"
        CrystalTypes.WRAP_DOUBLE_STAR_ASSIGN -> "&**"
        CrystalTypes.LSHIFT_ASSIGN -> "<<"
        CrystalTypes.RSHIFT_ASSIGN -> ">>"
        CrystalTypes.AMPERSAND_ASSIGN -> "&"
        CrystalTypes.PIPE_ASSIGN -> "|"
        CrystalTypes.CARET_ASSIGN -> "^"
        else -> null
    }

    /**
     * A multi-assignment evaluates to its last target's assigned value
     * (verified against the compiler: `x, y = [1, "s"]` is
     * `(Int32 | String)`, `x, *y = [1, "s"]` is `Array(Int32 | String)`).
     */
    private fun resolveMultiAssignmentValue(multi: CrystalMultiAssignment): CrystalTypeResolution {
        val targets = multi.multiAssignTargetList
        if (targets.isEmpty()) return CrystalTypeResolution.Unknown
        val lastIndex = targets.size - 1
        val isSplat = CrystalPsiUtils.multiAssignTargetLocal(targets.last())?.second == true
        return resolveMultiTargetType(multi, lastIndex to isSplat) ?: CrystalTypeResolution.Unknown
    }

    /**
     * `Int64[]` and `Int64[1, 2, 3]` invoke the `Number#[]` class macro
     * (`macro [](*nums)` in stdlib number.cr), which builds `Array(self)` with
     * every element cast to the receiver type — including zero arguments
     * (spec/std/number_spec.cr:398). Receivers inside the Number family with an
     * exact constant type root therefore resolve to `Array(<receiver>)`.
     * `Slice[...]` and `StaticArray[...]` invoke their own stdlib `[]` macros
     * over the union of the argument types (see [sliceFamilyResolution]).
     * Everything else (variable receivers, non-family types with their own
     * `def self.[]`, unresolvable roots) stays Unknown.
     */
    private fun bracketCallResolution(children: List<PsiElement>): CrystalTypeResolution? {
        val flat = CrystalPsiUtils.flattenBracketAccess(children)
        if (flat.lastOrNull()?.node?.elementType != CrystalTypes.RBRACKET) return null
        val openIndex = flat.indexOfLast { it.node.elementType == CrystalTypes.LBRACKET }
        if (openIndex < 0) return null
        val receiverElements = flat.take(openIndex)
        val root = CrystalReceiverExpression.extractExactConstantTypeRoot(receiverElements) ?: return null
        val identity = resolveTypeIdentity(root, receiverElements.first())?.toShared() ?: return null
        if (hierarchy.reachesSuperclassName(identity, "Number")) {
            return knownType("Array(${identity.qualifiedName})")
        }
        return sliceFamilyResolution(identity, flat)
    }

    /**
     * `Slice[1, 2]` and `StaticArray[1, 2]` invoke the stdlib `[]` macros
     * (`macro [](*args, read_only = false)` in slice.cr,
     * `macro [](*args)` in static_array.cr), which build the container from
     * the union of the argument types: `Slice(typeof(args...))` and
     * `StaticArray(typeof(args...), args.size)`. Every positional argument
     * must resolve to a known type; the `read_only:` option (Slice only) is
     * skipped as an option, not an element. Any other named argument, splat,
     * block pass, `out`, unknown argument, or empty call stays Unknown — as do
     * receivers that are not exactly `Slice`/`StaticArray`. The union is
     * sorted to match the compiler's canonical order.
     */
    private fun sliceFamilyResolution(
        identity: CrystalTypeIdentity,
        flat: List<PsiElement>,
    ): CrystalTypeResolution? {
        val family = identity.qualifiedName
        if (family != "Slice" && family != "StaticArray") return null
        val args = flat.filterIsInstance<CrystalArgumentList>().singleOrNull()?.argumentList.orEmpty()
        val elementNames = mutableListOf<String>()
        var elementCount = 0
        for (arg in args) {
            val label = CrystalPsiCallArguments.getNamedLabel(arg)
            if (label != null) {
                // Only the Slice `read_only:` option is allowed through (and
                // contributes no element); any other named argument — and any
                // named argument to StaticArray — leaves the type Unknown.
                if (family != "Slice" || label != "read_only") return null
                continue
            }
            if (isNonPositionalBracketArgument(arg)) return null
            val expression = arg.expression ?: return null
            val known = resolve(expression) as? CrystalTypeResolution.Known ?: return null
            elementNames.addAll(known.types.map { it.name })
            elementCount++
        }
        if (elementCount == 0) return null
        val union = elementNames.distinct().sorted().joinToString(" | ")
        if (union.isEmpty()) return null
        return knownType(
            if (family == "Slice") "Slice($union)"
            else "StaticArray($union, $elementCount)"
        )
    }

    /** Splat, double-splat, block-pass, and `out` arguments have no element type. */
    private fun isNonPositionalBracketArgument(arg: CrystalArgument): Boolean {
        return when (arg.node.getChildren(null).firstOrNull()?.elementType) {
            CrystalTypes.STAR, CrystalTypes.DOUBLE_STAR,
            CrystalTypes.AMPERSAND, CrystalTypes.OUT -> true
            else -> false
        }
    }

    /**
     * Index reads on a value receiver: `lines[index]`, `lines[index]?`, and
     * chains (`matrix[row][col]`). The element type comes from the receiver's
     * collection type — `Array(T)`/`Slice(T)`/`StaticArray(T, N)` yield `T`,
     * `Hash(K, V)` yields `V`, `String` yields `Char` for a single index, and
     * `Tuple(...)` yields the literal-indexed element (or the union of every
     * element for a dynamic index). A range or multi-argument index yields the
     * container again (`arr[1..2]` is an `Array`), and `[]?` adds `Nil` to the
     * element. Returns null when [children] is not an index read or the
     * receiver is not a supported collection, so the caller's fallback stays in
     * charge.
     */
    private fun indexedReadResolution(children: List<PsiElement>): CrystalTypeResolution? {
        val flat = CrystalPsiUtils.flattenBracketAccess(children)
        val firstBracket = flat.indexOfFirst { it.node.elementType == CrystalTypes.LBRACKET }
        if (firstBracket <= 0) return null
        val receiver = resolveIndexedReceiver(flat.take(firstBracket)) ?: return null
        var current: CrystalTypeResolution = receiver
        var index = firstBracket
        var sawBracket = false
        while (index < flat.size) {
            when (flat[index].node.elementType) {
                CrystalTypes.LBRACKET -> {
                    if (index + 2 >= flat.size) return null
                    val arguments = flat[index + 1] as? CrystalArgumentList ?: return null
                    if (flat[index + 2].node.elementType != CrystalTypes.RBRACKET) return null
                    current = indexedElementResolution(current, arguments) ?: return null
                    sawBracket = true
                    index += 3
                }
                CrystalTypes.QUESTION -> {
                    if (!sawBracket) return null
                    current = mergeKnown(listOf(current, knownType("Nil")))
                    index += 1
                }
                else -> return null
            }
        }
        return current.takeIf { sawBracket }
    }

    private fun resolveIndexedReceiver(elements: List<PsiElement>): CrystalTypeResolution? {
        if (elements.isEmpty()) return null
        if (elements.any { it is CrystalDotCallAccess }) {
            return resolvePostfix(elements, elements.first())
        }
        val single = elements.singleOrNull() ?: return null
        if (single.node.elementType == CrystalTypes.IDENTIFIER) {
            return resolveVariableValue(single.text, single).result
        }
        return resolve(single)
    }

    private fun indexedElementResolution(
        container: CrystalTypeResolution,
        arguments: CrystalArgumentList,
    ): CrystalTypeResolution? {
        val known = container as? CrystalTypeResolution.Known ?: return null
        val argumentList = arguments.argumentList
        val indexExpression = argumentList.singleOrNull()?.expression
        val isRange = indexExpression != null && (
            indexExpression.node.findChildByType(CrystalTypes.DOTDOT) != null ||
                indexExpression.node.findChildByType(CrystalTypes.DOTDOTDOT) != null
            )
        if (argumentList.size != 1 || isRange) {
            // Dispatch range and multi-argument `[]` reads through exact
            // annotated overload returns before falling back to compiler-proven
            // container fast paths (`Array`, `Slice`, `String`). Unknown or
            // unsupported containers (such as `StaticArray[0..1]`) stay Unknown.
            resolveCall(known.types.map { it.name }, "[]", false, arguments)
                .let { it as? CrystalTypeResolution.Known }
                ?.takeIf { it.types.isNotEmpty() }
                ?.let { return it }
            val sliceResults = known.types.mapNotNull { resolved ->
                nonElementIndexedType(resolved.name)
            }
            if (sliceResults.size == known.types.size && sliceResults.isNotEmpty()) {
                return mergeKnown(sliceResults)
            }
            return CrystalTypeResolution.Unknown
        }
        val literalIndex = indexExpression?.text?.trim()?.toIntOrNull()
        val indexTypeNames = indexExpression?.let { expr ->
            (resolve(expr) as? CrystalTypeResolution.Known)?.types?.map { it.name }?.toSet()
        }.orEmpty()
        var outOfBoundsTuple = false
        val elements = known.types.mapNotNull { resolved ->
            val (base, args) = CrystalTypeText.genericBaseAndArguments(resolved.name) ?: return@mapNotNull null
            if (base == "Tuple" && literalIndex != null && args.isNotEmpty()) {
                val resolvedIdx = if (literalIndex < 0) args.size + literalIndex else literalIndex
                if (resolvedIdx !in args.indices) {
                    outOfBoundsTuple = true
                    return@mapNotNull null
                }
            }
            indexedElementType(resolved.name, literalIndex, indexTypeNames)
        }
        if (outOfBoundsTuple && elements.isEmpty()) {
            return CrystalTypeResolution.Unknown
        }
        if (elements.isEmpty()) {
            // Custom collections (`def [](...)`) and collection families the
            // name table does not know (`Deque(T)`, the `Indexable` modules)
            // resolve through the shared exact call resolver, so the element is
            // the applicable overload's return annotation instead of a
            // name-only guess.
            return resolveCall(known.types.map { it.name }, "[]", false, arguments)
                .let { it as? CrystalTypeResolution.Known }
                ?.takeIf { it.types.isNotEmpty() }
        }
        return mergeKnown(elements)
    }

    private fun nonElementIndexedType(typeName: String): CrystalTypeResolution? {
        val (base, _) = CrystalTypeText.genericBaseAndArguments(typeName) ?: return null
        return when (base) {
            "Array", "Slice", "String" -> knownType(typeName)
            else -> null
        }
    }

    private fun indexedElementType(
        typeName: String,
        literalIndex: Int?,
        indexTypeNames: Set<String> = emptySet(),
    ): CrystalTypeResolution? {
        val (base, arguments) = CrystalTypeText.genericBaseAndArguments(typeName) ?: return null
        return when (base) {
            "Array", "Slice", "StaticArray" -> arguments.firstOrNull()?.let(::parseTypeSet)
            "Hash" -> arguments.getOrNull(1)?.let(::parseTypeSet)
            "String" -> {
                val hasSubstringIndex = indexTypeNames.any { it == "Regex" || it == "String" }
                val hasCharIndex = indexTypeNames.any { it != "Regex" && it != "String" }
                when {
                    hasSubstringIndex && hasCharIndex -> mergeKnown(listOf(knownType("Char"), knownType("String")))
                    hasSubstringIndex -> knownType("String")
                    else -> knownType("Char")
                }
            }
            "Tuple" -> {
                if (arguments.isEmpty()) return null
                if (literalIndex == null) {
                    mergeKnown(arguments.map(::parseTypeSet))
                } else {
                    val resolvedIndex = if (literalIndex < 0) arguments.size + literalIndex else literalIndex
                    arguments.getOrNull(resolvedIndex)?.let(::parseTypeSet)
                }
            }
            else -> null
        }
    }

    /** True for the tight `?` of the nil-safe index postfix (`lines[i]?`). */
    private fun isNilSafeIndexQuestion(children: List<PsiElement>, question: PsiElement): Boolean {
        val index = children.indexOfFirst { it === question }
        if (index <= 0) return false
        val previous = children[index - 1]
        return previous.node.elementType == CrystalTypes.RBRACKET &&
            previous.textRange.endOffset == question.textRange.startOffset
    }

    private fun resolveExpression(expression: CrystalExpression): CrystalTypeResolution {
        return resolveExpressionChildren(significantChildren(expression), expression)
    }

    private fun resolveExpressionChildren(
        children: List<PsiElement>,
        callContext: PsiElement
    ): CrystalTypeResolution {
        // A tight `?` directly after `]` is the nil-safe index postfix
        // (`lines[i]?`), not a ternary question; it belongs to the index-read
        // resolution below. A spaced `?` (or one without a preceding bracket)
        // keeps the ternary reading.
        val question = children.indexOfFirst { child ->
            child.node.elementType == CrystalTypes.QUESTION && !isNilSafeIndexQuestion(children, child)
        }
        if (question >= 0) {
            val colon = children.indexOfFirst { it.node.elementType == CrystalTypes.COLON }
            if (colon <= question) return CrystalTypeResolution.Unknown
            val trueExpression = children.getOrNull(question + 1) ?: return CrystalTypeResolution.Unknown
            val falseExpression = children.getOrNull(colon + 1) ?: return CrystalTypeResolution.Unknown
            return mergeKnown(listOf(resolve(trueExpression), resolve(falseExpression)))
        }
        if (children.any {
                it.node.elementType == CrystalTypes.DOTDOT || it.node.elementType == CrystalTypes.DOTDOTDOT
            }) {
            return knownType("Range")
        }
        // Binary operators must bind their postfix chains to each side's own
        // operand BEFORE any operator dispatch happens. Previously any
        // dot-call access anywhere in the expression made the whole expression
        // a postfix chain (the DOT access took priority over the operator),
        // leaving the operator in the middle dangling — the operand on the
        // other side of `Time.utc - date.to_utc` was silently assigned to the
        // left-side receiver and the expression degraded to Unknown/false call
        // counting.
        val segments = segmentFlatBinary(children) ?: return CrystalTypeResolution.Unknown
        if (segments.size == 1) {
            val operand = segments.single()
            if (operand.any { it is CrystalDotCallAccess }) return resolvePostfix(operand, callContext)
            bracketCallResolution(operand)?.let { return it }
            indexedReadResolution(operand)?.let { return it }
            return operand.firstOrNull()?.let(::resolve) ?: knownType("Nil")
        }
        return resolveFlattenedBinary(segments)
    }

    private fun isOperandSegmentType(elementType: IElementType?): Boolean = elementType in BINARY_OPERATOR_TYPES

    /**
     * Splits the flat PSI children of an expression into an alternating chain
     * of operand segments and operator tokens: element 0 is operand0, element
     * 1 is operator0, element 2 is operand1, and so on. A postfix chain (dot
     * calls, index brackets, nil-safe questions) belongs to the operand it
     * follows. Malformed shapes (leading/trailing operator, two operators in
     * a row) return null — the resolution stays honest instead of guessing.
     */
    private fun segmentFlatBinary(children: List<PsiElement>): List<List<PsiElement>>? {
        val items = ArrayList<List<PsiElement>>()
        var operand = ArrayList<PsiElement>()
        for (child in children) {
            if (child.node.elementType in BINARY_OPERATOR_TYPES) {
                // Binary position requires an operand on both sides (`a + b`);
                // a leading, doubled, or trailing operator cannot be resolved
                // through the flattened caller model — the PEG grammar binds
                // prefixed MINUS as unary elsewhere.
                if (operand.isEmpty()) return null
                items.add(operand)
                items.add(listOf(child))
                operand = ArrayList()
            } else {
                operand.add(child)
            }
        }
        if (operand.isEmpty()) return null
        if (items.isEmpty()) {
            // A plain operand without any operator: the caller's single-operand
            // fallback covers postfix/bracket resolution.
            items.add(operand)
            return items
        }
        items.add(operand)
        return items
    }

    private fun binaryOperatorPrecedence(operatorType: IElementType): Int = when (operatorType) {
        CrystalTypes.OR_OR -> 0
        CrystalTypes.AND_AND -> 1
        CrystalTypes.PIPE, CrystalTypes.CARET -> 2
        CrystalTypes.EQ, CrystalTypes.NEQ, CrystalTypes.LTE, CrystalTypes.LT,
        CrystalTypes.GT, CrystalTypes.GTE, CrystalTypes.SPACESHIP,
        CrystalTypes.CASE_EQ, CrystalTypes.MATCH_OP, CrystalTypes.BANG_TILDE,
        -> 3
        CrystalTypes.AMPERSAND -> 4
        CrystalTypes.LSHIFT, CrystalTypes.RSHIFT -> 5
        CrystalTypes.PLUS, CrystalTypes.MINUS, CrystalTypes.WRAP_PLUS, CrystalTypes.WRAP_MINUS -> 6
        CrystalTypes.STAR, CrystalTypes.SLASH, CrystalTypes.DOUBLE_SLASH,
        CrystalTypes.PERCENT, CrystalTypes.WRAP_STAR,
        -> 7
        CrystalTypes.DOUBLE_STAR, CrystalTypes.WRAP_DOUBLE_STAR -> 8
        else -> -1
    }

    /**
     * Pratt-style evaluation of the segmented chain. postfix chains bind to
     * their own operand BEFORE any operator dispatch happened
     * (`Time.utc - date.to_utc` never misshapes `to_utc` into the receiver of
     * the whole chain). `&&`/`||` keep the existing lazy truthiness
     * semantics; over-loadable arithmetic/bitwise operators dispatch through
     * [dispatchBinaryOperator] with the exact receiver/argument types.
     */
    private fun resolveFlattenedBinary(chain: List<List<PsiElement>>): CrystalTypeResolution =
        resolveBinaryPrecedenceLevel(chain, intArrayOf(0), 0)

    /** precedence-driven recursive descent over the flattened chain. */
    private fun resolveBinaryPrecedenceLevel(
        chain: List<List<PsiElement>>,
        cursor: IntArray,
        minPrecedence: Int
    ): CrystalTypeResolution {
        var left = resolveFlattenedOperand(chain[cursor[0]].also { cursor[0] += 1 })
        while (cursor[0] < chain.size) {
            val operatorPsi = chain[cursor[0]].singleOrNull()
                ?: return CrystalTypeResolution.Unknown
            val operator = operatorPsi.node.elementType
            val precedence = binaryOperatorPrecedence(operator)
            if (precedence < minPrecedence) return left
            cursor[0] += 1
            left = when (operator) {
                CrystalTypes.AND_AND, CrystalTypes.OR_OR -> {
                    val leftIndex = cursor[0] - 2
                    val rightIndex = cursor[0]
                    resolveLogicalFlattened(chain, leftIndex, rightIndex, operator == CrystalTypes.AND_AND)
                        .also { cursor[0] += 1 }
                }
                CrystalTypes.EQ, CrystalTypes.NEQ, CrystalTypes.LTE, CrystalTypes.LT,
                CrystalTypes.GT, CrystalTypes.GTE, CrystalTypes.CASE_EQ,
                -> {
                    // Equality/comparison operators are language constructs,
                    // not over-loadable method dispatch: consume the right
                    // operand at this level (left-assoc) and report Bool like
                    // the existing precedence lanes did.
                    resolveFlattenedOperand(chain[cursor[0]].also { cursor[0] += 1 })
                    knownType("Bool")
                }
                CrystalTypes.SPACESHIP, CrystalTypes.MATCH_OP, CrystalTypes.BANG_TILDE,
                -> {
                    // `<=>`, `=~`, and `!~` are ordinary methods with arbitrary
                    // return types (`String#=~` is `Int32 | Nil`), so dispatch
                    // through the exact overload resolver instead of guessing a
                    // boolean. An unannotated or ambiguous overload stays
                    // Unknown.
                    val right = resolveBinaryPrecedenceLevel(chain, cursor, precedence + 1)
                    val leftKnown = left as? CrystalTypeResolution.Known
                        ?: return CrystalTypeResolution.Unknown
                    val rightKnown = right as? CrystalTypeResolution.Known
                        ?: return CrystalTypeResolution.Unknown
                    val method = operatorMethodName(operator) ?: return CrystalTypeResolution.Unknown
                    val result = dispatchBinaryOperator(leftKnown, rightKnown, method, operatorPsi)
                    if (result is CrystalTypeResolution.Unknown) return CrystalTypeResolution.Unknown
                    result
                }
                else -> {
                    val right = resolveBinaryPrecedenceLevel(chain, cursor, precedence + 1)
                    if (right is CrystalTypeResolution.Unknown) return CrystalTypeResolution.Unknown
                    val leftKnown = left as? CrystalTypeResolution.Known
                        ?: return CrystalTypeResolution.Unknown
                    val rightKnown = right as? CrystalTypeResolution.Known
                        ?: return CrystalTypeResolution.Unknown
                    val result = dispatchBinaryOperator(
                        leftKnown,
                        rightKnown,
                        operatorMethodName(operator) ?: return CrystalTypeResolution.Unknown,
                        operatorPsi,
                    )
                    if (result is CrystalTypeResolution.Unknown) return CrystalTypeResolution.Unknown
                    result
                }
            }
        }
        return left
    }

    /**
     * Lazy `&&`/`||` on flattened operands: mirrors [resolveLogical]'s
     * truthiness semantics but resolves each side through the operand's own
     * postfix chain instead of a bare element.
     */
    private fun resolveLogicalFlattened(
        chain: List<List<PsiElement>>,
        leftIndex: Int,
        rightIndex: Int,
        andOperator: Boolean
    ): CrystalTypeResolution {
        // Token-level truthiness first: literal `false`/`nil`/`true` operands
        // keep the deterministic branch selection of [truthiness] instead of
        // becoming MIXED through their Bool/Nil value types.
        val normalizedElement = CrystalReceiverExpression.normalize(chain[leftIndex].first())
        val tokenTruthiness = when (normalizedElement.node.elementType) {
            CrystalTypes.TRUE -> Truthiness.ALWAYS_TRUTHY
            CrystalTypes.FALSE, CrystalTypes.NIL -> Truthiness.ALWAYS_FALSY
            else -> null
        }
        val left = resolveFlattenedOperand(chain[leftIndex])
        val leftKnown = left as? CrystalTypeResolution.Known
        val truthiness = tokenTruthiness ?: run {
            val known = leftKnown ?: return CrystalTypeResolution.Unknown
            val canBeFalsy = leftKnown.types.any { it.name == "Nil" || it.name == "Bool" }
            val canBeTruthy = leftKnown.types.any { it.name != "Nil" }
            when {
                canBeFalsy && canBeTruthy -> Truthiness.MIXED
                canBeFalsy -> Truthiness.ALWAYS_FALSY
                else -> Truthiness.ALWAYS_TRUTHY
            }
        }
        val right by lazy { resolveFlattenedOperand(chain[rightIndex]) }
        return when (truthiness) {
            Truthiness.ALWAYS_TRUTHY -> if (andOperator) right else left
            Truthiness.ALWAYS_FALSY -> if (andOperator) left else right
            Truthiness.MIXED -> {
                val known = leftKnown ?: return CrystalTypeResolution.Unknown
                val returnedLeft = known.types.filter { type ->
                    if (andOperator) type.name == "Nil" || type.name == "Bool"
                    else type.name != "Nil"
                }
                val rightReachable = known.types.any {
                    it.name == "Bool" || if (andOperator) it.name != "Nil" else it.name == "Nil"
                }
                mergeKnown(listOfNotNull(
                    returnedLeft.takeIf { it.isNotEmpty() }?.let(CrystalTypeResolution::Known),
                    right.takeIf { rightReachable }
                ))
            }
        }
    }

    private fun resolveFlattenedOperand(elements: List<PsiElement>): CrystalTypeResolution {
        if (elements.isEmpty()) return CrystalTypeResolution.Unknown
        if (elements.any { it is CrystalDotCallAccess }) {
            var context: PsiElement = elements.first()
            return resolvePostfix(elements, context)
        }
        bracketCallResolution(elements)?.let { return it }
        indexedReadResolution(elements)?.let { return it }
        return elements.firstOrNull()?.let(::resolve) ?: CrystalTypeResolution.Unknown
    }

    /**
     * Overload dispatch for over-loadable binary operators: `left op right`
     * binds exactly like `left.op(right)` — the left operand type is the
     * receiver, applicable overloads are those whose annotated parameter
     * type set intersects the right operand's type set, and the merged
     * return annotations decide the result. Unannotated or unknown parameter
     * returns keep the verdict honest (Unknown); hardcoding `Time` (or any
     * other family) is never needed.
     */
    private fun dispatchBinaryOperator(
        left: CrystalTypeResolution.Known,
        right: CrystalTypeResolution.Known,
        methodName: String,
        position: PsiElement,
    ): CrystalTypeResolution {
        val rightNames = right.types.map { it.name }.toSet()
        val leftNames = left.types.map { it.name }.toSet()
        // The plain-merging shortcut stays as the fallback for the numeric
        // family only (compiler-imposed primitive chain re Number): identical
        // left/right operand types make the return type known even when the
        // callee hierarchy cannot dispatch an annotated overload. User types
        // without applicable overload must degrade to Unknown, exactly like
        // a crystal compile error, so a mis-declared overload pair never
        // produces a guessed type.
        val sameTypesFallback: CrystalTypeResolution? = run {
            if (leftNames != rightNames) return@run null
            // Only the compiler-imposed numeric primitive family keeps the
            // plain-merging semantics; a user type (e.g. Moment) without an
            // applicable overload must degrade to Unknown exactly like a
            // crystal compile error.
            if (!leftNames.all { it in PRIMITIVE_NUMBER_FAMILY_NAMES }) return@run null
            mergeKnown(listOf(left))
        }
        val results = left.types.map { leftName ->
            val identity = resolveTypeIdentity(leftName.name, position)
            if (identity != null) {
                val collection = hierarchy.collectNamedMethods(
                    identity.toShared(),
                    CrystalReceiverMode.INSTANCE,
                    methodName
                )
                if (collection.complete && collection.methods.isNotEmpty()) {
                    val candidates = collection.methods.filter { method ->
                        method.parameterList?.parameterList.orEmpty().any { parameter ->
                            val parameterText = parameter.typeReference?.text ?: return@any false
                            val parameterTypes = parseTypeSet(parameterText) as? CrystalTypeResolution.Known
                                ?: return@any false
                            parameterTypes.types.any { parameterType -> parameterType.name in rightNames }
                        }
                    }
                    if (candidates.isNotEmpty() || sameTypesFallback == null) {
                        val returns = candidates.map { method ->
                            method.typeReference?.text?.filterNot(Char::isWhitespace)
                        }
                        if (candidates.isEmpty() || returns.any { it == null }) {
                            return CrystalTypeResolution.Unknown
                        }
                        val parsed = returns.mapNotNull { it?.let(::parseTypeSet) }
                        if (parsed.distinct().size != 1) return CrystalTypeResolution.Unknown
                        return@map parsed.single()
                    }
                }
            }
            return sameTypesFallback ?: CrystalTypeResolution.Unknown
        }
        return mergeKnown(results)
    }

    private fun operatorMethodName(operatorType: IElementType): String? = when (operatorType) {
        CrystalTypes.PLUS -> "+"
        CrystalTypes.MINUS -> "-"
        CrystalTypes.STAR -> "*"
        CrystalTypes.SLASH -> "/"
        CrystalTypes.DOUBLE_SLASH -> "//"
        CrystalTypes.PERCENT -> "%"
        CrystalTypes.DOUBLE_STAR -> "**"
        CrystalTypes.WRAP_PLUS -> "&+"
        CrystalTypes.WRAP_MINUS -> "&-"
        CrystalTypes.WRAP_STAR -> "&*"
        CrystalTypes.WRAP_DOUBLE_STAR -> "&**"
        CrystalTypes.LSHIFT -> "<<"
        CrystalTypes.RSHIFT -> ">>"
        CrystalTypes.AMPERSAND -> "&"
        CrystalTypes.PIPE -> "|"
        CrystalTypes.CARET -> "^"
        CrystalTypes.SPACESHIP -> "<=>"
        CrystalTypes.MATCH_OP -> "=~"
        CrystalTypes.BANG_TILDE -> "!~"
        else -> null
    }


    private fun resolvePostfix(children: List<PsiElement>, callContext: PsiElement): CrystalTypeResolution {
        val firstAccess = children.indexOfFirst { it is CrystalDotCallAccess }
        if (firstAccess < 0) return CrystalTypeResolution.Unknown
        val baseElements = children.take(firstAccess)
        // Generic owner arguments (`Node(K, V)`) survive into the constructor
        // result: the instance type is the parameterized identity, so later
        // parameter compatibility compares `Node(K, V)` against the same
        // parameterized form instead of the bare name.
        val genericSuffix = exactTypeRoot(baseElements)
            ?.let { root -> if (root.contains('(')) root.substring(root.indexOf('(')) else "" }
            .orEmpty()
        var receiver: ReceiverState = exactTypeRoot(baseElements)?.let { root ->
            val identity = resolveType(root, callContext) ?: return CrystalTypeResolution.Unknown
            ReceiverState.TypeObject(TypeIdentity(identity.simpleName, identity.qualifiedName))
        } ?: indexedReadResolution(baseElements)?.let { ReceiverState.Values(it) }
            ?: ReceiverState.Values(resolve(baseElements.singleOrNull() ?: return CrystalTypeResolution.Unknown))

        for (access in children.drop(firstAccess)) {
            val dotAccess = access as? CrystalDotCallAccess ?: return CrystalTypeResolution.Unknown
            for (component in CrystalPostfixChain.components(dotAccess)) {
                val call = component ?: return CrystalTypeResolution.Unknown
                val name = methodName(call) ?: return CrystalTypeResolution.Unknown
                receiver = when (receiver) {
                    is ReceiverState.TypeObject -> {
                        if (name == "new") {
                            ReceiverState.Values(resolveConstructorCall(receiver.identity.qualifiedName + genericSuffix, dotAccess))
                        } else {
                            ReceiverState.Values(
                                resolveCall(listOf(receiver.identity.qualifiedName), name, true, dotAccess)
                            )
                        }
                    }
                    is ReceiverState.Values -> {
                        val known = receiver.result as? CrystalTypeResolution.Known
                            ?: return CrystalTypeResolution.Unknown
                        ReceiverState.Values(resolveCall(known.types.map { it.name }, name, false, call))
                    }
                }
                if (receiver.result is CrystalTypeResolution.Unknown) {
                    return CrystalTypeResolution.Unknown
                }
            }
        }
        return (receiver as? ReceiverState.Values)?.result ?: CrystalTypeResolution.Unknown
    }

    private fun exactTypeRoot(elements: List<PsiElement>): String? {
        if (elements.isEmpty()) return null
        val callArgs = elements.lastOrNull() as? CrystalCallArgs
        val path = if (callArgs == null) elements else elements.dropLast(1)
        val root = path.lastOrNull()?.let(CrystalReceiverExpression::extractExactConstantTypeRoot) ?: return null
        if (callArgs != null) {
            val arguments = CrystalPsiCallArguments.getArguments(callArgs)
            if (arguments.isEmpty() || arguments.any {
                    it.expression?.let(CrystalReceiverExpression::extractExactConstantTypeRoot) == null
                }) return null
        }
        return root
    }

    private fun resolveIf(statement: CrystalIfStatement): CrystalTypeResolution {
        val execution = analyzeIf(statement)
        return execution.value ?: CrystalTypeResolution.Unknown
    }

    private fun resolveUnless(statement: CrystalUnlessStatement): CrystalTypeResolution =
        analyzeUnless(statement).value ?: CrystalTypeResolution.Unknown

    private fun resolveCase(statement: CrystalCaseStatement): CrystalTypeResolution {
        return analyzeCase(statement).value ?: CrystalTypeResolution.Unknown
    }

    private fun resolveBegin(statement: CrystalBeginStatement): CrystalTypeResolution =
        analyzeProtectedBody(
            statement.statementList,
            statement.rescueClauseList,
            statement.elseClause,
            statement.ensureClause
        ).value ?: CrystalTypeResolution.Unknown

    private fun resolveStatementList(statementList: CrystalStatementList?): CrystalTypeResolution {
        val statements = statementList?.statementList.orEmpty()
        return statements.lastOrNull()?.let(::resolve) ?: knownType("Nil")
    }

    private fun resolveVariableValue(name: String, position: PsiElement): VariableState {
        variableFlowMemo[position]?.get(name)?.let { return it }
        val activeNames = resolvingVariables.getOrPut(position) { mutableSetOf() }
        if (!activeNames.add(name)) return VariableState.Unknown
        try {
            val result = resolveVariableValueUncached(name, position)
            variableFlowMemo.getOrPut(position) { mutableMapOf() }[name] = result
            return result
        } finally {
            activeNames.remove(name)
            if (activeNames.isEmpty()) resolvingVariables.remove(position)
        }
    }

    private fun resolveVariableValueUncached(name: String, position: PsiElement): VariableState {
        val containingAssignment = PsiTreeUtil.getParentOfType(position, CrystalAssignment::class.java, false)
        val assignmentTarget = (containingAssignment as? PsiNameIdentifierOwner)?.nameIdentifier
        if (containingAssignment != null && assignmentName(containingAssignment) == name &&
            (position === containingAssignment || assignmentTarget?.textRange?.contains(position.textRange) == true)
        ) {
            // The write target can show its assigned value. Reads on the RHS
            // still see the preceding binding, including any guard guarantees.
            return VariableState.Bound(
                resolve(assignmentRhs(containingAssignment)
                    ?: return VariableState.Unknown),
                CrystalVariableProvenance.ASSIGNMENT
            )
        }
        val grouped = PsiTreeUtil.getParentOfType(position, CrystalGroupedExpression::class.java, false)
        if (grouped != null && grouped.expressionList.firstOrNull()?.textRange?.contains(position.textRange) == true) {
            flatAssignRhs(grouped, name)?.let { rhs ->
                // Like ordinary assignment targets, grouped write targets show
                // their assigned value before the enclosing truthiness test.
                return VariableState.Bound(resolve(rhs), CrystalVariableProvenance.ASSIGNMENT)
            }
        }
        // Hovering (or otherwise resolving at) a destructuring target itself:
        // the boundary flow below only binds preceding statements, so the
        // target's own multi-assignment is resolved directly, mirroring the
        // plain-assignment fast path above. Reads inside the values region
        // have no target ancestor and keep flowing generically.
        val target = PsiTreeUtil.getParentOfType(position, CrystalMultiAssignTarget::class.java, false)
        val containingMulti = target?.let { PsiTreeUtil.getParentOfType(it, CrystalMultiAssignment::class.java, false) }
        if (target != null && containingMulti != null) {
            val local = CrystalPsiUtils.multiAssignTargetLocal(target)
            if (local != null && local.first.text == name) {
                val index = containingMulti.multiAssignTargetList.indexOf(target)
                val type = if (index >= 0) {
                    resolveMultiTargetType(containingMulti, index to local.second)
                } else null
                return VariableState.Bound(
                    type ?: CrystalTypeResolution.Unknown,
                    CrystalVariableProvenance.ASSIGNMENT
                )
            }
        }
        val boundary = lexicalBoundary(position, name) ?: return VariableState.Unknown
        var state: VariableState = VariableState.Unbound
        if (position === boundary) {
            for (child in boundary.children) {
                val flow = flowElement(child, name, state)
                if (!flow.fallsThrough) return VariableState.Unknown
                state = flow.state
            }
            return state
        }
        val path = generateSequence(position) { it.parent }.takeWhile { it !== boundary }
            .toList().asReversed()
        var container = boundary
        for (next in path) {
            state = introduceParameter(container, name, state)
            val branchState = protectedBranchIncoming(container, next, name, state)
            if (branchState != null) {
                state = branchState
                container = next
                continue
            }
            val nextState = flowChildrenBefore(container, next, name, state)
                ?: return VariableState.Unknown
            state = nextState
            container = next
        }
        return state
    }

    private class ContainerFlowCursor(
        val incoming: VariableState,
        val children: Array<PsiElement>,
        var nextIndex: Int = 0,
        var currentState: VariableState = incoming,
        var fellThrough: Boolean = true,
        var inProgress: Boolean = false,
        val stateBeforeChild: IdentityHashMap<PsiElement, VariableState> = IdentityHashMap(),
    )

    private fun isCacheableFlowContainer(container: PsiElement): Boolean =
        container is CrystalStatementList ||
            container is PsiFile ||
            container is CrystalClassBody

    private fun flowChildrenBefore(
        container: PsiElement,
        next: PsiElement,
        name: String,
        incoming: VariableState,
    ): VariableState? {
        if (!isCacheableFlowContainer(container)) {
            var state = incoming
            for (child in container.children) {
                if (child === next) return state
                val flow = flowElement(child, name, state)
                if (!flow.fallsThrough) return null
                state = flow.state
            }
            return state
        }
        val perContainer = containerFlowCache.getOrPut(container) { mutableMapOf() }
        val existing = perContainer[name]
        if (existing != null && existing.inProgress) {
            var state = incoming
            for (child in container.children) {
                if (child === next) return state
                val flow = flowElement(child, name, state)
                if (!flow.fallsThrough) return null
                state = flow.state
            }
            return state
        }
        val cursor = if (existing != null && existing.incoming == incoming) {
            existing
        } else {
            ContainerFlowCursor(incoming, container.children).also { perContainer[name] = it }
        }
        cursor.stateBeforeChild[next]?.let { return it }
        if (!cursor.fellThrough) return null
        cursor.inProgress = true
        try {
            while (cursor.nextIndex < cursor.children.size) {
                val child = cursor.children[cursor.nextIndex]
                cursor.stateBeforeChild[child] = cursor.currentState
                if (child === next) return cursor.currentState
                cursor.nextIndex++
                val flow = flowElement(child, name, cursor.currentState)
                if (!flow.fallsThrough) {
                    cursor.fellThrough = false
                    return null
                }
                cursor.currentState = flow.state
            }
            return cursor.currentState
        } finally {
            cursor.inProgress = false
        }
    }

    private fun parameterResult(parameters: List<CrystalParameter>, name: String): CrystalTypeResolution? {
        val parameter = parameters.firstOrNull {
            name in it.localBindingNames() || it.parameterNameInfo().storageName == name
        } ?: return null
        if (parameter.node.findChildByType(CrystalTypes.DOUBLE_STAR) != null) {
            return knownType("NamedTuple")
        }
        val isSplat = parameter.node.findChildByType(CrystalTypes.STAR) != null
        val typeText = parameter.typeReference?.text?.trim()?.takeIf { it.isNotEmpty() }
        if (isSplat) {
            return if (typeText != null) parseTypeSet("Tuple($typeText)") else knownType("Tuple")
        }
        return typeText?.let(::parseTypeSet) ?: CrystalTypeResolution.Unknown
    }

    private fun lexicalBoundary(position: PsiElement, name: String): PsiElement? {
        if (position is PsiFile) return position
        if (name.startsWith("@")) {
            return generateSequence(position.parent) { it.parent }.firstOrNull(::isTypeBoundary)
        }
        return generateSequence(position.parent) { it.parent }.firstOrNull {
            it is CrystalMethodDefinition || it is CrystalMacroDefinition || it is CrystalTopLevelFun || it is PsiFile
        }
    }

    private fun introduceParameter(container: PsiElement, name: String, incoming: VariableState): VariableState {
        val parameters = when (container) {
            is CrystalMethodDefinition -> container.parameterList?.parameterList.orEmpty()
            is CrystalMacroDefinition -> container.parameterList?.parameterList.orEmpty()
            is CrystalTopLevelFun -> container.parameterList?.parameterList.orEmpty()
            is CrystalBlock -> container.parameterList?.parameterList.orEmpty()
            else -> emptyList()
        }
        return parameterResult(parameters, name)?.let {
            VariableState.Bound(it, CrystalVariableProvenance.ANNOTATION)
        } ?: incoming
    }

    private fun protectedBranchIncoming(
        container: PsiElement,
        next: PsiElement,
        name: String,
        incoming: VariableState
    ): VariableState? {
        if (next is CrystalRescueClause) {
            val body = when (container) {
                is CrystalBeginStatement -> container.statementList
                is CrystalMethodBody -> container.statementList
                else -> return null
            }
            val flow = flowStatementList(body, name, incoming)
            return exceptionalIncoming(flow, incoming)
        }
        if (container is CrystalBlock && next === container.statementList && incoming is VariableState.Bound) {
            val active = wideningBlocks.getOrPut(container) { mutableSetOf() }
            if (active.add(name)) {
                try {
                    val observed = mutableListOf<VariableState>(incoming)
                    flowStatementList(container.statementList, name, incoming, observed)
                    if (observed.size > 1) {
                        return mergeStates(observed)
                    }
                } finally {
                    active.remove(name)
                    if (active.isEmpty()) wideningBlocks.remove(container)
                }
            }
        }
        return conditionalBranchIncoming(container, next, name, incoming)
    }

    /**
     * Refined entry state when descending from a conditional into one of its
     * branches, or null to keep today's sibling folding. A returned state
     * replaces the fold (the guard already accounts for preceding siblings);
     * null preserves the existing behavior exactly. States equal to [incoming]
     * are reported as null so unchanged descents keep folding as before.
     */
    private fun conditionalBranchIncoming(
        container: PsiElement,
        next: PsiElement,
        name: String,
        incoming: VariableState,
    ): VariableState? {
        val conditional = (container as? CrystalStatement)?.let { statement ->
            statement.node.getChildren(null).map { it.psi }.firstOrNull {
                it is CrystalIfStatement || it is CrystalUnlessStatement ||
                    it is CrystalCaseStatement || it is CrystalWhileStatement ||
                    it is CrystalUntilStatement
            }
        } ?: container
        // An elsif clause body is a branch of the parent if chain: descending
        // through the clause applies its own condition at TRUE polarity (the
        // previous conditions already applied as FALSE on the clause step).
        val elsifClause = container as? CrystalElsifClause
        val elsifCondition = elsifClause?.condition
        if (elsifCondition != null && next === elsifClause.statementList) {
            return narrowedBranchState(elsifCondition, name, incoming, true)
                ?.takeIfChanged(incoming)
        }
        return when (conditional) {
            is CrystalIfStatement -> ifBranchIncoming(conditional, next, name, incoming)
            is CrystalUnlessStatement -> unlessBranchIncoming(conditional, next, name, incoming)
            is CrystalCaseStatement -> caseBranchIncoming(conditional, next, name, incoming)
            is CrystalWhileStatement -> if (next === conditional.statementList) {
                conditional.condition?.let { narrowedBranchState(it, name, incoming, true)?.takeIfChanged(incoming) }
            } else null
            is CrystalUntilStatement -> if (next === conditional.statementList) {
                conditional.condition?.let { narrowedBranchState(it, name, incoming, false)?.takeIfChanged(incoming) }
            } else null
            else -> ternaryBranchIncoming(container, next, name, incoming)
                ?: postfixBranchIncoming(container, next, name, incoming)
                ?: logicalOperandIncoming(container, next, name, incoming)
        }
    }

    private fun bareArgumentTernaryChildren(element: PsiElement): List<PsiElement> {
        val children = significantChildren(element)
        if (element !is CrystalBareArgument) return children
        val questionIndex = children.indexOfFirst {
            it.node.elementType == CrystalTypes.QUESTION && !isNilSafeIndexQuestion(children, it)
        }
        val limit = if (questionIndex >= 0) questionIndex else children.size
        val colonIndex = children.subList(0, limit).indexOfFirst { it.node.elementType == CrystalTypes.COLON }
        return if (colonIndex > 0 && children.getOrNull(colonIndex + 1) !is CrystalTypeReference) {
            children.subList(colonIndex + 1, children.size)
        } else {
            children
        }
    }

    private fun findTernaryIndices(children: List<PsiElement>): Pair<Int, Int>? {
        val question = children.indexOfFirst { child ->
            child.node.elementType == CrystalTypes.QUESTION && !isNilSafeIndexQuestion(children, child)
        }
        if (question < 0) return null
        val colon = (question + 1 until children.size).firstOrNull {
            children[it].node.elementType == CrystalTypes.COLON
        } ?: return null
        return question to colon
    }

    private fun ternaryBranchIncoming(
        container: PsiElement,
        next: PsiElement,
        name: String,
        incoming: VariableState,
    ): VariableState? {
        if (container !is CrystalExpression && container !is CrystalBareArgument) return null
        val children = bareArgumentTernaryChildren(container)
        val (question, colon) = findTernaryIndices(children) ?: return null
        val nextIndex = children.indexOf(next)
        if (nextIndex <= question || nextIndex == colon) return null
        val assignBeforeQuestion = if (container is CrystalBareArgument) {
            children.subList(0, question).indexOfLast { it.node.elementType == CrystalTypes.ASSIGN }
        } else {
            -1
        }
        val conditionStart = if (assignBeforeQuestion >= 0) assignBeforeQuestion + 1 else 0
        val conditionParts = children.subList(conditionStart, question)
        val condFlow = flowExpressionParts(conditionParts, name, incoming)
        if (!condFlow.fallsThrough) return VariableState.Unknown
        val conditionHolds = nextIndex < colon
        val narrowed = narrowedBranchStateForParts(conditionParts, container, name, condFlow.state, conditionHolds)
            ?: condFlow.state
        return narrowed
    }

    /**
     * Refined entry state when descending into the body guarded by a postfix
     * `if`/`unless` modifier (`type.accept(self) if type.responds_to? :accept`,
     * `x.upcase unless x.nil?`). The modifier executes before the guarded body,
     * with chained modifiers evaluated outermost-first; `rescue` runs after the
     * body and stops guard chaining.
     */
    private fun postfixBranchIncoming(
        container: PsiElement,
        next: PsiElement,
        name: String,
        incoming: VariableState,
    ): VariableState? {
        val postfix = directPostfixModifier(container) ?: return null
        if (next === postfix) return null
        val modifiers = mutableListOf<CrystalPostfixModifier>()
        var current: CrystalPostfixModifier? = postfix
        while (current != null) {
            val kw = current.node.firstChildNode?.elementType
            if (kw != CrystalTypes.IF && kw != CrystalTypes.UNLESS) break
            modifiers.add(current)
            current = current.postfixModifier
        }
        if (modifiers.isEmpty()) return null
        var state = incoming
        for (modifier in modifiers.asReversed()) {
            val cond = modifier.conditionElement()
            val holds = modifier.node.firstChildNode?.elementType == CrystalTypes.IF
            val condFlow = flowElement(cond, name, state)
            val flowed = if (condFlow.fallsThrough) condFlow.state else VariableState.Unknown
            state = narrowedBranchState(cond, name, flowed, holds) ?: flowed
        }
        for (child in container.children) {
            if (child === next) break
            if (child === postfix) continue
            val flow = flowElement(child, name, state)
            if (!flow.fallsThrough) return VariableState.Unknown
            state = flow.state
        }
        return state.takeIfChanged(incoming)
    }

    private fun directPostfixModifier(container: PsiElement): CrystalPostfixModifier? = when (container) {
        is CrystalExpressionStatement -> container.postfixModifier
        is CrystalAssignment -> container.postfixModifier
        is CrystalIndexedAssignment -> container.postfixModifier
        is CrystalMultiAssignment -> container.postfixModifier
        is CrystalConstantAssignment -> container.postfixModifier
        is CrystalReturnStatement -> container.postfixModifier
        is CrystalBreakStatement -> container.postfixModifier
        is CrystalNextStatement -> container.postfixModifier
        is CrystalYieldStatement -> container.postfixModifier
        is CrystalGroupedExpression -> container.postfixModifier
        is CrystalPostfixModifier -> container.postfixModifier
        else -> null
    }

    /** A later && operand executes only after every preceding operand was true. */
    private fun logicalOperandIncoming(
        container: PsiElement,
        next: PsiElement,
        name: String,
        incoming: VariableState,
    ): VariableState? {
        if (container !is CrystalExpression && container !is CrystalCondition &&
            container !is CrystalGroupedExpression && container !is CrystalBareArgument
        ) return null
        val children = bareArgumentTernaryChildren(container)
        // Mixed logical expressions retain the existing conservative flow.
        if (children.any { it.node.elementType == CrystalTypes.OR_OR }) return null
        val index = children.indexOf(next)
        if (index < 0) return null
        val preceding = children.take(index)
        val lastAnd = preceding.indexOfLast { it.node.elementType == CrystalTypes.AND_AND }
        if (lastAnd < 0) return null
        val segments = splitLogicalSegments(preceding.take(lastAnd), CrystalTypes.AND_AND)
        // Bare `x.is_a? T && ...` keeps the logical chain inside the guard's
        // argument PSI. Only later operands may assume the leading type check;
        // the guard receiver and the type operand still see the incoming state.
        val access = PsiTreeUtil.getParentOfType(container, CrystalDotCallAccess::class.java)
        val guard = access?.let { dotGuardCall(it, name) }
        val base = if (guard?.methodName == "is_a?" && container.text.trim() == guard.firstArgumentText?.trim()) {
            val assignedBase = guard.assignRhs?.let { rhs ->
                VariableState.Bound(
                    resolve(rhs),
                    CrystalVariableProvenance.ASSIGNMENT,
                    guaranteesAfterWrite(incoming, access, name),
                )
            } ?: incoming
            firstTypeOperand(guard.firstArgumentText)?.let { narrowIsAByName(it.trim(), container, assignedBase, true) }
                ?: assignedBase
        } else incoming
        val state = trueAndSegments(segments, container, name, base)
        // Preserve effects in the current operand before the actual use site.
        return flowExpressionSegment(preceding.drop(lastAnd + 1), name, state).state
    }

    /** A successful pure && condition proves each operand in evaluation order. */
    private fun trueAndSegments(
        segments: List<List<PsiElement>>,
        context: PsiElement,
        name: String,
        incoming: VariableState,
    ): VariableState {
        var state = incoming
        for (segment in segments) {
            val flow = flowExpressionSegment(segment, name, state)
            if (!flow.fallsThrough) {
                return VariableState.Unknown
            }
            state = flow.state
            state = if (segment.size == 1) {
                narrowedBranchState(segment.single(), name, state, true) ?: state
            } else {
                narrowedBranchStateForParts(segment, context, name, state, true) ?: state
            }
        }
        return state
    }

    private fun ifBranchIncoming(
        ifStatement: CrystalIfStatement,
        next: PsiElement,
        name: String,
        incoming: VariableState,
    ): VariableState? {
        if (next === ifStatement.statementList) {
            val condition = ifStatement.condition ?: return null
            return narrowedBranchState(condition, name, incoming, true)?.takeIfChanged(incoming)
        }
        if (next is CrystalElseClause) {
            val conditions = listOf(ifStatement.condition) +
                ifStatement.elsifClauseList.map { it.condition }
            val remaining = remainingAfterFalse(name, incoming, conditions)
            return remaining.takeIfChanged(incoming)
        }
        val clauseIndex = ifStatement.elsifClauseList.indexOf(next)
        if (clauseIndex < 0) return null
        // Descending into an elsif clause (e.g. its condition): all previous
        // conditions are false. The clause body's own condition refines one
        // descent step later, through the same hook.
        val previous = listOf(ifStatement.condition) +
            ifStatement.elsifClauseList.take(clauseIndex).map { it.condition }
        val remaining = remainingAfterFalse(name, incoming, previous)
        return remaining.takeIfChanged(incoming)
    }

    private fun unlessBranchIncoming(
        unlessStatement: CrystalUnlessStatement,
        next: PsiElement,
        name: String,
        incoming: VariableState,
    ): VariableState? {
        val condition = unlessStatement.condition ?: return null
        if (next === unlessStatement.statementList) {
            return narrowedBranchState(condition, name, incoming, false)?.takeIfChanged(incoming)
        }
        if (next is CrystalElseClause) {
            return narrowedBranchState(condition, name, incoming, true)?.takeIfChanged(incoming)
        }
        return null
    }

    private fun caseBranchIncoming(
        caseStatement: CrystalCaseStatement,
        next: PsiElement,
        name: String,
        incoming: VariableState,
    ): VariableState? {
        if (next !is CrystalWhenClause && next !is CrystalElseClause) return null
        val base = caseSubjectState(caseStatement, name, incoming)
        if (next is CrystalElseClause) {
            return caseElseState(caseStatement, name, base).takeIfChanged(incoming)
        }
        if (next !is CrystalWhenClause) return null
        if (!isVariableCaseSubject(caseStatement, name)) return null
        val matched = matchWhenTypes(next) ?: return null
        return VariableState.Bound(
            CrystalTypeResolution.Known(matched.map { CrystalResolvedType(it, false) }),
            base.provenance,
            base.guaranteedMethods,
        ).takeIfChanged(incoming)
    }

    private fun VariableState.takeIfChanged(incoming: VariableState): VariableState? =
        takeIf { it != incoming }

    /** Threads FALSE polarity through [conditions] for else/falling states. */
    private fun remainingAfterFalse(
        name: String,
        incoming: VariableState,
        conditions: List<PsiElement?>,
    ): VariableState {
        var remaining = incoming
        for (condition in conditions) {
            if (condition != null) {
                remaining = narrowedBranchState(condition, name, remaining, false) ?: remaining
            }
        }
        return remaining
    }

    private fun isVariableCaseSubject(caseStatement: CrystalCaseStatement, name: String): Boolean {
        val subject = caseSubjectElement(caseStatement) ?: return false
        val unwrapped = unwrapGrouping(subject)
        return (unwrapped is CrystalVariableReference && unwrapped.text == name) ||
            (unwrapped is CrystalAssignment && assignmentName(unwrapped) == name)
    }

    private fun caseSubjectState(
        statement: CrystalCaseStatement,
        name: String,
        incoming: VariableState,
    ): VariableState {
        val subject = caseSubjectElement(statement)?.let(::unwrapGrouping) ?: return incoming
        return if (subject is CrystalAssignment && assignmentName(subject) == name) {
            flowElement(subject, name, incoming).state
        } else incoming
    }

    /**
     * The `else`/falling state of a `case`: the incoming members minus every
     * matched `when` type, or incoming when anything is unrecognized.
     */
    private fun caseElseState(
        caseStatement: CrystalCaseStatement,
        name: String,
        incoming: VariableState,
    ): VariableState {
        val incomingKnown = (incoming as? VariableState.Bound)?.value as? CrystalTypeResolution.Known
            ?: return incoming
        if (!isVariableCaseSubject(caseStatement, name)) return incoming
        val matchedAll = mutableListOf<String>()
        for (whenClause in caseStatement.whenClauseList) {
            matchedAll.addAll(matchWhenTypes(whenClause) ?: return incoming)
        }
        if (caseStatement.inClauseList.isNotEmpty()) return incoming
        val remainder = incomingKnown.types.filter { it.name !in matchedAll }
        if (remainder.isEmpty()) return incoming
        return VariableState.Bound(
            CrystalTypeResolution.Known(remainder),
            incoming.provenance,
            incoming.guaranteedMethods,
        )
    }

    /**
     * Refines [incoming] for a branch entered when [condition] holds
     * ([conditionHolds] = true) or does not hold (false), or null when the
     * condition is not a directly provable guard for [name]. Guards stay
     * syntactically direct on purpose: a false positive here would create
     * incorrect navigation or diagnostics. Supported: bare-variable
     * truthiness, conditional assignment, `.nil?`, `.is_a?(Type)`, and
     * `.responds_to?(:name)` member availability —
     * A true pure && chain applies its operand facts in order; other binary
     * conditions, negations, method calls, and `== nil` keep the incoming state.
     */
    private fun narrowedBranchState(
        condition: PsiElement,
        name: String,
        incoming: VariableState,
        conditionHolds: Boolean,
    ): VariableState? {
        // Locals and parameters only: constants and ivars keep today's behavior.
        if (!isNarrowableName(name)) return null
        val target = unwrapGrouping(condition)
        val children = significantChildren(target)
        if (conditionHolds && children.any { it.node.elementType == CrystalTypes.AND_AND } &&
            children.none { it.node.elementType == CrystalTypes.OR_OR }
        ) {
            return trueAndSegments(splitLogicalSegments(children, CrystalTypes.AND_AND), target, name, incoming)
        }
        if (children.size >= 2 && children.first().node.elementType == CrystalTypes.BANG &&
            children.none { it.node.elementType == CrystalTypes.AND_AND || it.node.elementType == CrystalTypes.OR_OR }
        ) {
            return narrowedBranchStateForParts(children.drop(1), target, name, incoming, !conditionHolds)
        }
        // Conditional assignment binds first, then the truthiness test applies.
        val assignment = listOfNotNull(
            target as? CrystalAssignment,
            condition as? CrystalAssignment,
        ).firstOrNull { assignmentName(it) == name }
        if (assignment != null) {
            val rhs = assignmentRhs(assignment) ?: return null
            val bound = VariableState.Bound(
                resolve(rhs),
                CrystalVariableProvenance.ASSIGNMENT,
                guaranteesAfterWrite(incoming, target, name),
            )
            return narrowTruthiness(bound, conditionHolds)
        }
        // Bare-variable truthiness: `if x` / `unless x`.
        val variable = target as? CrystalVariableReference
        if (variable != null && variable.text == name) {
            return narrowTruthiness(incoming, conditionHolds)
        }
        // Flat `x = rhs` conditions inline as bare leaves (no composite).
        flatAssignRhs(target, name)?.let { rhs ->
            val resolved = resolve(rhs)
            if (resolved !is CrystalTypeResolution.Known) return null
            return narrowTruthiness(
                VariableState.Bound(resolved, CrystalVariableProvenance.ASSIGNMENT, guaranteesAfterWrite(incoming, target, name)),
                conditionHolds,
            )
        }
        // Inline `is_a?` shape: `Expression[var-ref, DOT, IS_A, (TypeRef)]`
        // carries no dot-call access; the method name is a dedicated token.
        inlineIsAGuard(target, name)?.let { guard ->
            return applyInlineIsAGuard(guard, target, name, incoming, conditionHolds)
        }
        // `x.nil?`, `.is_a?`, and `.responds_to?` dot-call shapes.
        val guard = dotGuardCall(target, name) ?: return null
        return applyDotGuard(guard, target, name, incoming, conditionHolds)
    }

    private fun narrowedBranchStateForParts(
        parts: List<PsiElement>,
        context: PsiElement,
        name: String,
        incoming: VariableState,
        conditionHolds: Boolean,
    ): VariableState? {
        if (!isNarrowableName(name)) return null
        if (parts.size == 1) return narrowedBranchState(parts.single(), name, incoming, conditionHolds)
        if (conditionHolds && parts.any { it.node.elementType == CrystalTypes.AND_AND } &&
            parts.none { it.node.elementType == CrystalTypes.OR_OR }
        ) {
            return trueAndSegments(splitLogicalSegments(parts, CrystalTypes.AND_AND), context, name, incoming)
        }
        if (parts.size >= 2 && parts.first().node.elementType == CrystalTypes.BANG &&
            parts.none { it.node.elementType == CrystalTypes.AND_AND || it.node.elementType == CrystalTypes.OR_OR }
        ) {
            return narrowedBranchStateForParts(parts.drop(1), context, name, incoming, !conditionHolds)
        }
        if (parts.size == 3 && parts[0].firstChild == null &&
            parts[0].node.elementType == CrystalTypes.IDENTIFIER && parts[0].text == name &&
            parts[1].node.elementType == CrystalTypes.ASSIGN
        ) {
            val resolved = resolve(parts[2])
            if (resolved !is CrystalTypeResolution.Known) return null
            return narrowTruthiness(
                VariableState.Bound(
                    resolved,
                    CrystalVariableProvenance.ASSIGNMENT,
                    guaranteesAfterWrite(incoming, context, name),
                ),
                conditionHolds,
            )
        }
        inlineIsAGuard(parts, name)?.let { guard ->
            return applyInlineIsAGuard(guard, context, name, incoming, conditionHolds)
        }
        val guard = dotGuardCall(parts, name) ?: return null
        return applyDotGuard(guard, context, name, incoming, conditionHolds)
    }

    private fun applyInlineIsAGuard(
        guard: InlineIsAGuard,
        context: PsiElement,
        name: String,
        incoming: VariableState,
        conditionHolds: Boolean,
    ): VariableState? {
        val base = guard.assignRhs?.let { rhs ->
            VariableState.Bound(
                resolve(rhs),
                CrystalVariableProvenance.ASSIGNMENT,
                guaranteesAfterWrite(incoming, context, name),
            )
        } ?: incoming
        return narrowIsAByName(guard.typeText, context, base, conditionHolds)
            ?: if (guard.assignRhs != null) base else null
    }

    private fun applyDotGuard(
        guard: DotGuardCall,
        context: PsiElement,
        name: String,
        incoming: VariableState,
        conditionHolds: Boolean,
    ): VariableState? {
        val base = guard.assignRhs?.let { rhs ->
            VariableState.Bound(
                resolve(rhs),
                CrystalVariableProvenance.ASSIGNMENT,
                guaranteesAfterWrite(incoming, guard.access, name),
            )
        } ?: incoming
        val narrowed = when (guard.methodName) {
            "nil?" -> narrowNilCheck(base, conditionHolds)
            "is_a?" -> {
                // `x.is_a? T && y` parses the logical chain into the guard's own
                // argument list, so the proven type lives before the top-level
                // logical operator (`x.is_a?(T) && y` per the compiler).
                val typeText = firstTypeOperand(guard.firstArgumentText).orEmpty().trim()
                narrowIsAByName(typeText, context, base, conditionHolds)
            }
            "responds_to?" -> {
                if (guard.argumentCount == 1 && conditionHolds && base is VariableState.Bound) {
                    val method = METHOD_SYMBOL.matchEntire(guard.firstArgumentText.orEmpty())?.groupValues?.get(1)
                        ?: return if (guard.assignRhs != null) base else null
                    val scope = guardBindingScope(guard.access, name)
                        ?: return if (guard.assignRhs != null) base else null
                    val methods = base.guaranteedMethods[scope].orEmpty() + method
                    VariableState.Bound(base.result, base.provenance, base.guaranteedMethods + (scope to methods))
                } else null
            }
            else -> null
        }
        return narrowed ?: if (guard.assignRhs != null) base else null
    }

    /**
     * Names that guards may refine: locals and parameters. Constants and
     * instance/class variables keep today's unrefined behavior.
     */
    private fun isNarrowableName(name: String): Boolean {
        val first = name.firstOrNull() ?: return false
        return first.isLowerCase() || first == '_'
    }

    /**
     * The operator-free leading operand of a text parsed into one guard
     * argument: `T && y` and `T || y` cut before the top-level logical
     * operator, while parenthesized or bracketed shapes keep their own text.
     */
    private fun firstTypeOperand(text: String?): String? {
        if (text == null) return null
        var depth = 0
        text.forEachIndexed { index, char ->
            when (char) {
                '(', '[', '{' -> depth++
                ')', ']', '}' -> if (depth > 0) depth--
            }
            if (depth == 0 &&
                index + 2 < text.length &&
                char in listOf('&', '|') &&
                text[index] == text[index + 1] &&
                index > 0
            ) {
                return text.take(index)
            }
        }
        return text
    }

    /**
     * Descends through transparent single-child wrappers (condition and
     * expression composites, grouped expressions) and stops at the first
     * shape the guard checks understand: a variable, an assignment, or a
     * dot-call. Anything else stops the descent, and the guards reject it.
     */
    private fun unwrapGrouping(element: PsiElement): PsiElement {
        var current = element
        while (current !is CrystalVariableReference &&
            current !is CrystalAssignment &&
            current !is CrystalDotCallAccess
        ) {
            val kids = current.node.getChildren(null).map { it.psi }.filterNot {
                it is PsiWhiteSpace || it.node.elementType == CrystalTypes.NEWLINE
            }
            if (kids.size != 1) return current
            current = kids.single()
        }
        return current
    }

    /** Truthiness refinement: `if x` drops `Nil`; `else` keeps only falsy members. */
    private fun narrowTruthiness(base: VariableState, holds: Boolean): VariableState? {
        val known = (base as? VariableState.Bound)?.value as? CrystalTypeResolution.Known
            ?: return null
        // `false` has no literal type in the model; Bool is kept as an
        // honest over-approximation of the falsy arm.
        val remaining = if (holds) {
            known.types.filter { it.name != "Nil" }
        } else {
            known.types.filter { it.name == "Nil" || it.name == "Bool" }
        }
        if (remaining.isEmpty()) return null
        return VariableState.Bound(
            CrystalTypeResolution.Known(remaining),
            base.provenance,
            base.guaranteedMethods,
        )
    }

    /** `.nil?` refinement: the taken arm proves nil, the other drops it. */
    private fun narrowNilCheck(incoming: VariableState, holds: Boolean): VariableState? {
        if (holds) {
            val members = (incoming as? VariableState.Bound)?.value as? CrystalTypeResolution.Known
            if (members?.types?.any { it.name == "Nil" } != true) return null
            return VariableState.Bound(
                CrystalTypeResolution.Known(listOf(CrystalResolvedType("Nil", false))),
                incoming.provenance,
                incoming.guaranteedMethods,
            )
        }
        val known = (incoming as? VariableState.Bound)?.value as? CrystalTypeResolution.Known
            ?: return null
        val remaining = known.types.filter { it.name != "Nil" }
        if (remaining.isEmpty()) return null
        return VariableState.Bound(
            CrystalTypeResolution.Known(remaining),
            incoming.provenance,
            incoming.guaranteedMethods,
        )
    }

    /**
     * Right-hand side of a flat `x = rhs` condition (bare `IDENTIFIER`,
     * `ASSIGN`, single value element), or null for anything else. Composite
     * assignments (postfix conditions carry the mixin) are handled separately;
     * multi-element shapes are not single assignable forms.
     */
    private fun flatAssignRhs(target: PsiElement, name: String): PsiElement? {
        if (target is CrystalGroupedExpression &&
            target.postfixModifier == null &&
            target.node.findChildByType(CrystalTypes.SEMICOLON) == null &&
            target.node.findChildByType(CrystalTypes.ASSIGN) != null
        ) {
            val expressions = target.expressionList
            if (expressions.size == 2 && unwrapGrouping(expressions.first()).let {
                    it is CrystalVariableReference && it.text == name
                }) return expressions.last()
        }
        val kids = target.node.getChildren(null).map { it.psi }.filterNot {
            it is PsiWhiteSpace || it.node.elementType == CrystalTypes.NEWLINE
        }
        if (kids.size != 3) return null
        val first = kids[0]
        if (first.firstChild != null) return null
        if (first.node.elementType != CrystalTypes.IDENTIFIER || first.text != name) return null
        if (kids[1].node.elementType != CrystalTypes.ASSIGN) return null
        return kids[2]
    }

    private data class GuardReceiver(val assignRhs: PsiElement?)

    private data class InlineIsAGuard(val typeText: String, val assignRhs: PsiElement?)

    private fun extractGuardReceiver(candidate: PsiElement, name: String): GuardReceiver? {
        var current = unwrapGrouping(candidate)
        while (current is CrystalGroupedExpression &&
            current.node.findChildByType(CrystalTypes.ASSIGN) == null &&
            current.node.findChildByType(CrystalTypes.SEMICOLON) == null &&
            current.postfixModifier == null &&
            current.expressionList.size == 1
        ) {
            current = unwrapGrouping(current.expressionList.single())
        }
        if (current is CrystalVariableReference && current.text == name) {
            return GuardReceiver(assignRhs = null)
        }
        if (current is CrystalAssignment && assignmentName(current) == name) {
            return GuardReceiver(assignRhs = assignmentRhs(current))
        }
        if (current is CrystalGroupedExpression &&
            current.node.findChildByType(CrystalTypes.SEMICOLON) == null &&
            current.postfixModifier == null &&
            current.node.findChildByType(CrystalTypes.ASSIGN) != null
        ) {
            flatAssignRhs(current, name)?.let { rhs ->
                return GuardReceiver(assignRhs = rhs)
            }
        }
        return null
    }

    /**
     * The type text of an inline `x.is_a?(T)` / `x.is_a? T` shape for the
     * tracked variable (or parenthesized assignment `(x = rhs).is_a?(T)`),
     * or null.
     */
    private fun inlineIsAGuard(target: PsiElement, name: String): InlineIsAGuard? {
        if (target is CrystalDotCallAccess) return null
        return inlineIsAGuard(significantChildren(target), name)
    }

    private fun inlineIsAGuard(kids: List<PsiElement>, name: String): InlineIsAGuard? {
        if (kids.size < 4) return null
        val receiver = extractGuardReceiver(kids[0], name) ?: return null
        if (kids[1].node.elementType != CrystalTypes.DOT) return null
        if (kids[2].node.elementType != CrystalTypes.IS_A) return null
        val rest = kids.drop(3)
        val typeRef = when {
            rest.size == 1 && rest[0] is CrystalTypeReference -> rest[0]
            rest.size == 3 && rest[0].node.elementType == CrystalTypes.LPAREN &&
                rest[1] is CrystalTypeReference &&
                rest[2].node.elementType == CrystalTypes.RPAREN -> rest[1]
            else -> return null
        }
        return InlineIsAGuard(typeRef.text.trim(), receiver.assignRhs)
    }

    /**
     * `.is_a?(Type)` refinement: the taken arm replaces the state with the
     * named type (the check proves it even from an unknown incoming state);
     * the other arm subtracts it from a known union.
     */
    private fun narrowIsAByName(
        typeText: String,
        context: PsiElement,
        incoming: VariableState,
        holds: Boolean,
    ): VariableState? {
        if (typeText.removePrefix("::").firstOrNull()?.isUpperCase() != true) return null
        val identity = resolveType(typeText, context) ?: return null
        if (holds) {
            return VariableState.Bound(
                CrystalTypeResolution.Known(
                    listOf(CrystalResolvedType(identity.qualifiedName, false))
                ),
                incoming.provenance,
                incoming.guaranteedMethods,
            )
        }
        val known = (incoming as? VariableState.Bound)?.value as? CrystalTypeResolution.Known
            ?: return null
        val remaining = known.types.filter { it.name != identity.qualifiedName }
        if (remaining.isEmpty()) return null
        return VariableState.Bound(
            CrystalTypeResolution.Known(remaining),
            incoming.provenance,
            incoming.guaranteedMethods,
        )
    }

    private data class DotGuardCall(
        val access: CrystalDotCallAccess,
        val methodName: String,
        val firstArgumentText: String?,
        val argumentCount: Int,
        val assignRhs: PsiElement? = null,
    )

    /**
     * Recognizes `name.<method>` / `name.<method>(args)` and `(name = rhs).<method>`
     * guard shapes, where the receiver is the tracked variable or grouped assignment.
     * Anything else (chained receivers like `foo.bar.nil?`, extra siblings) stays out
     * of scope and yields null.
     */
    private fun dotGuardCall(target: PsiElement, name: String): DotGuardCall? {
        val (receiverCandidate, access) = if (target is CrystalDotCallAccess) {
            (previousSignificantSibling(target) ?: return null) to target
        } else {
            val kids = significantChildren(target)
            if (kids.size != 2) return null
            val directAccess = kids[1] as? CrystalDotCallAccess ?: return null
            kids[0] to directAccess
        }
        return buildDotGuardCall(receiverCandidate, access, name)
    }

    private fun dotGuardCall(parts: List<PsiElement>, name: String): DotGuardCall? {
        if (parts.size != 2) return null
        val access = parts[1] as? CrystalDotCallAccess ?: return null
        return buildDotGuardCall(parts[0], access, name)
    }

    private fun buildDotGuardCall(
        receiverCandidate: PsiElement,
        access: CrystalDotCallAccess,
        name: String,
    ): DotGuardCall? {
        val receiver = extractGuardReceiver(receiverCandidate, name) ?: return null
        val accessKids = significantChildren(access)
        val dotIndex = accessKids.indexOfFirst { it.node.elementType == CrystalTypes.DOT }
        if (dotIndex < 0) return null
        val nameLeaf = accessKids.getOrNull(dotIndex + 1) ?: return null
        if (nameLeaf.firstChild != null) return null
        val methodName = nameLeaf.text
        if (methodName != "nil?" && methodName != "is_a?" && methodName != "responds_to?") return null
        val rest = accessKids.drop(dotIndex + 2)
        if (methodName == "nil?" && rest.isNotEmpty()) return null
        val holder = rest.singleOrNull()
        if (holder != null && holder !is CrystalCallArgs && holder !is CrystalBareArgumentList) {
            return null
        }
        val arguments = holder?.let(CrystalPsiCallArguments::argumentElements).orEmpty()
        return DotGuardCall(access, methodName, arguments.firstOrNull()?.text?.trim(), arguments.size, receiver.assignRhs)
    }

    private fun previousSignificantSibling(element: PsiElement): PsiElement? {
        var current = element.prevSibling
        while (current != null &&
            (current is PsiWhiteSpace || current.node?.elementType == CrystalTypes.NEWLINE)
        ) {
            current = current.prevSibling
        }
        return current
    }

    /**
     * Folds an `if`/`elsif` chain with per-branch refined entry states: each
     * branch runs under its condition at TRUE polarity, and the remaining
     * state carries every previous condition at FALSE polarity into the next
     * branch, the `else` body, or the falling state. Unrecognized conditions
     * keep the current state, preserving today's behavior exactly there.
     */
    private fun flowConditionBranches(
        name: String,
        incoming: VariableState,
        conditions: List<PsiElement?>,
        bodies: List<CrystalStatementList?>,
        elseBody: CrystalStatementList?,
    ): VariableFlow {
        var remaining = incoming
        val flows = mutableListOf<VariableFlow>()
        for ((condition, body) in conditions.zip(bodies)) {
            val branchIncoming = condition?.let { narrowedBranchState(it, name, remaining, true) }
                ?: remaining
            flows.add(flowStatementList(body, name, branchIncoming))
            if (condition != null) {
                remaining = narrowedBranchState(condition, name, remaining, false) ?: remaining
            }
        }
        if (elseBody != null) {
            flows.add(flowStatementList(elseBody, name, remaining))
        } else {
            // Falling state first, preserving the historical merge order.
            flows.add(0, VariableFlow.falling(remaining))
        }
        return mergeFlows(flows)
    }

    /**
     * Folds a `case` statement with per-branch refined entry states for a bare
     * variable subject (`case x when String`): each `when` arm replaces the
     * state with its matched types, and the `else`/falling state keeps the
     * incoming members minus every matched type. Assignment subjects
     * (`case x = expr`) bind the right-hand side in every arm without pattern
     * refinement. Missing or complex subjects, `in` patterns and non-type-shaped
     * patterns keep the incoming state. Unindexed constant type paths retain
     * their spelling so downstream member lookup cannot reuse the base type.
     */
    private fun flowCaseBranches(
        caseStatement: CrystalCaseStatement,
        name: String,
        incoming: VariableState,
    ): VariableFlow {
        if (!isVariableCaseSubject(caseStatement, name)) {
            return flowCaseBranchesUnrefined(caseStatement, name, incoming)
        }
        val base = caseSubjectState(caseStatement, name, incoming)
        val flows = mutableListOf<VariableFlow>()
        for (whenClause in caseStatement.whenClauseList) {
            val matched = matchWhenTypes(whenClause)
            val armState = if (matched == null) {
                base
            } else {
                VariableState.Bound(
                    CrystalTypeResolution.Known(matched.map { CrystalResolvedType(it, false) }),
                    base.provenance,
                    base.guaranteedMethods,
                )
            }
            flows.add(flowStatementList(whenClause.statementList, name, armState))
        }
        for (inClause in caseStatement.inClauseList) {
            flows.add(flowStatementList(inClause.statementList, name, base))
        }
        val elseState = caseElseState(caseStatement, name, base)
        if (caseStatement.elseClause?.statementList != null) {
            flows.add(flowStatementList(caseStatement.elseClause?.statementList, name, elseState))
        } else {
            flows.add(VariableFlow.falling(elseState))
        }
        return mergeFlows(flows)
    }

    /** Today's case folding without refinement: every arm starts from incoming. */
    private fun flowCaseBranchesUnrefined(
        caseStatement: CrystalCaseStatement,
        name: String,
        incoming: VariableState,
    ): VariableFlow {
        val lists = significantChildren(caseStatement).mapNotNull {
            when (it) {
                is CrystalWhenClause -> it.statementList
                is CrystalInClause -> it.statementList
                else -> null
            }
        }
        return mergeFlows(lists.map { flowStatementList(it, name, incoming) } +
            (caseStatement.elseClause?.statementList?.let { listOf(flowStatementList(it, name, incoming)) }
                ?: listOf(VariableFlow.falling(incoming))))
    }

    /**
     * The subject of `case <subject> when ...`: the single significant child
     * between the `CASE` token and the first `when`/`in` clause, or null.
     */
    private fun caseSubjectElement(caseStatement: CrystalCaseStatement): PsiElement? {
        var seenCase = false
        val parts = mutableListOf<PsiElement>()
        for (child in caseStatement.node.getChildren(null).map { it.psi }) {
            if (!seenCase) {
                if (child.node.elementType == CrystalTypes.CASE) seenCase = true
                continue
            }
            if (child is CrystalWhenClause || child is CrystalInClause) break
            if (child is PsiWhiteSpace || child.node.elementType == CrystalTypes.NEWLINE) continue
            parts.add(child)
        }
        return parts.singleOrNull()
    }

    /**
     * The type names of constant-path `when` patterns, qualified when indexed
     * and otherwise retaining their spelling. Other patterns (values, ranges,
     * regexes, unions and macro interpolations) do not provide type evidence.
     */
    private fun matchWhenTypes(whenClause: CrystalWhenClause): List<String>? {
        val expressions = whenClause.expressionList
        if (expressions.isEmpty()) return null
        if (whenClause.assignmentList.isNotEmpty() ||
            whenClause.multiAssignmentList.isNotEmpty() ||
            whenClause.macroControlList.isNotEmpty() ||
            whenClause.node.findChildByType(CrystalTypes.DOT) != null
        ) {
            return null
        }
        val result = mutableListOf<String>()
        for (pattern in expressions) {
            val text = CrystalReceiverExpression.extractExactConstantTypeRoot(pattern) ?: return null
            // Keep the guarded spelling when a macro-generated declaration has
            // no indexed identity. Member lookup must then remain unresolved,
            // rather than judging the branch against the original base type.
            val identity = resolveType(text, whenClause)
            result.add(identity?.qualifiedName ?: text)
        }
        return result.takeIf { it.isNotEmpty() }
    }

    private fun flowElement(element: PsiElement, name: String, incoming: VariableState): VariableFlow {
        if (isScopeBoundary(element)) return VariableFlow.falling(incoming)
        activeHeredocBodies[element]?.let { return flowElement(it, name, incoming) }
        val abruptStatement = when (element) {
            is CrystalStatement -> element.returnStatement ?: element.breakStatement ?: element.nextStatement
            is CrystalAbruptStatement -> element
            else -> null
        }
        if (abruptStatement != null) {
            val kind = when (abruptStatement) {
                is CrystalReturnStatement -> AbruptKind.RETURN
                is CrystalBreakStatement -> AbruptKind.BREAK
                else -> AbruptKind.NEXT
            }
            val postfix = when (abruptStatement) {
                is CrystalReturnStatement -> abruptStatement.postfixModifier
                is CrystalBreakStatement -> abruptStatement.postfixModifier
                is CrystalNextStatement -> abruptStatement.postfixModifier
                else -> null
            }
            if (postfix?.node?.findChildByType(CrystalTypes.RESCUE) != null) {
                val abrupt = flowAbruptValues(abruptStatement, name, incoming, kind)
                if (abrupt.exceptionalStates.isEmpty()) return abrupt
                val rescue = flowElement(postfix.conditionElement(), name, exceptionalIncoming(abrupt, incoming))
                val resumed = if (rescue.fallsThrough) {
                    rescue.copy(
                        state = VariableState.Unknown,
                        fallsThrough = false,
                        abruptExits = rescue.abruptExits + VariableExit(kind, rescue.state),
                    )
                } else {
                    rescue
                }
                return mergeFlows(
                    listOf(abrupt.copy(exceptionalStates = emptyList()), resumed),
                )
            }
            val condition = postfix?.let { flowElement(it.conditionElement(), name, incoming) }
            val base = condition?.state ?: incoming
            if (condition != null && !condition.fallsThrough) return condition
            val abrupt = flowAbruptValues(abruptStatement, name, base, kind)
            if (condition == null) return abrupt
            // The abrupt arm takes the guard: fall-through keeps the surviving
            // polarity (`return "" if x.nil?` continues with non-nil `x`).
            // Anything else (including a missing keyword) keeps the base state.
            val surviving = postfix.let { modifier ->
                if (modifier.node.findChildByType(CrystalTypes.UNLESS) != null &&
                    modifier.node.findChildByType(CrystalTypes.IF) == null
                ) {
                    narrowedBranchState(modifier.conditionElement(), name, base, true)
                } else if (modifier.node.findChildByType(CrystalTypes.IF) != null) {
                    narrowedBranchState(modifier.conditionElement(), name, base, false)
                } else {
                    null
                }
            } ?: base
            return VariableFlow(
                surviving,
                fallsThrough = true,
                exceptionalStates = condition.exceptionalStates + abrupt.exceptionalStates,
                abruptExits = condition.abruptExits + abrupt.abruptExits,
            )
        }
        val indexedAssignment = (element as? CrystalStatement)?.indexedAssignment
            ?: element as? CrystalIndexedAssignment
        if (indexedAssignment != null) {
            return flowIndexedAssignment(indexedAssignment, name, incoming)
        }
        if (element is CrystalNestedIndexedAssignment) {
            return flowNestedIndexedAssignment(element, name, incoming)
        }
        val property = (element as? CrystalStatement)?.propertyDeclaration
            ?: element as? CrystalPropertyDeclaration
        if (property != null) {
            val propertyName = propertyDeclarationName(property)
            if (propertyName == name) {
                val rhs = property.expression
                val rhsFlow = rhs?.let { flowElement(it, name, incoming) }
                if (rhsFlow != null && !rhsFlow.fallsThrough) return rhsFlow
                val bound = VariableState.Bound(
                    parseTypeSet(property.typeReference.text),
                    CrystalVariableProvenance.ANNOTATION,
                    guaranteesAfterWrite(rhsFlow?.state ?: incoming, property, name),
                )
                val exceptional = rhsFlow?.exceptionalStates.orEmpty() +
                    if (rhs != null && mayRaise(rhs)) listOf(VariableState.Unknown) else emptyList()
                return VariableFlow(bound, true, exceptional, rhsFlow?.abruptExits.orEmpty())
            } else if (property.expression != null) {
                return flowElement(property.expression!!, name, incoming)
            }
        }
        val assignment = when (element) {
            is CrystalAssignment -> element
            is CrystalStatement -> element.assignment
            else -> null
        }
        if (assignment != null) {
            val postfix = assignment.postfixModifier
            fun flowAssignmentBody(base: VariableState): VariableFlow {
                var currentAssignment: CrystalAssignment? = assignment
                while (currentAssignment != null) {
                    if (assignmentName(currentAssignment) == name) {
                        val rhs = assignmentRhs(currentAssignment)
                            ?: return VariableFlow.falling(VariableState.Unknown)
                        val rhsFlow = flowElement(rhs, name, base)
                        // `x += rhs` expands to `x = x + rhs`: the new binding is the operator
                        // result on the incoming value, never the bare right-hand side.
                        val compoundOperator = currentAssignment.node.getChildren(null)
                            .firstOrNull { it.elementType in COMPOUND_ASSIGN_OPERATOR_TYPES }
                            ?.elementType
                        val assignedValue = if (compoundOperator == null) {
                            resolve(rhs)
                        } else {
                            val incomingType = base.result as? CrystalTypeResolution.Known
                            if (incomingType == null) CrystalTypeResolution.Unknown
                            else resolveCompoundOperatorValue(incomingType, rhs, compoundOperator)
                        }
                        val assigned = VariableState.Bound(assignedValue, CrystalVariableProvenance.ASSIGNMENT,
                            guaranteesAfterWrite(rhsFlow.state, currentAssignment, name))
                        val exceptional = rhsFlow.exceptionalStates +
                            if (mayRaise(rhs)) listOf(VariableState.Unknown) else emptyList()
                        if (!rhsFlow.fallsThrough) return rhsFlow
                        return VariableFlow(assigned, true, exceptional, rhsFlow.abruptExits)
                    }
                    currentAssignment = currentAssignment.assignment
                }
                return flowElement(
                    assignmentRhs(assignment) ?: return VariableFlow.falling(base),
                    name,
                    base,
                )
            }
            if (postfix == null) return flowAssignmentBody(incoming)
            if (postfix.node.findChildByType(CrystalTypes.RESCUE) != null) {
                val body = flowAssignmentBody(incoming)
                if (body.exceptionalStates.isEmpty()) return body
                val rescue = flowElement(postfix.conditionElement(), name, exceptionalIncoming(body, incoming))
                return mergeFlows(listOf(body.copy(exceptionalStates = emptyList()), rescue))
            }
            val condition = flowElement(postfix.conditionElement(), name, incoming)
            if (!condition.fallsThrough) return condition
            val body = flowAssignmentBody(condition.state)
            return VariableFlow(
                if (body.fallsThrough) mergeStates(listOf(condition.state, body.state)) else condition.state,
                fallsThrough = true,
                exceptionalStates = condition.exceptionalStates + body.exceptionalStates,
                abruptExits = condition.abruptExits + body.abruptExits,
            )
        }
        val multiAssignment = (element as? CrystalStatement)?.multiAssignment
            ?: element as? CrystalMultiAssignment
        if (multiAssignment != null) {
            return flowMultiAssignment(multiAssignment, name, incoming)
        }
        val ifStatement = (element as? CrystalStatement)?.ifStatement ?: element as? CrystalIfStatement
        if (ifStatement != null) {
            return flowConditionBranches(
                name = name,
                incoming = incoming,
                conditions = listOf(ifStatement.condition) +
                    ifStatement.elsifClauseList.map { it.condition },
                bodies = listOf(ifStatement.statementList) +
                    ifStatement.elsifClauseList.map { it.statementList },
                elseBody = ifStatement.elseClause?.statementList,
            )
        }
        val unlessStatement = (element as? CrystalStatement)?.unlessStatement ?: element as? CrystalUnlessStatement
        if (unlessStatement != null) {
            val condition = unlessStatement.condition
            val bodyIncoming = condition?.let { narrowedBranchState(it, name, incoming, false) }
                ?: incoming
            val bodyFlow = flowStatementList(unlessStatement.statementList, name, bodyIncoming)
            val elseIncoming = condition?.let { narrowedBranchState(it, name, incoming, true) }
                ?: incoming
            return unlessStatement.elseClause?.statementList?.let {
                mergeFlows(listOf(bodyFlow, flowStatementList(it, name, elseIncoming)))
            } ?: mergeFlows(listOf(VariableFlow.falling(elseIncoming), bodyFlow))
        }
        val directCase = element as? CrystalCaseStatement
        val nestedCase = (element as? CrystalStatement)
            ?.node?.getChildren(null).orEmpty().map { it.psi }
            .filterIsInstance<CrystalCaseStatement>()
            .firstOrNull()
        val caseStatement = directCase ?: nestedCase
        if (caseStatement != null) {
            return flowCaseBranches(caseStatement, name, incoming)
        }
        val begin = (element as? CrystalStatement)?.beginStatement ?: element as? CrystalBeginStatement
        if (begin != null) return flowProtectedBody(begin, name, incoming)
        val loopBody = when (element) {
            is CrystalStatement -> element.whileStatement?.statementList
                ?: element.untilStatement?.statementList
                ?: element.forStatement?.statementList
            is CrystalWhileStatement -> element.statementList
            is CrystalUntilStatement -> element.statementList
            is CrystalForStatement -> element.statementList
            else -> null
        }
        if (loopBody != null) {
            val observed = mutableListOf(incoming)
            val bodyFlow = flowStatementList(loopBody, name, incoming, observed)
            observed.addAll(bodyFlow.abruptExits.filter { it.kind == AbruptKind.BREAK }.map { it.state })
            observed.addAll(bodyFlow.abruptExits.filter { it.kind == AbruptKind.NEXT }.map { it.state })
            return VariableFlow(
                mergeStates(observed),
                fallsThrough = true,
                exceptionalStates = bodyFlow.exceptionalStates,
                abruptExits = bodyFlow.abruptExits.filter { it.kind == AbruptKind.RETURN },
            )
        }
        val expressionStatement = (element as? CrystalStatement)?.expressionStatement
            ?: element as? CrystalExpressionStatement
        if (expressionStatement != null) {
            val postfix = expressionStatement.postfixModifier
            fun flowBody(base: VariableState): VariableFlow {
                var flow = VariableFlow.falling(base)
                val parts: List<PsiElement> = expressionStatement.expressionList +
                    listOfNotNull(expressionStatement.nestedAssignment, expressionStatement.nestedIndexedAssignment)
                for (part in parts) {
                    if (!flow.fallsThrough) break
                    val next = if (part is CrystalExpression) {
                        flowExpression(part, name, flow.state)
                    } else {
                        flowElement(part, name, flow.state)
                    }
                    flow = next.copy(
                        exceptionalStates = flow.exceptionalStates + next.exceptionalStates,
                        abruptExits = flow.abruptExits + next.abruptExits,
                    )
                }
                return flow
            }
            if (postfix == null) return flowBody(incoming)
            if (postfix.node.findChildByType(CrystalTypes.RESCUE) != null) {
                val body = flowBody(incoming)
                if (body.exceptionalStates.isEmpty()) return body
                val rescue = flowElement(postfix.conditionElement(), name, exceptionalIncoming(body, incoming))
                return mergeFlows(listOf(body.copy(exceptionalStates = emptyList()), rescue))
            }
            val condition = flowElement(postfix.conditionElement(), name, incoming)
            if (!condition.fallsThrough) return condition
            val body = flowBody(condition.state)
            return VariableFlow(
                if (body.fallsThrough) mergeStates(listOf(condition.state, body.state)) else condition.state,
                fallsThrough = true,
                exceptionalStates = condition.exceptionalStates + body.exceptionalStates,
                abruptExits = condition.abruptExits + body.abruptExits,
            )
        }
        val expression = element as? CrystalExpression
        val embeddedCase = expression?.let { PsiTreeUtil.findChildOfType(it, CrystalCaseStatement::class.java) }
        if (embeddedCase != null) {
            return flowCaseBranches(embeddedCase, name, incoming)
        }
        if (element is CrystalBlock &&
            (containsAssignment(element, name) || containsExpressionAbrupt(element))
        ) {
            val body = element.statementList
            return mergeFlows(listOf(VariableFlow.falling(incoming), flowStatementList(body, name, incoming)))
        }
        if (element is CrystalExpression || element is CrystalGroupedExpression || element is CrystalBareArgument) {
            return flowExpression(element, name, incoming)
        }
        if (containsAssignment(element, name) || containsExpressionAbrupt(element)) {
            return flowNestedEvaluation(element, name, incoming)
        }
        return VariableFlow(incoming, true, if (mayRaise(element)) listOf(incoming) else emptyList())
    }

    private fun flowAbruptValues(
        statement: CrystalAbruptStatement,
        name: String,
        incoming: VariableState,
        kind: AbruptKind,
    ): VariableFlow {
        val bindings = statement.heredocBodyBindings()
        bindings.forEach { (header, body) -> activeHeredocBodies[header] = body }
        try {
            var state = incoming
            val exceptions = mutableListOf<VariableState>()
            val exits = mutableListOf<VariableExit>()
            for (value in statement.valueElements()) {
                val flow = flowElement(value, name, state)
                exceptions.addAll(flow.exceptionalStates)
                exits.addAll(flow.abruptExits)
                state = flow.state
                if (!flow.fallsThrough) return flow.copy(
                    exceptionalStates = exceptions,
                    abruptExits = exits,
                )
            }
            exits.add(VariableExit(kind, state))
            return VariableFlow(
                VariableState.Unknown,
                fallsThrough = false,
                exceptionalStates = exceptions,
                abruptExits = exits,
            )
        } finally {
            bindings.forEach { (header) -> activeHeredocBodies.remove(header) }
        }
    }

    private fun flowIndexedAssignment(
        assignment: CrystalIndexedAssignment,
        name: String,
        incoming: VariableState,
    ): VariableFlow {
        val postfix = assignment.postfixModifier
        val evaluation = assignment.evaluationComponents()
        fun flowAssignment(base: VariableState): VariableFlow {
            val rhs = evaluation.rhs
            var target = VariableFlow.falling(base)
            for (child in evaluation.targetElements) {
                if (!target.fallsThrough) break
                val next = flowElement(child, name, target.state)
                target = VariableFlow(
                    next.state,
                    next.fallsThrough,
                    target.exceptionalStates + next.exceptionalStates,
                    target.abruptExits + next.abruptExits,
                )
            }
            if (!target.fallsThrough) return target
            val getterExceptions = target.exceptionalStates +
                if (evaluation.compound) listOf(target.state) else emptyList()
            if (rhs == null) return target.copy(exceptionalStates = getterExceptions)
            val value = flowElement(rhs, name, target.state)
            val normal = if (evaluation.shortCircuit) {
                if (value.fallsThrough) mergeStates(listOf(target.state, value.state)) else target.state
            } else {
                value.state
            }
            val setterExceptions = if (value.fallsThrough) listOf(value.state) else emptyList()
            return VariableFlow(
                normal,
                value.fallsThrough || evaluation.shortCircuit,
                getterExceptions + value.exceptionalStates + setterExceptions,
                target.abruptExits + value.abruptExits,
            )
        }
        if (postfix?.node?.findChildByType(CrystalTypes.RESCUE) != null) {
            val body = flowAssignment(incoming)
            if (body.exceptionalStates.isEmpty()) return body
            val rescue = flowElement(postfix.conditionElement(), name, exceptionalIncoming(body, incoming))
            return mergeFlows(listOf(body.copy(exceptionalStates = emptyList()), rescue))
        }
        val condition = postfix?.let { flowElement(it.conditionElement(), name, incoming) }
        val base = condition?.state ?: incoming
        if (condition != null && !condition.fallsThrough) return condition
        val flow = flowAssignment(base)
        if (postfix == null) return flow
        return VariableFlow(
            if (flow.fallsThrough) mergeStates(listOf(base, flow.state)) else base,
            fallsThrough = true,
            exceptionalStates = condition?.exceptionalStates.orEmpty() + flow.exceptionalStates,
            abruptExits = condition?.abruptExits.orEmpty() + flow.abruptExits,
        )
    }

    private fun flowNestedIndexedAssignment(
        assignment: CrystalNestedIndexedAssignment,
        name: String,
        incoming: VariableState,
    ): VariableFlow {
        val children = significantChildren(assignment)
        val assignOpIndex = children.indexOfFirst {
            it.node.elementType == CrystalTypes.ASSIGN || it.node.elementType in COMPOUND_ASSIGN_OPERATOR_TYPES
        }
        val targetElements = if (assignOpIndex > 0) children.take(assignOpIndex) else emptyList()
        val assignOpType = if (assignOpIndex >= 0) children[assignOpIndex].node.elementType else null
        val compound = assignOpType != null && assignOpType != CrystalTypes.ASSIGN
        val shortCircuit = assignOpType == CrystalTypes.OR_OR_ASSIGN || assignOpType == CrystalTypes.AND_AND_ASSIGN
        val rhs: PsiElement? = assignment.indexedAssignment ?: assignment.nestedAssignment ?: assignment.expression

        var target = VariableFlow.falling(incoming)
        for (child in targetElements) {
            if (!target.fallsThrough) break
            val next = flowElement(child, name, target.state)
            target = VariableFlow(
                next.state,
                next.fallsThrough,
                target.exceptionalStates + next.exceptionalStates,
                target.abruptExits + next.abruptExits,
            )
        }
        if (!target.fallsThrough) return target
        val getterExceptions = target.exceptionalStates +
            if (compound) listOf(target.state) else emptyList()
        if (rhs == null) return target.copy(exceptionalStates = getterExceptions)
        val value = flowElement(rhs, name, target.state)
        val normal = if (shortCircuit) {
            if (value.fallsThrough) mergeStates(listOf(target.state, value.state)) else target.state
        } else {
            value.state
        }
        val setterExceptions = if (value.fallsThrough) listOf(value.state) else emptyList()
        return VariableFlow(
            normal,
            value.fallsThrough || shortCircuit,
            getterExceptions + value.exceptionalStates + setterExceptions,
            target.abruptExits + value.abruptExits,
        )
    }

    /**
     * Destructuring assignments (`x, y = [1, "other"]`) bind one variable per
     * local target. Right-hand values flow first (exceptional and abrupt
     * states included); the named target then binds its positional element
     * type exactly like a plain assignment binds its right-hand side.
     */
    private fun flowMultiAssignment(
        multi: CrystalMultiAssignment,
        name: String,
        incoming: VariableState,
    ): VariableFlow {
        val postfix = multi.postfixModifier
        fun flowMultiBody(base: VariableState): VariableFlow {
            val binding = multiTargetBinding(multi, name)
            val values = multi.expressionList
            if (binding == null) return flowExpressionSegment(values, name, base)
            val valuesFlow = values.map { flowElement(it, name, base) }
            if (valuesFlow.any { !it.fallsThrough }) return VariableFlow.falling(VariableState.Unknown)
            val assigned = resolveMultiTargetType(multi, binding)
                ?: return VariableFlow.falling(VariableState.Unknown)
            val mayRaiseUnknown =
                if (values.any(::mayRaise)) listOf(VariableState.Unknown) else emptyList()
            return VariableFlow(
                VariableState.Bound(assigned, CrystalVariableProvenance.ASSIGNMENT, guaranteesAfterWrite(base, multi, name)),
                fallsThrough = true,
                exceptionalStates = valuesFlow.flatMap { it.exceptionalStates } + mayRaiseUnknown,
                abruptExits = valuesFlow.flatMap { it.abruptExits },
            )
        }
        if (postfix == null) return flowMultiBody(incoming)
        if (postfix.node.findChildByType(CrystalTypes.RESCUE) != null) {
            val body = flowMultiBody(incoming)
            if (body.exceptionalStates.isEmpty()) return body
            val rescue = flowElement(postfix.conditionElement(), name, exceptionalIncoming(body, incoming))
            return mergeFlows(listOf(body.copy(exceptionalStates = emptyList()), rescue))
        }
        val condition = flowElement(postfix.conditionElement(), name, incoming)
        if (!condition.fallsThrough) return condition
        val body = flowMultiBody(condition.state)
        return VariableFlow(
            if (body.fallsThrough) mergeStates(listOf(condition.state, body.state)) else condition.state,
            fallsThrough = true,
            exceptionalStates = condition.exceptionalStates + body.exceptionalStates,
            abruptExits = condition.abruptExits + body.abruptExits,
        )
    }

    /**
     * Target position of the named local in a multi-assignment: the index
     * plus whether it is a splat target. Later same-name targets win, matching
     * left-to-right runtime assignment. Null when the name binds no local
     * target here.
     */
    private fun multiTargetBinding(multi: CrystalMultiAssignment, name: String): Pair<Int, Boolean>? {
        var binding: Pair<Int, Boolean>? = null
        multi.multiAssignTargetList.forEachIndexed { index, target ->
            val (identifier, isSplat) = CrystalPsiUtils.multiAssignTargetLocal(target) ?: return@forEachIndexed
            if (identifier.text == name) binding = index to isSplat
        }
        return binding
    }

    /**
     * Positional element type for one destructuring target, following the
     * compiler-verified table: comma-separated right-hand values map
     * positionally (exact count modulo splat, else the program is invalid);
     * array right-hand sides contribute their element type to every target
     * (destructuring indexes); tuple right-hand sides resolve positionally;
     * any other single right-hand side resolves through its indexed element
     * type (`Array(T)` element, `Tuple(...)` positional). Splat targets
     * collect the remaining values (tuple) or keep the array element type.
     * Null (caller maps to `Unknown`) whenever the shape is not exact.
     */
    private fun resolveMultiTargetType(
        multi: CrystalMultiAssignment,
        binding: Pair<Int, Boolean>,
    ): CrystalTypeResolution? {
        val (targetIndex, isSplat) = binding
        val values = multi.expressionList
        if (values.size > 1) return resolveMultiValueTarget(multi, targetIndex, isSplat, values)
        val rhs = values.singleOrNull() ?: return null
        return when (rhs) {
            is CrystalArrayLiteral -> resolveArrayElementTarget(rhs, isSplat)
            is CrystalTupleLiteral -> resolveTupleElementTarget(tupleElements(rhs), multi, targetIndex, isSplat)
            else -> resolveIndexedRhsTarget(rhs, multi, targetIndex, isSplat)
        }
    }

    private fun resolveMultiValueTarget(
        multi: CrystalMultiAssignment,
        targetIndex: Int,
        isSplat: Boolean,
        values: List<CrystalExpression>,
    ): CrystalTypeResolution? {
        val targets = multi.multiAssignTargetList
        val splatIndex = targets.indices.firstOrNull { index ->
            CrystalPsiUtils.multiAssignTargetLocal(targets[index])?.second == true
        }
        if (splatIndex == null) {
            // Exact count required without a splat (the compiler rejects mismatches).
            if (values.size != targets.size) return null
            return resolve(values[targetIndex]).takeUnless { it is CrystalTypeResolution.Unknown }
        }
        // One splat at most; it absorbs the middle values.
        if (targets.indices.count { index ->
                CrystalPsiUtils.multiAssignTargetLocal(targets[index])?.second == true
            } > 1
        ) return null
        if (values.size < targets.size - 1) return null
        if (!isSplat) {
            val valueIndex =
                if (targetIndex < splatIndex) targetIndex else values.size - (targets.size - targetIndex)
            return resolve(values[valueIndex]).takeUnless { it is CrystalTypeResolution.Unknown }
        }
        val rest = values.subList(splatIndex, values.size - (targets.size - splatIndex - 1))
        if (rest.isEmpty()) return null
        // Splat-collected values form a tuple, preserving order and types
        // (verified: `a, *b = 1, "x"` gives `b: Tuple(String)`).
        val rendered = rest.map { resolve(it).render() ?: return null }
        return knownType("Tuple(${rendered.joinToString(", ")})")
    }

    private fun resolveArrayElementTarget(
        array: CrystalArrayLiteral,
        isSplat: Boolean,
    ): CrystalTypeResolution? {
        // Array destructuring indexes the array: every target carries the
        // element type, never a positional literal type (verified: neither
        // `y.upcase` nor `x.abs` compiles for `x, y = [1, "s"]`).
        val elements = array.expressionList?.expressionList.orEmpty()
        if (elements.isEmpty()) {
            // `[] of T` carries the element type in its annotation; bare `[]` is Unknown.
            val arrayType = resolve(array)
            if (!isSplat) {
                val name = (arrayType as? CrystalTypeResolution.Known)?.types?.singleOrNull()?.name
                    ?: return null
                return indexedElementType(name, null)
            }
            return arrayType.takeUnless { it is CrystalTypeResolution.Unknown }
        }
        val union = mergeKnown(elements.map(::resolve)) as? CrystalTypeResolution.Known ?: return null
        if (!isSplat) return union
        // Splat targets keep the whole array element type (verified:
        // `a, *b = [1, "x"]` gives `b: Array(Int32 | String)`).
        return knownType("Array(${union.types.joinToString(" | ") { it.name }})")
    }

    private fun resolveTupleElementTarget(
        elements: List<PsiElement>,
        multi: CrystalMultiAssignment,
        targetIndex: Int,
        isSplat: Boolean,
    ): CrystalTypeResolution? {
        if (!isSplat) {
            // A too-small tuple is a compile error: never guess its elements.
            if (targetIndex >= elements.size) return null
            return resolve(elements[targetIndex]).takeUnless { it is CrystalTypeResolution.Unknown }
        }
        return tupleSplatRestType(multi, targetIndex, elements.map(::resolve))
    }

    private fun resolveIndexedRhsTarget(
        rhs: PsiElement,
        multi: CrystalMultiAssignment,
        targetIndex: Int,
        isSplat: Boolean,
    ): CrystalTypeResolution? {
        val resolved = resolve(rhs) as? CrystalTypeResolution.Known ?: return null
        val typeName = resolved.types.singleOrNull()?.name ?: return null
        val (base, arguments) = CrystalTypeText.genericBaseAndArguments(typeName) ?: return null
        if (!isSplat) return indexedElementType(typeName, targetIndex)
        if (base != "Tuple") {
            // `a, *rest = array` keeps the array type for the splat target.
            if (base == "Array" || base == "Slice" || base == "StaticArray") return resolve(rhs)
            return null
        }
        val targets = multi.multiAssignTargetList
        val splatIndex = targets.indices.firstOrNull { index ->
            CrystalPsiUtils.multiAssignTargetLocal(targets[index])?.second == true
        } ?: return null
        val rest = arguments.subList(splatIndex, arguments.size - (targets.size - splatIndex - 1))
        if (rest.isEmpty()) return null
        return knownType("Tuple(${rest.joinToString(", ")})")
    }

    private fun tupleSplatRestType(
        multi: CrystalMultiAssignment,
        targetIndex: Int,
        elementTypes: List<CrystalTypeResolution>,
    ): CrystalTypeResolution? {
        val targets = multi.multiAssignTargetList
        val rest = elementTypes.subList(targetIndex, elementTypes.size - (targets.size - targetIndex - 1))
        if (rest.isEmpty()) return null
        val rendered = rest.map { it.render() ?: return null }
        return knownType("Tuple(${rendered.joinToString(", ")})")
    }

    private fun flowStatementList(
        statementList: CrystalStatementList?,
        name: String,
        incoming: VariableState,
        observed: MutableList<VariableState>? = null
    ): VariableFlow {
        var state = incoming
        var fallsThrough = true
        val exceptional = mutableListOf<VariableState>()
        val exits = mutableListOf<VariableExit>()
        for (statement in statementList?.statementList.orEmpty()) {
            if (!fallsThrough) break
            val flow = flowElement(statement, name, state)
            exceptional.addAll(flow.exceptionalStates)
            exits.addAll(flow.abruptExits)
            fallsThrough = flow.fallsThrough
            state = flow.state
            if (fallsThrough && state != incoming) observed?.add(state)
        }
        return VariableFlow(state, fallsThrough, exceptional, exits)
    }

    private fun flowProtectedBody(
        statement: CrystalBeginStatement,
        name: String,
        incoming: VariableState
    ): VariableFlow {
        val normal = flowStatementList(statement.statementList, name, incoming)
        val normalResult = if (normal.fallsThrough && statement.elseClause != null) {
            val elseFlow = flowStatementList(statement.elseClause!!.statementList, name, normal.state)
            elseFlow.copy(
                exceptionalStates = normal.exceptionalStates + elseFlow.exceptionalStates,
                abruptExits = normal.abruptExits + elseFlow.abruptExits,
            )
        } else {
            normal
        }
        val rescueIncoming = exceptionalIncoming(normal, incoming)
        val rescues = statement.rescueClauseList.map { flowStatementList(it.statementList, name, rescueIncoming) }
        val protected = mergeFlows(rescues + normalResult)
        val ensureBody = statement.ensureClause?.statementList ?: return protected
        return applyEnsure(protected, ensureBody, name)
    }

    private fun applyEnsure(
        flow: VariableFlow,
        ensureBody: CrystalStatementList,
        name: String,
    ): VariableFlow {
        val normal = if (flow.fallsThrough) flowStatementList(ensureBody, name, flow.state) else null
        val exits = mutableListOf<VariableExit>()
        val exceptional = mutableListOf<VariableState>()

        for (exit in flow.abruptExits) {
            val ensured = flowStatementList(ensureBody, name, exit.state)
            exceptional.addAll(ensured.exceptionalStates)
            exits.addAll(ensured.abruptExits)
            if (ensured.fallsThrough) exits.add(VariableExit(exit.kind, ensured.state))
        }
        for (exceptionalState in flow.exceptionalStates) {
            val ensured = flowStatementList(ensureBody, name, exceptionalState)
            exceptional.addAll(ensured.exceptionalStates)
            exits.addAll(ensured.abruptExits)
            if (ensured.fallsThrough) exceptional.add(ensured.state)
        }
        normal?.let {
            exceptional.addAll(it.exceptionalStates)
            exits.addAll(it.abruptExits)
        }
        return VariableFlow(
            normal?.state ?: VariableState.Unknown,
            normal?.fallsThrough == true,
            exceptional,
            exits,
        )
    }

    private fun flowExpression(element: PsiElement, name: String, incoming: VariableState): VariableFlow {
        val caseStatement = PsiTreeUtil.findChildOfType(element, CrystalCaseStatement::class.java)
        if (caseStatement != null) {
            return flowCaseBranches(caseStatement, name, incoming)
        }
        val children = bareArgumentTernaryChildren(element)
        val firstType = children.firstOrNull()?.node?.elementType
        if (firstType == CrystalTypes.RETURN || firstType == CrystalTypes.BREAK ||
            firstType == CrystalTypes.NEXT
        ) return flowExpressionSegment(children, name, incoming)
        val question = children.indexOfFirst {
            it.node.elementType == CrystalTypes.QUESTION && !isNilSafeIndexQuestion(children, it)
        }
        val assignIndex = children.indexOfFirst { it.node.elementType == CrystalTypes.ASSIGN }
        if (element is CrystalBareArgument && assignIndex > 0 && assignIndex < children.lastIndex &&
            (question < 0 || assignIndex < question)
        ) {
            val rhsParts = children.subList(assignIndex + 1, children.size)
            val rhsFlow = flowTernaryOrParts(rhsParts, element, name, incoming)
            if (!rhsFlow.fallsThrough) return rhsFlow
            val assignedName = children.take(assignIndex).lastOrNull()?.text
            if (assignedName == name) {
                val rhsType = resolveBareParts(rhsParts)
                val exceptional = rhsFlow.exceptionalStates +
                    if (rhsParts.any(::mayRaise)) listOf(VariableState.Unknown) else emptyList()
                return VariableFlow(
                    VariableState.Bound(rhsType, CrystalVariableProvenance.ASSIGNMENT, guaranteesAfterWrite(rhsFlow.state, element, name)),
                    true,
                    exceptional,
                    rhsFlow.abruptExits,
                )
            }
            return rhsFlow
        }
        if (question >= 0) {
            return flowTernaryParts(children, element, name, incoming, question)
        }
        val logical = children.indexOfFirst {
            it.node.elementType == CrystalTypes.AND_AND || it.node.elementType == CrystalTypes.OR_OR
        }
        if (logical >= 0) return flowLogicalExpression(children, name, incoming)
        if (element is CrystalGroupedExpression) {
            return flowGroupedExpression(element, name, incoming)
        }
        if (assignIndex == 1 && assignIndex < children.lastIndex) {
            val assignedName = children[0].text
            if (assignedName == name) {
                val rhs = children[assignIndex + 1]
                val rhsFlow = flowElement(rhs, name, incoming)
                if (!rhsFlow.fallsThrough) return rhsFlow
                val exceptional = rhsFlow.exceptionalStates +
                    if (mayRaise(rhs)) listOf(VariableState.Unknown) else emptyList()
                return VariableFlow(
                    VariableState.Bound(resolve(rhs), CrystalVariableProvenance.ASSIGNMENT, guaranteesAfterWrite(rhsFlow.state, element, name)),
                    true,
                    exceptional,
                    rhsFlow.abruptExits,
                )
            }
        }
        var state = incoming
        val exceptional = mutableListOf<VariableState>()
        val exits = mutableListOf<VariableExit>()
        var sawAssignment = false
        for (child in children) {
            if (child is CrystalExpression || child is CrystalGroupedExpression ||
                child is CrystalAssignment || child is CrystalNestedIndexedAssignment ||
                containsAssignment(child, name) || containsActiveHeredoc(child) ||
                containsExpressionAbrupt(child)
            ) {
                val next = flowElement(child, name, state)
                exceptional.addAll(next.exceptionalStates)
                exits.addAll(next.abruptExits)
                if (!next.fallsThrough) return next.copy(
                    exceptionalStates = exceptional,
                    abruptExits = exits,
                )
                if (next.state != state || child is CrystalAssignment || child is CrystalNestedIndexedAssignment) {
                    sawAssignment = true
                }
                state = next.state
            }
        }
        if (isPotentiallyRaisingOperation(element)) {
            exceptional.add(state)
        } else if (!sawAssignment && mayRaise(element)) {
            exceptional.add(incoming)
        }
        return VariableFlow(if (sawAssignment) state else incoming, true, exceptional, exits)
    }

    private fun flowTernaryOrParts(
        parts: List<PsiElement>,
        context: PsiElement,
        name: String,
        incoming: VariableState,
    ): VariableFlow {
        val question = parts.indexOfFirst {
            it.node.elementType == CrystalTypes.QUESTION && !isNilSafeIndexQuestion(parts, it)
        }
        return if (question >= 0) {
            flowTernaryParts(parts, context, name, incoming, question)
        } else {
            flowExpressionParts(parts, name, incoming)
        }
    }

    private fun flowTernaryParts(
        children: List<PsiElement>,
        context: PsiElement,
        name: String,
        incoming: VariableState,
        question: Int,
    ): VariableFlow {
        val colon = (question + 1 until children.size).firstOrNull {
            children[it].node.elementType == CrystalTypes.COLON
        } ?: -1
        if (colon <= question) return VariableFlow.falling(VariableState.Unknown)
        val conditionParts = children.subList(0, question)
        val condition = flowExpressionParts(conditionParts, name, incoming)
        if (!condition.fallsThrough) return condition
        val trueIncoming = narrowedBranchStateForParts(conditionParts, context, name, condition.state, true)
            ?: condition.state
        val falseIncoming = narrowedBranchStateForParts(conditionParts, context, name, condition.state, false)
            ?: condition.state
        val branches = listOf(
            flowExpressionSegment(children.subList(question + 1, colon), name, trueIncoming),
            flowExpressionSegment(children.subList(colon + 1, children.size), name, falseIncoming),
        )
        return mergeFlows(branches.sortedBy { it.state != condition.state }).withPriorEffects(condition)
    }

    private fun resolveBareParts(parts: List<PsiElement>): CrystalTypeResolution {
        val question = parts.indexOfFirst {
            it.node.elementType == CrystalTypes.QUESTION && !isNilSafeIndexQuestion(parts, it)
        }
        if (question >= 0) {
            val colon = (question + 1 until parts.size).firstOrNull {
                parts[it].node.elementType == CrystalTypes.COLON
            } ?: return CrystalTypeResolution.Unknown
            val trueExpr = parts.subList(question + 1, colon).singleOrNull() ?: return CrystalTypeResolution.Unknown
            val falseExpr = parts.subList(colon + 1, parts.size).singleOrNull() ?: return CrystalTypeResolution.Unknown
            return mergeKnown(listOf(resolve(trueExpr), resolve(falseExpr)))
        }
        return parts.singleOrNull()?.let(::resolve) ?: CrystalTypeResolution.Unknown
    }

    private fun flowGroupedExpression(
        element: CrystalGroupedExpression,
        name: String,
        incoming: VariableState,
    ): VariableFlow {
        val postfix = element.postfixModifier
        val children = significantChildren(element).filterNot { it === postfix }
        val inner = if (children.firstOrNull()?.node?.elementType == CrystalTypes.LPAREN &&
            children.lastOrNull()?.node?.elementType == CrystalTypes.RPAREN &&
            children.size >= 2
        ) {
            children.subList(1, children.size - 1)
        } else {
            children
        }

        fun flowGroupSegment(segment: List<PsiElement>, base: VariableState): VariableFlow {
            val assignIndex = segment.indexOfFirst { it.node.elementType == CrystalTypes.ASSIGN }
            if (assignIndex > 0 && assignIndex < segment.lastIndex) {
                val lhs = unwrapGrouping(segment[assignIndex - 1])
                if (lhs is CrystalVariableReference && lhs.text == name) {
                    val rhs = segment[assignIndex + 1]
                    val rhsFlow = flowElement(rhs, name, base)
                    if (!rhsFlow.fallsThrough) return rhsFlow
                    val exceptional = rhsFlow.exceptionalStates +
                        if (mayRaise(rhs)) listOf(VariableState.Unknown) else emptyList()
                    return VariableFlow(
                        VariableState.Bound(
                            resolve(rhs),
                            CrystalVariableProvenance.ASSIGNMENT,
                            guaranteesAfterWrite(rhsFlow.state, element, name),
                        ),
                        true,
                        exceptional,
                        rhsFlow.abruptExits,
                    )
                }
            }
            return flowExpressionSegment(segment, name, base)
        }

        fun flowBody(base: VariableState): VariableFlow {
            if (element.node.findChildByType(CrystalTypes.SEMICOLON) == null) {
                return flowGroupSegment(inner, base)
            }
            val segments = mutableListOf<MutableList<PsiElement>>(mutableListOf())
            for (child in inner) {
                if (child.node.elementType == CrystalTypes.SEMICOLON) {
                    segments.add(mutableListOf())
                } else {
                    segments.last().add(child)
                }
            }
            var state = base
            val exceptional = mutableListOf<VariableState>()
            val exits = mutableListOf<VariableExit>()
            for (segment in segments) {
                if (segment.isEmpty()) continue
                val next = flowGroupSegment(segment, state)
                exceptional.addAll(next.exceptionalStates)
                exits.addAll(next.abruptExits)
                if (!next.fallsThrough) {
                    return next.copy(exceptionalStates = exceptional, abruptExits = exits)
                }
                state = next.state
            }
            return VariableFlow(state, true, exceptional, exits)
        }

        if (postfix == null) return flowBody(incoming)
        if (postfix.node.findChildByType(CrystalTypes.RESCUE) != null) {
            val body = flowBody(incoming)
            if (body.exceptionalStates.isEmpty()) return body
            val rescue = flowElement(postfix.conditionElement(), name, exceptionalIncoming(body, incoming))
            return mergeFlows(listOf(body.copy(exceptionalStates = emptyList()), rescue))
        }
        val condition = flowElement(postfix.conditionElement(), name, incoming)
        if (!condition.fallsThrough) return condition
        val body = flowBody(condition.state)
        return VariableFlow(
            if (body.fallsThrough) mergeStates(listOf(condition.state, body.state)) else condition.state,
            fallsThrough = true,
            exceptionalStates = condition.exceptionalStates + body.exceptionalStates,
            abruptExits = condition.abruptExits + body.abruptExits,
        )
    }

    private fun flowExpressionParts(
        elements: List<PsiElement>,
        name: String,
        incoming: VariableState,
    ): VariableFlow = if (elements.any {
            it.node.elementType == CrystalTypes.AND_AND || it.node.elementType == CrystalTypes.OR_OR
        }) {
        flowLogicalExpression(elements, name, incoming)
    } else {
        flowExpressionSegment(elements, name, incoming)
    }

    private fun flowLogicalExpression(
        children: List<PsiElement>,
        name: String,
        incoming: VariableState,
    ): VariableFlow = flowOrExpression(children, name, incoming).flow

    private fun flowOrExpression(
        children: List<PsiElement>,
        name: String,
        incoming: VariableState,
    ): LogicalVariableFlow {
        val groups = splitLogicalSegments(children, CrystalTypes.OR_OR)
        var result = flowAndExpression(groups.first(), name, incoming)
        for (group in groups.drop(1)) {
            if (!result.flow.fallsThrough) return result
            result = combineLogical(
                result,
                flowAndExpression(group, name, result.flow.state),
                andOperator = false,
            )
        }
        return result
    }

    private fun flowAndExpression(
        children: List<PsiElement>,
        name: String,
        incoming: VariableState,
    ): LogicalVariableFlow {
        val segments = splitLogicalSegments(children, CrystalTypes.AND_AND)
        var result = flowLogicalOperand(segments.first(), name, incoming)
        for (segment in segments.drop(1)) {
            if (!result.flow.fallsThrough) return result
            result = combineLogical(
                result,
                flowLogicalOperand(segment, name, result.flow.state),
                andOperator = true,
            )
        }
        return result
    }

    private fun splitLogicalSegments(
        children: List<PsiElement>,
        operator: com.intellij.psi.tree.IElementType,
    ): List<List<PsiElement>> {
        val segments = mutableListOf<MutableList<PsiElement>>(mutableListOf())
        for (child in children) {
            if (child.node.elementType == operator) {
                segments.add(mutableListOf())
            } else {
                segments.last().add(child)
            }
        }
        return segments
    }

    private fun flowLogicalOperand(
        elements: List<PsiElement>,
        name: String,
        incoming: VariableState,
    ): LogicalVariableFlow {
        val flow = flowExpressionSegment(elements, name, incoming)
        val valueTruthiness = elements.singleOrNull()?.let(::truthiness) ?: Truthiness.MIXED
        return LogicalVariableFlow(flow, valueTruthiness)
    }

    private fun combineLogical(
        left: LogicalVariableFlow,
        right: LogicalVariableFlow,
        andOperator: Boolean,
    ): LogicalVariableFlow {
        val continuedRight = right.flow.withPriorEffects(left.flow)
        return when (left.truthiness) {
            Truthiness.ALWAYS_TRUTHY -> if (andOperator) {
                right.copy(flow = continuedRight)
            } else {
                left
            }
            Truthiness.ALWAYS_FALSY -> if (andOperator) {
                left
            } else {
                right.copy(flow = continuedRight)
            }
            Truthiness.MIXED -> {
                val flow = mergeFlows(listOf(left.flow, continuedRight))
                val skippedTruthiness = if (andOperator) Truthiness.ALWAYS_FALSY else Truthiness.ALWAYS_TRUTHY
                val resultTruthiness = if (right.flow.fallsThrough) {
                    mergeTruthiness(skippedTruthiness, right.truthiness)
                } else {
                    skippedTruthiness
                }
                LogicalVariableFlow(flow, resultTruthiness)
            }
        }
    }

    private fun mergeTruthiness(left: Truthiness, right: Truthiness): Truthiness =
        if (left == right) left else Truthiness.MIXED

    private fun flowExpressionSegment(
        elements: List<PsiElement>,
        name: String,
        incoming: VariableState,
    ): VariableFlow {
        val firstType = elements.firstOrNull()?.node?.elementType
        if (firstType == CrystalTypes.RETURN || firstType == CrystalTypes.BREAK || firstType == CrystalTypes.NEXT) {
            val kind = when (firstType) {
                CrystalTypes.RETURN -> AbruptKind.RETURN
                CrystalTypes.BREAK -> AbruptKind.BREAK
                else -> AbruptKind.NEXT
            }
            var state = incoming
            val exceptional = mutableListOf<VariableState>()
            val exits = mutableListOf<VariableExit>()
            for (value in elements.drop(1)) {
                if (value !is CrystalAssignment && value !is CrystalExpression) continue
                val flow = flowElement(value, name, state)
                exceptional.addAll(flow.exceptionalStates)
                exits.addAll(flow.abruptExits)
                if (!flow.fallsThrough) return flow.copy(
                    exceptionalStates = exceptional,
                    abruptExits = exits,
                )
                state = flow.state
            }
            exits.add(VariableExit(kind, state))
            return VariableFlow(VariableState.Unknown, false, exceptional, exits)
        }

        var state = incoming
        val exceptional = mutableListOf<VariableState>()
        val exits = mutableListOf<VariableExit>()
        for (element in elements) {
            if (element !is CrystalAssignment && element !is CrystalExpression &&
                element !is CrystalGroupedExpression && !containsAssignment(element, name) &&
                !containsActiveHeredoc(element) && !containsExpressionAbrupt(element)
            ) continue
            val flow = flowElement(element, name, state)
            exceptional.addAll(flow.exceptionalStates)
            exits.addAll(flow.abruptExits)
            if (!flow.fallsThrough) return flow.copy(
                exceptionalStates = exceptional,
                abruptExits = exits,
            )
            state = flow.state
        }
        return VariableFlow(state, true, exceptional, exits)
    }

    private fun flowNestedEvaluation(
        element: PsiElement,
        name: String,
        incoming: VariableState
    ): VariableFlow {
        if (element is CrystalBlock) return flowElement(element, name, incoming)
        if (element is CrystalExpression || element is CrystalGroupedExpression || element is CrystalBareArgument) {
            return flowExpression(element, name, incoming)
        }
        var state = incoming
        val exceptional = mutableListOf<VariableState>()
        val exits = mutableListOf<VariableExit>()
        for (child in significantChildren(element)) {
            val relevant = containsAssignment(child, name) || containsActiveHeredoc(child) ||
                containsExpressionAbrupt(child)
            if (!relevant) {
                if (mayRaise(child)) exceptional.add(state)
                continue
            }
            val next = if (child is CrystalAssignment || child is CrystalNestedIndexedAssignment) {
                flowElement(child, name, state)
            } else {
                flowNestedEvaluation(child, name, state)
            }
            exceptional.addAll(next.exceptionalStates)
            exits.addAll(next.abruptExits)
            if (!next.fallsThrough) return next.copy(
                exceptionalStates = exceptional,
                abruptExits = exits,
            )
            state = next.state
        }
        if (isPotentiallyRaisingOperation(element)) exceptional.add(state)
        return VariableFlow(state, true, exceptional, exits)
    }

    private fun containsActiveHeredoc(element: PsiElement): Boolean =
        activeHeredocBodies.keys.any { marker -> element === marker || PsiTreeUtil.isAncestor(element, marker, true) }

    private fun containsExpressionAbrupt(element: PsiElement): Boolean {
        fun contains(current: PsiElement): Boolean {
            if (current !== element &&
                (isScopeBoundary(current) || current is CrystalProcLiteral || current is CrystalBlock)
            ) return false
            return current.node.getChildren(null).any { child ->
                child.elementType == CrystalTypes.RETURN || child.elementType == CrystalTypes.BREAK ||
                    child.elementType == CrystalTypes.NEXT || contains(child.psi)
            }
        }
        return contains(element)
    }

    private fun mergeStates(states: List<VariableState>): VariableState {
        if (states.all { it is VariableState.Unbound }) return VariableState.Unbound
        if (states.any { it is VariableState.Unbound || it is VariableState.Unknown }) return VariableState.Unknown
        val bound = states.filterIsInstance<VariableState.Bound>()
        val provenance = bound.map { it.provenance }.distinct().singleOrNull() ?: CrystalVariableProvenance.MIXED
        var methods = bound.first().guaranteedMethods
        if (methods.isNotEmpty()) {
            for (state in bound.drop(1)) {
                if (methods.isEmpty()) break
                methods = methods.mapNotNull { (scope, names) ->
                    val common = names.intersect(state.guaranteedMethods[scope].orEmpty())
                    if (common.isEmpty()) null else scope to common
                }.toMap()
            }
        }
        return VariableState.Bound(mergeKnown(bound.map { it.value }), provenance, methods)
    }

    private fun mergeFlows(flows: List<VariableFlow>): VariableFlow {
        val falling = flows.filter { it.fallsThrough }
        return VariableFlow(
            if (falling.isEmpty()) VariableState.Unknown else mergeStates(falling.map { it.state }),
            falling.isNotEmpty(),
            flows.flatMap { it.exceptionalStates },
            flows.flatMap { it.abruptExits },
        )
    }

    private fun exceptionalIncoming(flow: VariableFlow, fallback: VariableState): VariableState =
        flow.exceptionalStates.takeIf { it.isNotEmpty() }?.let(::mergeStates) ?: fallback

    private fun mayRaise(element: PsiElement): Boolean {
        if (element.node.elementType in setOf(
                CrystalTypes.INTEGER_LITERAL,
                CrystalTypes.FLOAT_LITERAL,
                CrystalTypes.STRING_LITERAL,
                CrystalTypes.CHAR_LITERAL,
                CrystalTypes.SYMBOL_LITERAL,
                CrystalTypes.TRUE,
                CrystalTypes.FALSE,
                CrystalTypes.NIL
            )) return false
        if (element is CrystalStringExpression || element is CrystalSymbolStringExpression ||
            element is CrystalHeredocLiteral || element is CrystalOperatorSymbol) return false
        if (element is CrystalArrayLiteral) return element.expressionList?.expressionList.orEmpty().any(::mayRaise)
        if (element is CrystalTupleLiteral) return tupleElements(element).any(::mayRaise)
        if (element is CrystalHashLiteral) return element.hashEntryList?.hashEntryList.orEmpty()
            .flatMap { it.expressionList }.any(::mayRaise)
        if (element is CrystalMethodCallExpression || element is CrystalBareMethodCallExpression ||
            element is CrystalDotCallAccess || element is CrystalCommandExpression) return true
        if (PsiTreeUtil.findChildOfType(element, CrystalMethodCallExpression::class.java) != null ||
            PsiTreeUtil.findChildOfType(element, CrystalBareMethodCallExpression::class.java) != null ||
            PsiTreeUtil.findChildOfType(element, CrystalDotCallAccess::class.java) != null) return true
        val variable = element as? CrystalVariableReference
            ?: PsiTreeUtil.findChildOfType(element, CrystalVariableReference::class.java)
        if (variable != null) return resolveVariableValue(variable.text, variable) !is VariableState.Bound
        val children = significantChildren(element)
        if (children.size == 1) return mayRaise(children.single())
        return children.any(::mayRaise)
    }

    private fun isPotentiallyRaisingOperation(element: PsiElement): Boolean =
        element is CrystalMethodCallExpression || element is CrystalBareMethodCallExpression ||
            element is CrystalDotCallAccess || element is CrystalCommandExpression

    private fun containsAssignment(element: PsiElement, name: String): Boolean {
        if (isScopeBoundary(element) && element !is CrystalBlock) return false
        if (element is CrystalAssignment && assignmentName(element) == name) return true
        if (element is CrystalPropertyDeclaration && propertyDeclarationName(element) == name) return true
        val children = significantChildren(element)
        if (children.indices.any { idx ->
                idx > 0 && children[idx].node.elementType == CrystalTypes.ASSIGN && children[idx - 1].text == name
            }
        ) return true
        return element.children.any { containsAssignment(it, name) }
    }

    private fun propertyDeclarationName(property: CrystalPropertyDeclaration): String? =
        property.instanceVarAccess?.text
            ?: property.classVarAccess?.text
            ?: property.node.findChildByType(CrystalTypes.IDENTIFIER)?.psi
                ?.takeIf { property.node.findChildByType(CrystalTypes.SELF) == null && property.parent is CrystalStatement }
                ?.text

    private fun isLocalVariableOrParameter(reference: CrystalVariableReference): Boolean {
        val ref = reference.reference as? CrystalReference ?: return false
        return ref.resolveLocalDeclaration() != null
    }

    private fun assignmentName(assignment: CrystalAssignment): String? =
        (assignment as? PsiNameIdentifierOwner)?.name
            ?: assignment.instanceVarAccess?.text
            ?: assignment.classVarAccess?.text

    private fun resolveUnqualifiedCall(name: String?, call: PsiElement): CrystalTypeResolution {
        name ?: return CrystalTypeResolution.Unknown
        val enclosingMethod = PsiTreeUtil.getParentOfType(call, CrystalMethodDefinition::class.java)
        val ownerName = CrystalPsiUtils.callSiteOwnerQualifiedName(call)
        if (ownerName != null) {
            val identity = TypeIdentity(ownerName.substringAfterLast("::"), ownerName)
            val collection = hierarchy.collectNamedMethods(
                identity.toShared(),
                if (enclosingMethod?.let(CrystalPsiUtils::isSelfMethod) == true) {
                    CrystalReceiverMode.STATIC
                } else {
                    CrystalReceiverMode.INSTANCE
                },
                name
            )
            if (!collection.complete) return CrystalTypeResolution.Unknown
            val candidates = withoutRequiredBlockOverloads(collection.methods, call)
            if (candidates.isNotEmpty()) {
                // Multiple overloads may still agree on their return type: every
                // String#gsub overload declares `: String`, so the chain's type is
                // determinable even though the argument shapes differ. Diverging
                // or missing annotations stay Unknown (honest).
                if (candidates.size > 1 && candidates.any { it.typeReference == null }) {
                    return CrystalTypeResolution.Unknown
                }
                val returns = candidates.map { method ->
                    val declaredTrimmed = method.typeReference?.text?.trim()
                    if (declaredTrimmed == "self") knownType(ownerName)
                    else if (declaredTrimmed == "self?") parseTypeSet("$ownerName | Nil")
                    else resolveMethodReturn(method)
                }
                if (returns.distinct().size != 1) return CrystalTypeResolution.Unknown
                return returns.first()
            }
        }
        val topLevel = methods(name).filter {
            (it.stub?.ownerQualifiedName ?: CrystalPsiUtils.methodOwnerQualifiedName(it)) == null &&
                !CrystalPsiUtils.isSelfMethod(it)
        }
        return if (topLevel.size == 1) resolveMethodReturn(topLevel.single()) else CrystalTypeResolution.Unknown
    }

    fun resolveMethodReturn(method: CrystalMethodDefinition): CrystalTypeResolution {
        CrystalStaticDeclarations.accessorOrigin(method)?.let { origin ->
            val declared = method.typeReference?.text?.let(::parseTypeSet) as? CrystalTypeResolution.Known
                ?: return CrystalTypeResolution.Unknown
            val qualified = declared.types.mapNotNull { type ->
                // The compiler defines Nil without any Crystal source, so an
                // unindexed Nil branch must not erase the resolvable branches'
                // shared result (`matches the nilable-local lookup rule`).
                if (type.name == "Nil") return@mapNotNull type
                val identity = resolveType(type.name, origin) ?: return CrystalTypeResolution.Unknown
                type.copy(name = identity.qualifiedName)
            }
            return CrystalTypeResolution.Known(qualified)
        }
        method.typeReference?.text?.let { return parseTypeSet(it) }
        methodReturnMemo[method]?.let { return it }
        if (!resolvingMethods.add(method)) return CrystalTypeResolution.Unknown
        val body = method.methodBody
        if (body == null) {
            resolvingMethods.remove(method)
            return CrystalTypeResolution.Unknown
        }
        val execution = analyzeProtectedBody(
            body.statementList,
            body.rescueClauseList,
            body.elseClause,
            body.ensureClause
        )
        val results = execution.returns + if (execution.fallsThrough) listOfNotNull(execution.value) else emptyList()
        val result = mergeKnown(results)
        resolvingMethods.remove(method)
        methodReturnMemo[method] = result
        return result
    }

    private fun analyzeStatementList(statementList: CrystalStatementList?): ExecutionResult {
        val returns = mutableListOf<CrystalTypeResolution>()
        var fallsThrough = true
        var value: CrystalTypeResolution? = knownType("Nil")
        val statements = statementList?.statementList.orEmpty()
        if (statements.isEmpty() && statementList != null && hasMacroGeneratedContent(statementList)) {
            // A body whose visible statements are entirely macro-generated
            // (def colorize_text_styles with {% begin %} chains) has an
            // unknown generated return type — the empty-body `Nil` default
            // would poison tracked variable types (ameba util.cr).
            return ExecutionResult(emptyList(), CrystalTypeResolution.Unknown, true)
        }
        for (statement in statements) {
            if (!fallsThrough) break
            val execution = analyzeStatement(statement)
            returns.addAll(execution.returns)
            fallsThrough = execution.fallsThrough
            value = if (fallsThrough) execution.value else null
        }
        return ExecutionResult(returns, value, fallsThrough)
    }

    private fun hasMacroGeneratedContent(element: PsiElement): Boolean =
        PsiTreeUtil.findChildOfType(element, CrystalMacroControl::class.java) != null ||
            PsiTreeUtil.findChildOfType(element, CrystalMacroInterpolation::class.java) != null

    private fun analyzeStatement(statement: CrystalStatement): ExecutionResult {
        // Macro-control statements ({% begin %}, {% for %}...) compile to
        // generated code but carry no parser-visible value. Their earlier
        // fall-through to the empty-body `Nil` default poisoned inferred
        // method returns (ameba colorize_text_styles); a macro statement
        // contributes no value and lets the previous statement's value stand.
        if (PsiTreeUtil.getChildOfType(statement, CrystalMacroControl::class.java) != null) {
            return ExecutionResult(emptyList(), null, true)
        }
        statement.returnStatement?.let { returnStatement ->
            val result = resolveAbruptValues(returnStatement.valueElements())
            val postfix = returnStatement.postfixModifier
            return if (postfix == null) {
                ExecutionResult(listOf(result), null, false)
            } else if (postfix.node.findChildByType(CrystalTypes.RESCUE) != null &&
                returnStatement.valueElements().any(::mayRaise)
            ) {
                ExecutionResult(listOf(result, resolve(postfix.conditionElement())), null, false)
            } else if (postfix.node.findChildByType(CrystalTypes.RESCUE) != null) {
                ExecutionResult(listOf(result), null, false)
            } else {
                ExecutionResult(listOf(result), knownType("Nil"), true)
            }
        }
        statement.ifStatement?.let { return analyzeIf(it) }
        statement.unlessStatement?.let { return analyzeUnless(it) }
        statement.whileStatement?.let { return analyzeLoop(it.statementList) }
        statement.untilStatement?.let { return analyzeLoop(it.statementList) }
        statement.forStatement?.let { return analyzeLoop(it.statementList) }
        statement.beginStatement?.let { begin ->
            return analyzeProtectedBody(begin.statementList, begin.rescueClauseList, begin.elseClause, begin.ensureClause)
        }
        val case = statement.expressionStatement?.expressionList?.firstOrNull()?.let {
            PsiTreeUtil.findChildOfType(it, CrystalCaseStatement::class.java)
        }
        if (case != null) return analyzeCase(case)
        return ExecutionResult(emptyList(), resolve(statement), true)
    }

    private fun analyzeIf(statement: CrystalIfStatement): ExecutionResult = mergeExecutions(
        listOf(analyzeStatementList(statement.statementList)) +
            statement.elsifClauseList.map { analyzeStatementList(it.statementList) } +
            (statement.elseClause?.statementList?.let { listOf(analyzeStatementList(it)) }
                ?: listOf(ExecutionResult(emptyList(), knownType("Nil"), true)))
    )

    private fun analyzeUnless(statement: CrystalUnlessStatement): ExecutionResult = mergeExecutions(
        listOf(analyzeStatementList(statement.statementList)) +
            (statement.elseClause?.statementList?.let { listOf(analyzeStatementList(it)) }
                ?: listOf(ExecutionResult(emptyList(), knownType("Nil"), true)))
    )

    private fun analyzeLoop(body: CrystalStatementList?): ExecutionResult {
        val bodyExec = analyzeStatementList(body)
        // A loop body may execute zero times (evaluating to Nil) or exit via
        // an explicit `return` inside the body; include both in method returns.
        return ExecutionResult(bodyExec.returns, knownType("Nil"), true)
    }

    private fun analyzeCase(statement: CrystalCaseStatement): ExecutionResult {
        val branches = significantChildren(statement).mapNotNull {
            when (it) {
                is CrystalWhenClause -> analyzeStatementList(it.statementList)
                is CrystalInClause -> analyzeStatementList(it.statementList)
                else -> null
            }
        }
        return mergeExecutions(
            branches + (statement.elseClause?.statementList?.let { listOf(analyzeStatementList(it)) }
                ?: listOf(ExecutionResult(emptyList(), knownType("Nil"), true)))
        )
    }

    private fun analyzeProtectedBody(
        body: CrystalStatementList?,
        rescues: List<CrystalRescueClause>,
        elseClause: CrystalElseClause?,
        ensureClause: CrystalEnsureClause?
    ): ExecutionResult {
        val normal = analyzeStatementList(body)
        val rescueResults = rescues.map { analyzeStatementList(it.statementList) }
        val elseResult = if (elseClause != null && normal.fallsThrough) {
            analyzeStatementList(elseClause.statementList)
        } else {
            null
        }
        val fallingValues = buildList {
            if (elseResult == null && normal.fallsThrough) add(normal.value ?: CrystalTypeResolution.Unknown)
            rescueResults.filter { it.fallsThrough }.forEach { add(it.value ?: CrystalTypeResolution.Unknown) }
            if (elseResult?.fallsThrough == true) add(elseResult.value ?: CrystalTypeResolution.Unknown)
        }
        val protected = ExecutionResult(
            normal.returns + rescueResults.flatMap { it.returns } + elseResult?.returns.orEmpty(),
            fallingValues.takeIf { it.isNotEmpty() }?.let(::mergeKnown),
            fallingValues.isNotEmpty()
        )
        val ensure = ensureClause?.statementList?.let(::analyzeStatementList) ?: return protected
        return if (ensure.fallsThrough) {
            ExecutionResult(protected.returns + ensure.returns, protected.value, protected.fallsThrough)
        } else {
            ExecutionResult(ensure.returns, null, false)
        }
    }

    private fun mergeExecutions(executions: List<ExecutionResult>): ExecutionResult {
        val falling = executions.filter { it.fallsThrough }
        val value = if (falling.isEmpty()) null else mergeKnown(falling.map {
            it.value ?: CrystalTypeResolution.Unknown
        })
        return ExecutionResult(executions.flatMap { it.returns }, value, falling.isNotEmpty())
    }

    private fun resolveTypeIdentity(typeName: String, element: PsiElement): TypeIdentity? {
        val normalized = typeName.substringBefore('(').removePrefix("::").trim()
        val simpleName = normalized.substringAfterLast("::")
        if (simpleName.isEmpty()) return null
        for (candidate in typeIdentityCandidates(normalized, typeName.startsWith("::"), element)) {
            val identities = exactTypeIdentities(simpleName, candidate)
            if (identities.size > 1) return null
            identities.singleOrNull()?.let { return TypeIdentity(it.simpleName, it.qualifiedName) }
        }
        return null
    }

    /**
     * Type aliases are declarations in the alias index whose target lives in
     * the alias's `typeReference`. When the name itself resolves to no type,
     * a single visible alias with this exact (possibly qualified) name
     * unwraps to its target's identity — generic arguments drop, mirroring
     * the ordinary type-name normalization. Alias-to-alias chains recurse
     * with a depth guard; an ambiguous or unresolvable target stays null so
     * no arbitrary match is ever used.
     */
    private fun resolveAliasType(typeName: String, element: PsiElement, depth: Int = 0): TypeIdentity? {
        if (depth >= ALIAS_UNWRAP_LIMIT) return null
        val normalized = typeName.substringBefore('(').removePrefix("::").trim()
        val simpleName = normalized.substringAfterLast("::")
        if (simpleName.isEmpty() || simpleName[0].isLowerCase()) return null
        val aliases = CrystalIndexService.findAliases(simpleName, context.project, GlobalSearchScope.allScope(context.project))
            .filter(effectiveSources::contains)
        for (candidate in typeIdentityCandidates(normalized, typeName.startsWith("::"), element)) {
            val matched = aliases.filter { CrystalPsiUtils.buildQualifiedName(it) == candidate }
            if (matched.size > 1) return null
            matched.singleOrNull()?.let { alias ->
                val target = alias.typeReference?.text?.takeIf { it.isNotBlank() } ?: return null
                return resolveTypeIdentity(target, alias) ?: resolveAliasType(target, alias, depth + 1)
            }
        }
        return null
    }

    private fun exactTypeIdentities(simpleName: String, qualifiedName: String): List<CrystalTypeIdentity> {
        val written = types(simpleName).mapNotNull(CrystalPsiUtils::buildQualifiedName).filter { it == qualifiedName }
        // Macro-forged classes:
        val forgedMatched = forgedClassDeclarations(simpleName).any {
            CrystalPsiUtils.forgedClassQualifiedName(it, simpleName) == qualifiedName
        }
        return (written.map { CrystalTypeIdentity(simpleName, it) } + records(simpleName)
            .filter { it.qualifiedName == qualifiedName }
            .map { CrystalTypeIdentity(simpleName, it.qualifiedName) } +
            listOfNotNull(CrystalTypeIdentity(simpleName, qualifiedName).takeIf { forgedMatched }))
            .distinct()
    }

    /** Index misses are authoritative; never scan the require closure for a name. */
    private fun forgedClassDeclarations(simpleName: String): List<CrystalClassDefinition> =
        forgedClassCache.getOrPut(simpleName) {
            if (effectiveSources.files.isEmpty()) emptyList() else {
                CrystalIndexService.findForgedClasses(
                    simpleName, context.project, GlobalSearchScope.allScope(context.project),
                ).filter(effectiveSources::contains).toList()
            }
        }

    private val forgedClassCache = mutableMapOf<String, List<CrystalClassDefinition>>()

    private fun typeIdentityCandidates(
        normalized: String,
        absolute: Boolean,
        element: PsiElement
    ): List<String> {
        if (absolute) return listOf(normalized)
        return CrystalPsiUtils.buildLexicalQualifiedNameCandidates(normalized, element).toList()
    }

    private fun resolveArray(array: CrystalArrayLiteral): CrystalTypeResolution {
        array.typeReference?.text?.let { return knownType("Array(${it.trim()})") }
        val expressions = array.expressionList?.expressionList.orEmpty()
        if (expressions.isEmpty()) return CrystalTypeResolution.Unknown
        val elementTypes = mergeKnown(expressions.map(::resolve)) as? CrystalTypeResolution.Known
            ?: return CrystalTypeResolution.Unknown
        return knownType("Array(${elementTypes.types.joinToString(" | ") { it.name }})")
    }

    private fun resolveHash(hash: CrystalHashLiteral): CrystalTypeResolution {
        val entries = hash.hashEntryList?.hashEntryList.orEmpty()

        // `{} of Key => Value` declares the hash element types right at the
        // empty literal; the written pair is exact, unlike entry inference.
        if (entries.isEmpty()) {
            val declaredTypes = hash.node.getChildren(null)
                .filter { it.elementType == CrystalTypes.TYPE_REFERENCE }
            if (hash.node.findChildByType(CrystalTypes.OF) != null && declaredTypes.size == 2) {
                return knownType(
                    "Hash(${declaredTypes[0].text.filterNot(Char::isWhitespace)}, " +
                        "${declaredTypes[1].text.filterNot(Char::isWhitespace)})"
                )
            }
            return CrystalTypeResolution.Unknown
        }

        // `{a: 1, b: "x"}` (colon syntax, identifier keys) is a NAMED TUPLE literal;
        // only `=>` builds a Hash. Mixed forms are not valid crystal.
        val allColonNamed = entries.all { entry ->
            entry.node.findChildByType(CrystalTypes.COLON) != null &&
                entry.node.findChildByType(CrystalTypes.DOUBLE_ARROW) == null
        }
        if (allColonNamed && entries.isNotEmpty()) {
            var allIdentifiers = true
            val parts = mutableListOf<String>()
            for (entry in entries) {
                val exprs = entry.expressionList
                val nameExpr = exprs.getOrNull(0)
                val nameText = nameExpr?.text?.trim().orEmpty()
                if (!Regex("[a-z_][A-Za-z0-9_]*").matches(nameText)) {
                    allIdentifiers = false
                    break
                }
                val valueType = exprs.lastOrNull()?.let(::resolve)
                    as? CrystalTypeResolution.Known
                    ?: return CrystalTypeResolution.Unknown
                parts.add("$nameText: ${valueType.types.joinToString(" | ") { it.name }}")
            }
            if (allIdentifiers && parts.isNotEmpty()) {
                return knownType("NamedTuple(${parts.joinToString(", ")})")
            }
        }

        val keys = entries.map { entry ->
            if (entry.node.findChildByType(CrystalTypes.COLON) != null) {
                knownType("Symbol")
            } else {
                entry.expressionList.getOrNull(0)?.let(::resolve) ?: CrystalTypeResolution.Unknown
            }
        }
        val values = entries.map { entry ->
            if (entry.node.findChildByType(CrystalTypes.COLON) != null) {
                entry.expressionList.lastOrNull()?.let(::resolve) ?: CrystalTypeResolution.Unknown
            } else {
                entry.expressionList.getOrNull(1)?.let(::resolve) ?: CrystalTypeResolution.Unknown
            }
        }
        val keyTypes = mergeKnown(keys) as? CrystalTypeResolution.Known ?: return CrystalTypeResolution.Unknown
        val valueTypes = mergeKnown(values) as? CrystalTypeResolution.Known ?: return CrystalTypeResolution.Unknown
        return knownType(
            "Hash(${keyTypes.types.joinToString(" | ") { it.name }}, ${valueTypes.types.joinToString(" | ") { it.name }})"
        )
    }

    private fun resolveTuple(tuple: CrystalTupleLiteral): CrystalTypeResolution {
        return resolveTupleValues(tupleElements(tuple))
    }

    /**
     * Tuple entries in source order, including assignment entries
     * (`{real_inf_sign = @real.infinite?, ...}`). The shared expression-list
     * node still wraps them; flattened accessors cannot preserve order across
     * the two shapes, so children are traversed directly.
     */
    private fun tupleElements(tuple: CrystalTupleLiteral): List<PsiElement> =
        tuple.expressionList.children.mapNotNull { child ->
            child.takeIf { it is CrystalAssignment || it is CrystalExpression }
        }

    private fun resolveAbruptValues(values: List<PsiElement>): CrystalTypeResolution = when (values.size) {
        0 -> knownType("Nil")
        1 -> resolve(values.single())
        else -> resolveTupleValues(values)
    }

    private fun resolveTupleValues(values: List<PsiElement>): CrystalTypeResolution {
        val results = values.map(::resolve)
        if (results.any { it is CrystalTypeResolution.Unknown }) return CrystalTypeResolution.Unknown
        val names = results.map { (it as CrystalTypeResolution.Known).types.joinToString(" | ") { type -> type.name } }
        return knownType("Tuple(${names.joinToString(", ")})")
    }

    /**
     * Percent literals are fully typed at compile time, even when empty:
     * %w/%W → Array(String), %i/%I → Array(Symbol), %r → Regex,
     * %x and plain %/%q/%Q → String. The BEGIN token discriminates the
     * array forms; regex vs string content is distinguished by content token.
     */
    private fun resolvePercentLiteral(literal: CrystalPercentLiteral): CrystalTypeResolution {
        val node = literal.node
        return when {
            node.findChildByType(CrystalTypes.PERCENT_WORD_ARRAY_BEGIN) != null -> knownType("Array(String)")
            node.findChildByType(CrystalTypes.PERCENT_SYMBOL_BEGIN) != null -> knownType("Array(Symbol)")
            node.findChildByType(CrystalTypes.REGEX_LITERAL) != null -> knownType("Regex")
            else -> knownType("String")
        }
    }

    private fun resolveLogical(leftElement: PsiElement, rightElement: PsiElement, andOperator: Boolean): CrystalTypeResolution {
        val left = resolve(leftElement) as? CrystalTypeResolution.Known ?: return CrystalTypeResolution.Unknown
        val right by lazy { resolve(rightElement) }
        return when (truthiness(leftElement)) {
            Truthiness.ALWAYS_TRUTHY -> if (andOperator) right else left
            Truthiness.ALWAYS_FALSY -> if (andOperator) left else right
            Truthiness.MIXED -> {
                val returnedLeft = left.types.filter { type ->
                    if (andOperator) type.name == "Nil" || type.name == "Bool"
                    else type.name != "Nil"
                }
                val rightReachable = left.types.any { it.name == "Bool" || if (andOperator) it.name != "Nil" else it.name == "Nil" }
                mergeKnown(listOfNotNull(
                    returnedLeft.takeIf { it.isNotEmpty() }?.let(CrystalTypeResolution::Known),
                    right.takeIf { rightReachable }
                ))
            }
        }
    }

    private fun truthiness(element: PsiElement): Truthiness {
        val normalized = CrystalReceiverExpression.normalize(element)
        return when (normalized.node.elementType) {
            CrystalTypes.TRUE -> Truthiness.ALWAYS_TRUTHY
            CrystalTypes.FALSE, CrystalTypes.NIL -> Truthiness.ALWAYS_FALSY
            else -> {
                val known = resolve(normalized) as? CrystalTypeResolution.Known ?: return Truthiness.MIXED
                val canBeFalsy = known.types.any { it.name == "Nil" || it.name == "Bool" }
                val canBeTruthy = known.types.any { it.name != "Nil" }
                when {
                    canBeFalsy && canBeTruthy -> Truthiness.MIXED
                    canBeFalsy -> Truthiness.ALWAYS_FALSY
                    else -> Truthiness.ALWAYS_TRUTHY
                }
            }
        }
    }

    private fun resolveInteger(text: String): CrystalTypeResolution {
        val normalized = text.lowercase().replace("_", "")
        val name = when {
            normalized.endsWith("i8") -> "Int8"
            normalized.endsWith("i16") -> "Int16"
            normalized.endsWith("i32") -> "Int32"
            normalized.endsWith("i64") -> "Int64"
            normalized.endsWith("i128") -> "Int128"
            normalized.endsWith("u8") -> "UInt8"
            normalized.endsWith("u16") -> "UInt16"
            normalized.endsWith("u32") -> "UInt32"
            normalized.endsWith("u64") -> "UInt64"
            normalized.endsWith("u128") -> "UInt128"
            else -> "Int32"
        }
        val hasSuffix = INTEGER_SUFFIXES.any(normalized::endsWith)
        return knownType(name, isUnsuffixedNumericLiteral = !hasSuffix)
    }

    private fun resolveFloat(text: String): CrystalTypeResolution {
        val normalized = text.lowercase().replace("_", "")
        val name = if (normalized.endsWith("f32")) "Float32" else "Float64"
        return knownType(name, isUnsuffixedNumericLiteral = !normalized.endsWith("f32") && !normalized.endsWith("f64"))
    }

    private fun firstExpressionChild(element: PsiElement): PsiElement? {
        val children = significantChildren(element)
        val colonIndex = children.indexOfFirst { it.node.elementType == CrystalTypes.COLON }
        val valueChildren = if (colonIndex > 0) children.drop(colonIndex + 1) else children
        return valueChildren.firstOrNull {
            it.node.elementType !in setOf(CrystalTypes.IDENTIFIER, CrystalTypes.STAR, CrystalTypes.DOUBLE_STAR)
        }
    }

    private fun assignmentRhs(assignment: CrystalAssignment): PsiElement? =
        assignment.assignment ?: assignment.nestedIndexedAssignment ?: assignment.expression

    private fun methodName(element: PsiElement): String? = element.node.getChildren(null).firstOrNull {
        it.elementType == CrystalTypes.IDENTIFIER || it.elementType == CrystalTypes.CONSTANT
    }?.text

    private fun promote(element: PsiElement): PsiElement = when {
        element.parent is CrystalVariableReference || element.parent is CrystalInstanceVarAccess ||
            element.parent is CrystalClassVarAccess -> element.parent
        else -> element
    }

    private fun significantChildren(element: PsiElement): List<PsiElement> =
        element.node.getChildren(null).map { it.psi }.filterNot {
            it is PsiWhiteSpace || it.node.elementType == CrystalTypes.NEWLINE
        }

    private fun isScopeBoundary(element: PsiElement): Boolean =
        element is CrystalMethodDefinition || element is CrystalMacroDefinition || isTypeBoundary(element) || element is PsiFile

    private fun isTypeBoundary(element: PsiElement): Boolean =
        CrystalPsiUtils.isTypeDefinition(element)

    private fun types(name: String): List<CrystalNamedElement> = typeCache.getOrPut(name) {
        CrystalIndexService.findTypes(name, context.project, GlobalSearchScope.allScope(context.project))
            .filter(effectiveSources::contains)
            .toList() + finishedTypes.filter { it.name == name }
    }

    private fun methods(name: String): List<CrystalMethodDefinition> = methodCache.getOrPut(name) {
        CrystalIndexService.findMethods(name, context.project, GlobalSearchScope.allScope(context.project))
            .filter(effectiveSources::contains)
            .toList()
    }

    private val hasPrimitivesConversions by lazy {
        val manager = com.intellij.psi.PsiManager.getInstance(context.project)
        effectiveSources.files.any { vf ->
            vf.name == "primitives.cr" &&
                manager.findFile(vf)?.text?.let { PRIMITIVES_NUMERIC_FOR.containsMatchIn(it) } == true
        }
    }

    private fun explicitInstanceMethodNames(explicit: List<CrystalMethodDefinition>, owner: String): Set<String> =
        explicit.asSequence()
            .filter {
                !CrystalPsiUtils.isSelfMethod(it) &&
                    (it.stub?.ownerQualifiedName ?: CrystalPsiUtils.methodOwnerQualifiedName(it)) == owner
            }
            .mapNotNull { it.name }
            .toSet()

    private fun classMethods(name: String): List<CrystalMethodDefinition> = methodsByTypeCache.getOrPut(name) {
        val explicit = CrystalIndexService.findMethodsByClass(name, context.project, GlobalSearchScope.allScope(context.project))
            .filter(effectiveSources::contains)
            .toList() + types(name).flatMap { declaration ->
            val written = if (declaration in finishedTypes) {
                PsiTreeUtil.findChildrenOfType(declaration, CrystalMethodDefinition::class.java).toList()
            } else emptyList()
            written + CrystalStaticDeclarations.accessorMethods(declaration) +
                if (declaration is CrystalEnumDefinition) CrystalStaticDeclarations.enumPredicates(declaration) else emptyList()
        } + records(name).flatMap { CrystalStaticDeclarations.recordReaders(it.call) }
        if (name == "Pointer") {
            val pointerDeclarations = types(name).filterIsInstance<CrystalStructDefinition>()
                .filter { CrystalPsiUtils.buildQualifiedName(it) == "Pointer" }
            val pointerOwner = pointerDeclarations.firstOrNull {
                PsiTreeUtil.getChildOfType(it, CrystalTypeParameters::class.java) != null
            } ?: pointerDeclarations.firstOrNull() ?: return@getOrPut explicit
            val explicitNames = explicitInstanceMethodNames(explicit, "Pointer")
            return@getOrPut explicit + CrystalStaticDeclarations.pointerMethods(pointerOwner)
                .filter { it.name !in explicitNames }
        }
        if (!hasPrimitivesConversions || name !in CrystalStaticDeclarations.PRIMITIVE_NUMERIC_OR_ABSTRACT_TYPES) {
            return@getOrPut explicit
        }
        val primitiveOwner = types(name).firstOrNull {
            it is CrystalStructDefinition && CrystalPsiUtils.buildQualifiedName(it) == name
        } ?: return@getOrPut explicit
        val explicitNames = explicitInstanceMethodNames(explicit, name)
        explicit + CrystalStaticDeclarations.primitiveNumericMethods(primitiveOwner)
            .filter { it.name !in explicitNames }
    }

    private sealed interface ReceiverState {
        data class TypeObject(val identity: TypeIdentity) : ReceiverState
        data class Values(val result: CrystalTypeResolution) : ReceiverState
    }

    private sealed interface VariableState {
        val result: CrystalTypeResolution
        val provenance: CrystalVariableProvenance
        // Facts for this variable, keyed by the receiver binding's lexical scope.
        val guaranteedMethods: Map<PsiElement, Set<String>> get() = emptyMap()

        data object Unbound : VariableState {
            override val result: CrystalTypeResolution = CrystalTypeResolution.Unknown
            override val provenance: CrystalVariableProvenance = CrystalVariableProvenance.UNKNOWN
        }

        data object Unknown : VariableState {
            override val result: CrystalTypeResolution = CrystalTypeResolution.Unknown
            override val provenance: CrystalVariableProvenance = CrystalVariableProvenance.UNKNOWN
        }

        data class Bound(
            val value: CrystalTypeResolution,
            override val provenance: CrystalVariableProvenance,
            override val guaranteedMethods: Map<PsiElement, Set<String>> = emptyMap(),
        ) : VariableState {
            override val result: CrystalTypeResolution = value
        }
    }

    private fun VariableState.toPublic(): CrystalVariableResolution =
        CrystalVariableResolution(result, provenance)

    private data class VariableFlow(
        val state: VariableState,
        val fallsThrough: Boolean,
        val exceptionalStates: List<VariableState>,
        val abruptExits: List<VariableExit> = emptyList(),
    ) {
        fun withPriorEffects(prior: VariableFlow): VariableFlow =
            copy(
                exceptionalStates = prior.exceptionalStates + exceptionalStates,
                abruptExits = prior.abruptExits + abruptExits,
            )

        companion object {
            fun falling(state: VariableState): VariableFlow = VariableFlow(state, true, emptyList())
        }
    }

    private data class VariableExit(val kind: AbruptKind, val state: VariableState)

    private data class LogicalVariableFlow(val flow: VariableFlow, val truthiness: Truthiness)

    private enum class AbruptKind { RETURN, BREAK, NEXT }

    private data class ExecutionResult(
        val returns: List<CrystalTypeResolution>,
        val value: CrystalTypeResolution?,
        val fallsThrough: Boolean
    )

    private enum class Truthiness { ALWAYS_TRUTHY, ALWAYS_FALSY, MIXED }

    private data class TypeIdentity(val simpleName: String, val qualifiedName: String)

    private fun TypeIdentity.toShared(): CrystalTypeIdentity = CrystalTypeIdentity(simpleName, qualifiedName)
}

private val INTEGER_SUFFIXES = listOf(
    "i8", "i16", "i32", "i64", "i128",
    "u8", "u16", "u32", "u64", "u128"
)

private val BINARY_OPERATOR_TYPES = setOf(
    CrystalTypes.PLUS, CrystalTypes.MINUS, CrystalTypes.STAR, CrystalTypes.SLASH,
    CrystalTypes.DOUBLE_SLASH, CrystalTypes.PERCENT, CrystalTypes.DOUBLE_STAR,
    CrystalTypes.WRAP_PLUS, CrystalTypes.WRAP_MINUS, CrystalTypes.WRAP_STAR,
    CrystalTypes.WRAP_DOUBLE_STAR, CrystalTypes.LSHIFT, CrystalTypes.RSHIFT,
    CrystalTypes.AMPERSAND, CrystalTypes.PIPE, CrystalTypes.CARET,
    CrystalTypes.EQ, CrystalTypes.NEQ, CrystalTypes.LTE, CrystalTypes.LT,
    CrystalTypes.GT, CrystalTypes.GTE, CrystalTypes.SPACESHIP,
    CrystalTypes.CASE_EQ, CrystalTypes.MATCH_OP, CrystalTypes.BANG_TILDE,
    CrystalTypes.AND_AND, CrystalTypes.OR_OR,
)

private val PRIMITIVE_NUMBER_FAMILY_NAMES = setOf(
    "Int8", "Int16", "Int32", "Int64", "Int128",
    "UInt8", "UInt16", "UInt32", "UInt64", "UInt128",
    "Float32", "Float64", "Float", "Int", "Number"
)

private val COMPOUND_ASSIGN_OPERATOR_TYPES = setOf(
    CrystalTypes.PLUS_ASSIGN, CrystalTypes.MINUS_ASSIGN, CrystalTypes.STAR_ASSIGN,
    CrystalTypes.SLASH_ASSIGN, CrystalTypes.DOUBLE_SLASH_ASSIGN, CrystalTypes.PERCENT_ASSIGN,
    CrystalTypes.DOUBLE_STAR_ASSIGN, CrystalTypes.WRAP_PLUS_ASSIGN, CrystalTypes.WRAP_MINUS_ASSIGN,
    CrystalTypes.WRAP_STAR_ASSIGN, CrystalTypes.WRAP_DOUBLE_STAR_ASSIGN,
    CrystalTypes.LSHIFT_ASSIGN, CrystalTypes.RSHIFT_ASSIGN,
    CrystalTypes.AMPERSAND_ASSIGN, CrystalTypes.PIPE_ASSIGN, CrystalTypes.CARET_ASSIGN,
    CrystalTypes.OR_OR_ASSIGN, CrystalTypes.AND_AND_ASSIGN,
)

private val PRIMITIVES_NUMERIC_FOR = Regex("struct\\s+\\{\\{\\s*num\\.id\\s*\\}\\}")
