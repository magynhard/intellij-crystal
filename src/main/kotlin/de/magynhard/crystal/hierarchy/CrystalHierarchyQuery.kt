package de.magynhard.crystal.hierarchy

import com.intellij.psi.PsiElement
import com.intellij.psi.search.GlobalSearchScope
import com.intellij.psi.util.PsiTreeUtil
import de.magynhard.crystal.analysis.CrystalReceiverMode
import de.magynhard.crystal.analysis.CrystalTypeIdentity
import de.magynhard.crystal.analysis.CrystalTypeSetResolver
import de.magynhard.crystal.psi.*
import de.magynhard.crystal.stubs.CrystalIndexService

/**
 * Shared StubIndex-backed hierarchy queries powering gutter line markers,
 * Type Hierarchy (`Ctrl+H`), and Override/Implement Methods (`Ctrl+O`/`Ctrl+I`).
 * Never scans project files via `FileTypeIndex`.
 */
internal object CrystalHierarchyQuery {

    private const val MAX_SUBTYPE_WALK = 256

    fun isAbstractMethod(method: CrystalMethodDefinition): Boolean =
        method.node.findChildByType(CrystalTypes.ABSTRACT) != null

    fun isHierarchyType(element: PsiElement?): Boolean =
        element is CrystalClassDefinition ||
            element is CrystalStructDefinition ||
            element is CrystalModuleDefinition ||
            element is CrystalEnumDefinition

    fun qualifiedName(type: PsiElement): String? =
        CrystalPsiUtils.stubAwareQualifiedName(type) ?: CrystalPsiUtils.buildQualifiedName(type)

    fun directSupertypes(type: CrystalNamedElement): List<CrystalNamedElement> {
        val refs = mutableListOf<Pair<CrystalTypeReference, PsiElement>>()
        when (type) {
            is CrystalClassDefinition -> {
                type.superclassClause?.typeReference?.let { refs.add(it to type) }
                type.classBody?.includeStatementList.orEmpty().forEach { inc ->
                    inc.typeReference?.let { refs.add(it to inc) }
                }
                type.classBody?.extendStatementList.orEmpty().forEach { ext ->
                    ext.typeReference?.let { refs.add(it to ext) }
                }
            }
            is CrystalStructDefinition -> {
                type.superclassClause?.typeReference?.let { refs.add(it to type) }
                type.classBody?.includeStatementList.orEmpty().forEach { inc ->
                    inc.typeReference?.let { refs.add(it to inc) }
                }
                type.classBody?.extendStatementList.orEmpty().forEach { ext ->
                    ext.typeReference?.let { refs.add(it to ext) }
                }
            }
            is CrystalModuleDefinition -> {
                type.classBody?.includeStatementList.orEmpty().forEach { inc ->
                    inc.typeReference?.let { refs.add(it to inc) }
                }
                type.classBody?.extendStatementList.orEmpty().forEach { ext ->
                    ext.typeReference?.let { refs.add(it to ext) }
                }
            }
        }
        if (refs.isEmpty()) return emptyList()

        val project = type.project
        val scope = GlobalSearchScope.allScope(project)
        val session = CrystalTypeSetResolver.session(type)
        val seen = linkedMapOf<String, CrystalNamedElement>()
        val selfQualified = qualifiedName(type)

        for ((ref, ctx) in refs) {
            val rawName = ref.text.filterNot(Char::isWhitespace).substringBefore("(")
            if (rawName.isEmpty() || rawName == "self") continue
            val resolved = session.resolveType(rawName, ctx)
            val targetQualified = resolved?.qualifiedName ?: rawName.removePrefix("::")
            if (targetQualified == selfQualified) continue
            val simpleName = targetQualified.substringAfterLast("::")
            val match = CrystalIndexService.findTypes(simpleName, project, scope)
                .firstOrNull { candidate ->
                    isHierarchyType(candidate) && qualifiedName(candidate) == targetQualified
                }
            if (match != null) {
                seen.putIfAbsent(targetQualified, match)
            }
        }
        return seen.values.toList()
    }

    fun directSubtypes(type: CrystalNamedElement): List<CrystalNamedElement> {
        val targetQualified = qualifiedName(type) ?: return emptyList()
        val simpleName = targetQualified.substringAfterLast("::")
        val project = type.project
        val scope = GlobalSearchScope.allScope(project)
        val candidates = CrystalIndexService.findTypeInheritors(simpleName, project, scope)
        val seen = linkedMapOf<String, CrystalNamedElement>()
        for (candidate in candidates) {
            if (!isHierarchyType(candidate)) continue
            val candidateQualified = qualifiedName(candidate) ?: continue
            if (candidateQualified == targetQualified) continue
            val supers = directSupertypes(candidate)
            if (supers.any { qualifiedName(it) == targetQualified }) {
                seen.putIfAbsent(candidateQualified, candidate)
            }
        }
        return seen.values.sortedBy { qualifiedName(it).orEmpty() }
    }

    fun findSuperMethods(method: CrystalMethodDefinition): List<CrystalMethodDefinition> {
        val methodName = method.name ?: return emptyList()
        if (methodName == "initialize") return emptyList()
        val enclosingType = CrystalPsiUtils.getEnclosingType(method) as? CrystalNamedElement ?: return emptyList()
        val mode = if (CrystalPsiUtils.isSelfMethod(method)) CrystalReceiverMode.STATIC else CrystalReceiverMode.INSTANCE
        val session = CrystalTypeSetResolver.session(method)
        val result = linkedSetOf<CrystalMethodDefinition>()
        for (superType in directSupertypes(enclosingType)) {
            val superQualified = qualifiedName(superType) ?: continue
            val superIdentity = CrystalTypeIdentity(superQualified.substringAfterLast("::"), superQualified)
            session.collectMethods(superIdentity, mode).methods
                .filter { entry -> entry.method.name == methodName && entry.method !== method }
                .forEach { result.add(it.method) }
        }
        return result.toList()
    }

    fun findOverridingMethods(method: CrystalMethodDefinition): List<CrystalMethodDefinition> {
        val methodName = method.name ?: return emptyList()
        if (methodName == "initialize") return emptyList()
        val enclosingType = CrystalPsiUtils.getEnclosingType(method) as? CrystalNamedElement ?: return emptyList()
        val isStatic = CrystalPsiUtils.isSelfMethod(method)
        val project = method.project
        val scope = GlobalSearchScope.allScope(project)

        val visited = mutableSetOf<String>()
        qualifiedName(enclosingType)?.let(visited::add)
        val queue = ArrayDeque<CrystalNamedElement>()
        queue.addAll(directSubtypes(enclosingType))

        val overrides = linkedSetOf<CrystalMethodDefinition>()
        while (queue.isNotEmpty() && visited.size < MAX_SUBTYPE_WALK) {
            val subtype = queue.removeFirst()
            val subQualified = qualifiedName(subtype) ?: continue
            if (!visited.add(subQualified)) continue
            val simpleName = subQualified.substringAfterLast("::")
            val subMethods = CrystalIndexService.findMethodsByClass(simpleName, project, scope)
                .filter { candidate ->
                    candidate.name == methodName &&
                        CrystalPsiUtils.isSelfMethod(candidate) == isStatic &&
                        (candidate.stub?.ownerQualifiedName ?: CrystalPsiUtils.methodOwnerQualifiedName(candidate)) == subQualified
                }
            overrides.addAll(subMethods)
            queue.addAll(directSubtypes(subtype))
        }
        return overrides.toList()
    }

    fun collectOverridableOrImplementableMethods(
        type: CrystalNamedElement,
        onlyAbstract: Boolean,
    ): List<CrystalMethodDefinition> {
        val ownerQualified = qualifiedName(type) ?: return emptyList()
        val identity = CrystalTypeIdentity(ownerQualified.substringAfterLast("::"), ownerQualified)
        val session = CrystalTypeSetResolver.session(type)

        val ownKeys = PsiTreeUtil.findChildrenOfType(type, CrystalMethodDefinition::class.java)
            .filter { CrystalPsiUtils.getEnclosingType(it) === type }
            .mapNotNull { own ->
                val n = own.name ?: return@mapNotNull null
                CrystalPsiUtils.isSelfMethod(own) to n
            }
            .toSet()

        val candidates = mutableListOf<CrystalMethodDefinition>()
        val seenKeys = mutableSetOf<Triple<Boolean, String, String>>()

        for (mode in listOf(CrystalReceiverMode.INSTANCE, CrystalReceiverMode.STATIC)) {
            val collected = session.collectMethods(identity, mode).methods
            for (entry in collected) {
                if (entry.depth <= 0) continue
                val m = entry.method
                val name = m.name ?: continue
                if (name == "initialize") continue
                val isSelf = CrystalPsiUtils.isSelfMethod(m)
                if ((isSelf to name) in ownKeys) continue
                val isAbstract = isAbstractMethod(m)
                if (onlyAbstract && !isAbstract) continue
                if (!onlyAbstract && isAbstract) continue
                val paramKey = m.parameterList?.text?.filterNot(Char::isWhitespace).orEmpty()
                if (seenKeys.add(Triple(isSelf, name, paramKey))) {
                    candidates.add(m)
                }
            }
        }
        return candidates
    }
}
