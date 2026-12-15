package de.magynhard.crystal.psi

import com.intellij.openapi.util.TextRange
import com.intellij.openapi.vfs.VfsUtilCore
import com.intellij.psi.*
import com.intellij.psi.search.GlobalSearchScope
import com.intellij.psi.util.CachedValueProvider
import com.intellij.psi.util.CachedValuesManager
import com.intellij.psi.util.PsiModificationTracker
import com.intellij.psi.util.PsiTreeUtil
import java.util.concurrent.ConcurrentHashMap
import de.magynhard.crystal.analysis.CrystalConstructorResolution
import de.magynhard.crystal.analysis.CrystalRequireGraphService
import de.magynhard.crystal.analysis.CrystalEffectiveSourceSet
import de.magynhard.crystal.analysis.CrystalRequireVisibility
import de.magynhard.crystal.analysis.CrystalStaticDeclarations
import de.magynhard.crystal.analysis.CrystalTypeSetResolver
import de.magynhard.crystal.analysis.CrystalTypeResolutionSession
import de.magynhard.crystal.analysis.CrystalTypeIdentity
import de.magynhard.crystal.analysis.CrystalReceiverMode
import de.magynhard.crystal.completion.CrystalCompletionHelper
import de.magynhard.crystal.sdk.CrystalStdlibResolver
import de.magynhard.crystal.stubs.CrystalIndexService

/**
 * Reference from an identifier usage to its definition (class/module/struct/enum/method/macro/constant).
 *
 * Resolution order:
 * 1. Local scope (fast — walks up PSI tree, no I/O) — for variables and parameters
 * 2. StubIndex lookup (fast — in-memory index) — for types first (lexical type
 *    shadowing wins over same-named constants), then constants, then methods, etc.
 */
class CrystalReference(
    element: PsiElement,
    private val name: String,
    rangeStart: Int,
    rangeLength: Int
) : PsiPolyVariantReferenceBase<PsiElement>(element, TextRange(rangeStart, rangeStart + rangeLength), true) {

    companion object {
        /** Builtin macro-method API module (compiler/crystal/macros.cr). */
        const val CRYSTAL_MACROS_MODULE = "Crystal::Macros"
    }

    override fun resolve(): PsiElement? = multiResolve(false).singleOrNull()?.element

    override fun multiResolve(incompleteCode: Boolean): Array<ResolveResult> {
        if (name.firstOrNull()?.isUpperCase() == true && !CrystalMacroContext.isInMacroContext(element)) {
            CrystalForallBinding.findDeclaration(name, element)?.let {
                return arrayOf(PsiElementResolveResult(it))
            }
            CrystalFfiTypeResolver.resolve(name, element)?.let { targets ->
                return targets.map { PsiElementResolveResult(it) }.toTypedArray()
            }
        }
        if (name == "new" && !CrystalMacroContext.isInMacroContext(element)) {
            return resolveNewTargets().map { PsiElementResolveResult(it) }.toTypedArray()
        }
        return listOfNotNull(resolveOrdinaryDeclaration()).map { PsiElementResolveResult(it) }.toTypedArray()
    }

    private fun resolveNewTargets(): List<PsiElement> {
        resolveLocalDeclaration()?.let { return listOf(it) }
        val sources = CrystalRequireGraphService.getInstance(element.project).effectiveSources(element)
        if (sources.files.isEmpty()) return emptyList()
        val session = CrystalTypeSetResolver.session(element)
        val staticOwner = staticConstructorOwnerQualifiedName(element)
        if (staticOwner != null) {
            return when (val resolution = session.resolveConstructor(staticOwner, element)) {
                is CrystalConstructorResolution.Methods -> resolution.methods
                is CrystalConstructorResolution.Record -> listOf(resolution.recordDefinition)
                is CrystalConstructorResolution.Implicit -> session.findExactTypeDeclarations(resolution.identity)
                is CrystalConstructorResolution.Unavailable -> {
                    val collection = session.collectNamedMethods(
                        resolution.identity,
                        CrystalReceiverMode.STATIC,
                        "new",
                        actualSelf = true,
                        includeModuleEdges = false,
                    )
                    if (collection.complete) collection.methods else emptyList()
                }
                is CrystalConstructorResolution.Abstract,
                is CrystalConstructorResolution.Incomplete,
                -> emptyList()
            }
        }
        val callSiteOwner = CrystalPsiUtils.callSiteOwnerQualifiedName(element)
        if (callSiteOwner != null) {
            val enclosingMethod = PsiTreeUtil.getParentOfType(element, CrystalMethodDefinition::class.java)
            val mode = if (enclosingMethod?.let(CrystalPsiUtils::isSelfMethod) == true) {
                CrystalReceiverMode.STATIC
            } else {
                CrystalReceiverMode.INSTANCE
            }
            val identity = CrystalTypeIdentity(callSiteOwner.substringAfterLast("::"), callSiteOwner)
            val collection = session.collectNamedMethods(identity, mode, "new")
            return if (collection.complete) collection.methods else emptyList()
        }
        return CrystalIndexService.findTopLevelMethods("new", element.project, scope())
            .filter {
                sources.contains(it) &&
                    !CrystalPsiUtils.isSelfMethod(it) &&
                    CrystalPsiUtils.methodOwnerQualifiedName(it) == null
            }
    }

    private fun resolveOrdinaryDeclaration(): PsiElement? {
        // 1. Local scope fallback (fast — no I/O, walks up PSI tree)
        val local = resolveLocalDeclaration()
        if (local != null) return local

        // 2. StubIndex lookup (fast — in-memory index), restricted to the
        //    require-graph visibility of this file. Without this filter, an
        //    undefined name would "resolve" to an arbitrary same-named method
        //    from anywhere in the index (allScope), leaking unrelated
        //    signatures into hover documentation and Go to Definition.
        // Macro context ({{ … }} interpolations, macro bodies): unqualified
        // names resolve to macros or builtin Crystal::Macros macro-methods —
        // never to ordinary project methods (Catalyst::CLI.run must not capture
        // {{ run("…") }}).
        if (CrystalMacroContext.isInMacroContext(element)) {
            val macros = CrystalIndexService.findMacros(name, element.project, scope())
                .filter { it.project == element.project }
            if (macros.isNotEmpty()) {
                return macros.minByOrNull { it.containingFile?.name ?: "" }
            }
            val builtinMacroMethods = CrystalIndexService.findMethods(name, element.project, scope())
                .filter { isBuiltinMacroMethodDef(it) }
            if (builtinMacroMethods.isNotEmpty()) {
                return builtinMacroMethods.minByOrNull { it.containingFile?.name ?: "" }
            }
            return null
        }

        val sources = CrystalRequireGraphService.getInstance(element.project).effectiveSources(element)
        if (sources.files.isEmpty()) return null

        // Share lexical identity lookup with receiver inference: a visible
        // Hash::Entry must never capture Benchmark::IPS::Job's bare Entry.
        val session = CrystalTypeSetResolver.session(element)
        val identity = session.resolveType(name, element)
        if (identity != null) {
            val records = session.findExactRecordDeclarations(identity)
            if (records.isNotEmpty()) return records.singleOrNull()
            val types = session.findExactTypeDeclarations(identity)
            if (types.isNotEmpty()) {
                return types.minWithOrNull(
                    compareBy<CrystalNamedElement> { it.containingFile != element.containingFile }
                        .thenBy { it.containingFile?.virtualFile?.path ?: "" }
                        .thenBy { it.textOffset }
                )
            }
        }

        // Bare CONSTANT reads resolve to constant declarations visible
        // through the require closure (file top level, type and lib bodies).
        // Private globals are file-local; private members follow their owner
        // across reopenings. Same-file declarations win for determinism.
        if (name.firstOrNull()?.isUpperCase() == true) {
            resolveEnclosingEnumConstant(session)?.let { return it }
            val constants = CrystalIndexService.findConstants(name, element.project, scope())
                .filter { isConstantVisible(it, sources, element) }
            if (constants.isNotEmpty()) return deterministicConstant(constants, element)
        }

        if (name == "new") {
            return resolveNewTargets().firstOrNull()
        }

        val methods = CrystalIndexService.findMethods(name, element.project, scope())
            .filter { sources.contains(it) }
        if (methods.isNotEmpty()) return deterministicCandidate(methods)

        // Bare implicit-self reader calls declare no method definition in
        // the index (the reader name comes from the getter?/property macro).
        // Resolve the occurrence to the coupled accessor argument so rename
        // and highlight treat the bare call as a family trigger; real
        // methods, locals and macro shapes keep their precedence above.
        resolveToAccessorArg(session)?.let { return it }
        return resolveToSyntheticMember(session)
    }

    private fun resolveEnclosingEnumConstant(session: CrystalTypeResolutionSession): PsiElement? {
        var current: PsiElement? = element
        while (current != null) {
            val enumDef = PsiTreeUtil.getParentOfType(current, CrystalEnumDefinition::class.java) ?: break
            enumDef.enumBody?.enumConstantList?.firstOrNull {
                it.node.findChildByType(CrystalTypes.CONSTANT)?.text == name
            }?.let { return it }
            val qualifiedName = CrystalPsiUtils.buildQualifiedName(enumDef)
            if (qualifiedName != null) {
                val identity = CrystalTypeIdentity(qualifiedName.substringAfterLast("::"), qualifiedName)
                for (decl in session.findExactTypeDeclarations(identity)) {
                    if (decl is CrystalEnumDefinition) {
                        decl.enumBody?.enumConstantList?.firstOrNull {
                            it.node.findChildByType(CrystalTypes.CONSTANT)?.text == name
                        }?.let { return it }
                    }
                }
            }
            current = enumDef
        }
        return null
    }

    private fun resolveToSyntheticMember(session: CrystalTypeResolutionSession): PsiElement? {
        val owner = CrystalPsiUtils.callSiteOwnerQualifiedName(element) ?: return null
        val method = PsiTreeUtil.getParentOfType(element, CrystalMethodDefinition::class.java)
        if (method?.let(CrystalPsiUtils::isSelfMethod) == true) return null
        val identity = CrystalTypeIdentity(owner.substringAfterLast("::"), owner)
        val isEnum = session.findExactTypeDeclarations(identity).any { it is CrystalEnumDefinition }
        if (!isEnum && !name.endsWith("?")) return null
        val collection = session.collectNamedMethods(identity, CrystalReceiverMode.INSTANCE, name)
        if (!collection.complete || collection.methods.isEmpty()) return null
        val target = collection.methods.firstOrNull { CrystalStaticDeclarations.accessorOrigin(it) != null }
            ?: collection.methods.first()
        return CrystalStaticDeclarations.accessorOrigin(target) ?: target
    }

    /**
     * Coupled accessor argument for a bare reader/same-name hit in the
     * exact require-visible hierarchy, including reopenings, honoring the
     * generated-reader mapping
     * (`getter!`/`property!` declare both `name` and `name?`, never `name!`).
     * Instance and class-variable macros follow the enclosing method's receiver mode.
     * Local shadowing is already handled by the local-first
     * resolution above.
     */
    private fun resolveToAccessorArg(session: CrystalTypeResolutionSession): PsiElement? {
        val owner = CrystalPsiUtils.callSiteOwnerQualifiedName(element) ?: return null
        val identity = CrystalTypeIdentity(owner.substringAfterLast("::"), owner)
        val method = PsiTreeUtil.getParentOfType(element, CrystalMethodDefinition::class.java)
        val mode = if (method?.let(CrystalPsiUtils::isSelfMethod) == true) {
            CrystalReceiverMode.STATIC
        } else {
            CrystalReceiverMode.INSTANCE
        }
        if (!session.collectNamedMethods(identity, mode, name).complete) return null
        return deterministicAccessorArg(session.accessorArguments(identity, mode, name), element)
    }

    private fun deterministicAccessorArg(args: List<PsiElement>, context: PsiElement): PsiElement? {
        if (args.isEmpty()) return null
        if (args.size == 1) return args.single()
        val currentFile = context.containingFile?.originalFile
        val stdlibRoot = CrystalStdlibResolver.cachedStdlibPath(context.project)
        return args.minWithOrNull(
            compareBy<PsiElement> { it.containingFile?.originalFile != currentFile }
                .thenBy { candidate ->
                    val vf = candidate.containingFile?.originalFile?.virtualFile
                    stdlibRoot != null && vf != null && VfsUtilCore.isAncestor(stdlibRoot, vf, false)
                }
                .thenBy { it.containingFile?.originalFile?.virtualFile?.path ?: it.containingFile?.name.orEmpty() }
                .thenBy { it.textOffset }
        )
    }

    /**
     * Builtin macro-method defs (run, system, …) live in compiler/crystal/macros.cr
     * inside module Crystal::Macros — the enclosing-name helper reports the last
     * segment ("Macros"), so both spellings plus the file path are checked.
     */
    private fun isBuiltinMacroMethodDef(def: PsiElement): Boolean {
        if (def !is CrystalMethodDefinition) return false
        val owner = CrystalCompletionHelper.getEnclosingClassName(def) ?: return false
        if (owner != CRYSTAL_MACROS_MODULE && owner != "Macros") return false
        val path = def.containingFile?.virtualFile?.path ?: return false
        return path.contains("compiler/crystal/")
    }

    /** Stable pick for diagnostics/hover: prefer top-level defs, then enclosing name, then file. */
    private fun deterministicCandidate(methods: List<PsiElement>): PsiElement =
        methods.minWithOrNull(
            compareBy<PsiElement> { it !is CrystalMethodDefinition }
                .thenBy { (it as? CrystalMethodDefinition)?.let(CrystalCompletionHelper::getEnclosingClassName) ?: "" }
                .thenBy { (it as? CrystalMethodDefinition)?.containingFile?.name ?: "" }
        ) ?: methods.first()

    /**
     * True when a constant declaration is visible from [context]: its file is
     * in [sources], and the use site has access to private declarations.
     */
    private fun isConstantVisible(
        candidate: CrystalConstantAssignment,
        sources: CrystalEffectiveSourceSet,
        context: PsiElement,
    ): Boolean {
        return CrystalRequireVisibility.isConstantCandidateVisible(candidate, sources, context)
    }

    /** Stable pick: same-file declarations first, then file name. */
    private fun deterministicConstant(
        constants: Collection<CrystalConstantAssignment>,
        context: PsiElement,
    ): CrystalConstantAssignment {
        val file = context.containingFile
        return constants.minWithOrNull(
            compareBy<CrystalConstantAssignment> { it.containingFile != file }
                .thenBy { it.containingFile?.name ?: "" }
        ) ?: constants.first()
    }

    private fun scope(): GlobalSearchScope = GlobalSearchScope.allScope(element.project)

    /** Resolves only preceding assignments and enclosing parameters, without index access. */
    fun resolveLocalDeclaration(): PsiElement? {
        val local = findLocalDeclaration()
        if (local != null) {
            // If the result is an IDENTIFIER leaf (not PsiNameIdentifierOwner),
            // promote to its parent composite if it implements PsiNameIdentifierOwner.
            // This ensures IntelliJ's rename framework activates (requires
            // element instanceof PsiNameIdentifierOwner in MemberInplaceRenameHandler).
            // Go to Definition still works because getNavigationElement() returns
            // the IDENTIFIER leaf via getNameIdentifier().
            if (local !is PsiNameIdentifierOwner) {
                val parent = local.parent
                if (parent is PsiNameIdentifierOwner &&
                    parent.nameIdentifier === local &&
                    !isDestructuredParameter(parent)) {
                    return parent
                }
            }
            return local
        }
        return null
    }

    private fun findLocalDeclaration(): PsiElement? {
        val containingFile = element.containingFile ?: return null
        // Include siblings of the reference itself: flat logical expressions
        // can place an earlier grouped assignment beside the current read.
        var scope: PsiElement? = element
        // Walk up the PSI tree, but NEVER cross the file boundary — climbing into
        // PsiDirectory would traverse the whole project tree and lazily parse
        // every sibling file (including .sh build scripts), freezing the IDE for
        // tens of seconds on Ctrl+B / identifier highlighting.
        while (scope != null && scope !== containingFile) {
            val scopeParent = scope.parent
            if (isIndexedSiblingContainer(scopeParent)) {
                val found = findPrecedingBindingInContainer(containingFile, scopeParent, scope, name)
                if (found != null) return found
            } else {
                // Walk siblings before the reference looking for assignments like "name = ..."
                var sibling = scope.prevSibling
                while (sibling != null) {
                    val assignment = findAssignmentWithName(sibling, name)
                    if (assignment != null) return assignment
                    val groupedOrMulti = findGroupedOrMultiDeclaration(sibling, name)
                    if (groupedOrMulti != null) return groupedOrMulti
                    sibling = sibling.prevSibling
                }
            }
            // Bindings declared by an ancestor construct whose body contains
            // the reference: `for x in …` loop variables, `rescue e` bindings.
            // The iterable of a `for` is evaluated in the outer scope, so loop
            // variables bind only inside the statement list.
            val parent = scope.parent
            if (parent is CrystalForStatement) {
                val body = parent.statementList
                if (body != null && PsiTreeUtil.isAncestor(body, element, false)) {
                    val loopVar = parent.node.findChildByType(CrystalTypes.IDENTIFIER)?.psi
                    if (loopVar?.text == name) return loopVar
                }
            }
            if (parent is CrystalRescueClause) {
                val binding = parent.node.findChildByType(CrystalTypes.IDENTIFIER)?.psi
                if (binding?.text == name &&
                    PsiTreeUtil.isAncestor(parent.statementList, element, false)
                ) {
                    return binding
                }
            }
            // Check parameters if we're inside a method, macro, or top-level fun
            if (scope is CrystalMethodDefinition || scope is CrystalMacroDefinition || scope is CrystalTopLevelFun) {
                val paramList = when (scope) {
                    is CrystalMethodDefinition -> scope.parameterList
                    is CrystalMacroDefinition -> scope.parameterList
                    is CrystalTopLevelFun -> scope.parameterList
                    else -> null
                }
                paramList?.parameterList?.forEach { param ->
                    findParameterNameElement(param, name)?.let { return it }
                }
                break // Don't look beyond method boundaries for locals
            }
            // Check block parameters (e.g., |ola| in each do |ola| ... end)
            if (scope is CrystalBlock) {
                val paramList = scope.parameterList
                paramList?.parameterList?.forEach { param ->
                    findParameterNameElement(param, name)?.let { return it }
                }
            }
            // Check proc-literal parameters (e.g., `error` in
            // `->(context, error) { handler.call(context, error) }`). The proc
            // literal nests inside its enclosing def, so this must happen
            // before the method-boundary break below or the lambda's own
            // parameters are unreachable.
            if (scope is CrystalProcLiteral) {
                val paramList = scope.parameterList
                paramList?.parameterList?.forEach { param ->
                    findParameterNameElement(param, name)?.let { return it }
                }
            }
            scope = scope.parent
        }
        return null
    }

    private fun findParameterNameElement(parameter: CrystalParameter, targetName: String): PsiElement? {
        if (isDestructuredParameter(parameter)) {
            return parameter.node.getChildren(null)
                .firstOrNull { it.elementType == CrystalTypes.IDENTIFIER && it.text == targetName }
                ?.psi
        }

        val owner = parameter as? PsiNameIdentifierOwner ?: return null
        val names = parameter.parameterNameInfo()
        if (names.localName != targetName) return null
        return if (names.storageName != null) parameter else owner.nameIdentifier
    }

    private fun isDestructuredParameter(element: PsiElement): Boolean {
        return element is CrystalParameter &&
            element.node.getChildren(null).any { it.elementType == CrystalTypes.LPAREN }
    }

    override fun isReferenceTo(target: PsiElement): Boolean {
        val parameter = resolve() as? CrystalParameter
        if (parameter != null && target is CrystalParameter) {
            val storageName = parameter.parameterNameInfo().storageName
            val sameType = CrystalPsiUtils.getEnclosingType(parameter) === CrystalPsiUtils.getEnclosingType(target)
            if (storageName != null && sameType && storageName == target.parameterNameInfo().storageName) return true
        }
        val storageTarget = target as? CrystalInstanceVarAccess ?: target as? CrystalClassVarAccess
        if (parameter != null && storageTarget != null) {
            val sameType = CrystalPsiUtils.getEnclosingType(element) === CrystalPsiUtils.getEnclosingType(storageTarget)
            if (sameType && parameter.parameterNameInfo().storageName == storageTarget.text) return true
        }
        return super.isReferenceTo(target)
    }

    /**
     * Recursively searches a PSI subtree for a CrystalAssignment node
     * whose variable name matches [targetName].
     *
     * Stops at method/macro/class/struct boundaries to avoid resolving
     * across scope boundaries — a variable in method A should not resolve
     * to an assignment in sibling method B.
     *
     * Also refuses to cross file/directory boundaries — a defensive guard
     * so any future regression in [findLocalDeclaration] cannot cascade into the
     * project tree and lazily parse every sibling file.
     */
    private fun findAssignmentWithName(element: PsiElement, targetName: String): PsiElement? {
        // Don't cross scope boundaries
        if (element is CrystalMethodDefinition || element is CrystalMacroDefinition ||
            CrystalPsiUtils.isTypeDefinition(element)) {
            return null
        }
        // Hard boundary: never recurse into files or directories. This is a defensive
        // guard — findLocalDeclaration() also stops at the file boundary, but this ensures
        // that even if the walk escaped, we cannot trigger lazy parsing of every
        // file in the project (which caused 40+ second EDT freezes).
        if (element is PsiFile || element is PsiDirectory) return null
        // `if name = value` stores the target directly in CONDITION, not ASSIGNMENT.
        if (element is CrystalCondition && element.node.findChildByType(CrystalTypes.ASSIGN) != null) {
            val target = element.node.findChildByType(CrystalTypes.IDENTIFIER)?.psi
            if (target?.text == targetName) return target
        }
        if (element is CrystalAssignment && element is PsiNameIdentifierOwner &&
            (element as PsiNameIdentifierOwner).name == targetName) {
            return element
        }
        // Local typed variable declaration (`node : LSP::SelectionRange? = chain`).
        if (element is CrystalPropertyDeclaration &&
            element.parent is CrystalStatement &&
            element.instanceVarAccess == null &&
            element.classVarAccess == null &&
            element.node.findChildByType(CrystalTypes.SELF) == null
        ) {
            val target = element.node.findChildByType(CrystalTypes.IDENTIFIER)?.psi
            if (target?.text == targetName) return target
        }
        // `out var` argument declares local variable `var` in the enclosing scope.
        findOutVariableDeclaration(element, targetName)?.let { return it }
        for (child in element.children) {
            val result = findAssignmentWithName(child, targetName)
            if (result != null) return result
        }
        return null
    }

    /**
     * Searches a PSI subtree for grouped `(name = …)` and multi
     * `name, other = …` binding targets matching [targetName], mirroring the
     * scope boundaries of [findAssignmentWithName] (and of
     * `CrystalLocalUsageAnalyzer`, whose flow tracks the same bindings).
     */
    private fun findGroupedOrMultiDeclaration(element: PsiElement, targetName: String): PsiElement? {
        if (element is CrystalMethodDefinition || element is CrystalMacroDefinition ||
            CrystalPsiUtils.isTypeDefinition(element)
        ) {
            return null
        }
        if (element is PsiFile || element is PsiDirectory) return null
        if (element is CrystalGroupedExpression && element.expressionList.size >= 2) {
            val reference = element.expressionList.first().children.singleOrNull() as? CrystalVariableReference
            val identifier = reference?.node?.findChildByType(CrystalTypes.IDENTIFIER)?.psi
            if (identifier?.text == targetName) return identifier
        }
        if (element is CrystalMultiAssignment) {
            for (target in element.multiAssignTargetList) {
                if (CrystalPsiUtils.multiAssignTargetLocal(target)?.first?.text == targetName) {
                    return CrystalPsiUtils.multiAssignTargetLocal(target)?.first
                }
            }
        }
        for (child in element.children) {
            val result = findGroupedOrMultiDeclaration(child, targetName)
            if (result != null) return result
        }
        return null
    }

    private fun isIndexedSiblingContainer(element: PsiElement?): Boolean =
        element is CrystalStatementList ||
            element is CrystalClassBody ||
            element is PsiFile

    private fun findPrecedingBindingInContainer(
        containingFile: PsiFile,
        container: PsiElement,
        scope: PsiElement,
        targetName: String,
    ): PsiElement? {
        val cache = CachedValuesManager.getCachedValue(containingFile) {
            CachedValueProvider.Result.create(
                ConcurrentHashMap<PsiElement, Map<String, List<Pair<Int, PsiElement>>>>(),
                PsiModificationTracker.MODIFICATION_COUNT,
            )
        }
        val byName = cache.computeIfAbsent(container) { buildContainerBindingsIndex(it) }
        val entries = byName[targetName] ?: return null
        val scopeStart = scope.textRange.startOffset
        var lo = 0
        var hi = entries.lastIndex
        var best = -1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (entries[mid].first < scopeStart) {
                best = mid
                lo = mid + 1
            } else {
                hi = mid - 1
            }
        }
        return if (best >= 0) entries[best].second else null
    }

    private fun buildContainerBindingsIndex(container: PsiElement): Map<String, List<Pair<Int, PsiElement>>> {
        val byName = HashMap<String, MutableList<Pair<Int, PsiElement>>>()
        val siblingBindings = HashMap<String, PsiElement>()
        for (sibling in container.children) {
            siblingBindings.clear()
            collectAssignments(sibling, siblingBindings)
            collectGroupedOrMulti(sibling, siblingBindings)
            if (siblingBindings.isEmpty()) continue
            val startOffset = sibling.textRange.startOffset
            for ((bindingName, target) in siblingBindings) {
                byName.getOrPut(bindingName) { mutableListOf() }.add(startOffset to target)
            }
        }
        return byName
    }

    private fun collectAssignments(element: PsiElement, result: MutableMap<String, PsiElement>) {
        if (element is CrystalMethodDefinition || element is CrystalMacroDefinition ||
            CrystalPsiUtils.isTypeDefinition(element) ||
            element is PsiFile || element is PsiDirectory
        ) {
            return
        }
        if (element is CrystalCondition && element.node.findChildByType(CrystalTypes.ASSIGN) != null) {
            val target = element.node.findChildByType(CrystalTypes.IDENTIFIER)?.psi
            if (target != null) result.putIfAbsent(target.text, target)
        }
        if (element is CrystalAssignment && element is PsiNameIdentifierOwner) {
            val assignedName = (element as PsiNameIdentifierOwner).name
            if (assignedName != null) result.putIfAbsent(assignedName, element)
        }
        if (element is CrystalPropertyDeclaration &&
            element.parent is CrystalStatement &&
            element.instanceVarAccess == null &&
            element.classVarAccess == null &&
            element.node.findChildByType(CrystalTypes.SELF) == null
        ) {
            val target = element.node.findChildByType(CrystalTypes.IDENTIFIER)?.psi
            if (target != null) result.putIfAbsent(target.text, target)
        }
        collectOutVariableDeclarations(element, result)
        for (child in element.children) {
            collectAssignments(child, result)
        }
    }

    private fun findOutVariableDeclaration(element: PsiElement, targetName: String): PsiElement? {
        if (element !is CrystalArgument && element !is CrystalBareArgument && element !is CrystalExpression) {
            return null
        }
        var child = element.node.firstChildNode
        while (child != null) {
            if (child.elementType == CrystalTypes.OUT) {
                val ident = nextOutIdentifier(child)
                if (ident?.text == targetName) return ident
            }
            child = child.treeNext
        }
        return null
    }

    private fun collectOutVariableDeclarations(element: PsiElement, result: MutableMap<String, PsiElement>) {
        if (element !is CrystalArgument && element !is CrystalBareArgument && element !is CrystalExpression) {
            return
        }
        var child = element.node.firstChildNode
        while (child != null) {
            if (child.elementType == CrystalTypes.OUT) {
                val ident = nextOutIdentifier(child)
                if (ident != null) result.putIfAbsent(ident.text, ident)
            }
            child = child.treeNext
        }
    }

    private fun nextOutIdentifier(outNode: com.intellij.lang.ASTNode): PsiElement? {
        var next = outNode.treeNext
        while (next != null && (next.elementType == TokenType.WHITE_SPACE ||
                next.elementType == CrystalTypes.NEWLINE ||
                de.magynhard.crystal.lexer.CrystalTokenTypes.COMMENTS.contains(next.elementType))) {
            next = next.treeNext
        }
        return if (next?.elementType == CrystalTypes.IDENTIFIER) next.psi else null
    }

    private fun collectGroupedOrMulti(element: PsiElement, result: MutableMap<String, PsiElement>) {
        if (element is CrystalMethodDefinition || element is CrystalMacroDefinition ||
            CrystalPsiUtils.isTypeDefinition(element) ||
            element is PsiFile || element is PsiDirectory
        ) {
            return
        }
        if (element is CrystalGroupedExpression && element.expressionList.size >= 2) {
            val reference = element.expressionList.first().children.singleOrNull() as? CrystalVariableReference
            val identifier = reference?.node?.findChildByType(CrystalTypes.IDENTIFIER)?.psi
            if (identifier != null) result.putIfAbsent(identifier.text, identifier)
        }
        if (element is CrystalMultiAssignment) {
            for (target in element.multiAssignTargetList) {
                val local = CrystalPsiUtils.multiAssignTargetLocal(target)?.first
                if (local != null) result.putIfAbsent(local.text, local)
            }
        }
        for (child in element.children) {
            collectGroupedOrMulti(child, result)
        }
    }

    override fun handleElementRename(newElementName: String): PsiElement {
        val identNode = element.node.findChildByType(CrystalTypes.IDENTIFIER)
            ?: element.node.findChildByType(CrystalTypes.CONSTANT)
            ?: element.node.findChildByType(CrystalTypes.INSTANCE_VAR)
            ?: element.node.findChildByType(CrystalTypes.CLASS_VAR)
            ?: element.node.getChildren(null)
                .firstOrNull { de.magynhard.crystal.lexer.CrystalTokenTypes.KEYWORD_VARIABLES.contains(it.elementType) }
            ?: return element

        // Strip any @/@@ prefix the user may have typed, then re-apply from original token type.
        val bareName = newElementName.removePrefix("@").removePrefix("@")
        val fixedName = when (identNode.elementType) {
            CrystalTypes.INSTANCE_VAR -> "@$bareName"
            CrystalTypes.CLASS_VAR -> "@@$bareName"
            else -> bareName
        }

        // A keyword variable (e.g. `union`) renames to a plain identifier: the
        // new text no longer lexes as the keyword token.
        val targetType = if (de.magynhard.crystal.lexer.CrystalTokenTypes.KEYWORD_VARIABLES.contains(identNode.elementType)) {
            CrystalTypes.IDENTIFIER
        } else {
            identNode.elementType
        }
        val newLeaf = createLeafFromText(element.project, fixedName, targetType) ?: return element
        identNode.treeParent.replaceChild(identNode, newLeaf)
        return element
    }

    override fun getVariants(): Array<Any> = emptyArray()
}

/**
 * Returns the static owner qualified name when a receiver-less `new` call sits
 * in a valid static constructor context (`def self.X`, `def Type.X`, or
 * directly inside a class/struct/enum/record body outside any instance `def`),
 * or `null` inside instance methods and top-level scopes.
 */
internal fun staticConstructorOwnerQualifiedName(element: PsiElement): String? {
    val enclosingMethod = PsiTreeUtil.getParentOfType(
        element,
        CrystalMethodDefinition::class.java,
        false,
        CrystalClassDefinition::class.java,
        CrystalStructDefinition::class.java,
        CrystalModuleDefinition::class.java,
        CrystalEnumDefinition::class.java,
        CrystalLibDefinition::class.java,
    )
    if (enclosingMethod != null) {
        if (!CrystalPsiUtils.isSelfMethod(enclosingMethod)) return null
        return CrystalPsiUtils.callSiteOwnerQualifiedName(element)
    }
    val enclosingType = CrystalPsiUtils.getEnclosingType(element) ?: return null
    if (enclosingType !is CrystalClassDefinition &&
        enclosingType !is CrystalStructDefinition &&
        enclosingType !is CrystalEnumDefinition &&
        !(enclosingType is CrystalMethodCallExpression && CrystalPsiUtils.recordName(enclosingType) != null)
    ) {
        return null
    }
    return CrystalPsiUtils.callSiteOwnerQualifiedName(element)
}
