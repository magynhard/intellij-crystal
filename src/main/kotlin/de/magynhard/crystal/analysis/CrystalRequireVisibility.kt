package de.magynhard.crystal.analysis

import com.intellij.openapi.application.ReadAction
import com.intellij.openapi.project.Project
import com.intellij.openapi.roots.ProjectFileIndex
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.PsiElement
import com.intellij.psi.StubBasedPsiElement
import com.intellij.psi.search.GlobalSearchScope
import com.intellij.psi.stubs.PsiFileStub
import com.intellij.psi.stubs.StubIndex
import com.intellij.psi.util.PsiTreeUtil
import de.magynhard.crystal.psi.CrystalConstantAssignment
import de.magynhard.crystal.psi.CrystalLibDefinition
import de.magynhard.crystal.psi.CrystalMethodDefinition
import de.magynhard.crystal.psi.CrystalNamedElement
import de.magynhard.crystal.psi.CrystalPsiUtils
import de.magynhard.crystal.stubs.CrystalClassByEnclosingIndex
import de.magynhard.crystal.stubs.CrystalClassDefinitionStub
import de.magynhard.crystal.stubs.CrystalEnumDefinitionStub
import de.magynhard.crystal.stubs.CrystalIndexService
import de.magynhard.crystal.stubs.CrystalModuleDefinitionStub
import de.magynhard.crystal.stubs.CrystalStructDefinitionStub
import de.magynhard.crystal.sdk.CrystalStdlibResolver

/**
 * Require-graph visibility for name-based lookups that bypass the shared
 * resolution session (argument-count / type-check inspections, reference
 * fallbacks). Crystal resolves unqualified names against one containing
 * entry's forward require closure and the prelude — a project-wide or
 * all-scope index search must be filtered through the same lens, otherwise
 * definitions from unrelated files leak into diagnostics and hovers.
 */
internal object CrystalRequireVisibility {

    /**
     * Keeps only methods whose defining file is visible from [context]'s
     * effective source set. Returns an empty list when no visibility can be
     * established (nonphysical PSI), so callers stay silent instead of guessing.
     */
    fun visibleMethods(
        methods: Collection<CrystalMethodDefinition>,
        context: PsiElement,
    ): List<CrystalMethodDefinition> {
        val sources = CrystalRequireGraphService.getInstance(context.project).effectiveSources(context)
        return visibleMethods(methods, sources)
    }

    /**
     * Keeps only methods whose defining file is part of [sources]. Returns an
     * empty list for an empty snapshot, so callers stay silent instead of
     * leaking unrequired definitions. Prefer this overload when the caller
     * already holds the snapshot so it is computed once per completion.
     */
    fun visibleMethods(
        methods: Collection<CrystalMethodDefinition>,
        sources: CrystalEffectiveSourceSet,
    ): List<CrystalMethodDefinition> {
        if (sources.files.isEmpty()) return emptyList()
        return methods.filter { sources.contains(it) }
    }

    /**
     * True when [element]'s defining file is part of [context]'s effective
     * source set. Returns false when no visibility can be established, so
     * callers omit the candidate instead of leaking unrequired definitions.
     */
    fun isVisible(element: PsiElement, context: PsiElement): Boolean {
        val sources = CrystalRequireGraphService.getInstance(context.project).effectiveSources(context)
        return isVisible(element, sources)
    }

    /**
     * True when [element]'s defining file is part of [sources]. Returns false
     * for an empty snapshot, so callers omit the candidate instead of leaking
     * unrequired definitions.
     */
    fun isVisible(element: PsiElement, sources: CrystalEffectiveSourceSet): Boolean {
        return sources.files.isNotEmpty() && sources.contains(element)
    }

    /**
     * Callable-scope filter for receiver-less calls on top of [visibleMethods]:
     * an unqualified name resolves against top-level methods plus the
     * implicit-self scope of the enclosing type. Instance methods of unrelated
     * types (a shard's `Frame#context` meeting the spec DSL's top-level
     * `context`) need a receiver and must not enter the overload pool.
     * Top-level `def self.` methods stay excluded, mirroring the shared
     * unqualified-call resolution.
     */
    fun callableUnqualified(
        methods: Collection<CrystalMethodDefinition>,
        context: PsiElement,
    ): List<CrystalMethodDefinition> {
        val callSiteType = CrystalPsiUtils.callSiteOwnerQualifiedName(context)
        return methods.filter { method ->
            // An explicit header receiver (`def Time::Location.new`) owns the
            // method even outside any lexical type; otherwise ownership falls
            // back to the enclosing type or record.
            val owner = method.stub?.ownerQualifiedName
                ?: CrystalPsiUtils.methodOwnerQualifiedName(method)
            when {
                owner == null -> !CrystalPsiUtils.isSelfMethod(method)
                else -> callSiteType != null && (owner == callSiteType || callSiteType.startsWith("$owner::"))
            }
        }
    }

    /** A published SDK root is not evidence of an indexed, attached library yet. */
    internal fun stdlibMissingFromLibraryScope(
        project: Project,
        inLibrary: (VirtualFile) -> Boolean = { file ->
            ReadAction.computeBlocking<Boolean, RuntimeException> {
                ProjectFileIndex.getInstance(project).isInLibrary(file)
            }
        },
    ): Boolean {
        val root = CrystalStdlibResolver.cachedStdlibPath(project) ?: return false
        val prelude = root.findChild("prelude.cr") ?: return false
        return !inLibrary(prelude)
    }

    /**
     * True when the stub index holds at least one type declaration whose
     * simple name is [simpleName] and qualified name is in [identities] within
     * [sources], or an implicit parent namespace matching one of [identities]
     * in [sources].
     */
    fun isTypeQualifiedNameVisible(
        simpleName: String,
        identities: Collection<String>,
        project: Project,
        scope: GlobalSearchScope,
        sources: CrystalEffectiveSourceSet,
    ): Boolean {
        if (sources.files.isEmpty()) return false
        var visible = false
        try {
            CrystalIndexService.processTypes(simpleName, project, scope) { element ->
                if (sources.contains(element) && CrystalPsiUtils.stubAwareQualifiedName(element) in identities) {
                    visible = true
                    false
                } else {
                    true
                }
            }
        } catch (_: Throwable) {
            // A single broken index entry must not abort lookup.
        }
        return visible || identities.any { isImplicitNamespaceVisible(it, project, scope, sources) }
    }

    /**
     * True when the stub index holds any type declaration with simple name
     * [simpleName] and qualified name in [identities], or an implicit parent
     * namespace matching one of [identities], visible or not.
     */
    fun hasIndexedTypeQualifiedName(
        simpleName: String,
        identities: Collection<String>,
        project: Project,
        scope: GlobalSearchScope,
    ): Boolean {
        var found = false
        try {
            CrystalIndexService.processTypes(simpleName, project, scope) { element ->
                if (CrystalPsiUtils.stubAwareQualifiedName(element) in identities) {
                    found = true
                    false
                } else {
                    true
                }
            }
        } catch (_: Throwable) {
            // Fall through with whatever was observed.
        }
        return found || identities.any { hasIndexedImplicitNamespace(it, project, scope) }
    }

    /**
     * True when the stub index holds at least one type declaration [name]
     * whose defining file is part of [sources], or an implicit parent namespace
     * declared via a qualified header (`class A::B`) in [sources]. Stops at
     * the first visible declaration instead of loading every same-named PSI
     * element. Returns false for an empty snapshot.
     */
    fun isTypeNameVisible(
        name: String,
        project: Project,
        scope: GlobalSearchScope,
        sources: CrystalEffectiveSourceSet,
    ): Boolean {
        if (sources.files.isEmpty()) return false
        var visible = false
        try {
            CrystalIndexService.processTypes(name, project, scope) { element ->
                if (sources.contains(element)) {
                    visible = true
                    false
                } else {
                    true
                }
            }
        } catch (_: Throwable) {
            // A single broken index entry must not abort completion.
        }
        return visible || isImplicitNamespaceVisible(name, project, scope, sources)
    }

    /**
     * True when the stub index holds any type declaration [name] (explicit or
     * implicit parent namespace of a qualified `A::B` declaration), visible or
     * not. Lets callers distinguish "known but unrequired" (hide) from
     * "unknown to the index" (best-effort offer, e.g. stdlib without an
     * indexed SDK).
     */
    fun hasIndexedType(name: String, project: Project, scope: GlobalSearchScope): Boolean {
        var found = false
        try {
            CrystalIndexService.processTypes(name, project, scope) {
                found = true
                false
            }
        } catch (_: Throwable) {
            // Fall through with whatever was observed.
        }
        return found || hasIndexedImplicitNamespace(name, project, scope)
    }

    /**
     * True when [sources] contains a type declaration whose qualified name has
     * [namespace] as an implicit enclosing namespace prefix (e.g. `class A::B`
     * or `class A::B::C` implicitly declares `A` and `A::B` in Crystal).
     *
     * Uses [CrystalClassByEnclosingIndex] keyed by each distinct segment of
     * [namespace] and verifies the full qualified prefix so nested
     * declarations like `Outer::A::Inner` never satisfy top-level `A`.
     */
    fun isImplicitNamespaceVisible(
        namespace: String,
        project: Project,
        scope: GlobalSearchScope,
        sources: CrystalEffectiveSourceSet,
    ): Boolean {
        if (sources.files.isEmpty()) return false
        return anyMatchingNestedType(namespace, project, scope) { element ->
            sources.contains(element)
        }
    }

    /**
     * True when any indexed type declaration has [namespace] as an implicit
     * enclosing namespace prefix, visible or not.
     */
    fun hasIndexedImplicitNamespace(
        namespace: String,
        project: Project,
        scope: GlobalSearchScope,
    ): Boolean = anyMatchingNestedType(namespace, project, scope) { true }

    private inline fun anyMatchingNestedType(
        namespace: String,
        project: Project,
        scope: GlobalSearchScope,
        crossinline predicate: (CrystalNamedElement) -> Boolean,
    ): Boolean {
        val normalized = namespace.removePrefix("::")
        val keys = normalized.split("::").filter { it.isNotEmpty() }.distinct()
        val rootKey = keys.firstOrNull() ?: return false
        val requiredPrefix = "$normalized::"
        var found = false
        for (key in keys) {
            if (found) break
            try {
                StubIndex.getInstance().processElements(
                    CrystalClassByEnclosingIndex.KEY,
                    key,
                    project,
                    scope,
                    null,
                    CrystalNamedElement::class.java,
                ) { element ->
                    if (predicate(element) && matchesNamespacePrefix(element, rootKey, normalized, requiredPrefix)) {
                        found = true
                        false
                    } else {
                        true
                    }
                }
            } catch (_: Throwable) {
                // A single broken index entry must not abort lookup.
            }
        }
        return found
    }

    private fun matchesNamespacePrefix(
        element: CrystalNamedElement,
        rootKey: String,
        normalized: String,
        requiredPrefix: String,
    ): Boolean {
        if (rootKey == normalized) {
            val stub = (element as? StubBasedPsiElement<*>)?.stub
            val hasTopLevelQualifiedStub = stub?.parentStub is PsiFileStub<*> &&
                when (stub) {
                    is CrystalClassDefinitionStub -> stub.enclosingNamespace == rootKey
                    is CrystalModuleDefinitionStub -> stub.enclosingNamespace == rootKey
                    is CrystalStructDefinitionStub -> stub.enclosingNamespace == rootKey
                    is CrystalEnumDefinitionStub -> stub.enclosingNamespace == rootKey
                    else -> false
                }
            if (hasTopLevelQualifiedStub) return true
        }
        return CrystalPsiUtils.stubAwareQualifiedName(element)?.startsWith(requiredPrefix) == true
    }

    /**
     * True when the alias index holds a declaration [name] whose defining
     * file is part of [sources]: aliases are indexed type declarations, only
     * they live in the alias index. False for an empty snapshot.
     */
    fun isAliasNameVisible(
        name: String,
        project: Project,
        scope: GlobalSearchScope,
        sources: CrystalEffectiveSourceSet,
    ): Boolean {
        if (sources.files.isEmpty()) return false
        return try {
            CrystalIndexService.findAliases(name, project, scope).any(sources::contains)
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * True when the alias index holds any declaration [name], visible or
     * not — the alias counterpart of [hasIndexedType] for known-vs-unrequired
     * distinctions.
     */
    fun hasIndexedAlias(name: String, project: Project, scope: GlobalSearchScope): Boolean {
        return try {
            CrystalIndexService.findAliases(name, project, scope).isNotEmpty()
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * True when the stub index holds at least one constant declaration [name]
     * visible from [context]: the defining file is part of the effective
     * source set, with private constants restricted to their file or owner.
     * Stops at the first visible declaration instead of loading every
     * same-named PSI element. Returns false for an empty snapshot.
     */
    fun isConstantNameVisible(
        name: String,
        context: PsiElement,
        scope: GlobalSearchScope,
        sources: CrystalEffectiveSourceSet,
    ): Boolean {
        if (sources.files.isEmpty()) return false
        var visible = false
        try {
            CrystalIndexService.processConstants(name, context.project, scope) { element ->
                if (isConstantCandidateVisible(element, sources, context)) {
                    visible = true
                    false
                } else {
                    true
                }
            }
        } catch (_: Throwable) {
            // A single broken index entry must not abort completion.
        }
        return visible
    }

    /**
     * True when the stub index holds any constant declaration [name], visible
     * or not. Lets callers distinguish "known but unrequired" (report) from
     * "unknown to the index" (stay silent).
     */
    fun hasIndexedConstant(name: String, project: Project, scope: GlobalSearchScope): Boolean {
        var found = false
        try {
            CrystalIndexService.processConstants(name, project, scope) {
                found = true
                false
            }
        } catch (_: Throwable) {
            // Fall through with whatever was observed.
        }
        return found
    }

    /**
     * Shared constant-candidate gate: the defining file must be in [sources],
     * with accessibility checked at the actual use site, not just its file.
     */
    fun isConstantCandidateVisible(
        element: CrystalConstantAssignment,
        sources: CrystalEffectiveSourceSet,
        context: PsiElement,
        qualifiedAccess: Boolean = false,
    ): Boolean {
        if (!sources.contains(element)) return false
        return isConstantAccessible(element, context, qualifiedAccess)
    }

    /** File-private globals and namespace-private members have different scopes. */
    fun isConstantAccessible(
        element: CrystalConstantAssignment,
        context: PsiElement,
        qualifiedAccess: Boolean = false,
    ): Boolean {
        if (!CrystalPsiUtils.isPrivateConstant(element)) return true
        val owner = element.stub?.ownerQualifiedName ?: CrystalPsiUtils.constantOwnerQualifiedName(element)
        if (owner == null) {
            val candidateFile = element.containingFile?.originalFile?.virtualFile ?: return false
            return candidateFile == context.containingFile?.originalFile?.virtualFile
        }
        // Even inside the owner, Crystal rejects explicit Owner::PRIVATE access.
        if (qualifiedAccess) return false
        val lib = PsiTreeUtil.getParentOfType(context, CrystalLibDefinition::class.java)
        val contextOwner = lib?.let(CrystalPsiUtils::libQualifiedName)
            ?: CrystalPsiUtils.callSiteOwnerQualifiedName(context)
            ?: return false
        if (contextOwner == owner || contextOwner.startsWith("$owner::")) return true
        val session = CrystalTypeSetResolver.session(context)
        return generateSequence(contextOwner) { it.substringBeforeLast("::", "").takeIf(String::isNotEmpty) }
            .any { namespace ->
                session.reachesConstantOwner(CrystalTypeIdentity(namespace.substringAfterLast("::"), namespace), owner)
            }
    }
}
