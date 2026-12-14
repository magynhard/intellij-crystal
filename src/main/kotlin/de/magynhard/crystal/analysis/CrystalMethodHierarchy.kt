package de.magynhard.crystal.analysis

import com.intellij.psi.PsiElement
import com.intellij.psi.TokenType
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.psi.search.GlobalSearchScope
import de.magynhard.crystal.psi.*
import de.magynhard.crystal.navigation.CrystalAccessorCoupling
import de.magynhard.crystal.stubs.CrystalIndexService

internal data class CrystalTypeIdentity(val simpleName: String, val qualifiedName: String)

internal enum class CrystalReceiverMode { STATIC, INSTANCE }

internal data class CrystalCollectedMethod(
    val method: CrystalMethodDefinition,
    val signatureKey: String,
    val receiverType: CrystalTypeIdentity,
    val declarationMode: CrystalReceiverMode,
    val depth: Int,
    val precedence: Int
)

internal data class CrystalAllMethodCollection(
    val methods: List<CrystalCollectedMethod>,
    val complete: Boolean
)

internal data class CrystalMethodCollection(
    val methods: List<CrystalMethodDefinition>,
    val complete: Boolean
)

internal sealed interface CrystalConstructorResolution {
    val identity: CrystalTypeIdentity

    data class Methods(
        override val identity: CrystalTypeIdentity,
        val methods: List<CrystalMethodDefinition>
    ) : CrystalConstructorResolution

    data class Record(
        override val identity: CrystalTypeIdentity,
        val recordDefinition: CrystalMethodCallExpression
    ) : CrystalConstructorResolution

    data class Implicit(override val identity: CrystalTypeIdentity) : CrystalConstructorResolution
    data class Unavailable(override val identity: CrystalTypeIdentity) : CrystalConstructorResolution
    data class Abstract(override val identity: CrystalTypeIdentity) : CrystalConstructorResolution
    data class Incomplete(
        override val identity: CrystalTypeIdentity,
        val knownMethods: List<CrystalMethodDefinition> = emptyList(),
    ) : CrystalConstructorResolution
}

internal data class CrystalInstanceAncestorDeclarations(
    val declarations: List<CrystalNamedElement>,
    val complete: Boolean,
)

internal class CrystalMethodHierarchy(
    private val context: PsiElement,
    private val findTypesByName: (String) -> List<CrystalNamedElement>,
    private val findMethodsByTypeName: (String) -> List<CrystalMethodDefinition>,
    private val findRecords: (CrystalTypeIdentity) -> List<CrystalMethodCallExpression> = { emptyList() },
) {
    private val declarations = mutableMapOf<CrystalTypeIdentity, List<CrystalNamedElement>>()
    private val methods = mutableMapOf<CrystalTypeIdentity, List<CrystalMethodDefinition>>()
    private val metadata = mutableMapOf<MetadataKey, TypeMetadata>()
    private val allCollections = mutableMapOf<CollectionKey, CrystalAllMethodCollection>()
    private val namedCollections = mutableMapOf<NamedCollectionKey, CrystalMethodCollection>()

    fun collectMethods(
        receiverType: CrystalTypeIdentity,
        mode: CrystalReceiverMode,
        includeModuleEdges: Boolean = true
    ): CrystalAllMethodCollection = allCollections.getOrPut(CollectionKey(receiverType, mode, includeModuleEdges)) {
        val hierarchy = collectHierarchy(receiverType, mode, includeModuleEdges, walkIncompleteEdges = true)
        val result = mutableListOf<CrystalCollectedMethod>()
        val seenSignatures = mutableSetOf<String>()
        var complete = hierarchy.complete
        for (exposure in hierarchy.exposures) {
            val typeMetadata = metadata(exposure.type, exposure.declarationMode, includeModuleEdges)
            val exposedMethods = findExactMethods(exposure.type)
                .filter { CrystalPsiUtils.isSelfMethod(it) == (exposure.declarationMode == CrystalReceiverMode.STATIC) }
                .filter {
                    it.macroInterpolation == null &&
                        it.name !in typeMetadata.uncertainMethodNames &&
                        !(typeMetadata.hasRecordMacroUncertainty && it.name in RECORD_UNCERTAIN_METHODS)
                }
            val signatures = exposedMethods.groupBy(::canonicalSignature)
            // Lenient mode (incomplete hierarchy — macro-generated members in
            // stdlib types like Number): offer every explicitly written method;
            // macro-generated names and edges beyond incomplete types are absent.
            // First occurrence per signature wins.
            for (group in signatures.values) {
                val method = group.first()
                val signature = canonicalSignature(method)
                if (hierarchy.complete && group.map {
                        CrystalStaticDeclarations.sourceFile(it)?.virtualFile?.path
                    }.distinct().size > 1) {
                    // An ambiguous reopening must not discard unrelated completion
                    // methods or restore a shadowed ancestor implementation.
                    complete = false
                    seenSignatures.add(signature)
                    continue
                }
                if (seenSignatures.add(signature)) {
                    result.add(
                        CrystalCollectedMethod(
                            method,
                            signature,
                            exposure.type,
                            exposure.declarationMode,
                            exposure.depth,
                            result.size
                        )
                    )
                }
            }
        }
        CrystalAllMethodCollection(result, complete)
    }

    fun collectNamedMethods(
        receiverType: CrystalTypeIdentity,
        mode: CrystalReceiverMode,
        methodName: String,
        actualSelf: Boolean? = null,
        includeModuleEdges: Boolean = true
    ): CrystalMethodCollection = collectNamedMethodsInternal(
        receiverType,
        mode,
        methodName,
        actualSelf,
        includeModuleEdges,
        ignoreRecordUncertainty = false,
    )

    /**
     * Collects explicit `def initialize` declarations for constructor resolution
     * without letting a `record` macro's own `initialize` synthesis block lookup.
     */
    fun collectConstructorInitializers(receiverType: CrystalTypeIdentity): CrystalMethodCollection =
        collectNamedMethodsInternal(
            receiverType,
            CrystalReceiverMode.INSTANCE,
            "initialize",
            actualSelf = false,
            includeModuleEdges = true,
            ignoreRecordUncertainty = true,
        )

    private fun collectNamedMethodsInternal(
        receiverType: CrystalTypeIdentity,
        mode: CrystalReceiverMode,
        methodName: String,
        actualSelf: Boolean?,
        includeModuleEdges: Boolean,
        ignoreRecordUncertainty: Boolean,
    ): CrystalMethodCollection = namedCollections.getOrPut(
        NamedCollectionKey(receiverType, mode, methodName, actualSelf, includeModuleEdges, ignoreRecordUncertainty)
    ) {
        val hierarchy = collectHierarchy(receiverType, mode, includeModuleEdges)
        if (!hierarchy.complete) return@getOrPut CrystalMethodCollection(emptyList(), false)
        val result = mutableListOf<CrystalMethodDefinition>()
        val seen = mutableSetOf<String>()
        var ownBodyUncertainty = false
        for (exposure in hierarchy.exposures) {
            val typeMetadata = metadata(exposure.type, exposure.declarationMode, includeModuleEdges)
            if (methodName in typeMetadata.uncertainMethodNames ||
                (!ignoreRecordUncertainty && typeMetadata.hasRecordMacroUncertainty && methodName in RECORD_UNCERTAIN_METHODS)
            ) {
                return@getOrPut CrystalMethodCollection(emptyList(), false)
            }
            val candidates = findExactMethods(exposure.type).filter { method ->
                method.name == methodName &&
                    CrystalPsiUtils.isSelfMethod(method) == (exposure.declarationMode == CrystalReceiverMode.STATIC) &&
                    (actualSelf == null || CrystalPsiUtils.isSelfMethod(method) == actualSelf)
            }
            if (candidates.isEmpty() && exposure.depth == 0 && typeMetadata.hasOwnBodyMacroUncertainty) {
                ownBodyUncertainty = true
            }
            // Macro-generated method names (def {{...}}) make a type's member set
            // uncertain — but only for names that are NOT explicitly defined. A
            // textually written `def self.new` is real regardless of what the type's
            // {% for %} loops additionally generate (stdlib http/client.cr).
            // A fixed inherited prefix (`to_{{name}}`) cannot add overloads
            // to an already proven nearer method with a different name.
            val hasRecordUncertainty = !ignoreRecordUncertainty && typeMetadata.hasRecordMacroUncertainty
            if (candidates.isEmpty() && (typeMetadata.macroMethodPrefixes.isNotEmpty() || hasRecordUncertainty) &&
                (result.isEmpty() || hasRecordUncertainty || typeMetadata.macroMethodPrefixes.any(methodName::startsWith))) {
                return@getOrPut CrystalMethodCollection(emptyList(), false)
            }
            if (candidates.groupBy(::canonicalSignature).values.any { group ->
                    group.map { CrystalStaticDeclarations.sourceFile(it)?.virtualFile?.path }.distinct().size > 1
                }) {
                return@getOrPut CrystalMethodCollection(emptyList(), false)
            }
            candidates.forEach { if (seen.add(canonicalSignature(it))) result.add(it) }
        }
        if (result.isEmpty() && ownBodyUncertainty) {
            return@getOrPut CrystalMethodCollection(emptyList(), false)
        }
        CrystalMethodCollection(result, true)
    }

    /**
     * Walks the type's nominal superclass chain (compiler-imposed edges included
     * via the metadata pass, e.g. `Int64 -> Int -> Number -> Value`) and reports
     * whether the given simple name appears anywhere in it. Bracket-call typing
     * uses this to gate the `Number#[]` class-macro result (`Int64[]` →
     * `Array(Int64)`), so only genuine `Number` family receivers get the typing
     * while `Env[]`-style custom `self.[]` overloads stay unresolved.
     */
    internal fun reachesSuperclassName(type: CrystalTypeIdentity, targetSimpleName: String): Boolean {
        val exposures = collectHierarchy(type, CrystalReceiverMode.INSTANCE, includeModuleEdges = false)
        return exposures.exposures.any { it.type.simpleName == targetSimpleName }
    }

    /** Constant lookup follows exact superclass and included-module identities. */
    internal fun reachesConstantOwner(type: CrystalTypeIdentity, owner: String): Boolean {
        val collection = collectHierarchy(type, CrystalReceiverMode.INSTANCE, includeModuleEdges = true)
        return collection.exposures.any { it.type.qualifiedName == owner }
    }

    internal fun provesInstanceAncestor(type: CrystalTypeIdentity, ancestor: CrystalTypeIdentity): Boolean {
        val collection = collectHierarchy(type, CrystalReceiverMode.INSTANCE, includeModuleEdges = true)
        return collection.complete && collection.exposures.any { it.type == ancestor }
    }

    fun findExactTypeDeclarations(type: CrystalTypeIdentity): List<CrystalNamedElement> =
        declarations.getOrPut(type) {
            val written = findTypesByName(type.simpleName).filter { CrystalPsiUtils.buildQualifiedName(it) == type.qualifiedName }
            if (written.isNotEmpty()) return@getOrPut written
            // Macro-forged classes ({% for %} class {{name.id}} include M end {% end %}):
            // no written declaration exists; the %w stub names the expansion, so
            // the forged declaration resolves through the forge index.
            val sources = CrystalRequireGraphService.getInstance(context.project).effectiveSources(context)
            if (sources.files.isEmpty()) return@getOrPut emptyList()
            CrystalIndexService.findForgedClasses(
                type.simpleName, context.project, GlobalSearchScope.allScope(context.project),
            )
                .filter(sources::contains)
                .filter { cls ->
                    CrystalPsiUtils.forgedClassQualifiedName(cls, type.simpleName) == type.qualifiedName &&
                        CrystalPsiUtils.forgedClassIncludeNames(cls).isNotEmpty()
                }
        }

    /** [resolveEdge] without a written type reference: the edge text lives on the forged class stub. */
    private fun resolveForgedEdge(moduleName: String, edgeContext: PsiElement): CrystalTypeIdentity? {
        val simpleName = moduleName.substringAfterLast("::")
        val candidates = if (moduleName.startsWith("::")) {
            listOf(moduleName.removePrefix("::"))
        } else {
            lexicalTypeCandidates(moduleName, edgeContext)
        }
        for (candidate in candidates) {
            val identities = findTypesByName(simpleName).mapNotNull(CrystalPsiUtils::buildQualifiedName)
                .filter { it == candidate }.distinct()
            if (identities.size > 1) return null
            identities.singleOrNull()?.let { return CrystalTypeIdentity(simpleName, it) }
        }
        return null
    }

    fun collectAccessorArguments(type: CrystalTypeIdentity, mode: CrystalReceiverMode, methodName: String): List<PsiElement> {
        val allowed = CrystalAccessorCoupling.allowedAccessorMacros(methodName) ?: return emptyList()
        val property = methodName.removeSuffix("=").removeSuffix("?").removeSuffix("!")
        val hierarchy = collectHierarchy(type, mode, includeModuleEdges = true)
        if (!hierarchy.complete) return emptyList()
        for (exposure in hierarchy.exposures) {
            val arguments = findExactTypeDeclarations(exposure.type).flatMap { declaration ->
                CrystalAccessorCoupling.accessorArgsMatching(
                    declaration, property, allowed,
                    classMacrosOnly = exposure.declarationMode == CrystalReceiverMode.STATIC,
                )
            }
            if (arguments.isNotEmpty()) return arguments
        }
        return emptyList()
    }

    /**
     * Collect ordered instance-side type declarations (self, included modules,
     * and superclasses) for receiver evidence when the full hierarchy is
     * complete and free of unordered cross-file reopenings.
     */
    fun collectInstanceAncestorDeclarations(root: CrystalTypeIdentity): CrystalInstanceAncestorDeclarations {
        val hierarchy = collectHierarchy(root, CrystalReceiverMode.INSTANCE, includeModuleEdges = true)
        if (!hierarchy.complete) {
            return CrystalInstanceAncestorDeclarations(emptyList(), complete = false)
        }
        val declarations = mutableListOf<CrystalNamedElement>()
        for (exposure in hierarchy.exposures) {
            val exact = findExactTypeDeclarations(exposure.type).sortedWith(sourceOrder())
            val distinctFiles = exact.mapNotNull {
                it.containingFile?.virtualFile?.path ?: it.containingFile?.name
            }.distinct()
            if (distinctFiles.size > 1) {
                return CrystalInstanceAncestorDeclarations(emptyList(), complete = false)
            }
            declarations.addAll(exact)
        }
        return CrystalInstanceAncestorDeclarations(declarations, complete = true)
    }

    /** Instantiate a method owner's parameters through exact written hierarchy edges. */
    fun ownerTypeBindings(
        receiver: CrystalTypeIdentity,
        arguments: List<String>,
        owner: String,
    ): Map<String, String>? {
        val results = mutableListOf<Map<String, String>>()
        val visited = mutableSetOf<Pair<CrystalTypeIdentity, List<String>>>()
        var incomplete = false
        fun visit(type: CrystalTypeIdentity, actual: List<String>, depth: Int) {
            if (depth > 16) {
                incomplete = true
                return
            }
            if (!visited.add(type to actual)) return
            val declarations = findExactTypeDeclarations(type)
            val parameterSets = declarations.mapNotNull { declaration ->
                PsiTreeUtil.getChildOfType(declaration, CrystalTypeParameters::class.java)?.let { parameters ->
                    CrystalTypeText.splitTopLevelCommas(parameters.text.removeSurrounding("(", ")"))
                }
            }.distinct()
            if (parameterSets.size > 1) {
                incomplete = true
                return
            }
            val parameters = parameterSets.singleOrNull().orEmpty()
            if (parameters.size != actual.size || parameters.any { !it.matches(Regex("[A-Z][A-Za-z0-9_]*")) }) {
                incomplete = true
                return
            }
            val bindings = parameters.zip(actual).toMap()
            if (type.qualifiedName == owner) {
                results.add(bindings)
                return
            }
            fun follow(reference: CrystalTypeReference?, edgeContext: PsiElement) {
                if (reference == null) return
                val edge = resolveEdge(reference, edgeContext) ?: run { incomplete = true; return }
                val instantiated = CrystalTypeText.substituteParameters(reference.text, bindings)
                val args = CrystalTypeText.genericBaseAndArguments(instantiated)?.second
                    ?: run { incomplete = true; return }
                visit(edge, args, depth + 1)
            }
            for (declaration in declarations) {
                val stubFlags = de.magynhard.crystal.stubs.CrystalTypeBodyFlags.stubFlagsOrNull(declaration)
                if (stubFlags != null && (stubFlags and (
                        de.magynhard.crystal.stubs.CrystalTypeBodyFlags.HAS_INCLUDE or
                            de.magynhard.crystal.stubs.CrystalTypeBodyFlags.HAS_SUPERCLASS
                        )) == 0
                ) {
                    continue
                }
                if (stubFlags == null || (stubFlags and de.magynhard.crystal.stubs.CrystalTypeBodyFlags.HAS_INCLUDE) != 0) {
                    val body = when (declaration) {
                        is CrystalClassDefinition -> declaration.classBody
                        is CrystalStructDefinition -> declaration.classBody
                        is CrystalModuleDefinition -> declaration.classBody
                        else -> null
                    }
                    for (member in body?.children.orEmpty().flatMap(::semanticMembers)) {
                        if (member is CrystalIncludeStatement) {
                            follow(member.typeReference, member)
                        }
                    }
                }
                if (stubFlags == null || (stubFlags and de.magynhard.crystal.stubs.CrystalTypeBodyFlags.HAS_SUPERCLASS) != 0) {
                    val superclass = when (declaration) {
                        is CrystalClassDefinition -> declaration.superclassClause?.typeReference
                        is CrystalStructDefinition -> declaration.superclassClause?.typeReference
                        else -> null
                    }
                    follow(superclass, declaration)
                }
            }
            if (declarations.none {
                    val f = de.magynhard.crystal.stubs.CrystalTypeBodyFlags.stubFlagsOrNull(it)
                    if (f != null) (f and de.magynhard.crystal.stubs.CrystalTypeBodyFlags.HAS_SUPERCLASS) != 0
                    else (it is CrystalClassDefinition && it.superclassClause != null) ||
                        (it is CrystalStructDefinition && it.superclassClause != null)
                }) {
                implicitPrimitiveSuperclass(type)?.let { visit(it, emptyList(), depth + 1) }
            }
        }
        visit(receiver, arguments, 0)
        return results.distinct().singleOrNull()?.takeUnless { incomplete }
    }

    private fun collectHierarchy(
        root: CrystalTypeIdentity,
        mode: CrystalReceiverMode,
        includeModuleEdges: Boolean,
        walkIncompleteEdges: Boolean = false,
    ): HierarchyCollection {
        val result = mutableListOf<TypeExposure>()
        val visited = mutableSetOf<Pair<CrystalTypeIdentity, CrystalReceiverMode>>()
        var complete = true

        fun visit(type: CrystalTypeIdentity, declarationMode: CrystalReceiverMode, depth: Int) {
            if ((!complete && !walkIncompleteEdges) || !visited.add(type to declarationMode)) return
            result.add(TypeExposure(type, declarationMode, depth))
            val typeMetadata = metadata(type, declarationMode, includeModuleEdges)
            if (!typeMetadata.complete) {
                complete = false
                if (!walkIncompleteEdges) return
            }
            if (includeModuleEdges) {
                val edges = when (declarationMode) {
                    CrystalReceiverMode.INSTANCE -> typeMetadata.includes
                    CrystalReceiverMode.STATIC -> typeMetadata.extends
                }
                edges.forEach { visit(it, CrystalReceiverMode.INSTANCE, depth + 1) }
            }
            typeMetadata.superclass?.let { visit(it, declarationMode, depth + 1) }
        }

        visit(root, mode, 0)
        return HierarchyCollection(result, complete)
    }

    private fun metadata(
        type: CrystalTypeIdentity,
        mode: CrystalReceiverMode,
        includeModuleEdges: Boolean
    ): TypeMetadata = metadata.getOrPut(MetadataKey(type, mode, includeModuleEdges)) {
        collectMetadata(type, mode, includeModuleEdges)
    }

    private fun collectMetadata(
        type: CrystalTypeIdentity,
        mode: CrystalReceiverMode,
        includeModuleEdges: Boolean
    ): TypeMetadata {
        val exactDeclarations = findExactTypeDeclarations(type).sortedWith(sourceOrder())
        val records = findRecords(type)
        val includes = mutableListOf<CrystalTypeIdentity>()
        val extends = mutableListOf<CrystalTypeIdentity>()
        val superclasses = mutableListOf<CrystalTypeIdentity>()
        val uncertainMethodNames = mutableSetOf<String>()
        val edgeFiles = mutableSetOf<String>()
        val hasRecordMacroUncertainty = records.isNotEmpty() && mode == CrystalReceiverMode.INSTANCE
        val macroMethodPrefixes = mutableSetOf<String>()
        var hasOwnBodyMacroUncertainty = false
        var complete = (exactDeclarations.isNotEmpty() || records.isNotEmpty()) &&
            records.size <= 1 && records.all(CrystalStaticDeclarations::recordIsComplete)

        for (declaration in exactDeclarations + records) {
            val stubFlags = de.magynhard.crystal.stubs.CrystalTypeBodyFlags.stubFlagsOrNull(declaration)
            if (stubFlags == 0) continue
            // Macro-forged class declarations (the {% for %} body) carry an
            // indexed %w include stub: their edges are written code the
            // compiler expands deterministically, so only other
            // macro-controlled declarations stay incomplete.
            val forgedDeclaration = when {
                stubFlags != null -> (stubFlags and de.magynhard.crystal.stubs.CrystalTypeBodyFlags.HAS_FORGED_INCLUDE) != 0
                declaration is CrystalClassDefinition -> declaration.classBody?.children.orEmpty()
                    .any { child -> child is CrystalIncludeStatement && CrystalPsiUtils.isDeterministicForgedInclude(child) }
                else -> false
            }
            if (!forgedDeclaration &&
                (stubFlags == null || (stubFlags and de.magynhard.crystal.stubs.CrystalTypeBodyFlags.HAS_MACRO_CONTROL) != 0) &&
                CrystalPsiUtils.isInsideMacroControlRegion(declaration)
            ) {
                complete = false
            }
            val needsBodyScan = stubFlags == null || (stubFlags and (
                de.magynhard.crystal.stubs.CrystalTypeBodyFlags.HAS_INCLUDE or
                    de.magynhard.crystal.stubs.CrystalTypeBodyFlags.HAS_EXTEND or
                    de.magynhard.crystal.stubs.CrystalTypeBodyFlags.HAS_MACRO_CONTROL or
                    de.magynhard.crystal.stubs.CrystalTypeBodyFlags.HAS_BODY_CALL or
                    de.magynhard.crystal.stubs.CrystalTypeBodyFlags.HAS_INTERPOLATED_DEF
                )) != 0
            val body = if (!needsBodyScan) null else when (declaration) {
                is CrystalClassDefinition -> declaration.classBody
                is CrystalModuleDefinition -> declaration.classBody
                is CrystalStructDefinition -> declaration.classBody
                is CrystalEnumDefinition -> declaration.enumBody
                is CrystalMethodCallExpression -> declaration.classBody
                else -> null
            }
            if (body != null) {
                if (body is CrystalEnumBody && mode == CrystalReceiverMode.INSTANCE &&
                    (body.macroControlList.isNotEmpty() || body.macroInterpolationList.isNotEmpty())) {
                    macroMethodPrefixes.add("")
                }
                var macroDepth = 0
                body.children.forEach { child ->
                    if (child is CrystalMacroControl) {
                        macroDepth = updateMacroDepth(macroDepth, child)
                        return@forEach
                    }
                    semanticMembers(child).forEach { member ->
                        if (member is CrystalMethodDefinition &&
                            CrystalPsiUtils.isSelfMethod(member) == (mode == CrystalReceiverMode.STATIC)) {
                            if (member.macroInterpolation != null) {
                                macroMethodPrefixes.add(macroMethodPrefix(member))
                            } else if (macroDepth > 0) {
                                member.name?.let(uncertainMethodNames::add) ?: macroMethodPrefixes.add("")
                            }
                        }
                        if (macroDepth > 0 &&
                            !forgedDeclaration &&
                            isRelevantMacroControlledEdge(member, mode, includeModuleEdges)
                        ) {
                            complete = false
                            return@forEach
                        }
                        when (member) {
                            is CrystalIncludeStatement -> if (includeModuleEdges && mode == CrystalReceiverMode.INSTANCE) {
                                resolveEdge(member.typeReference, member)?.let {
                                    includes.add(it)
                                    edgeFiles.add(CrystalStaticDeclarations.sourceFile(member)?.virtualFile?.path.orEmpty())
                                } ?: run { complete = false }
                            }
                            is CrystalExtendStatement -> if (includeModuleEdges && mode == CrystalReceiverMode.STATIC) {
                                if (member.node.findChildByType(CrystalTypes.SELF) != null ||
                                    member.text.filterNot(Char::isWhitespace) == "extendself") {
                                    extends.add(type)
                                    edgeFiles.add(member.containingFile.virtualFile?.path.orEmpty())
                                } else {
                                    resolveEdge(member.typeReference, member)?.let {
                                        extends.add(it)
                                        edgeFiles.add(CrystalStaticDeclarations.sourceFile(member)?.virtualFile?.path.orEmpty())
                                    } ?: run { complete = false }
                                }
                            }
                        }
                    }
                }
                if (body is CrystalClassBody && !hasOwnBodyMacroUncertainty) {
                    hasOwnBodyMacroUncertainty = hasDefGeneratingBodyMacroCall(body, type, mode)
                }
            }
            val superclass = if (stubFlags != null && (stubFlags and de.magynhard.crystal.stubs.CrystalTypeBodyFlags.HAS_SUPERCLASS) == 0) {
                null
            } else when (declaration) {
                is CrystalClassDefinition -> declaration.superclassClause?.typeReference
                is CrystalStructDefinition -> declaration.superclassClause?.typeReference
                // An enum's optional `: Type` suffix is the base enum type
                // (`enum Color : UInt8`), never a nominal superclass — enums
                // always inherit the compiler-imposed `Enum` struct.
                is CrystalEnumDefinition -> null
                else -> null
            }
            if (superclass != null) {
                resolveEdge(superclass, declaration)?.let(superclasses::add) ?: run { complete = false }
            }
        }

        if (superclasses.isEmpty()) {
            implicitPrimitiveSuperclass(type)?.let(superclasses::add)
                ?: implicitDeclaredKindSuperclass(type, exactDeclarations, records.isNotEmpty())?.let(superclasses::add)
        }

        // Deterministic macro class forges ({% for name in %w(...) %} forging
        // `class {{name.id}}; include M; end`) write the include once and the
        // compiler expands it for every listed class; treat that edge as a
        // written include of the receiver type. The edge completes the
        // hierarchy: conditional macro branches never reach the index
        // (see the forged include element type).
        if (includeModuleEdges && mode == CrystalReceiverMode.INSTANCE) {
            val sources = CrystalRequireGraphService.getInstance(context.project).effectiveSources(context)
            if (sources.files.isNotEmpty()) {
                CrystalIndexService.findForgedClasses(
                    type.simpleName, context.project, GlobalSearchScope.allScope(context.project),
                ).filter(sources::contains)
                    .forEach { cls ->
                        // The forge names every expanded class; the class body's
                        // written `include M` statements supply the module edges.
                        for (moduleName in cls.classBody?.children.orEmpty()
                            .filterIsInstance<CrystalIncludeStatement>()
                            .mapNotNull { it.typeReference?.text }) {
                            resolveForgedEdge(moduleName, cls)?.let(includes::add) ?: run { complete = false }
                        }
                        edgeFiles.add(CrystalStaticDeclarations.sourceFile(cls)?.virtualFile?.path.orEmpty())
                    }
            }
        }

        val distinctSuperclasses = superclasses.distinct()
        if (distinctSuperclasses.size > 1 || edgeFiles.size > 1) complete = false
        return TypeMetadata(
            includes.asReversed().distinct(),
            extends.asReversed().distinct(),
            distinctSuperclasses.singleOrNull(),
            complete,
            uncertainMethodNames,
            macroMethodPrefixes,
            hasRecordMacroUncertainty,
            hasOwnBodyMacroUncertainty,
        )
    }

    private fun hasDefGeneratingBodyMacroCall(
        body: CrystalClassBody,
        ownerType: CrystalTypeIdentity,
        mode: CrystalReceiverMode,
    ): Boolean {
        val bodyCalls = directBodyMacroCalls(body)
        if (bodyCalls.isEmpty()) return false
        val sources = CrystalRequireGraphService.getInstance(context.project).effectiveSources(context)
        if (sources.files.isEmpty()) return false
        for (call in bodyCalls) {
            if (CrystalAccessorCoupling.isAccessorMacroCall(call)) continue
            if (call is CrystalMethodCallExpression && CrystalPsiUtils.recordName(call) != null) continue
            val callName = call.node.getChildren(null).firstOrNull {
                it.elementType == CrystalTypes.IDENTIFIER || it.elementType == CrystalTypes.CONSTANT
            }?.text ?: continue
            if (callName in FIXED_SURFACE_BODY_MACROS) continue
            val macros = CrystalIndexService.findMacros(
                callName, context.project, GlobalSearchScope.allScope(context.project),
            ).filter { macro ->
                CrystalRequireVisibility.isVisible(macro, sources) &&
                    macroVisibleToType(macro, ownerType.qualifiedName)
            }
            if (macros.any { macro ->
                    macro.macroBody?.text?.let { macroBodyGeneratesDef(it, mode) } == true
                }) {
                return true
            }
        }
        return false
    }

    private fun directBodyMacroCalls(classBody: CrystalClassBody): List<PsiElement> {
        val calls = mutableListOf<PsiElement>()
        fun collect(element: PsiElement) {
            when (element) {
                is CrystalMethodCallExpression, is CrystalBareMethodCallExpression -> calls.add(element)
                is CrystalVisibilityModifier, is CrystalStatement, is CrystalExpressionStatement, is CrystalExpression ->
                    element.children.forEach(::collect)
            }
        }
        classBody.children.forEach(::collect)
        return calls
    }

    private fun macroVisibleToType(macro: CrystalMacroDefinition, typeQualifiedName: String): Boolean {
        val owner = CrystalPsiUtils.getEnclosingType(macro)?.let(CrystalPsiUtils::buildQualifiedName)
            ?: return true
        return typeQualifiedName == owner || typeQualifiedName.startsWith("$owner::")
    }

    private fun macroBodyGeneratesDef(bodyText: String, mode: CrystalReceiverMode): Boolean {
        val interpolatedDef = if (mode == CrystalReceiverMode.STATIC) {
            INTERPOLATED_STATIC_DEF_REGEX
        } else {
            INTERPOLATED_INSTANCE_DEF_REGEX
        }
        if (interpolatedDef.containsMatchIn(bodyText)) return true
        var controlDepth = 0
        for (match in MACRO_DEF_SCAN_REGEX.findAll(bodyText)) {
            val text = match.value
            if (text.startsWith("{%")) {
                val keyword = text.removePrefix("{%").removeSuffix("%}").trim().takeWhile { !it.isWhitespace() }
                when (keyword) {
                    "end" -> if (controlDepth > 0) controlDepth--
                    "if", "unless", "for", "case", "begin" -> controlDepth++
                }
            } else if (controlDepth > 0) {
                val isStaticDef = match.groupValues[1] == "self."
                if (isStaticDef == (mode == CrystalReceiverMode.STATIC)) return true
            }
        }
        return false
    }

    /** Empty means unrestricted; only prove simple written instance/self prefixes. */
    private fun macroMethodPrefix(method: CrystalMethodDefinition): String {
        val interpolation = method.macroInterpolation ?: return ""
        val prefix = method.text.take(interpolation.textRange.startOffset - method.textRange.startOffset).trim()
        return Regex("def\\s+(?:self\\.)?([a-z_][A-Za-z0-9_]*)").matchEntire(prefix)?.groupValues?.get(1).orEmpty()
    }

    private fun resolveEdge(reference: CrystalTypeReference?, edgeContext: PsiElement): CrystalTypeIdentity? {
        val root = reference?.text?.let(::normalizeExactTypeRoot) ?: return null
        val simpleName = root.substringAfterLast("::")
        val absolute = reference.text.filterNot(Char::isWhitespace).startsWith("::")
        val candidates = if (absolute) {
            listOf(root)
        } else {
            lexicalTypeCandidates(root, edgeContext)
        }
        // A type is never its own superclass: `class ExceptionPage < ExceptionPage`
        // inside `module Kemal` lexically matches Kemal::ExceptionPage first, but
        // Crystal resolves the edge to the outer declaration instead (the compiler
        // compiles the shard pattern against the top-level ExceptionPage). Skipping
        // the self-match lets the next lexical candidate resolve the real edge.
        val selfIdentity = CrystalPsiUtils.buildQualifiedName(edgeContext)
        for (candidate in candidates) {
            val identities = findTypesByName(simpleName).mapNotNull(CrystalPsiUtils::buildQualifiedName)
                .filter { it == candidate && it != selfIdentity }.distinct()
            if (identities.size > 1) return null
            identities.singleOrNull()?.let { return CrystalTypeIdentity(simpleName, it) }
        }
        return null
    }

    private fun implicitPrimitiveSuperclass(type: CrystalTypeIdentity): CrystalTypeIdentity? {
        if (type.qualifiedName != type.simpleName) return null
        val parentName = IMPLICIT_PRIMITIVE_SUPERCLASSES[type.simpleName] ?: return null
        val declarations = findTypesByName(parentName).filter {
            CrystalPsiUtils.buildQualifiedName(it) == parentName
        }
        return if (declarations.isEmpty()) null else CrystalTypeIdentity(parentName, parentName)
    }

    /**
     * Every Crystal class/struct/enum without a declared superclass inherits the
     * compiler-imposed base (class → Reference → Object, struct → Struct →
     * Value → Object, enum → Enum → Value → Object). Neither Reference, Value,
     * Struct, nor Enum declare their superclass in stdlib source, so these edges
     * are invisible to source-only resolution and must be implicit. Modules
     * cannot inherit. An enum's `: Type` suffix is the underlying integer type,
     * not a nominal superclass, so it is never treated as one.
     */
    private fun implicitDeclaredKindSuperclass(
        type: CrystalTypeIdentity,
        declarations: List<CrystalNamedElement>,
        hasRecord: Boolean = false,
    ): CrystalTypeIdentity? {
        // Object is the hierarchy root (Object.superclass == nil) and must not
        // fall through to the generic class → Reference edge.
        if (type.simpleName == "Object") return null
        val parentName = when {
            hasRecord -> "Struct"
            declarations.any { it is CrystalEnumDefinition } -> "Enum"
            declarations.any { it is CrystalStructDefinition } -> "Struct"
            declarations.any { it is CrystalClassDefinition } -> "Reference"
            else -> return null
        }
        if (parentName == type.simpleName) return null
        val parentDeclarations = findTypesByName(parentName).filter {
            CrystalPsiUtils.buildQualifiedName(it) == parentName
        }
        return if (parentDeclarations.isEmpty()) null else CrystalTypeIdentity(parentName, parentName)
    }

    private fun findExactMethods(type: CrystalTypeIdentity): List<CrystalMethodDefinition> = methods.getOrPut(type) {
        findMethodsByTypeName(type.simpleName).asSequence().filter { method ->
            val owner = method.stub?.ownerQualifiedName
                ?: CrystalPsiUtils.methodOwnerQualifiedName(method)
            owner == type.qualifiedName
        }.sortedWith(sourcePrecedence()).toList()
    }

    internal fun canonicalSignature(method: CrystalMethodDefinition): String {
        val parameterList = method.parameterList
        val parameters = parameterList?.parameterList.orEmpty().map { canonicalParameter(it, parameterList) }
        return encodeFields(listOf(method.name.orEmpty(), parameters.size.toString()) + parameters)
    }

    internal fun constructorDispatchSignatures(method: CrystalMethodDefinition): Set<String> {
        val parameterList = method.parameterList ?: return setOf(encodeFields(emptyList()))
        var signatures = setOf(emptyList<String>())
        for (parameter in parameterList.parameterList) {
            val descriptor = constructorDispatchParameter(parameter, parameterList)
            val withParameter = signatures.mapTo(linkedSetOf()) { it + descriptor }
            signatures = if (parameter.expression != null) signatures + withParameter else withParameter
        }
        return signatures.mapTo(linkedSetOf()) { encodeFields(it) }
    }

    private fun constructorDispatchParameter(
        parameter: CrystalParameter,
        parameterList: CrystalParameterList
    ): String {
        val kind = when {
            parameter.node.findChildByType(CrystalTypes.DOUBLE_STAR) != null ||
                parameter.node.findChildByType(CrystalTypes.WRAP_DOUBLE_STAR) != null -> "double-splat"
            parameter.node.findChildByType(CrystalTypes.STAR) != null ||
                parameter.node.findChildByType(CrystalTypes.WRAP_STAR) != null -> "splat"
            parameter.node.findChildByType(CrystalTypes.AMPERSAND) != null -> "block"
            isNamedOnly(parameter, parameterList) -> "named-only"
            else -> "regular"
        }
        val callName = if (kind == "named-only") {
            parameter.parameterNameInfo().callSiteName.orEmpty()
        } else {
            ""
        }
        return encodeFields(listOf(kind, callName, canonicalTypeRestriction(parameter, kind)))
    }

    private fun canonicalParameter(parameter: CrystalParameter, parameterList: CrystalParameterList?): String {
        val kind = when {
            parameter.node.findChildByType(CrystalTypes.DOUBLE_STAR) != null ||
                parameter.node.findChildByType(CrystalTypes.WRAP_DOUBLE_STAR) != null -> "double-splat"
            parameter.node.findChildByType(CrystalTypes.STAR) != null ||
                parameter.node.findChildByType(CrystalTypes.WRAP_STAR) != null -> "splat"
            parameter.node.findChildByType(CrystalTypes.AMPERSAND) != null -> "block"
            parameterList != null && isNamedOnly(parameter, parameterList) -> "named-only"
            else -> "regular"
        }
        return encodeFields(
            listOf(kind, parameter.parameterNameInfo().callSiteName.orEmpty(), "",
                canonicalTypeRestriction(parameter, kind),
                (parameter.expression != null).toString())
        )
    }

    private fun isNamedOnly(parameter: CrystalParameter, parameterList: CrystalParameterList): Boolean {
        val index = parameterList.parameterList.indexOf(parameter)
        if (parameterList.parameterList.take(index).any { it.node.findChildByType(CrystalTypes.STAR) != null }) return true
        return parameterList.node.getChildren(null).any {
            it.startOffset < parameter.node.startOffset && it.elementType == CrystalTypes.STAR
        }
    }

    private fun canonicalTypeRestriction(parameter: CrystalParameter, kind: String): String {
        parameter.typeReference?.let { return it.text.filterNot(Char::isWhitespace) }
        if (kind != "block") return ""
        val children = parameter.node.getChildren(null).toList()
        val colonIndex = children.indexOfFirst { it.elementType == CrystalTypes.COLON }
        if (colonIndex < 0) return ""
        return children.drop(colonIndex + 1).joinToString("") {
            when (it.elementType) {
                TokenType.WHITE_SPACE, CrystalTypes.NEWLINE, CrystalTypes.LINE_COMMENT -> ""
                else -> it.text.filterNot(Char::isWhitespace)
            }
        }
    }

    private fun semanticMembers(element: PsiElement): List<PsiElement> = when (element) {
        is CrystalIncludeStatement, is CrystalExtendStatement, is CrystalMethodDefinition -> listOf(element)
        is CrystalVisibilityModifier, is CrystalStatement -> element.children.flatMap(::semanticMembers)
        else -> emptyList()
    }

    private fun isRelevantMacroControlledEdge(
        member: PsiElement,
        mode: CrystalReceiverMode,
        includeModuleEdges: Boolean
    ): Boolean = when (member) {
        is CrystalIncludeStatement -> includeModuleEdges && mode == CrystalReceiverMode.INSTANCE
        is CrystalExtendStatement -> includeModuleEdges && mode == CrystalReceiverMode.STATIC
        else -> false
    }

    private fun updateMacroDepth(depth: Int, control: CrystalMacroControl): Int {
        val keyword = control.text.removePrefix("{%").removeSuffix("%}").trim().takeWhile { !it.isWhitespace() }
        return when (keyword) {
            "end" -> (depth - 1).coerceAtLeast(0)
            "if", "unless", "for", "case", "begin" -> depth + 1
            else -> depth
        }
    }

    private fun encodeFields(fields: List<String>): String = fields.joinToString("|") { "${it.length}:$it" }

    private fun <T : PsiElement> sourceOrder(): Comparator<T> =
        compareBy<T>({ CrystalStaticDeclarations.sourceFile(it)?.virtualFile?.path.orEmpty() }, { CrystalStaticDeclarations.sourceOffset(it) })

    private fun <T : PsiElement> sourcePrecedence(): Comparator<T> =
        compareBy<T> { CrystalStaticDeclarations.sourceFile(it)?.virtualFile?.path.orEmpty() }
            .thenByDescending { CrystalStaticDeclarations.sourceOffset(it) }

    private data class CollectionKey(
        val type: CrystalTypeIdentity,
        val mode: CrystalReceiverMode,
        val includeModuleEdges: Boolean
    )
    private data class NamedCollectionKey(
        val type: CrystalTypeIdentity,
        val mode: CrystalReceiverMode,
        val methodName: String,
        val actualSelf: Boolean?,
        val includeModuleEdges: Boolean,
        val ignoreRecordUncertainty: Boolean,
    )
    private data class MetadataKey(
        val type: CrystalTypeIdentity,
        val mode: CrystalReceiverMode,
        val includeModuleEdges: Boolean
    )
    private data class TypeExposure(
        val type: CrystalTypeIdentity,
        val declarationMode: CrystalReceiverMode,
        val depth: Int
    )
    private data class TypeMetadata(
        val includes: List<CrystalTypeIdentity>,
        val extends: List<CrystalTypeIdentity>,
        val superclass: CrystalTypeIdentity?,
        val complete: Boolean,
        val uncertainMethodNames: Set<String>,
        val macroMethodPrefixes: Set<String>,
        val hasRecordMacroUncertainty: Boolean,
        val hasOwnBodyMacroUncertainty: Boolean,
    )
    private data class HierarchyCollection(val exposures: List<TypeExposure>, val complete: Boolean)
}

private val RECORD_UNCERTAIN_METHODS = setOf("initialize", "copy_with", "clone")

private val FIXED_SURFACE_BODY_MACROS = setOf("def_equals", "def_hash", "def_equals_and_hash", "def_clone")

private val INTERPOLATED_INSTANCE_DEF_REGEX = Regex("(?:^|\\n)\\s*(?:(?:private|protected)\\s+)?def\\s+(?!self\\.)[^\\n]*\\{\\{")

private val INTERPOLATED_STATIC_DEF_REGEX = Regex("(?:^|\\n)\\s*(?:(?:private|protected)\\s+)?def\\s+self\\.[^\\n]*\\{\\{")

private val MACRO_DEF_SCAN_REGEX = Regex("\\{%[\\s\\S]*?%\\}|(?:^|\\n)\\s*(?:(?:private|protected)\\s+)?def\\s+(self\\.)?")

private val IMPLICIT_PRIMITIVE_SUPERCLASSES = mapOf(
    "Int8" to "Int",
    "Int16" to "Int",
    "Int32" to "Int",
    "Int64" to "Int",
    "Int128" to "Int",
    // The source never declares an abstract `UInt` and the compiler-imposed
    // parent is Int (crystal eval: UInt32.superclass == Int, UInt32 < Int) —
    // mapping to "UInt" resolved to nothing and left UInt receivers chainless.
    "UInt8" to "Int",
    "UInt16" to "Int",
    "UInt32" to "Int",
    "UInt64" to "Int",
    "UInt128" to "Int",
    "Float32" to "Float",
    "Float64" to "Float",
    // The source never declares these supers (compiler-imposed primitive
    // hierarchy): without the extra hop, Number's methods (round, clamp, step)
    // are unreachable from Float64/Float receivers.
    "Float" to "Number",
    // No stdlib base type declares its superclass either (compiler-imposed,
    // verified via crystal eval: Reference < Object, Value < Object,
    // Struct < Value, Number < Value, Int < Number, Enum/Bool/Char/Symbol < Value).
    // Without these edges the hierarchy walk never reaches Object, so methods
    // written inside a reopened `class Object` (e.g. Object#to_json from
    // `require "json"`) are invisible to every receiver.
    "Int" to "Number",
    "Number" to "Value",
    "Enum" to "Value",
    "Bool" to "Value",
    "Char" to "Value",
    "Symbol" to "Value",
    "Struct" to "Value",
    "Value" to "Object",
    "Reference" to "Object",
)

internal fun normalizeExactTypeRoot(typeText: String): String? {
    val compact = typeText.filterNot(Char::isWhitespace).removePrefix("::")
    if (compact.isEmpty()) return null
    var depth = 0
    var genericStart = -1
    for (index in compact.indices) {
        when (compact[index]) {
            '(' -> {
                if (depth == 0) genericStart = index
                depth++
            }
            ')' -> {
                depth--
                if (depth < 0) return null
                if (depth == 0 && index != compact.lastIndex) return null
            }
            '|' -> if (depth == 0) return null
        }
    }
    if (depth != 0) return null
    val root = if (genericStart >= 0) compact.substring(0, genericStart) else compact
    return root.takeIf { it.split("::").all { part -> part.firstOrNull()?.isUpperCase() == true } }
}

private fun lexicalTypeCandidates(simpleName: String, context: PsiElement): List<String> {
    val enclosing = CrystalPsiUtils.getEnclosingType(context)?.let(CrystalPsiUtils::buildQualifiedName)
        ?.split("::").orEmpty()
    return buildList {
        for (size in enclosing.size downTo 1) {
            add(enclosing.take(size).joinToString("::") + "::$simpleName")
        }
        add(simpleName)
    }
}
