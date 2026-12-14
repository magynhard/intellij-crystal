package de.magynhard.crystal.analysis

import com.intellij.openapi.fileEditor.OpenFileDescriptor
import com.intellij.openapi.util.Key
import com.intellij.openapi.util.TextRange
import com.intellij.psi.*
import com.intellij.psi.impl.light.LightElement
import com.intellij.psi.search.GlobalSearchScope
import com.intellij.psi.util.CachedValueProvider
import com.intellij.psi.util.CachedValuesManager
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.util.IncorrectOperationException
import com.intellij.psi.tree.IElementType
import de.magynhard.crystal.CrystalFileType
import de.magynhard.crystal.CrystalLanguage
import de.magynhard.crystal.lexer.CrystalLexerAdapter
import de.magynhard.crystal.lexer.CrystalTokenTypes
import de.magynhard.crystal.navigation.CrystalAccessorCoupling
import de.magynhard.crystal.psi.*
import de.magynhard.crystal.stubs.CrystalIndexService

/** Read-only declaration views, never inserted into the physical PSI/stub tree. */
internal object CrystalStaticDeclarations {
    // Each cache belongs to one source element. Concurrent computations produce
    // equivalent declarations but distinct nonphysical PSI objects: compare the
    // source revision, not those temporary object identities, for CachedValue's
    // idempotence contract.
    private class View<T>(val elements: List<T>, private val source: PsiFile) {
        private val stamp = source.modificationStamp
        override fun equals(other: Any?): Boolean = other is View<*> && source == other.source && stamp == other.stamp
        override fun hashCode(): Int = 31 * source.hashCode() + stamp.hashCode()
    }
    private data class FinishedBody(val file: PsiFile, val declarations: List<CrystalNamedElement>)
    private data class Origin(val body: SmartPsiElementPointer<CrystalMacroBody>, val prefixLength: Int)
    private data class ConstructorHookText(val text: String, val hiddenInitializers: Set<Int>)
    private val ORIGIN = Key.create<Origin>("crystal.static.finished.origin")
    private val ACCESSOR = Key.create<SmartPsiElementPointer<PsiElement>>("crystal.static.accessor.origin")
    private val VIEW = Key.create<Boolean>("crystal.static.declaration.view")
    private val CONSTRUCTOR_HOOK = Key.create<Boolean>("crystal.static.constructor.hook")
    private val PRIMITIVE_NUMERIC_METHODS_KEY =
        Key.create<com.intellij.psi.util.CachedValue<View<CrystalMethodDefinition>>>("crystal.static.primitive.numeric.methods")
    private val POINTER_METHODS_KEY =
        Key.create<com.intellij.psi.util.CachedValue<View<CrystalMethodDefinition>>>("crystal.static.pointer.methods")
    private val RECORD_INITIALIZE_KEY =
        Key.create<com.intellij.psi.util.CachedValue<View<CrystalMethodDefinition>>>("crystal.static.record.initialize")
    private val RECORD_ORIGIN = Key.create<RecordFieldOrigin>("crystal.static.record.origin")
    private val TYPE_PATH = Regex("(?:::)?[A-Z][A-Za-z0-9_]*(?:::[A-Z][A-Za-z0-9_]*)*\\??")
    private val ENUM_ACRONYM_BOUNDARY = Regex("([\\p{Lu}\\p{N}]+)([\\p{Lu}][\\p{Ll}])")
    private val ENUM_WORD_BOUNDARY = Regex("([\\p{Ll}\\p{N}])([\\p{Lu}])")
    private val PRIMITIVE_INTEGER_TYPES = setOf(
        "Int8", "Int16", "Int32", "Int64", "Int128",
        "UInt8", "UInt16", "UInt32", "UInt64", "UInt128",
    )
    internal val ABSTRACT_NUMERIC_TYPES = setOf("Int", "Float", "Number")
    internal val PRIMITIVE_NUMERIC_TYPES = PRIMITIVE_INTEGER_TYPES + setOf("Float32", "Float64")
    internal val PRIMITIVE_NUMERIC_OR_ABSTRACT_TYPES = PRIMITIVE_NUMERIC_TYPES + ABSTRACT_NUMERIC_TYPES
    private val PRIMITIVE_CONVERSION_SIGNATURES = listOf(
        "to_i" to "Int32",
        "to_u" to "UInt32",
        "to_f" to "Float64",
        "to_i8" to "Int8",
        "to_i16" to "Int16",
        "to_i32" to "Int32",
        "to_i64" to "Int64",
        "to_i128" to "Int128",
        "to_u8" to "UInt8",
        "to_u16" to "UInt16",
        "to_u32" to "UInt32",
        "to_u64" to "UInt64",
        "to_u128" to "UInt128",
        "to_f32" to "Float32",
        "to_f64" to "Float64",
    ).flatMap { (name, returnType) ->
        listOf(
            "def $name : $returnType\nend",
            "def $name! : $returnType\nend",
        )
    }

    fun finishedTypes(context: PsiElement, sources: CrystalEffectiveSourceSet): List<CrystalNamedElement> =
        CrystalIndexService.findMacros("finished", context.project, GlobalSearchScope.allScope(context.project))
            .filter(sources::contains)
            .flatMap { finishedView(it)?.declarations.orEmpty() }

    /** Syntax can be projected even while a static body's declarations are incomplete. */
    fun finishedSyntax(macro: CrystalMacroDefinition): PsiFile? = finishedView(macro)?.file

    /** Inverse source mapping for editor actions inside an opaque macro token. */
    fun syntaxElementAt(body: CrystalMacroBody, offset: Int): PsiElement? {
        if (offset < body.textRange.startOffset || offset >= body.textRange.endOffset) return null
        val macro = body.parent as? CrystalMacroDefinition ?: return null
        val file = finishedSyntax(macro) ?: return null
        val origin = file.getUserData(ORIGIN) ?: return null
        return file.findElementAt(offset - body.textRange.startOffset + origin.prefixLength)
    }

    private fun finishedView(macro: CrystalMacroDefinition): FinishedBody? =
        CachedValuesManager.getCachedValue(macro) {
            CachedValueProvider.Result.create(View(listOfNotNull(parseFinished(macro)), macro.containingFile), macro.containingFile)
        }.elements.singleOrNull()

    /** Fixed method headers from an included/inherited hook, without expanding its bodies. */
    fun constructorHookMethods(macro: CrystalMacroDefinition): List<CrystalMethodDefinition>? =
        CachedValuesManager.getCachedValue(macro) {
            CachedValueProvider.Result.create(
                View(listOfNotNull(parseConstructorHook(macro)), macro.containingFile), macro.containingFile,
            )
        }.elements.singleOrNull()

    private fun parseConstructorHook(macro: CrystalMacroDefinition): List<CrystalMethodDefinition>? {
        if (macro.name !in setOf("included", "inherited") || macro.parameterList != null ||
            macro.node.findChildByType(CrystalTypes.DOT) != null ||
            CrystalPsiUtils.isInsideMacroControlRegion(macro)) return null
        if (generateSequence(CrystalPsiUtils.getEnclosingType(macro)) { CrystalPsiUtils.getEnclosingType(it) }
                .any { it.node.findChildByType(CrystalTypes.TYPE_PARAMETERS) != null }) return null
        val body = macro.macroBody ?: return null
        val prefix = "class CrystalConstructorHookView\n"
        val projected = opaqueConstructorInitializers(body.text)
        val file = createFile(macro, prefix + projected.text + "\nend")
        file.putUserData(CONSTRUCTOR_HOOK, true)
        file.putUserData(ORIGIN, Origin(SmartPointerManager.createPointer(body), prefix.length))
        if (PsiTreeUtil.findChildOfType(file, PsiErrorElement::class.java) != null) return null
        val wrapper = PsiTreeUtil.findChildOfType(file, CrystalClassDefinition::class.java) ?: return null
        val declarations = wrapper.classBody?.children.orEmpty().flatMap(::members).flatMap { member ->
            if (member is CrystalVisibilityModifier) member.children.filter {
                it.node.elementType != CrystalTypes.PRIVATE && it.node.elementType != CrystalTypes.PROTECTED
            }.flatMap(::members) else listOf(member)
        }
        val controls = declarations.filterIsInstance<CrystalMacroControl>()
        if (controls.isNotEmpty() && (controls.size != 2 ||
                declarations.first() !== controls.first() || declarations.last() !== controls.last() ||
                controls.first().text.filterNot(Char::isWhitespace) != "{%verbatimdo%}" ||
                controls.last().text.filterNot(Char::isWhitespace) != "{%end%}")) return null
        if (declarations.any { member ->
                when (member) {
                    is CrystalMethodDefinition -> member.macroInterpolation != null ||
                        (CrystalPsiUtils.isSelfMethod(member) && member.node.findChildByType(CrystalTypes.SELF) == null) ||
                        member.node.findChildByType(CrystalTypes.MACRO_BRANCH_METHOD_HEADER) != null ||
                        member.node.findChildByType(CrystalTypes.FORALL) != null ||
                        listOfNotNull(member.parameterList, member.typeReference).any {
                            PsiTreeUtil.findChildOfAnyType(it, CrystalMacroControl::class.java, CrystalMacroInterpolation::class.java) != null
                        }
                    is CrystalMacroControl -> false
                    is CrystalMacroDefinition -> member.name != "inherited" &&
                        !(member.name == "initialize" && member.node.findChildByType(CrystalTypes.IDENTIFIER)?.startOffset
                            ?.let { it - prefix.length in projected.hiddenInitializers } == true)
                    else -> true
                }
            }) return null
        return declarations.filterIsInstance<CrystalMethodDefinition>()
    }

    /** Hide generated private initializer bodies without shifting any source offsets. */
    private fun opaqueConstructorInitializers(text: String): ConstructorHookText {
        val lexer = CrystalLexerAdapter()
        lexer.start(text)
        val tokens = mutableListOf<Triple<IElementType, Int, Int>>()
        while (lexer.tokenType != null) {
            val type = lexer.tokenType!!
            if (type != CrystalTokenTypes.WHITE_SPACE) tokens.add(Triple(type, lexer.tokenStart, lexer.tokenEnd))
            lexer.advance()
        }
        val projected = StringBuilder(text)
        val hidden = mutableSetOf<Int>()
        for ((modifier, definition, name) in tokens.windowed(3)) {
            if (modifier.first !in setOf(CrystalTypes.PRIVATE, CrystalTypes.PROTECTED) ||
                definition.first != CrystalTypes.DEF || name.first != CrystalTypes.IDENTIFIER ||
                text.substring(name.second, name.third) != "initialize") continue
            // `private def` is wider than `macro`: the normal lexer can then
            // keep its initializer body opaque, with all later offsets intact.
            val width = definition.third - modifier.second
            projected.replace(modifier.second, definition.third, "macro" + " ".repeat(width - 5))
            hidden.add(name.second)
        }
        return ConstructorHookText(projected.toString(), hidden)
    }

    fun isConstructorHookMethod(method: CrystalMethodDefinition): Boolean =
        method.containingFile?.getUserData(CONSTRUCTOR_HOOK) == true

    private fun parseFinished(macro: CrystalMacroDefinition): FinishedBody? {
        if (macro.name != "finished" || macro.parameterList != null ||
            macro.node.findChildByType(CrystalTypes.DOT) != null ||
            CrystalPsiUtils.isInsideMacroControlRegion(macro)) return null
        val owner = CrystalPsiUtils.getEnclosingType(macro) as? CrystalModuleDefinition ?: return null
        // A nested macro or a generic module is not a fixed, once-per-module hook.
        if (PsiTreeUtil.getParentOfType(macro, CrystalMacroDefinition::class.java) != null) return null
        var namespace: PsiElement? = owner
        while (namespace != null) {
            if (namespace !is CrystalModuleDefinition ||
                namespace.node.findChildByType(CrystalTypes.TYPE_PARAMETERS) != null) return null
            namespace = CrystalPsiUtils.getEnclosingType(namespace)
        }
        val body = macro.macroBody ?: return null
        val text = body.text
        if (text.contains("{{") || text.contains("{%") || text.contains("@type")) return null
        val namespaceName = CrystalPsiUtils.buildQualifiedName(owner) ?: return null
        val prefix = "module $namespaceName\n"
        val file = createFile(macro, prefix + text + "\nend")
        file.putUserData(ORIGIN, Origin(SmartPointerManager.createPointer(body), prefix.length))
        if (PsiTreeUtil.findChildOfType(file, PsiErrorElement::class.java) != null) return FinishedBody(file, emptyList())
        val wrapper = PsiTreeUtil.findChildOfType(file, CrystalModuleDefinition::class.java) ?: return FinishedBody(file, emptyList())
        val declarations = wrapper.classBody?.children.orEmpty().flatMap(::members)
        // No calls, conditionals, or nested hooks at the hook's outer level.
        if (declarations.isEmpty() || declarations.any { it !is CrystalClassDefinition }) return FinishedBody(file, emptyList())
        if (declarations.any { !staticClass(it as CrystalClassDefinition) }) return FinishedBody(file, emptyList())
        return FinishedBody(file, declarations.filterIsInstance<CrystalNamedElement>())
    }

    private fun staticClass(declaration: CrystalClassDefinition): Boolean {
        if (declaration.macroInterpolation != null ||
            declaration.node.findChildByType(CrystalTypes.TYPE_PARAMETERS) != null) return false
        return declaration.classBody?.children.orEmpty().flatMap(::members).all { member ->
            when (member) {
                is CrystalMethodDefinition -> member.macroInterpolation == null
                is CrystalAssignment -> member.instanceVarAccess != null
                is CrystalMethodCallExpression, is CrystalBareMethodCallExpression ->
                    CrystalAccessorCoupling.isAccessorMacroCall(member)
                else -> false
            }
        }
    }

    private fun members(element: PsiElement): List<PsiElement> = when {
        element is PsiWhiteSpace || element is PsiComment || element.node.elementType == CrystalTypes.NEWLINE -> emptyList()
        element is CrystalStatement || element is CrystalExpressionStatement || element is CrystalExpression ->
            element.children.flatMap(::members)
        else -> listOf(element)
    }

    /** Typed plain and query accessor signatures share the ordinary method pipeline. */
    fun accessorMethods(declaration: CrystalNamedElement): List<CrystalMethodDefinition> {
        val stubFlags = de.magynhard.crystal.stubs.CrystalTypeBodyFlags.stubFlagsOrNull(declaration)
        if (stubFlags != null && (stubFlags and de.magynhard.crystal.stubs.CrystalTypeBodyFlags.HAS_BODY_CALL) == 0) {
            return emptyList()
        }
        return CachedValuesManager.getCachedValue(declaration) {
            val source = sourceFile(declaration) ?: declaration.containingFile
            CachedValueProvider.Result.create(View(buildAccessors(declaration), source), declaration.containingFile)
        }.elements
    }

    private fun buildAccessors(declaration: CrystalNamedElement): List<CrystalMethodDefinition> {
        val typeParameters = generateSequence(declaration as PsiElement?) { CrystalPsiUtils.getEnclosingType(it) }
            .flatMap { type ->
                type.node.findChildByType(CrystalTypes.TYPE_PARAMETERS)?.getChildren(null).orEmpty()
                    .filter { it.elementType == CrystalTypes.CONSTANT }.map { it.text }
            }.toSet()
        val owner = CrystalPsiUtils.buildQualifiedName(declaration) ?: return emptyList()
        return CrystalAccessorCoupling.findAccessorCallsIn(declaration).flatMap { call ->
            val macro = CrystalAccessorCoupling.accessorMacroName(call) ?: return@flatMap emptyList()
            val plain = macro.removePrefix("class_")
            if (plain !in setOf("getter", "property", "setter", "getter?", "property?")) return@flatMap emptyList()
            if (CrystalPsiUtils.isInsideMacroControlRegion(call)) return@flatMap emptyList()
            val arguments = when (call) {
                is CrystalMethodCallExpression -> call.bareArgumentList?.bareArgumentList.orEmpty() +
                    call.callArgs?.argumentList?.argumentList.orEmpty()
                is CrystalBareMethodCallExpression -> call.bareArgumentList?.bareArgumentList.orEmpty() +
                    call.callArgs?.argumentList?.argumentList.orEmpty()
                else -> emptyList()
            }
            arguments.flatMap { argument ->
                val hasAnnotation = argument.node.findChildByType(CrystalTypes.COLON) != null
                if (!hasAnnotation) {
                    // Boolean defaults provide a built-in type without resolving
                    // arbitrary initializer calls. `getter(x) { … }` uses the
                    // initializer block's value, convertible only when
                    // its sole statement is a single bounded-inferable expression;
                    // the resulting annotation is a plain type name (`Hash(K, V)`,
                    // `Array(Int32)`). Anything else — multi-statement bodies,
                    // unknown defaults or block values — keeps the name-only reader.
                    val callArgs = call as? CrystalMethodCallExpression ?: return@flatMap emptyList()
                    val inferred = booleanDefaultType(argument) ?: blockValueType(callArgs)
                    val name = CrystalAccessorCoupling.accessorArgName(argument) ?: return@flatMap emptyList()
                    if (plain == "setter") return@flatMap emptyList()
                    val receiver = if (macro.startsWith("class_")) "self." else ""
                    val reader = if (plain.endsWith('?')) "$name?" else name
                    val signatures = buildList {
                        if (inferred != null) add("def $receiver$reader : $inferred\nend")
                        else {
                            add("def $receiver$reader\nend")
                            if (plain == "property") add("def $receiver$name=(value)\nend")
                        }
                    }
                    val file = if (inferred != null) {
                        parse(declaration, "class $owner\n${signatures.joinToString("\n")}\nend")
                            // An inferred name the view cannot parse keeps the
                            // reader unannotated instead of dropping the name.
                            ?: parse(declaration, "class $owner\ndef $receiver$reader\nend")
                    } else {
                        parse(declaration, "class $owner\n${signatures.joinToString("\n")}\nend")
                    } ?: return@flatMap emptyList()
                    return@flatMap PsiTreeUtil.findChildrenOfType(file, CrystalMethodDefinition::class.java).onEach {
                        it.putUserData(ACCESSOR, SmartPointerManager.createPointer(argument as PsiElement))
                    }.toList()
                }
                val name = CrystalAccessorCoupling.accessorArgName(argument) ?: return@flatMap emptyList()
                val type = PsiTreeUtil.getChildOfType(argument, CrystalTypeReference::class.java)?.text
                    ?.filterNot(Char::isWhitespace) ?: return@flatMap emptyList()
                if (!TYPE_PATH.matches(type)) return@flatMap emptyList()
                if (type.removePrefix("::").substringBefore("::").removeSuffix("?") in typeParameters &&
                    !type.startsWith("::")) return@flatMap emptyList()
                val receiver = if (macro.startsWith("class_")) "self." else ""
                val reader = if (plain.endsWith('?')) "$name?" else name
                val signatures = buildList {
                    if (plain != "setter") add("def $receiver$reader : $type\nend")
                    if (plain !in setOf("getter", "getter?")) add("def $receiver$name=(value : $type) : $type\nend")
                }
                val file = parse(declaration, "class $owner\n${signatures.joinToString("\n")}\nend")
                    ?: return@flatMap emptyList()
                PsiTreeUtil.findChildrenOfType(file, CrystalMethodDefinition::class.java).onEach {
                    it.putUserData(ACCESSOR, SmartPointerManager.createPointer(argument as PsiElement))
                }.toList()
            }
        }
    }

    fun accessorOrigin(method: CrystalMethodDefinition): PsiElement? =
        method.getUserData(RECORD_ORIGIN)?.resolve() ?: method.getUserData(ACCESSOR)?.element

    /** A query suffix alone does not imply Bool; only a written boolean default does. */
    private fun booleanDefaultType(argument: PsiElement): String? {
        val assignment = PsiTreeUtil.getChildOfType(argument, CrystalAssignment::class.java) ?: return null
        return when (assignment.expression?.text?.trim()) {
            "true", "false" -> "::Bool"
            else -> null
        }
    }

    /**
     * The bounded type of a one-statement block initializer (`getter(x) { hash }`):
     * null for anything but exactly one statement whose value resolves to exactly
     * one known type. Multi-statement blocks and unknown values keep the reader
     * unannotated, never infer partial evidence.
     */
    private fun blockValueType(call: CrystalMethodCallExpression): String? {
        val statements = call.block?.statementList?.children.orEmpty()
            .filterIsInstance<CrystalStatement>()
        if (statements.size != 1) return null
        val value = CrystalTypeSetResolver.resolve(statements.single()) as? CrystalTypeResolution.Known
            ?: return null
        return value.types.singleOrNull()?.name
    }

    /** Macro-generated numeric conversions from stdlib `primitives.cr` (lines 434-458, 492-494) and integer `unsafe_*`. */
    fun primitiveNumericMethods(declaration: CrystalNamedElement): List<CrystalMethodDefinition> {
        if (declaration !is CrystalStructDefinition) return emptyList()
        val owner = CrystalPsiUtils.buildQualifiedName(declaration) ?: return emptyList()
        if (owner !in PRIMITIVE_NUMERIC_OR_ABSTRACT_TYPES) return emptyList()
        return CachedValuesManager.getCachedValue(declaration, PRIMITIVE_NUMERIC_METHODS_KEY) {
            val signatures = buildList {
                addAll(PRIMITIVE_CONVERSION_SIGNATURES)
                if (owner in PRIMITIVE_INTEGER_TYPES || owner == "Int") {
                    add("def unsafe_chr : Char\nend")
                    add("def unsafe_div(other : Int) : self\nend")
                    add("def unsafe_mod(other : Int) : self\nend")
                    add("def unsafe_shl(count : Int) : self\nend")
                    add("def unsafe_shr(count : Int) : self\nend")
                }
            }
            val file = parse(declaration, "struct $owner\n${signatures.joinToString("\n")}\nend")
            val methods = file?.let {
                PsiTreeUtil.findChildrenOfType(it, CrystalMethodDefinition::class.java).toList()
            }.orEmpty()
            CachedValueProvider.Result.create(
                View(methods, declaration.containingFile),
                declaration.containingFile,
            )
        }.elements
    }

    /** Compiler-intrinsic `Pointer(T)` value accessors when absent from explicit declarations. */
    fun pointerMethods(declaration: CrystalNamedElement): List<CrystalMethodDefinition> {
        if (declaration !is CrystalStructDefinition) return emptyList()
        if (CrystalPsiUtils.buildQualifiedName(declaration) != "Pointer") return emptyList()
        return CachedValuesManager.getCachedValue(declaration, POINTER_METHODS_KEY) {
            val typeParam = PsiTreeUtil.getChildOfType(declaration, CrystalTypeParameters::class.java)
                ?.let { CrystalTypeText.splitTopLevelCommas(it.text.removeSurrounding("(", ")")) }
                ?.singleOrNull()
                ?.takeIf { it.matches(Regex("[A-Z][A-Za-z0-9_]*")) }
                ?: "T"
            val file = parse(
                declaration,
                "struct Pointer($typeParam)\ndef value : $typeParam\nend\ndef value=(value : $typeParam) : $typeParam\nend\nend",
            )
            val methods = file?.let {
                PsiTreeUtil.findChildrenOfType(it, CrystalMethodDefinition::class.java).toList()
            }.orEmpty()
            CachedValueProvider.Result.create(
                View(methods, declaration.containingFile),
                declaration.containingFile,
            )
        }.elements
    }

    /** The compiler generates an instance query for every written enum member. */
    fun enumPredicates(declaration: CrystalEnumDefinition): List<CrystalMethodDefinition> =
        CachedValuesManager.getCachedValue(declaration) {
            val predicates = buildEnumPredicates(declaration)
            CachedValueProvider.Result.create(View(predicates, declaration.containingFile), declaration.containingFile)
        }.elements

    private fun buildEnumPredicates(declaration: CrystalEnumDefinition): List<CrystalMethodDefinition> {
        if (CrystalPsiUtils.isInsideMacroControlRegion(declaration)) return emptyList()
        val body = declaration.enumBody ?: return emptyList()
        if (body.macroControlList.isNotEmpty() || body.macroInterpolationList.isNotEmpty()) return emptyList()
        val owner = CrystalPsiUtils.stubAwareQualifiedName(declaration) ?: return emptyList()
        return body.enumConstantList.mapNotNull { constant ->
            val name = constant.node.findChildByType(CrystalTypes.CONSTANT)?.text ?: return@mapNotNull null
            val predicate = name.replace(ENUM_ACRONYM_BOUNDARY, "$1_$2")
                .replace(ENUM_WORD_BOUNDARY, "$1_$2").lowercase() + "?"
            val file = parse(declaration, "enum $owner\ndef $predicate() : ::Bool\nend\nend")
                ?: return@mapNotNull null
            PsiTreeUtil.findChildOfType(file, CrystalMethodDefinition::class.java)?.also {
                it.putUserData(ACCESSOR, SmartPointerManager.createPointer(constant as PsiElement))
            }
        }
    }

    fun recordIsComplete(call: CrystalMethodCallExpression): Boolean {
        if (CrystalPsiUtils.isInsideMacroControlRegion(call)) return false
        val file = call.containingFile
        return CachedValuesManager.getCachedValue(file) {
            CachedValueProvider.Result.create(
                PsiTreeUtil.findChildOfType(file, PsiErrorElement::class.java) == null,
                file,
            )
        }
    }

    /** Record fields generate readers, never setters; retain their physical field as origin. */
    fun recordReaders(call: CrystalMethodCallExpression): List<CrystalMethodDefinition> =
        CachedValuesManager.getCachedValue(call) {
            val readers = buildRecordReaders(call)
            CachedValueProvider.Result.create(View(readers, call.containingFile), call.containingFile)
        }.elements

    private fun buildRecordReaders(call: CrystalMethodCallExpression): List<CrystalMethodDefinition> {
        if (!recordIsComplete(call)) return emptyList()
        val owner = CrystalPsiUtils.stubAwareQualifiedName(call) ?: return emptyList()
        val parameters = generateSequence(CrystalPsiUtils.getEnclosingType(call)) { CrystalPsiUtils.getEnclosingType(it) }
            .flatMap { type ->
                type.node.findChildByType(CrystalTypes.TYPE_PARAMETERS)?.getChildren(null).orEmpty()
                    .filter { it.elementType == CrystalTypes.CONSTANT }.map { it.text }
            }.toSet()
        val callPointer = SmartPointerManager.createPointer(call)
        return CrystalPsiUtils.recordFieldArguments(call).mapIndexedNotNull { index, argument ->
            val field = CrystalPsiUtils.recordFieldInfo(argument)
            val name = field.name ?: CrystalAccessorCoupling.accessorArgName(argument)
                ?.takeIf { argument.text.trim() == it } ?: return@mapIndexedNotNull null
            val type = field.typeText?.filterNot(Char::isWhitespace)?.takeIf {
                TYPE_PATH.matches(it) &&
                    (it.startsWith("::") || it.substringBefore("::").removeSuffix("?") !in parameters)
            }
            val annotation = type?.let { " : $it" }.orEmpty()
            val file = parse(call, "struct $owner\ndef $name()$annotation\nend\nend") ?: return@mapIndexedNotNull null
            PsiTreeUtil.findChildOfType(file, CrystalMethodDefinition::class.java)?.also {
                it.putUserData(RECORD_ORIGIN, RecordFieldOrigin(callPointer, index))
            }
        }
    }

    /**
     * Synthesizes the `record` macro's generated `def initialize(...)` view for
     * reopened records that also declare `def self.new` or `def initialize`.
     * Uses `@name` parameter syntax so Crystal keyword field names (`end : Char`)
     * parse cleanly while reporting `callSiteName == name`. Returns null when any
     * field lacks a name or even the `= nil` optionality fallback fails to parse.
     */
    fun recordInitialize(recordCall: CrystalMethodCallExpression): CrystalMethodDefinition? =
        CachedValuesManager.getCachedValue(recordCall, RECORD_INITIALIZE_KEY) {
            val init = buildRecordInitialize(recordCall)
            CachedValueProvider.Result.create(
                View(listOfNotNull(init), recordCall.containingFile),
                recordCall.containingFile,
            )
        }.elements.singleOrNull()

    private fun buildRecordInitialize(call: CrystalMethodCallExpression): CrystalMethodDefinition? {
        if (!recordIsComplete(call)) return null
        val owner = CrystalPsiUtils.stubAwareQualifiedName(call) ?: return null
        val fields = CrystalPsiUtils.recordFieldArguments(call).map { argument ->
            val field = CrystalPsiUtils.recordFieldInfo(argument)
            val name = field.name ?: return null
            field.copy(name = name)
        }
        fun renderParams(useNilFallbackDefaults: Boolean): String = fields.joinToString(", ") { field ->
            buildString {
                append("@")
                append(field.name)
                val typeText = field.typeText?.trim()?.takeIf { it.isNotEmpty() }
                if (typeText != null) {
                    append(" : ")
                    append(typeText)
                }
                if (field.hasDefault) {
                    val defaultText = if (useNilFallbackDefaults) {
                        "nil"
                    } else {
                        field.defaultText?.trim()?.takeIf { it.isNotEmpty() } ?: "nil"
                    }
                    append(" = ")
                    append(defaultText)
                }
            }
        }
        val file = parse(call, "struct $owner\ndef initialize(${renderParams(useNilFallbackDefaults = false)})\nend\nend")
            ?: if (fields.any { it.hasDefault }) {
                parse(call, "struct $owner\ndef initialize(${renderParams(useNilFallbackDefaults = true)})\nend\nend")
            } else {
                null
            }
            ?: return null
        return PsiTreeUtil.findChildOfType(file, CrystalMethodDefinition::class.java)?.also {
            it.putUserData(ACCESSOR, SmartPointerManager.createPointer(call as PsiElement))
        }
    }

    fun isView(element: PsiElement): Boolean = element.containingFile?.getUserData(VIEW) == true

    fun accessorReader(argument: PsiElement): CrystalMethodDefinition? {
        if (argument is CrystalEnumConstant) {
            val owner = PsiTreeUtil.getParentOfType(argument, CrystalEnumDefinition::class.java) ?: return null
            return enumPredicates(owner).firstOrNull { accessorOrigin(it) === argument }
        }
        val record = PsiTreeUtil.getParentOfType(argument, CrystalMethodCallExpression::class.java)
        if (record != null && CrystalPsiUtils.recordName(record) != null &&
            argument in CrystalPsiUtils.recordFieldArguments(record)) {
            return recordReaders(record).firstOrNull { accessorOrigin(it) === argument }
        }
        val type = CrystalPsiUtils.getEnclosingType(argument) as? CrystalNamedElement ?: return null
        val name = CrystalAccessorCoupling.accessorArgName(argument) ?: return null
        return accessorMethods(type).firstOrNull {
            it.name in setOf(name, "$name?") && accessorOrigin(it) === argument
        }
    }

    fun sourceOffset(element: PsiElement): Int {
        accessorOriginIfMethod(element)?.let { return sourceOffset(it) }
        val origin = element.containingFile?.getUserData(ORIGIN) ?: return element.textOffset
        val body = origin.body.element ?: return element.textOffset
        return body.textOffset + element.textOffset - origin.prefixLength
    }

    fun sourceFile(element: PsiElement): PsiFile? {
        accessorOriginIfMethod(element)?.let { return sourceFile(it) }
        val file = element.containingFile ?: return null
        return file.getUserData(ORIGIN)?.body?.element?.containingFile ?: file
    }

    private fun accessorOriginIfMethod(element: PsiElement): PsiElement? =
        (element as? CrystalMethodDefinition)?.let(::accessorOrigin)

    fun navigation(element: PsiElement): PsiElement? {
        accessorOriginIfMethod(element)?.let { return navigation(it) ?: it }
        val origin = element.containingFile?.getUserData(ORIGIN) ?: return null
        val body = origin.body.element ?: return null
        val offset = element.textOffset - origin.prefixLength
        if (offset !in 0 until body.textLength) return null
        return SourceNavigation(body, offset, (element as? PsiNamedElement)?.name ?: element.text)
    }

    private fun parse(context: PsiElement, text: String): PsiFile? =
        createFile(context, text).takeIf { PsiTreeUtil.findChildOfType(it, PsiErrorElement::class.java) == null }

    private fun createFile(context: PsiElement, text: String): PsiFile {
        val file = PsiFileFactory.getInstance(context.project).createFileFromText(
            "static-declarations.cr", CrystalFileType, text,
        )
        file.putUserData(VIEW, true)
        return file
    }

    private class SourceNavigation(body: CrystalMacroBody, private val relativeOffset: Int, private val label: String) :
        LightElement(body.manager, CrystalLanguage), NavigatablePsiElement, PsiNamedElement {
        private val pointer = SmartPointerManager.createPointer(body)
        override fun getParent(): PsiElement? = pointer.element
        override fun getContainingFile(): PsiFile? = pointer.element?.containingFile
        override fun getName(): String = label
        override fun setName(name: String): PsiElement = throw IncorrectOperationException("Static macro declarations are read-only")
        override fun isWritable(): Boolean = false
        override fun getTextOffset(): Int = (pointer.element?.textOffset ?: 0) + relativeOffset
        override fun getTextRange(): TextRange = TextRange(textOffset, textOffset + label.length)
        override fun getText(): String = label
        override fun isValid(): Boolean = pointer.element?.text?.let { text ->
            relativeOffset >= 0 && text.startsWith(label, relativeOffset)
        } == true
        override fun canNavigate(): Boolean = containingFile?.virtualFile != null && isValid
        override fun canNavigateToSource(): Boolean = canNavigate()
        override fun navigate(requestFocus: Boolean) {
            if (!canNavigate()) return
            val file = containingFile?.virtualFile ?: return
            OpenFileDescriptor(project, file, textOffset).navigate(requestFocus)
        }
        override fun toString(): String = "Crystal finished declaration: $label"
    }

    /**
     * Stub-backed record field origin: avoids creating a SmartPsiElementPointer
     * directly on a non-stub CrystalBareArgument, whose AST can be reloaded
     * under GC pressure in large multi-thousand-file projects.
     */
    private class RecordFieldOrigin(
        private val callPointer: SmartPsiElementPointer<CrystalMethodCallExpression>,
        private val index: Int,
    ) {
        fun resolve(): PsiElement? = callPointer.element?.let { CrystalPsiUtils.recordFieldArguments(it).getOrNull(index) }
    }
}
