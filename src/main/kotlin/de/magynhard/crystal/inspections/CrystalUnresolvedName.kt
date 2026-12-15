package de.magynhard.crystal.inspections

import com.intellij.openapi.vfs.VfsUtilCore
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.PsiComment
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.PsiNameIdentifierOwner
import com.intellij.psi.PsiPolyVariantReference
import com.intellij.psi.PsiWhiteSpace
import com.intellij.psi.search.GlobalSearchScope
import com.intellij.psi.util.PsiTreeUtil
import de.magynhard.crystal.analysis.CrystalConstructorResolution
import de.magynhard.crystal.analysis.CrystalReceiverMode
import de.magynhard.crystal.analysis.CrystalEffectiveSourceSet
import de.magynhard.crystal.analysis.CrystalRequireGraphService
import de.magynhard.crystal.analysis.CrystalRequireVisibility
import de.magynhard.crystal.analysis.CrystalStaticDeclarations
import de.magynhard.crystal.analysis.CrystalTypeIdentity
import de.magynhard.crystal.analysis.CrystalTypeResolutionSession
import de.magynhard.crystal.analysis.CrystalTypeSetResolver
import de.magynhard.crystal.analysis.CrystalAnnotationResolver
import de.magynhard.crystal.completion.CrystalTypeCompletionProvider
import de.magynhard.crystal.lexer.CrystalTokenTypes
import de.magynhard.crystal.navigation.CrystalAccessorCoupling
import de.magynhard.crystal.psi.*
import de.magynhard.crystal.sdk.CrystalStdlibResolver
import de.magynhard.crystal.sdk.CrystalStdlibRoots
import de.magynhard.crystal.stubs.CrystalIndexService

/**
 * Shared unresolved-name predicate for the `CrystalUnresolvedName` inspection
 * and hover documentation.
 *
 * A name is reported only when it resolves to nothing *and* its absence can
 * be proven. The result distinguishes truly unknown names ([UnresolvedKind.UNKNOWN],
 * warning) from names indexed only outside the current require closure
 * ([UnresolvedKind.UNREQUIRED], weak warning) — the same require-closure lens
 * as dependency-aware completion. Macro-uncertain enclosing types, incomplete
 * hierarchies, and macro contexts stay silent. See
 * `docs/specs/unresolved-names.md`.
 */
object CrystalUnresolvedName {

    fun messageFor(name: String): String = "Cannot find '$name'"

    /** Truly unknown vs. indexed-but-unrequired (weak warning). */
    enum class UnresolvedKind { UNKNOWN, UNREQUIRED }

    /**
     * Top-level methods available through `prelude.cr` without any explicit
     * require, verified against the Crystal distribution (column-0 `def`s in
     * prelude-required files: `kernel`, `concurrent`, `process`,
     * `crystal/main`, `io`, `random`, `signal`). Always known, even without a
     * configured SDK.
     */
    internal val PRELUDE_TOP_LEVEL_METHODS = setOf(
        "abort", "at_exit", "caller", "exit", "gets", "loop",
        "p", "pp", "print", "printf", "puts", "raise", "rand",
        "read_line", "sleep", "spawn", "sprintf", "system",
        // Prelude-internal helpers: callable without require, never warned.
        "consume_unicode_character", "consume_unicode_glob_character",
        "dup_as_array", "pool_slice", "traverse_eh_table", "unescape",
    )

    /**
     * Compiler builtins callable without any `def`/`macro` in the index
     * (`sizeof`, `typeof`, … are compiler intrinsics, not stdlib macros).
     * `require` is a compiler pseudo-keyword, not a resolvable call.
     */
    private val COMPILER_BUILTIN_CALLS = setOf(
        "sizeof", "typeof", "pointerof", "instance_sizeof", "offsetof",
        "alignof", "uninitialized", "require",
    )

    /** Compiler-provided magic constants with no declaration in the index. */
    private val MAGIC_CONSTANTS = setOf(
        "__DIR__", "__FILE__", "__LINE__", "__END_LINE__", "__METHOD__",
    )

    /**
     * Well-known prelude macros (`macros.cr` and `object/properties.cr`, both
     * reachable from `prelude.cr`). A same-named macro makes the name a macro
     * invocation; the index guard below covers project and stdlib macros when
     * they are indexed.
     */
    private val PRELUDE_MACROS = setOf(
        "record", "property", "property!", "property?", "getter", "getter!",
        "getter?", "setter", "delegate", "spawn", "debugger", "pp!", "p!",
    )

    /**
     * Kind of unresolvedness for a bare lowercase name read or called at
     * [context], or `null` when the name is known or must stay silent.
     */
    fun isUnresolvedBareName(name: String, context: PsiElement): UnresolvedKind? {
        if (CrystalMacroContext.isInterpolatedName(context)) return null
        if (name == "_" && isCaseWhenTupleWildcard(context)) return null
        if (name in MAGIC_CONSTANTS) return null
        if (name in PRELUDE_TOP_LEVEL_METHODS || name in COMPILER_BUILTIN_CALLS) return null
        if (name in CrystalTypeCompletionProvider.OPTIONAL_STDLIB_TYPES &&
            !hasIndexedType(name, context)
        ) {
            return null
        }

        if (resolvesThroughReference(context)) return null
        if (name in PRELUDE_MACROS || hasMacro(name, context)) return null

        if (name == "new") {
            return unresolvedBareNewKind(context)
        }

        // An implicit-self call inside a macro-uncertain type may still bind
        // to a macro-generated member: silence unless the enclosing type's
        // named-method collection for this name is complete.
        if (!isEnclosingTypeCompleteFor(context, name)) return null
        if (!visibilityKnown(context)) return null
        if (hasIndexedType(name, context) || hasIndexedMethod(name, context)) {
            return UnresolvedKind.UNREQUIRED
        }
        return UnresolvedKind.UNKNOWN
    }

    /**
     * Kind of unresolvedness for a bare `CONSTANT` read at [context], or
     * `null` when known or silent. Require-gated stdlib names unknown to the
     * index (no SDK) stay silent; cross-file non-type constants resolve
     * through the constant index with require visibility.
     */
    fun isUnresolvedConstant(name: String, context: PsiElement): UnresolvedKind? {
        if (CrystalMacroContext.isInterpolatedName(context)) return null
        if (isBaselineConstant(name, context)) return null
        if (isFlagsEnumConstant(name, context)) return null
        if (resolvesThroughReference(context)) return null
        return declaredConstantKind(name, context)
    }

    private fun isBaselineConstant(name: String, context: PsiElement): Boolean {
        if (name in MAGIC_CONSTANTS) return true
        if (name in CrystalTypeCompletionProvider.CORE_STDLIB_TYPES) return true
        if (name in CrystalTypeCompletionProvider.OPTIONAL_STDLIB_TYPES &&
            !hasIndexedType(name, context)
        ) {
            return true
        }
        return false
    }

    /**
     * Kind of unresolvedness for a constant [name] in a position the full
     * reference resolution may miss (namespace roots), or `null` when a
     * require-visible indexed type or constant declaration, a same-file
     * assignment or record, or a macro covers it. Unjudgeable contexts
     * (injections, empty snapshots, broken index) count as declared: silence,
     * never warn.
     */
    private fun declaredConstantKind(name: String, context: PsiElement): UnresolvedKind? {
        if (isFlagsEnumConstant(name, context)) return null
        if (hasSameFileConstantAssignment(context, name)) return null
        if (hasVisibleRecord(name, context)) return null
        if (hasSameFileAlias(name, context)) return null
        if (name in PRELUDE_MACROS || hasMacro(name, context)) return null
        val sources = requireSources(context) ?: return null
        if (isRequireVisibleConstant(name, context, sources) ||
            isVisibleTypeName(name, context, sources) ||
            isAliasVisibleInSources(name, context, sources) ||
            isLibVisible(name, context)
        ) {
            return null
        }
        if (!isAbsoluteTypeReference(context) &&
            isInsideMacroUncertainTypeNamespace(context, sources)
        ) {
            return null
        }
        if (hasIndexedType(name, context) || hasIndexedRecord(name, context) || hasIndexedAlias(name, context) ||
            hasIndexedConstant(name, context) || hasIndexedLib(name, context)
        ) {
            return UnresolvedKind.UNREQUIRED
        }
        return UnresolvedKind.UNKNOWN
    }

    /**
     * The effective sources for visibility judgments, or `null` when no
     * program can be established (injected fragments, unresolvable context):
     * callers then keep silent instead of warning.
     */
    private fun requireSources(context: PsiElement): CrystalEffectiveSourceSet? {
        return try {
            val service = CrystalRequireGraphService.getInstance(context.project)
            if (service.isProgramLessInjection(context)) return null
            service.effectiveSources(context).takeIf { it.files.isNotEmpty() }
        } catch (_: Throwable) {
            null
        }
    }

    /** False for injected fragments, empty snapshots, and broken lookups. */
    private fun visibilityKnown(context: PsiElement): Boolean = requireSources(context) != null

    private fun isVisibleTypeName(
        name: String,
        context: PsiElement,
        sources: CrystalEffectiveSourceSet,
    ): Boolean {
        return try {
            val identities = typeLookupIdentities(name, context)
            if (CrystalRequireVisibility.isTypeQualifiedNameVisible(
                    name,
                    identities,
                    context.project,
                    allScope(context),
                    sources,
                )
            ) {
                return true
            }
            if (name.startsWith("::") || isAbsoluteTypeReference(context)) return false
            val inheritedIdentities = inheritedNestedTypeIdentities(name, context)
            inheritedIdentities.isNotEmpty() && CrystalRequireVisibility.isTypeQualifiedNameVisible(
                name,
                inheritedIdentities,
                context.project,
                allScope(context),
                sources,
            )
        } catch (_: Throwable) {
            false
        }
    }

    private fun inheritedNestedTypeIdentities(name: String, context: PsiElement): List<String> {
        val clean = name.substringBefore("(").removePrefix("::")
        if (clean.isEmpty()) return emptyList()
        val enclosing = CrystalPsiUtils.getEnclosingType(context) ?: return emptyList()
        val enclosingQualified = CrystalPsiUtils.stubAwareQualifiedName(enclosing) ?: return emptyList()
        val session = CrystalTypeSetResolver.session(context)
        val identity = session.resolveType(enclosingQualified, context) ?: return emptyList()
        val ancestors = session.collectInstanceAncestorDeclarations(identity).declarations
        if (ancestors.isEmpty()) return emptyList()
        return ancestors.asSequence()
            .mapNotNull { CrystalPsiUtils.stubAwareQualifiedName(it) }
            .filter { it != enclosingQualified }
            .distinct()
            .map { "$it::$clean" }
            .toList()
    }

    private fun typeLookupIdentities(name: String, context: PsiElement): List<String> {
        val clean = name.substringBefore("(").removePrefix("::")
        if (name.startsWith("::") || isAbsoluteTypeReference(context)) {
            return listOf(clean)
        }
        return CrystalPsiUtils.buildLexicalQualifiedNameCandidates(clean, context).toList()
    }

    private fun isAbsoluteTypeReference(context: PsiElement): Boolean = when (context) {
        is CrystalTypePath -> context.text.trimStart().startsWith("::")
        is CrystalNamespaceAccess ->
            CrystalReceiverExpression.extractExactConstantTypeRoot(context)?.startsWith("::") == true
        else -> false
    }

    /**
     * True when the constant index holds a declaration [name] visible from
     * [context]'s effective sources and accessible from its file or namespace.
     * Same-file assignments are covered separately above so unindexed
     * contexts keep their fallback.
     */
    private fun isRequireVisibleConstant(
        name: String,
        context: PsiElement,
        sources: CrystalEffectiveSourceSet,
    ): Boolean {
        return try {
            CrystalRequireVisibility.isConstantNameVisible(name, context, allScope(context), sources)
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * Returns the flagged element and its kind for a DOT call whose method
     * cannot be resolved, or `null` when the call is known or must stay
     * silent. The receiver is judged first through the require closure: with
     * a visible receiver type only an unresolvable method name is flagged
     * ([UnresolvedKind.UNKNOWN]); an unknown receiver root is flagged as
     * [UnresolvedKind.UNREQUIRED] when indexed elsewhere, else
     * [UnresolvedKind.UNKNOWN]. Suppressed or incomplete resolutions stay
     * silent, and operators/keywords are never method names.
     */
    fun dotCallFlagElement(access: CrystalDotCallAccess): Pair<PsiElement, UnresolvedKind>? {
        val call = CrystalCallExtractor.extractDotCall(access) ?: return null
        if (CrystalDotCallTargetResolver.hasInterpolatedMethodName(access)) return null
        val nameElement = call.methodNameElement
        val nameType = nameElement.node?.elementType
        if (nameType != CrystalTypes.IDENTIFIER && nameType != CrystalTypes.CONSTANT) return null
        val root = CrystalReceiverExpression.extractExactConstantTypeRoot(call.receiver)
            ?: call.receiver.text.takeIf {
                it.removePrefix("::").firstOrNull()?.isUpperCase() == true
            }
        if (root != null) {
            // Generic arguments are not part of declaration identities.
            val cleanRoot = root.substringBefore("(")
            val simpleName = cleanRoot.substringAfterLast("::")
            // Prelude baseline (rule 2): prelude types are always known,
            // also as DOT receivers and without a configured SDK — same
            // lens as rootFlagElement.
            if (isBaselineConstant(simpleName, access)) return null
            if (isFlagsEnumConstant(cleanRoot, access)) return null
            // A method-local type parameter has no concrete method set before specialization.
            if (CrystalForallBinding.findPathRootDeclaration(cleanRoot, access) != null) return null
            // FFI aliases and member types have dedicated PSI, not ordinary alias-index entries.
            // Reuse exact library-member lookup, including conditional declarations.
            // Their method sets remain unjudgeable without unwrapping the member.
            if (CrystalFfiTypeResolver.resolve(cleanRoot, access)?.any {
                    it is CrystalTypeAliasLib ||
                        it is CrystalLibTypeAlias ||
                        it is CrystalLibStructDefinition ||
                        it is CrystalLibUnionDefinition ||
                        it is CrystalEnumDefinition
                } == true
            ) {
                return null
            }
            if (cleanRoot.removePrefix("::").startsWith("LibC::") && isLibCExcludedFromIndexing(access)) {
                return null
            }
            // Aliases are indexed type declarations (alias index): a visible
            // alias receiver is known, and member resolution through it is
            // unjudgeable until the type session unwraps aliases — silence.
            val aliasReceiver = isAliasTypeVisible(simpleName, access)
            val session = CrystalTypeSetResolver.session(access)
            if (!isReceiverTypeVisible(cleanRoot, access, session) &&
                !aliasReceiver &&
                !isVisibleConstantRoot(access, simpleName) &&
                !isLibVisible(cleanRoot, access) &&
                !isImplicitNamespaceReceiverVisible(cleanRoot, access) &&
                !isMacroUncertainOrEnumMemberReceiver(cleanRoot, access, session)
            ) {
                if (hasSameFileConstantAssignment(access, simpleName)) return null
                if (hasSameFileAlias(simpleName, access)) return null
                if (hasVisibleRecord(cleanRoot, access, session)) return null
                if (!visibilityKnown(access)) return null
                val kind = if (hasIndexedQualifiedType(cleanRoot, simpleName, access) ||
                    hasIndexedRecord(simpleName, access) ||
                    hasIndexedAlias(simpleName, access) ||
                    hasIndexedConstant(simpleName, access) ||
                    hasIndexedLib(simpleName, access)
                ) {
                    UnresolvedKind.UNREQUIRED
                } else {
                    UnresolvedKind.UNKNOWN
                }
                return (firstConstantLeaf(call.receiver) ?: nameElement) to kind
            }
            if (aliasReceiver) return null
        }
        if (CrystalDotCallTargetResolver.resolve(access) is DotCallResolution.Unresolved) {
            // Macro-only DOT target (`Foo.bar(1)` with `macro bar` in Foo and
            // no def): the call is valid but the resolver has no macro
            // variant — a visible receiver-owned macro heals the diagnostic.
            val root = CrystalReceiverExpression.extractExactConstantTypeRoot(call.receiver)
                ?.substringBefore("(")?.trim()
            if (root != null &&
                receiverMacros(call.methodName, root.removePrefix("::"), access).isNotEmpty()
            ) {
                return null
            }
            val distRoot = findCrystalDistributionRoot(access)
            if (distRoot != null && isDistributionNumberReopeningMethod(call, access, distRoot)) {
                return null
            }
            return nameElement to UnresolvedKind.UNKNOWN
        }
        return null
    }
    /**
     * Returns the flagged leaf and its kind for a qualified `A::B` path, or
     * `null` when the path is known or must stay silent. Only the last chain
     * segment is considered; when its root resolves the member scope is
     * unknown (no member index for enum values or constants), so only an
     * unresolvable root is flagged — on the root leaf itself.
     */
    fun namespaceFlagElement(access: CrystalNamespaceAccess): Pair<PsiElement, UnresolvedKind>? {
        if (hasFollowingDoubleColon(access)) return null
        return rootFlagElement(collectNamespaceSegments(access), access)
    }

    /**
     * Returns the flagged leaf and its kind for a type path (`x : Helper`,
     * `Array(Helper)`, `A | B`), or `null` when known or silent. Single
     * segments use the full bare-constant chain; qualified paths use the
     * root rule, mirroring namespace paths.
     */
    fun typePathFlagElement(path: CrystalTypePath): Pair<PsiElement, UnresolvedKind>? {
        // UInt{{n}} names a generated type, not a reference to a type named UInt.
        if (path.children.any { it is CrystalMacroInterpolation }) return null
        if (path.parent is CrystalAnnotationUsage) {
            val lookup = CrystalAnnotationResolver.lookup(path) ?: return null
            if (lookup.known) return null
            val leaf = path.node.getChildren(null).lastOrNull { it.elementType == CrystalTypes.CONSTANT }?.psi
                ?: return null
            return leaf to if (lookup.indexed) UnresolvedKind.UNREQUIRED else UnresolvedKind.UNKNOWN
        }
        val pieces = path.node.getChildren(null)
            .map { it.psi }
            .filter { it.node?.elementType == CrystalTypes.CONSTANT }
        if (pieces.isEmpty()) return null
        if (pieces.size == 1) {
            val name = pieces.single().text
            if (name.isBlank()) return null
            return isUnresolvedConstant(name, path)?.let { pieces.single() to it }
        }
        return rootFlagElement(pieces.map { it.text to it }, path)
    }

    private fun rootFlagElement(
        segments: List<Pair<String, PsiElement>>,
        context: PsiElement,
    ): Pair<PsiElement, UnresolvedKind>? {
        if (segments.isEmpty()) return null
        val (rootName, rootLeaf) = segments.first()
        if (rootName.isBlank()) return null
        val path = CrystalReceiverExpression.extractExactConstantTypeRoot(context)
        if (path != null && CrystalForallBinding.findPathRootDeclaration(path, context) != null) return null
        // The reference resolves the whole path, never the root alone, so a
        // resolvable root with an unresolvable member (e.g. `Color::Red`)
        // needs the declared-constant rule instead of the full chain.
        val rootKind = if (rootName.first().isUpperCase()) {
            if (isBaselineConstant(rootName, context)) null
            else declaredConstantKind(rootName, context)
        } else {
            isUnresolvedBareName(rootName, context)
        }
        return rootKind?.let { rootLeaf to it }
    }

    private fun resolvesThroughReference(context: PsiElement): Boolean {
        return try {
            val ref = context.reference ?: context.parent?.reference ?: return false
            if ((ref as? PsiPolyVariantReference)?.multiResolve(false)?.any { it.isValidResult } == true) {
                return true
            }
            ref.resolve() != null
        } catch (_: Throwable) {
            // A broken index entry must silence, never warn.
            true
        }
    }

    private fun unresolvedBareNewKind(context: PsiElement): UnresolvedKind? {
        val staticOwner = staticConstructorOwnerQualifiedName(context)
        if (staticOwner != null) {
            val session = CrystalTypeSetResolver.session(context)
            return when (val resolution = session.resolveConstructor(staticOwner, context)) {
                is CrystalConstructorResolution.Incomplete,
                is CrystalConstructorResolution.Abstract,
                is CrystalConstructorResolution.Implicit,
                is CrystalConstructorResolution.Methods,
                is CrystalConstructorResolution.Record,
                -> null
                is CrystalConstructorResolution.Unavailable -> {
                    val collection = session.collectNamedMethods(
                        resolution.identity,
                        CrystalReceiverMode.STATIC,
                        "new",
                        actualSelf = true,
                        includeModuleEdges = false,
                    )
                    if (!collection.complete || collection.methods.isNotEmpty()) return null
                    if (!visibilityKnown(context)) return null
                    UnresolvedKind.UNKNOWN
                }
            }
        }
        if (!isEnclosingTypeCompleteFor(context, "new")) return null
        if (!visibilityKnown(context)) return null
        return UnresolvedKind.UNKNOWN
    }

    private fun isCaseWhenTupleWildcard(context: PsiElement): Boolean {
        val tuple = PsiTreeUtil.getParentOfType(context, CrystalTupleLiteral::class.java) ?: return false
        val whenClause = PsiTreeUtil.getParentOfType(tuple, CrystalWhenClause::class.java)
        if (whenClause != null) {
            return !PsiTreeUtil.isAncestor(whenClause.statementList, tuple, false)
        }
        val inClause = PsiTreeUtil.getParentOfType(tuple, CrystalInClause::class.java)
        if (inClause != null) {
            return !PsiTreeUtil.isAncestor(inClause.statementList, tuple, false)
        }
        return false
    }

    private fun isFlagsEnumConstant(name: String, context: PsiElement): Boolean {
        if (name != "None" && name != "All") return false
        val enclosingEnum = PsiTreeUtil.getParentOfType(context, CrystalEnumDefinition::class.java)
        if (enclosingEnum != null && hasFlagsAnnotation(enclosingEnum)) return true
        val owner = CrystalPsiUtils.callSiteOwnerQualifiedName(context)
        return owner == "Enum" && isInsideMacroControl(context)
    }

    private fun hasFlagsAnnotation(enumDef: CrystalEnumDefinition): Boolean {
        var sibling = enumDef.prevSibling
        while (sibling != null) {
            when {
                sibling is PsiWhiteSpace ||
                    sibling is PsiComment ||
                    sibling.node?.elementType == CrystalTypes.NEWLINE ||
                    sibling.node?.elementType == CrystalTypes.SEMICOLON -> sibling = sibling.prevSibling
                sibling is CrystalAnnotationUsage -> {
                    if (sibling.typePath.text.trim().removePrefix("::") == "Flags") return true
                    sibling = sibling.prevSibling
                }
                else -> break
            }
        }
        return false
    }

    private fun isInsideMacroControl(context: PsiElement): Boolean {
        var current: com.intellij.lang.ASTNode? = context.node
        while (current != null) {
            val parent = current.treeParent ?: return false
            val parentPsi = parent.psi
            if (parentPsi is CrystalStatementList ||
                parentPsi is CrystalClassBody ||
                parentPsi is CrystalEnumBody ||
                parentPsi is CrystalLibBody ||
                parentPsi is PsiFile
            ) {
                var depth = 0
                var child = parent.firstChildNode
                while (child != null && child !== current) {
                    val macroControl = when {
                        child.elementType == CrystalTypes.MACRO_CONTROL -> child
                        child.psi is CrystalStatement -> child.findChildByType(CrystalTypes.MACRO_CONTROL)
                        else -> null
                    }
                    if (macroControl != null) {
                        val keyword = macroControl.text.removePrefix("{%").removeSuffix("%}")
                            .trim().takeWhile { !it.isWhitespace() }
                        depth = when (keyword) {
                            "end" -> (depth - 1).coerceAtLeast(0)
                            "if", "unless", "for", "case", "begin" -> depth + 1
                            else -> depth
                        }
                    }
                    child = child.treeNext
                }
                if (depth > 0) return true
            }
            current = parent
        }
        return false
    }

    internal fun isInsideCrystalDistributionSource(context: PsiElement): Boolean =
        findCrystalDistributionRoot(context) != null

    private fun findCrystalDistributionRoot(context: PsiElement): VirtualFile? {
        val file = context.containingFile?.originalFile?.virtualFile ?: return null
        var dir = file.parent
        var steps = 0
        while (dir != null && steps < 32) {
            if (isCrystalDistributionDir(dir)) return dir
            val src = dir.findChild("src")?.takeIf { it.isDirectory }
            if (src != null && isCrystalDistributionDir(src)) return src
            dir = dir.parent
            steps++
        }
        return null
    }

    private fun isCrystalDistributionDir(dir: VirtualFile): Boolean =
        dir.findChild("prelude.cr") != null && dir.findChild("number.cr") != null

    private fun isLibCExcludedFromIndexing(context: PsiElement): Boolean {
        val root = CrystalStdlibResolver.cachedStdlibPath(context.project)
            ?: findCrystalDistributionRoot(context)
            ?: return false
        return CrystalStdlibRoots.excludedDirectories(root).any {
            it.name.equals("lib_c", ignoreCase = true)
        }
    }

    private fun isDistributionNumberReopeningMethod(
        call: DotCallDescriptor,
        access: CrystalDotCallAccess,
        distRoot: VirtualFile,
    ): Boolean {
        val session = CrystalTypeSetResolver.session(access)
        val normalized = CrystalReceiverExpression.normalize(call.receiver)
        val receiverType = CrystalExactReceiverTypeResolver.resolve(normalized, access, session)
            ?: return false
        val identity = CrystalTypeIdentity(receiverType.simpleName, receiverType.qualifiedName)
        val isInt = receiverType.qualifiedName in INT_REACHABLE_TYPES ||
            session.reachesConstantOwner(identity, "Int")
        val isFloat = receiverType.qualifiedName in FLOAT_REACHABLE_TYPES ||
            session.reachesConstantOwner(identity, "Float")
        val isNumber = receiverType.qualifiedName == "Number" ||
            isInt ||
            isFloat ||
            session.reachesConstantOwner(identity, "Number")
        if (!isNumber) return false

        val stdlibRoot = CrystalStdlibResolver.cachedStdlibPath(access.project)
        val distributionOwners = try {
            CrystalIndexService.findMethods(call.methodName, access.project, allScope(access))
                .asSequence()
                .filter { !CrystalPsiUtils.isSelfMethod(it) && isInCrystalDistributionOrStdlib(it, distRoot, stdlibRoot) }
                .mapNotNull { it.stub?.ownerQualifiedName ?: CrystalPsiUtils.methodOwnerQualifiedName(it) }
                .filter { it == "Number" || it == "Int" || it == "Float" }
                .toSet()
        } catch (_: Throwable) {
            emptySet()
        }
        if ("Number" in distributionOwners) return true
        return when {
            isInt -> "Int" in distributionOwners
            isFloat -> "Float" in distributionOwners
            receiverType.qualifiedName == "Number" ->
                "Int" in distributionOwners && "Float" in distributionOwners
            else -> false
        }
    }

    private fun isInCrystalDistributionOrStdlib(
        element: PsiElement,
        distRoot: VirtualFile,
        stdlibRoot: VirtualFile?,
    ): Boolean {
        val vf = element.containingFile?.originalFile?.virtualFile ?: return false
        if (VfsUtilCore.isAncestor(distRoot, vf, false)) return true
        if (stdlibRoot != null && VfsUtilCore.isAncestor(stdlibRoot, vf, false)) return true
        return findCrystalDistributionRoot(element) != null
    }

    private val INT_REACHABLE_TYPES = setOf(
        "Int",
        "Int8", "Int16", "Int32", "Int64", "Int128",
        "UInt8", "UInt16", "UInt32", "UInt64", "UInt128",
    )

    private val FLOAT_REACHABLE_TYPES = setOf(
        "Float",
        "Float32", "Float64",
    )

    private fun hasIndexedType(name: String, context: PsiElement): Boolean {
        return try {
            CrystalRequireVisibility.hasIndexedTypeQualifiedName(
                name,
                typeLookupIdentities(name, context),
                context.project,
                allScope(context),
            )
        } catch (_: Throwable) {
            false
        }
    }

    private fun hasIndexedQualifiedType(
        cleanRoot: String,
        simpleName: String,
        context: PsiElement,
    ): Boolean {
        return try {
            CrystalRequireVisibility.hasIndexedTypeQualifiedName(
                simpleName,
                typeLookupIdentities(cleanRoot, context),
                context.project,
                allScope(context),
            )
        } catch (_: Throwable) {
            false
        }
    }

    private fun hasIndexedAlias(name: String, context: PsiElement): Boolean {
        return try {
            CrystalRequireVisibility.hasIndexedAlias(name, context.project, allScope(context))
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * True when [name] names an alias declaration whose defining file belongs
     * to [context]'s require closure (the file itself counts): aliases are
     * indexed type declarations, only they live in the alias index.
     */
    private fun isAliasVisibleInSources(
        name: String,
        context: PsiElement,
        sources: CrystalEffectiveSourceSet,
    ): Boolean {
        return try {
            CrystalRequireVisibility.isAliasNameVisible(name, context.project, allScope(context), sources)
        } catch (_: Throwable) {
            false
        }
    }

    /** Same-file alias fallback for unindexed or unjudgeable contexts. */
    private fun hasSameFileAlias(name: String, context: PsiElement): Boolean {
        val file = context.containingFile ?: return false
        return try {
            PsiTreeUtil.findChildrenOfType(file, CrystalAliasDefinition::class.java).any { it.name == name }
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * True when [name] names an alias declaration visible from [context]:
     * an alias used as a DOT receiver root (e.g. `Bytes.new`) is a type
     * declaration, judged through the same require closure as classes.
     */
    private fun isAliasTypeVisible(name: String, context: PsiElement): Boolean {
        return try {
            CrystalIndexService.findAliases(name, context.project, allScope(context)).any { candidate ->
                CrystalRequireVisibility.isVisible(candidate, context)
            }
        } catch (_: Throwable) {
            false
        }
    }

    private fun hasIndexedMethod(name: String, context: PsiElement): Boolean {
        return try {
            CrystalIndexService.findMethods(name, context.project, allScope(context)).isNotEmpty()
        } catch (_: Throwable) {
            false
        }
    }

    private fun hasIndexedConstant(name: String, context: PsiElement): Boolean {
        return try {
            CrystalIndexService.findConstants(name, context.project, allScope(context)).isNotEmpty()
        } catch (_: Throwable) {
            false
        }
    }

    /** False for injected fragments, empty snapshots, and broken lookups. */
    private fun hasMacro(name: String, context: PsiElement): Boolean {
        return try {
            CrystalIndexService.findMacros(name, context.project, allScope(context)).isNotEmpty()
        } catch (_: Throwable) {
            false
        }
    }

    private fun hasSameFileConstantAssignment(context: PsiElement, name: String): Boolean {
        val file = context.containingFile ?: return false
        return try {
            PsiTreeUtil.findChildrenOfType(file, CrystalConstantAssignment::class.java).any { assignment ->
                assignment.node.findChildByType(CrystalTypes.CONSTANT)?.text == name &&
                    CrystalRequireVisibility.isConstantAccessible(assignment, context)
            }
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * True when an implicit-self bare call could still bind to the enclosing
     * type: either there is no enclosing type (top-level has no implicit
     * members beyond top-level defs, checked above), the enclosing type
     * cannot be established (conservative silence), or its named-method
     * collection for [name] is incomplete (macro-uncertain members,
     * unresolvable edges). Only a complete-but-empty collection proves absence.
     */
    private fun isEnclosingTypeCompleteFor(context: PsiElement, name: String): Boolean {
        return try {
            val enclosing = CrystalPsiUtils.getEnclosingType(context) ?: return true
            val qualified = CrystalPsiUtils.buildQualifiedName(enclosing) ?: return false
            val identity = CrystalTypeIdentity(
                qualified.substringAfterLast("::"),
                qualified,
            )
            val session = CrystalTypeSetResolver.session(context)
            session.collectNamedMethods(identity, CrystalReceiverMode.INSTANCE, name).complete
        } catch (_: Throwable) {
            false
        }
    }

    private fun isReceiverTypeVisible(
        root: String,
        context: PsiElement,
        session: CrystalTypeResolutionSession = CrystalTypeSetResolver.session(context),
    ): Boolean {
        return try {
            session.resolveType(root, context) != null
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * True when [cleanRoot] names an implicit parent namespace created by a
     * qualified `class A::B` / `module A::B` / `struct A::B` / `enum A::B`
     * declaration in [context]'s effective require closure.
     */
    private fun isImplicitNamespaceReceiverVisible(cleanRoot: String, context: PsiElement): Boolean {
        return try {
            val sources = requireSources(context) ?: return false
            val scope = allScope(context)
            val absolute = cleanRoot.startsWith("::")
            val normalized = cleanRoot.removePrefix("::")
            val candidates = if (absolute) {
                listOf(normalized)
            } else {
                CrystalPsiUtils.buildLexicalQualifiedNameCandidates(normalized, context).toList()
            }
            candidates.any { CrystalRequireVisibility.isImplicitNamespaceVisible(it, context.project, scope, sources) }
        } catch (_: Throwable) {
            false
        }
    }

    private fun isInsideMacroUncertainTypeNamespace(
        context: PsiElement,
        sources: CrystalEffectiveSourceSet,
    ): Boolean {
        return try {
            val enclosing = CrystalPsiUtils.getEnclosingType(context) ?: return false
            val qualified = CrystalPsiUtils.buildQualifiedName(enclosing) ?: return false
            val session = CrystalTypeSetResolver.session(context)
            var prefix: String? = qualified
            while (!prefix.isNullOrEmpty()) {
                val identity = session.resolveType(prefix, context)
                if (identity != null && session.findExactTypeDeclarations(identity).any {
                        hasTypeBodyMacroUncertainty(it, sources)
                    }
                ) {
                    return true
                }
                prefix = prefix.substringBeforeLast("::", "").takeIf { it.isNotEmpty() }
            }
            false
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * True when a qualified DOT receiver's absence cannot be proven because:
     * 1. Its immediate resolved parent is an `enum` declaring the constant
     *    (`Color::Red.value`), or
     * 2. A resolved ancestor namespace in `effectiveSources` contains
     *    body-level macro uncertainty (macro controls/interpolations, opaque
     *    `macro finished`, or non-accessor/non-record macro invocations such as
     *    `Enum.string` / `Enum.number` inside `module LSP`), which may generate
     *    nested enums or constants absent from stub indexes.
     */
    private fun isMacroUncertainOrEnumMemberReceiver(
        cleanRoot: String,
        context: PsiElement,
        session: CrystalTypeResolutionSession,
    ): Boolean {
        return try {
            val sources = session.effectiveSources.takeIf { it.files.isNotEmpty() } ?: return false
            val absolute = cleanRoot.startsWith("::")
            val normalized = cleanRoot.removePrefix("::")
            val candidates = if (absolute) {
                listOf(normalized)
            } else {
                CrystalPsiUtils.buildLexicalQualifiedNameCandidates(normalized, context).toList()
            }
            for (candidate in candidates) {
                if (!candidate.contains("::")) continue
                val memberName = candidate.substringAfterLast("::")
                val immediateParent = candidate.substringBeforeLast("::")
                var prefix: String? = immediateParent
                while (!prefix.isNullOrEmpty()) {
                    val lookup = if (absolute) "::$prefix" else prefix
                    val identity = session.resolveType(lookup, context)
                    if (identity != null) {
                        val declarations = session.findExactTypeDeclarations(identity)
                        val enumDeclarations = if (prefix == immediateParent) {
                            declarations.filterIsInstance<CrystalEnumDefinition>()
                        } else {
                            emptyList()
                        }
                        if (enumDeclarations.any { decl ->
                                decl.enumBody?.enumConstantList.orEmpty().any { constant ->
                                    constant.node.findChildByType(CrystalTypes.CONSTANT)?.text == memberName
                                } || (hasFlagsAnnotation(decl) && (memberName == "None" || memberName == "All"))
                            }
                        ) {
                            return true
                        }
                        if (declarations.any { hasTypeBodyMacroUncertainty(it, sources) }) {
                            return true
                        }
                        if (enumDeclarations.isNotEmpty()) {
                            return false
                        }
                    }
                    prefix = prefix.substringBeforeLast("::", "").takeIf { it.isNotEmpty() }
                }
            }
            false
        } catch (_: Throwable) {
            false
        }
    }

    private fun hasTypeBodyMacroUncertainty(
        declaration: CrystalNamedElement,
        sources: CrystalEffectiveSourceSet,
    ): Boolean {
        val stubFlags = de.magynhard.crystal.stubs.CrystalTypeBodyFlags.stubFlagsOrNull(declaration)
        if (stubFlags != null && (stubFlags and (
                de.magynhard.crystal.stubs.CrystalTypeBodyFlags.HAS_MACRO_CONTROL or
                    de.magynhard.crystal.stubs.CrystalTypeBodyFlags.HAS_MACRO_DEF or
                    de.magynhard.crystal.stubs.CrystalTypeBodyFlags.HAS_BODY_CALL
                )) == 0
        ) {
            return false
        }
        if ((stubFlags == null || (stubFlags and de.magynhard.crystal.stubs.CrystalTypeBodyFlags.HAS_MACRO_CONTROL) != 0) &&
            CrystalPsiUtils.isInsideMacroControlRegion(declaration)
        ) {
            return true
        }
        if (declaration is CrystalEnumDefinition) {
            val body = declaration.enumBody ?: return false
            return body.macroControlList.isNotEmpty() || body.macroInterpolationList.isNotEmpty()
        }
        val classBody = when (declaration) {
            is CrystalClassDefinition -> declaration.classBody
            is CrystalModuleDefinition -> declaration.classBody
            is CrystalStructDefinition -> declaration.classBody
            else -> null
        } ?: return false
        for (member in directTypeBodyMembers(classBody)) {
            when (member) {
                is CrystalMacroControl, is CrystalMacroInterpolation -> return true
                is CrystalMacroDefinition -> if (isOpaqueFinishedMacro(member)) return true
                is CrystalMethodCallExpression, is CrystalBareMethodCallExpression -> {
                    if (CrystalAccessorCoupling.isAccessorMacroCall(member)) continue
                    if (member is CrystalMethodCallExpression && CrystalPsiUtils.recordName(member) != null) continue
                    val callName = CrystalCallExtractor.extractMethodName(member) ?: continue
                    if (callName in PRELUDE_MACROS || callableMacros(callName, member).isNotEmpty()) {
                        return true
                    }
                }
                is CrystalDotCallAccess -> {
                    val call = CrystalCallExtractor.extractDotCall(member) ?: continue
                    val receiverRoot = CrystalReceiverExpression.extractExactConstantTypeRoot(call.receiver)
                        ?.substringBefore("(")?.trim()?.removePrefix("::") ?: continue
                    if (isReceiverMacroCall(call.methodName, receiverRoot, member, sources)) {
                        return true
                    }
                }
            }
        }
        return false
    }

    private fun directTypeBodyMembers(classBody: CrystalClassBody): List<PsiElement> {
        val result = mutableListOf<PsiElement>()
        fun collect(element: PsiElement) {
            when (element) {
                is CrystalStatement,
                is CrystalExpressionStatement,
                is CrystalExpression,
                is CrystalVisibilityModifier,
                -> element.children.forEach(::collect)
                else -> result.add(element)
            }
        }
        classBody.children.forEach(::collect)
        return result
    }

    private fun isOpaqueFinishedMacro(macro: CrystalMacroDefinition): Boolean {
        if (macro.name != "finished") return false
        val body = macro.macroBody ?: return false
        if (body.text.isBlank()) return false
        val syntax = CrystalStaticDeclarations.finishedSyntax(macro) ?: return true
        val wrapper = PsiTreeUtil.findChildOfType(syntax, CrystalModuleDefinition::class.java) ?: return true
        val members = wrapper.classBody?.children.orEmpty().flatMap { child ->
            when (child) {
                is CrystalStatement, is CrystalExpressionStatement, is CrystalExpression ->
                    child.children.toList()
                else -> listOf(child)
            }
        }.filterNot { it is PsiWhiteSpace || it.node?.elementType == CrystalTypes.NEWLINE }
        return members.isEmpty() || members.any { it !is CrystalClassDefinition }
    }

    private fun isReceiverMacroCall(
        methodName: String,
        receiverRoot: String,
        context: PsiElement,
        sources: CrystalEffectiveSourceSet,
    ): Boolean {
        if (receiverMacros(methodName, receiverRoot, context).isNotEmpty()) return true
        return CrystalIndexService.findMacros(methodName, context.project, allScope(context)).any { macro ->
            CrystalRequireVisibility.isVisible(macro, sources) && explicitMacroReceiver(macro) == receiverRoot
        }
    }

    private fun explicitMacroReceiver(macro: CrystalMacroDefinition): String? {
        val segments = mutableListOf<String>()
        var expectConstant = true
        var sawMacro = false
        var child = macro.node.firstChildNode
        while (child != null) {
            val type = child.elementType
            if (!sawMacro) {
                if (type == CrystalTypes.MACRO) sawMacro = true
                child = child.treeNext
                continue
            }
            when (type) {
                CrystalTypes.LPAREN, CrystalTypes.MACRO_BODY -> break
                CrystalTypes.DOT -> return segments.joinToString("::").takeIf { segments.isNotEmpty() }
                CrystalTypes.CONSTANT -> {
                    if (!expectConstant) return null
                    segments.add(child.text)
                    expectConstant = false
                }
                CrystalTypes.DOUBLE_COLON -> {
                    if (expectConstant) return null
                    expectConstant = true
                }
                com.intellij.psi.TokenType.WHITE_SPACE -> Unit
                else -> return null
            }
            child = child.treeNext
        }
        return null
    }

    /**
     * True when [simpleName] names a constant declaration visible from
     * [context]'s require closure (DOT-receiver roots that are values, not
     * types, e.g. `KODORRA` in `KODORRA.foo`). Same-file assignments and
     * records are checked separately by the caller.
     */
    private fun isVisibleConstantRoot(context: PsiElement, simpleName: String): Boolean {
        return try {
            val service = CrystalRequireGraphService.getInstance(context.project)
            if (service.isProgramLessInjection(context)) return true
            val sources = service.effectiveSources(context).takeIf { it.files.isNotEmpty() } ?: return true
            isRequireVisibleConstant(simpleName, context, sources)
        } catch (_: Throwable) {
            true
        }
    }

    /**
     * True when [cleanRoot] names a library declaration visible from
     * [context]'s require closure (DOT receivers or type-path namespace roots,
     * e.g. `LibC` in `LibC.exit` and `LibC::SizeT`). Same conservative silence as constants:
     * unjudgeable contexts count as visible.
     */
    private fun isLibVisible(cleanRoot: String, context: PsiElement): Boolean {
        return try {
            val normalized = cleanRoot.removePrefix("::")
            val simpleName = normalized.substringAfterLast("::")
            if (simpleName.isEmpty()) return false
            val absolute = cleanRoot.startsWith("::") ||
                (context is CrystalTypePath && context.text.trimStart().startsWith("::"))
            val identities = if (absolute || normalized.contains("::")) setOf(normalized)
                else CrystalPsiUtils.buildLexicalQualifiedNameCandidates(normalized, context)
            val service = CrystalRequireGraphService.getInstance(context.project)
            if (service.isProgramLessInjection(context)) return true
            val sources = service.effectiveSources(context).takeIf { it.files.isNotEmpty() } ?: return true
            CrystalIndexService.findLibs(simpleName, context.project, allScope(context)).any { lib ->
                CrystalPsiUtils.libQualifiedName(lib) in identities && sources.contains(lib)
            }
        } catch (_: Throwable) {
            true
        }
    }

    private fun hasIndexedLib(name: String, context: PsiElement): Boolean {
        return try {
            CrystalIndexService.findLibs(name, context.project, allScope(context)).isNotEmpty()
        } catch (_: Throwable) {
            false
        }
    }

    private fun firstConstantLeaf(element: PsiElement): PsiElement? {
        // Node-level traversal: token leaves are not exposed as PSI children.
        val node = element.node ?: return null
        if (node.elementType == CrystalTypes.CONSTANT) return element
        node.getChildren(null).forEach { child ->
            firstConstantLeaf(child.psi)?.let { return it }
        }
        return null
    }

    private fun hasFollowingDoubleColon(access: CrystalNamespaceAccess): Boolean {
        var sibling = access.nextSibling
        while (sibling is PsiWhiteSpace || sibling?.node?.elementType == CrystalTypes.NEWLINE) {
            sibling = sibling.nextSibling
        }
        return sibling is CrystalNamespaceAccess || sibling?.node?.elementType == CrystalTypes.DOUBLE_COLON
    }

    private fun collectNamespaceSegments(access: CrystalNamespaceAccess): List<Pair<String, PsiElement>> {
        val segments = mutableListOf<Pair<String, PsiElement>>()
        val ownConstant = access.node.findChildByType(CrystalTypes.CONSTANT)?.psi
            ?: return emptyList()
        var current: PsiElement? = access.prevSibling
        while (current != null) {
            when {
                current is PsiWhiteSpace || current.node?.elementType == CrystalTypes.NEWLINE -> {
                    current = current.prevSibling
                }
                current is CrystalNamespaceAccess -> {
                    val constant = current.node.findChildByType(CrystalTypes.CONSTANT)?.psi
                        ?: return emptyList()
                    segments.add(0, constant.text to constant)
                    current = current.prevSibling
                }
                current is CrystalVariableReference -> {
                    val constant = current.node.findChildByType(CrystalTypes.CONSTANT)?.psi
                    if (constant != null) segments.add(0, constant.text to constant)
                    // A lowercase root is a value, not a namespace segment, and
                    // ends the constant path.
                    break
                }
                else -> break
            }
        }
        segments.add(ownConstant.text to ownConstant)
        return segments
    }

    private fun hasVisibleRecord(
        name: String,
        context: PsiElement,
        session: CrystalTypeResolutionSession = CrystalTypeSetResolver.session(context),
    ): Boolean {
        return try {
            val lookup = if (context is CrystalTypePath && context.text.trimStart().startsWith("::") && !name.startsWith("::"))
                "::$name" else name
            val identity = session.resolveType(lookup, context) ?: return false
            session.findExactRecordDeclarations(identity).isNotEmpty()
        } catch (_: Throwable) {
            false
        }
    }

    private fun hasIndexedRecord(name: String, context: PsiElement): Boolean =
        CrystalIndexService.findRecords(name, context.project, allScope(context)).isNotEmpty()

    private fun allScope(context: PsiElement) = GlobalSearchScope.allScope(context.project)

    /**
     * Returns the warnable name leaf of a `variable_reference` (bare read or
     * bare `CONSTANT`), or `null` when the position is not a name read:
     * definition names, member-access receivers and roots, symbol keys,
     * `case ... in` patterns (owned by `CrystalInvalidInPattern`), globals,
     * and keyword spellings.
     *
     * The boolean is true for `CONSTANT` leaves.
     */
    fun variableReferenceLeaf(reference: CrystalVariableReference): Pair<PsiElement, Boolean>? {
        val parent = reference.parent
        if (parent is CrystalNamedElement) return null
        if (parent?.parent is CrystalNamedElement) return null
        // Write targets: an assignment target wrapped in a reference
        // composite (e.g. grouped `(grouped = 1)`) binds rather than reads.
        // The reference is a target when it sits before the assignment's
        // `=`; reads on the right-hand side keep resolving normally.
        if (isAssignmentTarget(reference)) return null
        if (PsiTreeUtil.getParentOfType(reference, CrystalInClause::class.java) != null) return null
        // Arguments of macro invocations are macro data, not runtime names:
        // `record Config, …`, `property name`, `getter age` declare API
        // surface through expansion — never measured against defs.
        if (isInsideMacroInvocation(reference)) return null

        val leaf = reference.node.findChildByType(CrystalTypes.IDENTIFIER)?.psi
            ?: reference.node.findChildByType(CrystalTypes.CONSTANT)?.psi
            ?: return null
        val leafType = leaf.node?.elementType
        if (leafType == CrystalTypes.GLOBAL_VAR) return null
        if (leafType != CrystalTypes.IDENTIFIER && leafType != CrystalTypes.CONSTANT) return null

        if (isAdjacentToMemberAccess(leaf)) return null
        if (isHashKeyColon(leaf)) return null

        val name = leaf.text
        if (name.isBlank()) return null
        return leaf to (leafType == CrystalTypes.CONSTANT)
    }

    /**
     * Returns the warnable callee leaf of a non-DOT call expression, or
     * `null` when the call has a DOT shape (owned by the DOT path) or the
     * callee is not a plain name.
     */
    fun callCalleeLeaf(callExpr: PsiElement): Pair<PsiElement, Boolean>? {
        if (callExpr.node?.findChildByType(CrystalTypes.DOT) != null) return null
        if (isInsideMacroInvocation(callExpr, skipSelfCall = true)) return null
        val callee = CrystalCallExtractor.findMethodNameElement(callExpr) ?: return null
        if (isKeywordSpelling(callee)) return null
        val calleeType = callee.node?.elementType
        if (calleeType != CrystalTypes.IDENTIFIER && calleeType != CrystalTypes.CONSTANT) return null
        val name = callee.text
        if (name.isBlank()) return null
        return callee to (calleeType == CrystalTypes.CONSTANT)
    }

    /** Kind of unresolvedness for a warnable leaf, or `null` when known or silent. */
    fun isUnresolvedLeaf(leaf: PsiElement, isConstant: Boolean, context: PsiElement): UnresolvedKind? {
        val name = leaf.text
        return if (isConstant) isUnresolvedConstant(name, context)
        else isUnresolvedBareName(name, context)
    }

    /**
     * True when [element] sits inside the argument list of a macro invocation:
     * macro arguments are expansion data, never runtime name reads. The
     * immediate call itself is skipped for callees ([skipSelfCall]), since a
     * callee trivially sits inside its own call.
     */
    private fun isInsideMacroInvocation(element: PsiElement, skipSelfCall: Boolean = false): Boolean {
        var start: PsiElement? = if (skipSelfCall) element.parent else element
        // A callee leaf's parent is its own call — step over it as well.
        if (skipSelfCall && start is CrystalMethodCallExpression) start = start.parent
        if (skipSelfCall && start is CrystalBareMethodCallExpression) start = start.parent
        val owningCall = generateSequence(start) { it.parent }
            .takeWhile { it !is PsiFile }
            .firstOrNull {
                it is CrystalMethodCallExpression || it is CrystalBareMethodCallExpression
            } ?: return false
        val callName = CrystalCallExtractor.extractMethodName(owningCall) ?: return false
        if (callName in PRELUDE_MACROS) return true
        return try {
            CrystalIndexService.findMacros(
                callName, element.project, GlobalSearchScope.allScope(element.project),
            ).isNotEmpty()
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * True when [reference] is a write target rather than a read: the target
     * of an enclosing assignment (sitting before its `=`), or the grouped
     * `(grouped = …)` binding identifier (mirroring
     * `CrystalLocalUsageAnalyzer`, which tracks the same binding).
     */
    private fun isAssignmentTarget(reference: CrystalVariableReference): Boolean {
        var current: PsiElement? = reference
        while (current != null && current !is PsiFile) {
            val parent = current.parent ?: return false
            if (parent is CrystalAssignment) {
                val assignToken = parent.node.findChildByType(CrystalTypes.ASSIGN) ?: return false
                return reference.textRange.startOffset < assignToken.startOffset
            }
            if (parent is CrystalGroupedExpression && parent.expressionList.size >= 2) {
                if (parent.expressionList.first().children.singleOrNull() === reference) return true
            }
            current = parent
        }
        return false
    }

    /** Keyword spellings are language syntax, never unresolved names. */
    fun isKeywordSpelling(element: PsiElement): Boolean {        val type = element.node?.elementType ?: return false
        return CrystalTokenTypes.KEYWORDS.contains(type) || CrystalTokenTypes.OPERATORS.contains(type) ||
            CrystalTokenTypes.KEYWORD_VARIABLES.contains(type)
    }

    /** Receivers (`foo` in `foo.bar`) and namespace roots (`A` in `A::B`). */
    private fun isAdjacentToMemberAccess(leaf: PsiElement): Boolean {
        var previous = leaf.prevSibling
        while (previous is PsiWhiteSpace || previous?.node?.elementType == CrystalTypes.NEWLINE) {
            previous = previous.prevSibling
        }
        // A preceding DOT/DOUBLE_COLON makes the leaf a receiver or root, and
        // a following one hands ownership to the DOT/namespace path. The leaf
        // itself may sit inside a wrapper (e.g. an argumentless call), so the
        // DOT check also considers the wrapper's next sibling.
        if (previous?.node?.elementType == CrystalTypes.DOT ||
            previous?.node?.elementType == CrystalTypes.DOUBLE_COLON
        ) {
            return true
        }
        var next: PsiElement? = leaf
        while (next != null) {
            var candidate = next.nextSibling
            while (candidate is PsiWhiteSpace || candidate?.node?.elementType == CrystalTypes.NEWLINE) {
                candidate = candidate.nextSibling
            }
            val type = candidate?.node?.elementType
            if (type == CrystalTypes.DOT || type == CrystalTypes.DOUBLE_COLON) return true
            if (candidate is CrystalDotCallAccess || candidate is CrystalNamespaceAccess) return true
            next = if (candidate == null) next.parent else null
        }
        return false
    }

    /** Hash-entry keys (`{error: …}`) are symbol-like keys, not name reads. */
    private fun isHashKeyColon(leaf: PsiElement): Boolean {
        val entry = PsiTreeUtil.getParentOfType(leaf, CrystalHashEntry::class.java) ?: return false
        if (entry.node.findChildByType(CrystalTypes.COLON) == null) return false
        val keyExpression = entry.node.getChildren(null)
            .firstOrNull { it.elementType == CrystalTypes.EXPRESSION } ?: return false
        return PsiTreeUtil.isAncestor(keyExpression.psi, leaf, false)
    }
}
