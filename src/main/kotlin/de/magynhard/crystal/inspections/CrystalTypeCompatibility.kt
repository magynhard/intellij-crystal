package de.magynhard.crystal.inspections

/**
 * Determines whether an argument type is compatible with a parameter type,
 * considering Crystal's type system rules including union types, nilable types,
 * and numeric autocasting.
 */
object CrystalTypeCompatibility {

    /** All known built-in types where we can confidently detect mismatches. */
    private val KNOWN_BUILTINS = setOf(
        "Int8", "Int16", "Int32", "Int64", "Int128",
        "UInt8", "UInt16", "UInt32", "UInt64", "UInt128",
        "Float32", "Float64",
        "String", "Char", "Bool", "Nil", "Symbol", "Regex"
    )

    /**
     * Generic base types whose instantiations we can compare structurally.
     * A bare unparameterized generic in a restriction (`paragraph : Array`)
     * is `Array(_)` in Crystal and accepts every instantiation of the same
     * base, while a mismatched base is a definite rejection.
     */
    private val KNOWN_GENERIC_BASES = setOf(
        "Array", "Hash", "Set", "Tuple", "NamedTuple", "Range", "Pointer",
        "Slice", "StaticArray", "Enumerable", "Indexable", "Iterable",
        "Comparable", "Proc"
    )

    /** Concrete generic container/value bases that cannot be inherited by builtins or each other. */
    private val CONCRETE_GENERIC_BASES = setOf(
        "Array", "Hash", "Set", "Tuple", "NamedTuple", "Range", "Pointer",
        "Slice", "StaticArray", "Proc"
    )

    private val KNOWN_CONCRETE_TYPES = KNOWN_BUILTINS + CONCRETE_GENERIC_BASES

    /** All numeric types (integers + floats). */
    private val NUMERIC_TYPES = setOf(
        "Int8", "Int16", "Int32", "Int64", "Int128",
        "UInt8", "UInt16", "UInt32", "UInt64", "UInt128",
        "Float32", "Float64"
    )

    /** All integer types. */
    private val INTEGER_TYPES = setOf(
        "Int8", "Int16", "Int32", "Int64", "Int128",
        "UInt8", "UInt16", "UInt32", "UInt64", "UInt128"
    )

    /**
     * Numeric autocast hierarchy: which suffixed types can be implicitly widened.
     * Crystal allows lossless widening (no precision loss).
     * Int → Float is NOT allowed (precision loss).
     */
    private val NUMERIC_AUTOCAST: Map<String, Set<String>> = mapOf(
        "Int8" to setOf("Int16", "Int32", "Int64", "Int128"),
        "Int16" to setOf("Int32", "Int64", "Int128"),
        "Int32" to setOf("Int64", "Int128"),
        "Int64" to setOf("Int128"),
        "UInt8" to setOf("UInt16", "UInt32", "UInt64", "UInt128", "Int16", "Int32", "Int64", "Int128"),
        "UInt16" to setOf("UInt32", "UInt64", "UInt128", "Int32", "Int64", "Int128"),
        "UInt32" to setOf("UInt64", "UInt128", "Int64", "Int128"),
        "UInt64" to setOf("UInt128", "Int128"),
        "Float32" to setOf("Float64")
    )

    /**
     * Checks if an argument type is compatible with a parameter type.
     *
     * @param argType The resolved type of the argument
     * @param paramType The declared type of the parameter (from type annotation)
     * @param isUnsuffixedNumericLiteral If true, the argument is a numeric literal without suffix
     *        (Crystal autocasts these to any numeric type that can hold the value)
     * @return true if compatible, false if definite mismatch
     */
    fun isCompatible(argType: String, paramType: String, isUnsuffixedNumericLiteral: Boolean = false): Boolean {
        val normalizedArg = normalizeTupleShorthand(normalizePointerShorthand(unwrapOuterParens(argType.trim())))
        val argMembers = splitTopLevelUnion(normalizedArg)
        if (argMembers.size > 1) {
            return argMembers.all { isCompatible(it, paramType, isUnsuffixedNumericLiteral) }
        }

        val normalizedParam = normalizeTupleShorthand(normalizeType(paramType))

        // Unresolved generic wildcard (CrystalGenericIncludeCompat models a bare
        // generic restriction `X` as its instantiation with `_` type arguments):
        // an unrestricted element accepts anything and vice versa. "_" never
        // appears in crystal source, so this cannot mask a written type.
        if (normalizedArg == de.magynhard.crystal.analysis.CrystalGenericIncludeCompat.WILDCARD_ARG ||
            normalizedParam == de.magynhard.crystal.analysis.CrystalGenericIncludeCompat.WILDCARD_ARG
        ) return true

        // NamedTuple inference vs {k: T, ...} parameter notation (both directions):
        // crystal named tuple types are structural — same key set, compatible value types.
        val argIsNamedTuple = normalizedArg.startsWith("NamedTuple(")
        val paramIsNamedTuple = normalizedParam.startsWith("NamedTuple(")
        val argIsBraceTuple = normalizedArg.trimStart().startsWith("{") && normalizedArg.contains(":")
        val paramIsBraceTuple = normalizedParam.startsWith("{") && normalizedParam.contains(":")
        if ((argIsNamedTuple && paramIsBraceTuple) || (argIsBraceTuple && paramIsNamedTuple)) {
            val argEntries = parseTupleEntries(normalizedArg)
            val paramEntries = parseTupleEntries(normalizedParam)
            if (argEntries != null && paramEntries != null && argEntries.keys == paramEntries.keys) {
                val allValuesCompatible = argEntries.all { (key, argEntry) ->
                    paramEntries[key]?.let { paramEntry ->
                        isCompatible(argEntry, paramEntry, isUnsuffixedNumericLiteral)
                    } ?: false
                }
                if (allValuesCompatible) return true
            }
        }

        // Exact match
        if (normalizedArg == normalizedParam) return true

        // Handle union types: "Type1 | Type2 | ..." (top-level only, keeping generics intact)
        val paramMembers = splitTopLevelUnion(normalizedParam)
        if (paramMembers.size > 1) {
            return paramMembers.any { isCompatible(normalizedArg, it, isUnsuffixedNumericLiteral) }
        }

        // Handle nilable types: "Type?" is sugar for "Type | Nil"
        if (normalizedParam.endsWith("?")) {
            val baseType = normalizedParam.dropLast(1).trim()
            if (normalizedArg == "Nil") return true
            if (normalizedArg == baseType) return true
            // Recurse for autocast check against the base type
            return isCompatible(normalizedArg, baseType, isUnsuffixedNumericLiteral)
        }

        // Unsuffixed numeric literals autocast to ANY numeric type
        if (isUnsuffixedNumericLiteral && normalizedParam in NUMERIC_TYPES) {
            return true
        }

        // Suffixed numeric autocast (lossless widening)
        if (normalizedArg in NUMERIC_TYPES && normalizedParam in NUMERIC_TYPES) {
            val targets = NUMERIC_AUTOCAST[normalizedArg]
            if (targets != null && normalizedParam in targets) return true
        }

        // Handle generic types: "Array(Int32)", "Hash(String, Int32)", etc.
        if (normalizedParam.contains("(") && normalizedArg.contains("(")) {
            // Compare the simple base names: a generic instance written inside
            // its own class (`Node(K, V)`) and the resolved qualified identity
            // (`Kemal::LRUCache::Node(K, V)`) name the same type.
            val paramBase = normalizedParam.substringBefore("(").trim().substringAfterLast("::")
            val argBase = normalizedArg.substringBefore("(").trim().substringAfterLast("::")
            if (paramBase != argBase) return false
            // Same base generic — compare inner types
            val paramInner = extractGenericTypeArgs(normalizedParam)
            val argInner = extractGenericTypeArgs(normalizedArg)
            if (paramInner.size != argInner.size) return false
            return paramInner.zip(argInner).all { (p, a) -> isCompatible(a, p, isUnsuffixedNumericLiteral) }
        }
        // Generic vs non-generic sides. Crystal's unary-restriction rule: a
        // bare unparameterized generic parameter (`paragraph : Array`) is
        // `Array(_)` and accepts every instantiation of the same base, while
        // a known builtin on the non-generic side is a definite mismatch. A
        // non-builtin non-generic side (user class/module) stays unknown —
        // include/subclass edges the string comparison cannot see may apply.
        // Named-tuple forms keep the definite verdict: their comparison is
        // structural (same keys, compatible values), so a failed structural
        // match is definite, not unknown.
        if (normalizedArg.contains("(") && !normalizedParam.contains("(")) {
            if (!paramIsBraceTuple && normalizedParam == normalizedArg.substringBefore("(").trim()) return true
            if (argIsNamedTuple || paramIsBraceTuple) return false
            if (normalizedParam in KNOWN_BUILTINS) return false
            if (normalizedParam in KNOWN_GENERIC_BASES) return false
            return true
        }
        if (normalizedParam.contains("(") && !normalizedArg.contains("(")) {
            if (argIsNamedTuple || paramIsBraceTuple) return false
            if (normalizedArg in KNOWN_BUILTINS) return false
            if (normalizedArg in KNOWN_GENERIC_BASES) {
                return normalizedArg == normalizedParam.substringBefore("(").trim()
            }
            return true
        }

        // If the parameter type is NOT a known concrete type, we can't be sure it's incompatible
        // (it could be a superclass, an alias, a generic module like Enumerable, etc.)
        if (normalizedParam !in KNOWN_CONCRETE_TYPES) return true

        // If the argument type is NOT a known concrete type, we also can't be sure
        if (normalizedArg !in KNOWN_CONCRETE_TYPES) return true

        // Both are known concrete types and we didn't find a match → incompatible
        return false
    }

    /**
     * Normalizes a type string by trimming whitespace and handling common patterns.
     */
    /**
     * Crystal shorthand type aliases that expand to union types.
     */
    private val TYPE_ALIASES = mapOf(
        "Int" to "Int8 | Int16 | Int32 | Int64 | Int128 | UInt8 | UInt16 | UInt32 | UInt64 | UInt128",
        "UInt" to "UInt8 | UInt16 | UInt32 | UInt64 | UInt128",
        "Float" to "Float32 | Float64",
        "Number" to "Int8 | Int16 | Int32 | Int64 | Int128 | UInt8 | UInt16 | UInt32 | UInt64 | UInt128 | Float32 | Float64"
    )

    /** Splits a union type on top-level `|` only, unwrapping outer parens while keeping `()[]{}`-nested unions intact. */
    fun splitTopLevelUnion(typeText: String): List<String> {
        val unwrapped = unwrapOuterParens(typeText.trim())
        if (unwrapped.isEmpty()) return emptyList()
        if (!unwrapped.contains("|")) return listOf(unwrapped)
        val members = mutableListOf<String>()
        var depth = 0
        var start = 0
        for (index in unwrapped.indices) {
            when (unwrapped[index]) {
                '(', '[', '{' -> depth++
                ')', ']', '}' -> if (depth > 0) depth--
                '|' -> if (depth == 0) {
                    val slice = unwrapped.substring(start, index)
                    if (slice != unwrapped) {
                        members.addAll(splitTopLevelUnion(slice))
                    } else if (slice.isNotEmpty()) {
                        members.add(slice)
                    }
                    start = index + 1
                }
            }
        }
        if (start == 0) return listOf(unwrapped)
        val tail = unwrapped.substring(start)
        if (tail != unwrapped) {
            members.addAll(splitTopLevelUnion(tail))
        } else if (tail.isNotEmpty()) {
            members.add(tail)
        }
        return members.filter { it.isNotEmpty() }
    }

    private fun unwrapOuterParens(typeText: String): String {
        var current = typeText
        while (current.startsWith('(') && current.endsWith(')')) {
            var depth = 0
            var complete = true
            for (index in current.indices) {
                when (current[index]) {
                    '(', '[', '{' -> depth++
                    ')', ']', '}' -> depth--
                }
                if (depth == 0 && index != current.lastIndex) {
                    complete = false
                    break
                }
            }
            if (!complete || depth != 0) break
            current = current.substring(1, current.lastIndex).trim()
        }
        return current
    }

    private fun normalizeType(type: String): String {
        val normalized = normalizePointerShorthand(type)
        return TYPE_ALIASES[normalized] ?: normalized
    }

    private fun normalizePointerShorthand(typeText: String): String {
        var current = unwrapOuterParens(typeText.trim())
        if (current.isEmpty() || containsTopLevelArrow(current) || current.all { it == '*' }) return current
        var pointerDepth = 0
        while (current.endsWith("*") && !containsTopLevelArrow(current)) {
            val stem = unwrapOuterParens(current.dropLast(1).trim())
            if (stem.isEmpty() || stem.all { it == '*' }) break
            pointerDepth++
            current = stem
        }
        if (pointerDepth == 0) return current
        var wrapped = current
        repeat(pointerDepth) {
            wrapped = "Pointer($wrapped)"
        }
        return wrapped
    }

    private fun containsTopLevelArrow(typeText: String): Boolean {
        var depth = 0
        for (index in typeText.indices) {
            when (typeText[index]) {
                '(', '[', '{' -> depth++
                ')', ']', '}' -> if (depth > 0) depth--
                '-' -> if (depth == 0 && typeText.getOrNull(index + 1) == '>') return true
            }
        }
        return false
    }

    /**
     * Extracts generic type arguments from a type like "Array(Int32)" → ["Int32"]
     * or "Hash(String, Int32)" → ["String", "Int32"].
     * Handles nested parens by tracking depth.
     */
    private fun extractGenericTypeArgs(type: String): List<String> {
        val openIdx = type.indexOf('(')
        val closeIdx = type.lastIndexOf(')')
        if (openIdx < 0 || closeIdx < 0 || closeIdx <= openIdx) return emptyList()
        val inner = type.substring(openIdx + 1, closeIdx)
        // Split by comma, respecting nested parens
        val result = mutableListOf<String>()
        var depth = 0
        var start = 0
        for (i in inner.indices) {
            when (inner[i]) {
                '(', '{', '[' -> depth++
                ')', '}', ']' -> depth--
                ',' -> {
                    if (depth == 0) {
                        result.add(inner.substring(start, i).trim())
                        start = i + 1
                    }
                }
            }
        }
        result.add(inner.substring(start).trim())
        return result
    }

    /**
     * Returns the set of expected types for error messages.
     * For union types, returns all members.
     */
    fun describeExpectedType(paramType: String): String {
        val normalized = normalizeType(paramType)
        if (normalized.endsWith("?")) {
            return "${normalized.dropLast(1).trim()} | Nil"
        }
        return normalized
    }

    /** Depth-aware split on top-level commas, respecting (), [], {} nesting. */
    private fun splitTopLevel(text: String): List<String> {
        val parts = mutableListOf<String>()
        var depth = 0
        val current = StringBuilder()
        for (ch in text) {
            when (ch) {
                '(', '[', '{' -> { depth++; current.append(ch) }
                ')', ']', '}' -> { depth--; current.append(ch) }
                ',' -> if (depth == 0) {
                    parts.add(current.toString())
                    current.setLength(0)
                } else current.append(ch)
                else -> current.append(ch)
            }
        }
        parts.add(current.toString())
        return parts.map(String::trim).filter(String::isNotEmpty)
    }

    /**
     * Parses "NamedTuple(a: Int32, b: String)" or "{a: Int32, b: String}" into a
     * key→typeText map (first top-level ':' splits key and value). Returns null
     * when the text doesn't match either notation or an entry is malformed.
     */
    private fun parseTupleEntries(typeName: String): Map<String, String>? {
        val compact = typeName.trim()
        val inner = when {
            compact.startsWith("NamedTuple(") && compact.endsWith(")") ->
                compact.removePrefix("NamedTuple(").removeSuffix(")")
            compact.startsWith("{") && compact.endsWith("}") ->
                compact.removePrefix("{").removeSuffix("}")
            else -> return null
        }
        if (inner.isBlank()) return emptyMap()
        val result = linkedMapOf<String, String>()
        for (part in splitTopLevel(inner)) {
            var depth = 0
            var colonIdx = -1
            for ((index, ch) in part.withIndex()) {
                when (ch) {
                    '(', '[', '{' -> depth++
                    ')', ']', '}' -> depth--
                    ':' -> if (depth == 0 && colonIdx < 0) { colonIdx = index; break }
                }
            }
            if (colonIdx <= 0) return null
            val key = part.substring(0, colonIdx).trim()
            val value = part.substring(colonIdx + 1).trim()
            if (key.isEmpty() || value.isEmpty()) return null
            result[key] = value
        }
        return result
    }

    /**
     * Normalizes positional tuple shorthand `{A, B}` to `Tuple(A, B)` so
     * `Array({String, String})` and `Array(Tuple(String, String))` match in
     * both directions. Named-tuple shorthand `{a: A}` (top-level `:`) stays
     * untouched for the structural NamedTuple matcher.
     */
    private fun normalizeTupleShorthand(type: String): String {
        val trimmed = type.trim()
        if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) return trimmed
        val inner = trimmed.substring(1, trimmed.length - 1)
        if (inner.isBlank()) return trimmed
        val parts = splitTopLevel(inner)
        if (parts.any { hasTopLevelSingleColon(it) }) return trimmed
        return "Tuple(${parts.joinToString(", ")})"
    }

    private fun hasTopLevelSingleColon(text: String): Boolean {
        var depth = 0
        var i = 0
        while (i < text.length) {
            when (text[i]) {
                '(', '[', '{' -> depth++
                ')', ']', '}' -> depth--
                ':' -> if (depth == 0) {
                    if (i + 1 < text.length && text[i + 1] == ':') {
                        i += 2
                        continue
                    }
                    return true
                }
            }
            i++
        }
        return false
    }
}
