package de.magynhard.crystal.psi

import de.magynhard.crystal.stubs.CrystalRecordStub

import com.intellij.lang.ASTNode
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.PsiWhiteSpace
import com.intellij.psi.StubBasedPsiElement
import com.intellij.psi.stubs.PsiFileStub
import com.intellij.psi.stubs.StubElement
import com.intellij.psi.util.PsiTreeUtil
import de.magynhard.crystal.lexer.CrystalTokenTypes
import de.magynhard.crystal.stubs.CrystalAliasDefinitionStub
import de.magynhard.crystal.stubs.CrystalClassDefinitionStub
import de.magynhard.crystal.stubs.CrystalEnumDefinitionStub
import de.magynhard.crystal.stubs.CrystalLibDefinitionStub
import de.magynhard.crystal.stubs.CrystalModuleDefinitionStub
import de.magynhard.crystal.stubs.CrystalNamedStub
import de.magynhard.crystal.stubs.CrystalStructDefinitionStub

/**
 * Utility functions for Crystal PSI elements.
 */
object CrystalPsiUtils {

    /**
     * Expands bracket-call wrappers into their flat token sequence
     * (`LBRACKET`, optional `CrystalArgumentList`, `RBRACKET`, optional `?`),
     * reproducing the pre-wrapper postfix shape. Lets flat-shape consumers
     * (index reads, the Number `[]` macro path) work unchanged.
     */
    fun flattenBracketAccess(children: List<PsiElement>): List<PsiElement> =
        children.flatMap { child ->
            if (child is CrystalBracketCallAccess) {
                child.node.getChildren(null).map { it.psi }
            } else {
                listOf(child)
            }
        }

    data class RecordDefinition(
        val qualifiedName: String,
        val call: CrystalMethodCallExpression
    )

    fun findRecordDefinition(className: String, file: PsiFile): CrystalMethodCallExpression? {
        return findRecordDefinitions(className, file).firstOrNull()?.call
    }

    fun findRecordDefinitions(className: String, file: PsiFile): List<RecordDefinition> {
        return PsiTreeUtil.findChildrenOfType(file, CrystalMethodCallExpression::class.java).mapNotNull { call ->
            val name = recordName(call) ?: return@mapNotNull null
            if (name != className) return@mapNotNull null
            RecordDefinition(
                buildQualifiedName(call) ?: return@mapNotNull null,
                call
            )
        }
    }

    fun recordName(call: CrystalMethodCallExpression): String? {
        call.stub?.let { return it.name }
        return recordDeclaredName(call)?.removePrefix("::")?.substringAfterLast("::")
    }

    fun recordArguments(call: CrystalMethodCallExpression): List<PsiElement> =
        call.bareArgumentList?.bareArgumentList.orEmpty() +
            call.callArgs?.argumentList?.argumentList.orEmpty()

    /** Field arguments of a record declaration, without the leading type-name argument. */
    fun recordFieldArguments(call: CrystalMethodCallExpression): List<PsiElement> =
        recordArguments(call).drop(1)

    /**
     * Parsed shape of one record field argument (`name : Type = default`).
     * [name] is null when the argument carries no leading name.
     */
    data class RecordFieldInfo(
        val name: String?,
        val typeText: String?,
        val defaultText: String?,
        val hasDefault: Boolean,
    )

    /**
     * Extracts the name/type/default of a single record field argument. The name
     * is the first significant token before the colon — an `IDENTIFIER`, a
     * keyword (`record Span, start : Int32, end : Int32`), or a shorthand
     * instance/class variable (`record Point, @x : Int32, @@y : Int32`), each
     * matching the grammar's `named_type_bare_argument`. Instance/class-variable
     * names drop their `@`/`@@` sigil so the accessor and call-site name is the
     * bare field name. Keyword tokens after the colon stay part of the type text
     * (`x : Nil`, `x : self`).
     */
    fun recordFieldInfo(fieldArgument: PsiElement): RecordFieldInfo {
        if (fieldArgument.node.findChildByType(CrystalTypes.COLON) == null) {
            val assignment = PsiTreeUtil.getChildOfType(fieldArgument, CrystalAssignment::class.java)
            if (assignment != null && assignment.node.findChildByType(CrystalTypes.ASSIGN) != null) {
                val rawName = (assignment as? com.intellij.psi.PsiNameIdentifierOwner)?.name
                    ?: assignment.instanceVarAccess?.text
                    ?: assignment.classVarAccess?.text
                val name = rawName?.removePrefix("@@")?.removePrefix("@")
                    ?.takeIf { it.isNotEmpty() && !it[0].isUpperCase() }
                val defaultText = assignment.assignment?.text
                    ?: assignment.nestedIndexedAssignment?.text
                    ?: assignment.expression?.text
                return RecordFieldInfo(name, null, defaultText, hasDefault = true)
            }
            val bareExpr = PsiTreeUtil.getChildOfType(fieldArgument, CrystalExpression::class.java)
                ?.children?.singleOrNull()
                ?: fieldArgument.children.singleOrNull()
            when (bareExpr) {
                is CrystalVariableReference -> {
                    val ident = bareExpr.node.findChildByType(CrystalTypes.IDENTIFIER)
                        ?: bareExpr.node.getChildren(null).firstOrNull { CrystalTokenTypes.KEYWORDS.contains(it.elementType) }
                    if (ident != null) {
                        return RecordFieldInfo(ident.text, null, null, hasDefault = false)
                    }
                }
                is CrystalInstanceVarAccess, is CrystalClassVarAccess -> {
                    return RecordFieldInfo(
                        bareExpr.text.removePrefix("@@").removePrefix("@"),
                        null,
                        null,
                        hasDefault = false,
                    )
                }
            }
        }
        var name: String? = null
        var typeText: String? = null
        var defaultText: String? = null
        var pastColon = false
        var pastAssign = false
        for (child in fieldArgument.node.getChildren(null)) {
            val type = child.elementType
            when {
                type == CrystalTypes.COLON -> pastColon = true
                type == CrystalTypes.ASSIGN -> pastAssign = true
                type == com.intellij.psi.TokenType.WHITE_SPACE -> Unit
                !pastColon && type == CrystalTypes.IDENTIFIER -> name = child.text
                !pastColon && CrystalTokenTypes.KEYWORDS.contains(type) -> name = child.text
                !pastColon && (type == CrystalTypes.INSTANCE_VAR_ACCESS || type == CrystalTypes.CLASS_VAR_ACCESS) ->
                    name = child.text.removePrefix("@@").removePrefix("@")
                pastAssign -> defaultText = (defaultText ?: "") + child.text
                pastColon -> typeText = (typeText ?: "") + child.text
            }
        }
        return RecordFieldInfo(name, typeText, defaultText, pastAssign)
    }

    private fun recordDeclaredName(call: CrystalMethodCallExpression): String? = recordDeclaredName(call.node)

    /** AST-only: also used while the platform computes its stub/PSI mirror. */
    internal fun recordDeclaredName(node: com.intellij.lang.ASTNode): String? {
        if (node.firstChildNode?.text != "record") return null
        val arguments = node.findChildByType(CrystalTypes.BARE_ARGUMENT_LIST)
            ?: node.findChildByType(CrystalTypes.CALL_ARGS)?.findChildByType(CrystalTypes.ARGUMENT_LIST)
            ?: return null
        val argument = arguments.findChildByType(CrystalTypes.BARE_ARGUMENT)
            ?: arguments.findChildByType(CrystalTypes.ARGUMENT) ?: return null
        val candidate = argument.text.filterNot(Char::isWhitespace)
        if (RECORD_NAME.matches(candidate)) return candidate
        return stripValidGenericRecordSuffix(candidate)
    }

    private fun stripValidGenericRecordSuffix(candidate: String): String? {
        if (!candidate.endsWith(')')) return null
        val openParen = candidate.indexOf('(')
        if (openParen <= 0) return null
        val baseName = candidate.substring(0, openParen)
        if (!RECORD_NAME.matches(baseName)) return null
        var depth = 0
        for (i in openParen until candidate.length) {
            when (candidate[i]) {
                '(' -> depth++
                ')' -> {
                    depth--
                    if (depth < 0) return null
                    if (depth == 0 && i < candidate.lastIndex) return null
                }
            }
        }
        if (depth != 0) return null
        val paramsText = candidate.substring(openParen + 1, candidate.lastIndex)
        if (paramsText.isEmpty()) return null
        val params = splitRecordTypeParams(paramsText) ?: return null
        if (params.isEmpty() || params.any { !isValidRecordTypeParameter(it) }) return null
        return baseName
    }

    private fun splitRecordTypeParams(text: String): List<String>? {
        val parts = mutableListOf<String>()
        var parenDepth = 0
        var bracketDepth = 0
        var braceDepth = 0
        var start = 0
        for (i in text.indices) {
            when (text[i]) {
                '(' -> parenDepth++
                ')' -> if (--parenDepth < 0) return null
                '[' -> bracketDepth++
                ']' -> if (--bracketDepth < 0) return null
                '{' -> braceDepth++
                '}' -> if (--braceDepth < 0) return null
                ',' -> if (parenDepth == 0 && bracketDepth == 0 && braceDepth == 0) {
                    val part = text.substring(start, i)
                    if (part.isEmpty()) return null
                    parts.add(part)
                    start = i + 1
                }
            }
        }
        if (parenDepth != 0 || bracketDepth != 0 || braceDepth != 0) return null
        val last = text.substring(start)
        if (last.isEmpty()) {
            if (parts.isEmpty()) return null
        } else {
            parts.add(last)
        }
        return parts
    }

    private fun isValidRecordTypeParameter(param: String): Boolean {
        val withoutStar = if (param.startsWith("*")) param.substring(1) else param
        val eqIndex = withoutStar.indexOf('=')
        return if (eqIndex < 0) {
            RECORD_TYPE_PARAM.matches(withoutStar)
        } else {
            val name = withoutStar.substring(0, eqIndex)
            val defaultText = withoutStar.substring(eqIndex + 1)
            RECORD_TYPE_PARAM.matches(name) &&
                defaultText.isNotEmpty() &&
                !defaultText.startsWith("=")
        }
    }

    /**
     * Returns whether the element is a nominal type boundary: a class, module,
     * struct, or enum definition, or a `record` declaration with a type body.
     */
    fun isTypeDefinition(element: PsiElement): Boolean =
        element is CrystalClassDefinition ||
            element is CrystalModuleDefinition ||
            element is CrystalStructDefinition ||
            element is CrystalEnumDefinition ||
            element is CrystalMethodCallExpression && recordName(element) != null &&
            element.classBody != null

    /**
     * The method header line (`private def in_call_args(value = true, &)`):
     * from the line start through the closing bracket of the parameter list.
     * The rename dialog target display and the descriptive name use it — the
     * platform fallbacks render the WHOLE method text (including the body).
     */
    fun methodHeaderText(def: CrystalMethodDefinition): String? {
        val fileText = def.containingFile?.text ?: return null
        var endOffset = def.parameterList?.textRange?.endOffset
            ?: (def.textRange.startOffset + def.text.substringBefore('\n').length)
        // The closing `)` of the parameter list belongs to the def node, not
        // to the parameterList element — include it (plus a trailing block
        // param when present).
        while (endOffset < fileText.length && fileText[endOffset].isWhitespace()) endOffset++
        if (endOffset < fileText.length && fileText[endOffset] == ')') {
            endOffset++
            while (endOffset < fileText.length && fileText[endOffset].isWhitespace()) endOffset++
        }
        if (endOffset < fileText.length && fileText[endOffset] == '&') {
            while (endOffset < fileText.length && fileText[endOffset] != '\n') endOffset++
        }
        var start = def.textRange.startOffset
        while (start > 0 && fileText[start - 1] != '\n') start--
        return fileText.substring(start, endOffset.coerceAtMost(fileText.length))
            .replace(Regex("\\s+"), " ")
            .trim()
            .ifEmpty { null }
    }

    fun buildLexicalQualifiedNameCandidates(simpleName: String, context: PsiElement): Set<String> {
        val candidates = linkedSetOf<String>()
        val enclosingParts = PsiTreeUtil.findFirstParent(context) {
            isTypeDefinition(it) || it is CrystalLibDefinition
        }
            ?.let(::buildQualifiedName)
            ?.split("::")
            .orEmpty()
        for (size in enclosingParts.size downTo 1) {
            candidates.add(enclosingParts.take(size).joinToString("::") + "::$simpleName")
        }
        candidates.add(simpleName)
        return candidates
    }

    fun isInsideMacroControlRegion(element: PsiElement): Boolean = isInsideMacroControlRegion(element.node)

    /**
     * Module names the `%w(...)` forge references for a class that sits inside
     * a deterministic `{% for name in %w(...) %} class {{name.id}} ... {% end %}`
     * macro loop; empty when the declaration is not part of such a forge.
     */
    fun forgedClassIncludeNames(cls: CrystalClassDefinition): List<String> {
        if (!isInsideMacroControlRegion(cls)) return emptyList()
        var current: com.intellij.lang.ASTNode? = cls.node
        while (current != null) {
            val parent: com.intellij.lang.ASTNode = current.treeParent ?: return emptyList()
            var lastControl: com.intellij.lang.ASTNode? = null
            for (sibling in parent.getChildren(null)) {
                if (sibling === current) break
                if (sibling.elementType == CrystalTypes.MACRO_CONTROL) lastControl = sibling
            }
            lastControl?.let { control ->
                if (control.text.startsWith("{% for")) {
                    val start = control.text.indexOf("%w(")
                    if (start >= 0) {
                        val end = control.text.indexOf(')', start)
                        if (end > start) {
                            return control.text.substring(start + 3, end).trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
                        }
                    }
                }
                return emptyList()
            }
            current = parent
        }
        return emptyList()
    }

    /**
     * True for an `include`/`extend` statement written inside a deterministic
     * class forge (`{% for name in %w(...) %} class {{name.id}} ... {% end %}`):
     * the statement's region is a for-loop, so the compiler applies it to
     * every listed expansion without executing anything dynamic.
     */
    fun isDeterministicForgedInclude(statement: PsiElement): Boolean {
        if (!isInsideMacroControlRegion(statement)) return false
        var current = statement.node
        while (current != null) {
            val parent = current.treeParent ?: return false
            var lastControl: com.intellij.lang.ASTNode? = null
            for (sibling in parent.getChildren(null)) {
                if (sibling === current) break
                if (sibling.elementType == CrystalTypes.MACRO_CONTROL) lastControl = sibling
            }
            lastControl?.let { return it.text.startsWith("{% for") }
            current = parent
        }
        return false
    }

    internal fun isInsideMacroControlRegion(node: com.intellij.lang.ASTNode): Boolean {
        var current = node
        while (true) {
            val parent = current.treeParent ?: return false
            if (parent.elementType is com.intellij.psi.tree.IFileElementType || parent.elementType == CrystalTypes.CLASS_BODY) {
                var depth = 0
                for (sibling in parent.getChildren(null)) {
                    if (sibling === current) {
                        if (depth > 0) return true
                        break
                    }
                    if (sibling.elementType == CrystalTypes.MACRO_CONTROL) {
                        depth = updateMacroDepth(depth, sibling)
                    }
                }
            }
            current = parent
        }
    }

    private fun updateMacroDepth(depth: Int, control: com.intellij.lang.ASTNode): Int {
        val keyword = control.text.removePrefix("{%")
            .removeSuffix("%}")
            .trim()
            .takeWhile { !it.isWhitespace() }
        return when (keyword) {
            "end" -> (depth - 1).coerceAtLeast(0)
            "if", "unless", "for", "case", "begin" -> depth + 1
            else -> depth
        }
    }

    /**
     * Returns whether a method has an explicit static receiver in its definition
     * header: `self` (`def self.build`) or a constant path (`def Float64.new`,
     * `def Time::Location.new`). Macro-interpolated receivers stay unclassified
     * here — their concrete owner is unknown before macro expansion.
     */
    fun isSelfMethod(method: CrystalMethodDefinition): Boolean {
        method.stub?.isSelfMethod?.let { return it }
        val node = method.node
        var sawReceiver = false
        var child = node.firstChildNode
        while (child != null) {
            when (child.elementType) {
                CrystalTypes.LPAREN, CrystalTypes.METHOD_BODY, CrystalTypes.COLON -> break
                CrystalTypes.SELF, CrystalTypes.CONSTANT -> sawReceiver = true
                CrystalTypes.DOT -> if (sawReceiver) return true
            }
            child = child.treeNext
        }
        return false
    }

    /**
     * Returns the explicit constant receiver of a method definition header, if
     * any: `def Time::Location.new` → `"Time::Location"`, `def Float64.new` →
     * `"Float64"`. Returns null for `self` receivers, macro-interpolated
     * receivers, and receiver-less definitions. Only strict
     * `CONSTANT (:: CONSTANT)*` shapes qualify, mirroring the grammar.
     */
    fun explicitMethodReceiverQualifiedName(method: CrystalMethodDefinition): String? {
        val segments = mutableListOf<String>()
        var expectConstant = true
        var child = method.node.firstChildNode
        while (child != null) {
            when (child.elementType) {
                CrystalTypes.LPAREN, CrystalTypes.METHOD_BODY, CrystalTypes.COLON -> break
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
                else -> {
                    // SELF, macro interpolation, or the method target itself:
                    // only a DOT-terminated constant path is an explicit owner.
                    if (segments.isNotEmpty()) return null
                }
            }
            child = child.treeNext
        }
        return null
    }

    /**
     * Qualified owner library of a `fun` declaration — or of a `lib`
     * definition itself (`LibC`, `Outer::Inner`) — following the enclosing
     * `lib` chain and prefixing an enclosing type like constant owners do.
     * Null when no enclosing lib exists. Used identically at stub-build time
     * and query time so indexed owner strings always match resolution-time
     * receiver roots.
     */
    fun libOwnerQualifiedName(element: PsiElement): String? {
        val libs = mutableListOf<String>()
        if (element is CrystalLibDefinition) {
            libs.add(element.name ?: return null)
        }
        var outer: String? = null
        var current: PsiElement? = element.parent
        while (current != null && current !is PsiFile) {
            when (current) {
                is CrystalLibDefinition -> libs.add(0, current.name ?: return null)
                is CrystalClassDefinition,
                is CrystalModuleDefinition,
                is CrystalStructDefinition,
                is CrystalEnumDefinition -> {
                    outer = buildQualifiedName(current) ?: return null
                    current = null
                    continue
                }
            }
            current = current?.parent
        }
        if (libs.isEmpty()) return null
        val chain = libs.joinToString("::")
        return if (outer != null) "$outer::$chain" else chain
    }

    /**
     * Qualified name of a `lib` definition itself, for matching receiver
     * roots (`LibC`, `Outer::Inner`).
     */
    fun libQualifiedName(lib: CrystalLibDefinition): String? = libOwnerQualifiedName(lib)

    /**
     * Returns the qualified owner governing a constant declaration: the
     * lexically enclosing class/module/struct/enum, or the enclosing lib
     * (qualified by an outer type when nested, e.g. `Foo::LibBar`). Returns
     * null for file top-level constants, which live in the global namespace.
     */
    fun constantOwnerQualifiedName(assignment: CrystalConstantAssignment): String? {
        var current: PsiElement? = assignment.parent
        while (current != null && current !is PsiFile) {
            when (current) {
                is CrystalClassDefinition,
                is CrystalModuleDefinition,
                is CrystalStructDefinition,
                is CrystalEnumDefinition -> return buildQualifiedName(current)
                is CrystalLibDefinition -> {
                    val lib = current.name ?: return null
                    val outer = getEnclosingType(current)?.let(::buildQualifiedName)
                    return if (outer != null) "$outer::$lib" else lib
                }
            }
            current = current.parent
        }
        return null
    }

    /**
     * True when a constant declaration is wrapped in a `private` (or
     * `protected`) visibility modifier. Accessibility depends on whether the
     * constant belongs to a file or a type namespace.
     */
    fun isPrivateConstant(assignment: CrystalConstantAssignment): Boolean {
        assignment.stub?.let { return it.isPrivate }
        val modifier = assignment.parent as? CrystalVisibilityModifier ?: return false
        var child = modifier.node.firstChildNode
        while (child != null) {
            val type = child.elementType
            if (type == CrystalTypes.PRIVATE || type == CrystalTypes.PROTECTED) return true
            if (type != com.intellij.psi.TokenType.WHITE_SPACE) return false
            child = child.treeNext
        }
        return false
    }

    /**
     * Returns the qualified owner governing a method definition: the explicit
     * receiver first (`def Time::Location.new` inside any scope belongs to
     * `Time::Location`), otherwise the lexically enclosing type or record.
     */
    fun methodOwnerQualifiedName(method: CrystalMethodDefinition): String? {
        explicitMethodReceiverQualifiedName(method)?.let { return it }
        return getEnclosingType(method)?.let(::buildQualifiedName)
    }

    /**
     * Returns the qualified owner governing an unqualified call site: the
     * explicit receiver of the enclosing method definition first (so `load`
     * inside `def Time::Location.new` resolves against `Time::Location`),
     * otherwise the lexically enclosing type.
     */
    fun callSiteOwnerQualifiedName(context: PsiElement): String? {
        val enclosingMethod = PsiTreeUtil.getParentOfType(context, CrystalMethodDefinition::class.java)
        if (enclosingMethod != null) {
            explicitMethodReceiverQualifiedName(enclosingMethod)?.let { return it }
        }
        return getEnclosingType(context)?.let(::buildQualifiedName)
    }

    /**
     * Builds the fully-qualified name of a type, alias, or library declaration
     * by walking up the PSI tree and collecting enclosing type names.
     *
     * Examples:
     * - `class Foo; class Sub; end; end` → `"Foo::Sub"`
     * - `class Foo::Sub` (namespace-defined) → `"Foo::Sub"` (from stub.name)
     * - `class C` in `class B` in `class A` → `"A::B::C"`
     * - `module Foo; class Bar; end; end` → `"Foo::Bar"`
     * - `lib LibGMP; struct MPF; end; end` → `"LibGMP::MPF"`
     */
    fun buildQualifiedName(element: PsiElement): String? {
        val stub = (element as? StubBasedPsiElement<*>)?.stub
        if (stub != null) {
            buildQualifiedNameFromStub(stub)?.let { return it }
        }
        (element as? CrystalMethodCallExpression)?.stub?.let { return it.qualifiedName }
        val parts = mutableListOf<String>()
        var current: PsiElement? = element
        while (current != null) {
            val name = when (current) {
                is CrystalClassDefinition -> extractQualifiedTypeName(current) ?: current.name
                is CrystalModuleDefinition -> extractQualifiedTypeName(current) ?: current.name
                is CrystalStructDefinition -> extractQualifiedTypeName(current) ?: current.name
                is CrystalEnumDefinition -> extractQualifiedTypeName(current) ?: current.name
                is CrystalAliasDefinition -> current.name
                is CrystalLibDefinition -> current.name
                is CrystalLibStructDefinition,
                is CrystalLibUnionDefinition,
                is CrystalTypeAliasLib,
                is CrystalLibTypeAlias -> current.node.findChildByType(CrystalTypes.CONSTANT)?.text
                is CrystalAnnotationDefinition -> extractQualifiedTypeName(current) ?: current.name
                is CrystalMethodCallExpression -> recordDeclaredName(current)
                else -> null
            }
            if (name?.startsWith("::") == true) {
                parts.clear()
                parts.add(name.removePrefix("::"))
                break
            }
            if (name != null) parts.add(0, name)
            current = current.parent
        }
        return if (parts.isNotEmpty()) parts.joinToString("::") else null
    }

    /**
     * Builds the fully-qualified name of a class/module/struct/enum definition
     * from a stub element, using the stub tree for faster traversal.
     * Returns null whenever the stub chain cannot prove the exact name, so
     * callers fall back to the PSI walk (which stays authoritative):
     * a qualified header (`struct Foo::Bar`) stores only its first segment,
     * so anything deeper (`A::B::C`, whose middle segments stubs never
     * store) is unprovable. Other named scopes (macros and methods) are
     * skipped exactly like [buildQualifiedName] skips them.
     */
    fun buildQualifiedNameFromStub(stub: com.intellij.psi.stubs.StubElement<*>): String? {
        val parts = mutableListOf<String>()
        var current: com.intellij.psi.stubs.StubElement<*>? = stub
        while (current != null) {
            if (current is PsiFileStub<*>) break
            when (current) {
                is CrystalRecordStub -> {
                    parts.add(0, current.qualifiedName)
                    return parts.joinToString("::")
                }
                is CrystalClassDefinitionStub,
                is CrystalModuleDefinitionStub,
                is CrystalStructDefinitionStub,
                is CrystalEnumDefinitionStub,
                is CrystalAliasDefinitionStub,
                is CrystalLibDefinitionStub,
                -> {
                    val name = (current as CrystalNamedStub).name ?: return null
                    parts.add(0, name)
                    if (hasQualifiedHeader(current)) return null
                }
                else -> Unit
            }
            current = current.parentStub
        }
        return if (parts.isNotEmpty()) parts.joinToString("::") else null
    }

    /** True when a type stub carries a qualified header (`struct Foo::Bar`). */
    private fun hasQualifiedHeader(stub: StubElement<*>): Boolean = when (stub) {
        is CrystalClassDefinitionStub -> stub.enclosingNamespace != null
        is CrystalModuleDefinitionStub -> stub.enclosingNamespace != null
        is CrystalStructDefinitionStub -> stub.enclosingNamespace != null
        is CrystalEnumDefinitionStub -> stub.enclosingNamespace != null
        else -> false
    }

    /**
     * Qualified name without forcing stub→PSI materialization: index-hot paths
     * call this per candidate, and each PSI walk parses the file under the
     * global PsiLock. Stub-based elements resolve from the stub tree alone;
     * anything inconclusive (or already-loaded trees, where the walk is
     * cheap) falls back to [buildQualifiedName].
     */
    fun stubAwareQualifiedName(element: PsiElement): String? {
        val stub = (element as? StubBasedPsiElement<*>)?.stub
        if (stub != null) {
            buildQualifiedNameFromStub(stub)?.let { return it }
        }
        return buildQualifiedName(element)
    }

    /**
     * Returns the immediate enclosing class/module/struct/enum (or body-bearing
     * record declaration) of an element.
     */
    fun getEnclosingType(element: PsiElement): PsiElement? {
        return PsiTreeUtil.findFirstParent(element) { parent ->
            parent !== element && isTypeDefinition(parent)
        }
    }

    /**
     * Builds the full namespace path from a [CrystalNamespaceAccess] element
     * by walking left through preceding [CrystalNamespaceAccess] and
     * [CrystalVariableReference] elements.
     *
     * Example: for `Foo::Sub.space`, when called on the `::Sub` element,
     * returns `"Foo::Sub"`.
     */
    fun buildNamespacePath(namespaceAccess: CrystalNamespaceAccess): String {
        val parts = mutableListOf<String>()

        // Get the CONSTANT from this namespace_access
        namespaceAccess.node.findChildByType(de.magynhard.crystal.psi.CrystalTypes.CONSTANT)
            ?.text?.let { parts.add(0, it) }

        // Walk left through preceding namespace_access and variable_reference
        var current = namespaceAccess.prevSibling
        while (current != null) {
            when {
                current is PsiWhiteSpace ||
                    current.node?.elementType == de.magynhard.crystal.psi.CrystalTypes.NEWLINE -> {
                    current = current.prevSibling
                }
                current is CrystalNamespaceAccess -> {
                    current.node.findChildByType(de.magynhard.crystal.psi.CrystalTypes.CONSTANT)
                        ?.text?.let { parts.add(0, it) }
                    current = current.prevSibling
                }
                current is CrystalVariableReference -> {
                    current.node.findChildByType(de.magynhard.crystal.psi.CrystalTypes.CONSTANT)
                        ?.text?.let { parts.add(0, it) }
                    break
                }
                else -> break
            }
        }

        return parts.joinToString("::")
    }

    /**
     * Extracts the fully-qualified type name from a type definition's PSI children.
     * For `class Foo::Bar`, returns "Foo::Bar". For `class Baz`, returns null.
     *
     * Works by scanning the PSI children for CONSTANT tokens (type_name is inlined as
     * direct children of the definition node) and joining them with "::" if there are
     * multiple CONSTANTS before the class_body.
     */
    private fun extractQualifiedTypeName(element: PsiElement): String? {
        val constants = mutableListOf<String>()
        var child = element.node.firstChildNode
        while (child != null) {
            if (child.elementType == CrystalTypes.CONSTANT) {
                constants.add(child.text)
            }
            // Stop at class_body — CONSTANTS inside the body are not part of the type_name
            if (child.elementType == CrystalTypes.CLASS_BODY) break
            child = child.treeNext
        }
        // If there are multiple CONSTANTS (e.g. Foo::Bar), return the full qualified name
        return if (constants.size >= 2) constants.joinToString("::") else null
    }

    /**
     * The qualified name a macro-forged class declaration expands to for the
     * given %w name: enclosing namespaces from the stub tree, skipping the
     * `{{name.id}}` placeholder, joined to the expansion name.
     */
    fun forgedClassQualifiedName(cls: PsiElement, expandedName: String): String? {
        // Stub-backed PSI carries the trustworthy namespace chain; the class
        // name itself is the `{{ name.id }}` placeholder and gets replaced by
        // the expansion name.
        val stub = (cls as? StubBasedPsiElement<*>)?.stub
        if (stub != null) {
            buildQualifiedNameFromStub(stub)?.let { written ->
                val namespace = written.split("::").filterNot { it.startsWith("{{") }
                return if (namespace.isEmpty()) expandedName else (namespace + expandedName).joinToString("::")
            }
        }
        val parts = mutableListOf<String>()
        // Stub-inflated PSI can detach the declaration from its namespace
        // chain (parent = file). Re-locate the same declaration in the file's
        // live PSI tree and walk its parents instead.
        var current: PsiElement? = cls
        if (cls.parent is PsiFile || cls.parent.parent is PsiFile) {
            findLiveDeclaration(cls)?.let { current = it }
        }
        while (current != null) {
            val name: String? = when (current) {
                is CrystalModuleDefinition -> current.name
                is CrystalClassDefinition -> current.name
                is CrystalStructDefinition -> current.name
                is CrystalEnumDefinition -> current.name
                else -> null
            }
            if (name != null && !name.startsWith("{{")) parts.add(0, name)
            current = current.parent
        }
        val namespace = parts.joinToString("::")
        return if (namespace.isEmpty()) expandedName else "$namespace::$expandedName"
    }

    /**
     * The same class declaration within [cls]'s containing file's live PSI tree,
     * or null when the file-level placeholder chain is the only view.
     */
    private fun findLiveDeclaration(cls: PsiElement): PsiElement? {
        val file = cls.containingFile ?: return null
        val range = cls.textRange
        // Lift the leaf at the declaration start to the matching class node.
        val leafStart = file.findElementAt(range.startOffset) ?: return null
        return PsiTreeUtil.getParentOfType(leafStart, CrystalClassDefinition::class.java, false)
            ?.takeIf { it.textRange == range }
    }

    /**
     * True when the element is exactly one bare identifier token and nothing
     * else (no dots, brackets, quotes, or sibling tokens). Used for positions
     * where the compiler never accepts a bare identifier, such as
     * `case ... in` patterns.
     */
    fun isBareIdentifier(element: PsiElement): Boolean {
        val leaves = mutableListOf<ASTNode>()
        fun collect(node: ASTNode) {
            val children = node.getChildren(null)
            if (children.isEmpty()) {
                if (!node.text.isBlank()) leaves.add(node)
                return
            }
            for (child in children) collect(child)
        }
        collect(element.node)
        return leaves.size == 1 && leaves.single().elementType == CrystalTypes.IDENTIFIER
    }

    private val RECORD_NAME = Regex("(?:::)?[A-Z][A-Za-z0-9_]*(?:::[A-Z][A-Za-z0-9_]*)*")
    private val RECORD_TYPE_PARAM = Regex("[A-Z][A-Za-z0-9_]*")

    /**
     * Local binding of one `multi_assign_target`, or null when the target
     * binds no local: the identifier leaf plus whether it is a splat target
     * (`*rest`).
     *
     * Only compiler-valid local forms qualify: a bare `variable` identifier
     * (including `_`) and `STAR variable`. Indexed/member targets
     * (`arr[0]`, `a.foo`) bind no locals, `macro_interpolation` targets are
     * not statically known, and parenthesized, nested, or typed shapes are
     * compiler syntax errors — none of them may become bindings.
     */
    fun multiAssignTargetLocal(target: CrystalMultiAssignTarget): Pair<PsiElement, Boolean>? {
        val significant = target.node.getChildren(null).map { it.psi }.filter { !it.text.isBlank() }
        if (significant.size == 1 && significant[0].node.elementType == CrystalTypes.IDENTIFIER) {
            return significant[0] to false
        }
        if (significant.size == 2 && significant[0].node.elementType == CrystalTypes.STAR &&
            significant[1].node.elementType == CrystalTypes.IDENTIFIER
        ) {
            return significant[1] to true
        }
        return null
    }
}
