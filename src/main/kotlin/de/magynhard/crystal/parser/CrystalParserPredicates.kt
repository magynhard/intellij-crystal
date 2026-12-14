package de.magynhard.crystal.parser

import com.intellij.lang.PsiBuilder
import com.intellij.psi.TokenType
import de.magynhard.crystal.analysis.CrystalStringLiteralDecoder
import de.magynhard.crystal.psi.CrystalTypes

object CrystalParserPredicates {
    private val SPLAT_FRAGMENT_SUFFIX = Regex("[\\s\\S]*\\.\\s*splat\\s*(\\([^()]*\\))?\\s*")

    @JvmStatic
    fun isRecordDeclaration(
        builder: PsiBuilder,
        @Suppress("UNUSED_PARAMETER") level: Int,
    ): Boolean = builder.tokenType === CrystalTypes.IDENTIFIER && builder.tokenText == "record"

    /**
     * Gates the string-literal external parameter name (`def fetch("http-header"
     * internal)`). The current token must open a double-quoted string that is
     * neither interpolated nor empty: the compiler rejects `"#{x}"` with
     * "interpolation not allowed in external name" and `""` with "external
     * parameter name cannot be empty". The rule excludes macro interpolation
     * structurally; this predicate scans the raw literal for an unescaped `#{`
     * and decodes the content so line-continuation-only literals also fail.
     */
    @JvmStatic
    fun isNonEmptyStringParameterName(
        builder: PsiBuilder,
        @Suppress("UNUSED_PARAMETER") level: Int,
    ): Boolean {
        if (builder.tokenType !== CrystalTypes.STRING_LITERAL) return false
        val source = builder.originalText
        val start = builder.currentOffset
        if (start >= source.length || source[start] != '"') return false
        var index = start + 1
        val raw = StringBuilder()
        while (index < source.length) {
            when (val character = source[index]) {
                '"' -> {
                    val decoded = CrystalStringLiteralDecoder.decode(raw.toString())
                    return decoded?.isNotEmpty() ?: raw.isNotEmpty()
                }
                '\\' -> {
                    raw.append(character)
                    index++
                    if (index < source.length) {
                        raw.append(source[index])
                        index++
                    }
                }
                '#' -> {
                    if (index + 1 < source.length && source[index + 1] == '{') return false
                    raw.append(character)
                    index++
                }
                else -> {
                    raw.append(character)
                    index++
                }
            }
        }
        return false
    }

    /**
     * Distinguishes the queued heredoc BODY opener from a header marker. The lexer
     * emits both as HEREDOC_START, but the body opener's token text is the newline
     * it consumes while a header carries the delimiter text (`<<-MSG`). Nested bare
     * calls (`fail <<-MSG, file, line`) must not bind the body opener as their own
     * argument; the bodies attach at statement level instead.
     */
    @JvmStatic
    fun isHeredocBodyOpener(
        builder: PsiBuilder,
        @Suppress("UNUSED_PARAMETER") level: Int,
    ): Boolean = builder.tokenType === CrystalTypes.HEREDOC_START && builder.tokenText?.startsWith("\n") == true

    /**
     * True when the current token starts immediately after the previous raw token
     * with no whitespace or newline in between. Macro-generated names concatenate
     * textually (`{{ type.capitalize }}Def`) while macro-call arguments are
     * whitespace separated (`{{ method.id }} path`), so fragment suffixes bind
     * only when tight.
     */
    @JvmStatic
    fun isTokenTightAfterPreviousToken(
        builder: PsiBuilder,
        @Suppress("UNUSED_PARAMETER") level: Int,
    ): Boolean {
        val previous = builder.rawLookup(-1) ?: return false
        return previous !== TokenType.WHITE_SPACE && previous !== CrystalTypes.NEWLINE
    }

    /**
     * Gates the leading-`::` bare argument (`expect_raises ::JSON::SerializableError,
     * error_message do ... end`, serializable_spec.cr). The `::` must be preceded
     * by horizontal whitespace after an identifier callee, so a receiver-first
     * namespace path keeps its variable + postfix shape: `Outer :: Service` and
     * `Qualified::Entry` stay namespace accesses instead of becoming
     * `Outer(::Service)` / `Qualified(::Entry)`. A tight `::` after a constant
     * or a constant receiver therefore never selects this alternative.
     */
    @JvmStatic
    fun isSpacedAbsoluteNamespaceArgument(
        builder: PsiBuilder,
        @Suppress("UNUSED_PARAMETER") level: Int,
    ): Boolean {
        if (builder.tokenType !== CrystalTypes.DOUBLE_COLON) return false
        val prev = builder.rawLookup(-1) ?: return false
        if (prev === CrystalTypes.COMMA) return true
        if (prev !== TokenType.WHITE_SPACE && prev !== CrystalTypes.NEWLINE) return false
        var step = -2
        while (true) {
            val token = builder.rawLookup(step) ?: return false
            if (token === TokenType.WHITE_SPACE || token === CrystalTypes.NEWLINE) {
                step--
                continue
            }
            return token === CrystalTypes.IDENTIFIER || token === CrystalTypes.COMMA
        }
    }

    /**
     * True when the previous significant token is an assignment operator
     * (`=`, `||=`, `+=`, …). Gates the stray-operator recovery alternative:
     * right after `variable assign_op`, a purely infix-capable operator can
     * never start a valid right-hand side, so the pinned assignment rule has
     * already recorded its error there and the stray token may be consumed
     * silently to resync parsing. Anywhere else (leading `&& x`, trailing
     * `a &&`, block-param bars) no upstream error exists, and swallowing the
     * token would mask a genuine syntax error — so the gate stays closed and
     * the previous error behavior is preserved. Only whitespace and newlines
     * are skipped looking back; comments or anything else fail closed.
     */
    @JvmStatic
    fun isAfterAssignOp(
        builder: PsiBuilder,
        @Suppress("UNUSED_PARAMETER") level: Int,
    ): Boolean {
        var step = -1
        while (true) {
            val token = builder.rawLookup(step) ?: return false
            if (token === TokenType.WHITE_SPACE || token === CrystalTypes.NEWLINE) {
                step--
                continue
            }
            return token === CrystalTypes.ASSIGN ||
                token === CrystalTypes.PLUS_ASSIGN ||
                token === CrystalTypes.MINUS_ASSIGN ||
                token === CrystalTypes.STAR_ASSIGN ||
                token === CrystalTypes.SLASH_ASSIGN ||
                token === CrystalTypes.PERCENT_ASSIGN ||
                token === CrystalTypes.AMPERSAND_ASSIGN ||
                token === CrystalTypes.PIPE_ASSIGN ||
                token === CrystalTypes.CARET_ASSIGN ||
                token === CrystalTypes.DOUBLE_STAR_ASSIGN ||
                token === CrystalTypes.DOUBLE_SLASH_ASSIGN ||
                token === CrystalTypes.LSHIFT_ASSIGN ||
                token === CrystalTypes.RSHIFT_ASSIGN ||
                token === CrystalTypes.OR_OR_ASSIGN ||
                token === CrystalTypes.AND_AND_ASSIGN
        }
    }

    /**
     * Binary-operator lookahead for dot-call bare arguments, honoring Crystal's
     * whitespace rule for unary operators: `Time.monotonic - start` is the
     * binary minus (spaced after the operator), while `file.seek -ZIP_TAIL_SIZE`
     * and `shift -span.to_i` use the tight minus as the unary negation of the
     * first bare argument. The range operators (`..`, `...`) are binary only —
     * they always bind to the left expression (`0.seconds..1.day` is a Range,
     * never `0.seconds(..1.day)`); Crystal rejects a leading `..` in bare
     * argument position ("wrong number of arguments").
     */
    /**
     * Gates macro-generated parameter fragments: immediately after a
     * `macro_interpolation` element, accepts only fragments whose text ends
     * with `.splat` (optionally with an argument list), e.g.
     * `{{ properties.map do |field| ... end.splat }}` or
     * `{{ operands.splat(", ") }}`. Bare `{{ x }}` fragments stay syntax
     * errors, so the parameter rule keeps rejecting them.
     */
    @JvmStatic
    fun isMacroSplatFragment(
        builder: PsiBuilder,
        @Suppress("UNUSED_PARAMETER") level: Int,
    ): Boolean {
        var step = -1
        var token = builder.rawLookup(step)
        while (token === TokenType.WHITE_SPACE || token === CrystalTypes.NEWLINE) {
            step--
            token = builder.rawLookup(step)
        }
        if (token !== CrystalTypes.MACRO_INTERPOLATION_END) return false
        val fragmentEnd = builder.rawTokenTypeStart(step)
        var depth = 0
        while (true) {
            step--
            token = builder.rawLookup(step) ?: return false
            if (token === CrystalTypes.MACRO_INTERPOLATION_END) {
                depth++
            } else if (token === CrystalTypes.MACRO_INTERPOLATION_BEGIN) {
                if (depth == 0) {
                    // The begin token is always exactly `{{`.
                    val fragment = builder.originalText.subSequence(
                        builder.rawTokenTypeStart(step) + 2,
                        fragmentEnd
                    )
                    return SPLAT_FRAGMENT_SUFFIX.containsMatchIn(fragment)
                }
                depth--
            }
        }
    }

    /**
     * Gates the nameless trailing dot-call access typed while a member access is
     * still being written (`token.` before the enclosing statement resumes).
     * The remaining raw line after the DOT must hold only comments; anything
     * else keeps the established error reporting so an invalid pseudo-method
     * suffix such as `value.!(args)` can never silently pass as a call.
     */
    @JvmStatic
    fun isDotAccessIncomplete(
        builder: PsiBuilder,
        @Suppress("UNUSED_PARAMETER") level: Int,
    ): Boolean {
        val source = builder.originalText
        var index = builder.currentOffset
        while (index < source.length) {
            when (source[index]) {
                ' ', '\t', '\r' -> index++
                '\n' -> return true
                '#' -> {
                    while (index < source.length && source[index] != '\n') index++
                }
                else -> return false
            }
        }
        return true
    }

    @JvmStatic
    fun isDotBareArgsBinaryOp(
        builder: PsiBuilder,
        @Suppress("UNUSED_PARAMETER") level: Int,
    ): Boolean = when (builder.tokenType) {
        CrystalTypes.PLUS, CrystalTypes.SLASH,
        CrystalTypes.DOUBLE_SLASH, CrystalTypes.PERCENT,
        CrystalTypes.DOTDOT, CrystalTypes.DOTDOTDOT,
        -> true
        CrystalTypes.STAR, CrystalTypes.DOUBLE_STAR,
        CrystalTypes.MINUS -> {
            // Crystal only starts a bare argument list when the token after the
            // callee was preceded by whitespace (parse_call_args `when .space?`),
            // and `*`/`**` additionally require no whitespace after the operator
            // (parse_call_args_space_consumed). A tight operator (`indent*2`,
            // `a-b`) therefore always continues a binary expression, never a
            // splat/unary bare argument — without this check `x: indent*2, y: ...`
            // bound `*2, y: ...` as bare arguments of `indent` and stranded the
            // enclosing call's `y`. Spaced forms stay bare arguments
            // (`start_attribute *args`, `shift -span.to_i`) and spaced binary
            // operators stay binary (` - `, ` * `).
            val offset = builder.currentOffset
            val previous = if (offset > 0) builder.originalText.getOrNull(offset - 1) else null
            if (previous != null && !Character.isWhitespace(previous)) return true
            val tokenLength = builder.tokenText?.length ?: 1
            val next = builder.originalText.getOrNull(offset + tokenLength)
            next == ' ' || next == '\t' || next == '\n' || next == '\r'
        }
        else -> false
    }


    @JvmStatic
    fun colonHasLeadingDeclarationWhitespace(
        builder: PsiBuilder,
        @Suppress("UNUSED_PARAMETER") level: Int,
    ): Boolean {
        if (builder.tokenType !== CrystalTypes.COLON) return false
        val offset = builder.currentOffset
        if (offset == 0) return false
        var rawStep = -1
        var start = offset
        while (builder.rawLookup(rawStep) === TokenType.WHITE_SPACE) {
            start = builder.rawTokenTypeStart(rawStep)
            rawStep--
        }
        val source = builder.originalText
        return (start until offset).any { index ->
            val next = source.getOrNull(index + 1)
            source[index] in " \t\u000C" ||
                source[index] == '\\' && (next == '\r' || next == '\n')
        }
    }

    /** Tokens that end an operand, after which `&+`/`&-` read as binary. */
    private val OPERAND_END_TOKENS = setOf(
        CrystalTypes.IDENTIFIER, CrystalTypes.CONSTANT,
        CrystalTypes.INTEGER_LITERAL, CrystalTypes.FLOAT_LITERAL, CrystalTypes.CHAR_LITERAL,
        CrystalTypes.STRING_LITERAL,
        CrystalTypes.RPAREN, CrystalTypes.RBRACKET, CrystalTypes.RBRACE,
        CrystalTypes.END, CrystalTypes.TRUE, CrystalTypes.FALSE, CrystalTypes.NIL,
        CrystalTypes.SELF, CrystalTypes.INSTANCE_VAR, CrystalTypes.CLASS_VAR, CrystalTypes.GLOBAL_VAR,
    )

    /**
     * Wrapping operators are binary after an operand on the same line
     * (`size &+ s.size`, `new_len &- @length`): the compiler reads the left
     * side as a complete operand, so a prefix reading would swallow the
     * following expression into a phantom call argument. A prefix position
     * (after `(`, `,`, `=`, an operator, or a newline) keeps the unary
     * reading (`(&-boundary)` in pointer.cr). Only whitespace is skipped
     * looking back; comments or anything else fail open to the established
     * behavior, as does a newline between operand and operator (leading
     * operator continuation is a separate concern).
     */
    @JvmStatic
    fun isWrapUnaryAllowed(
        builder: PsiBuilder,
        @Suppress("UNUSED_PARAMETER") level: Int,
    ): Boolean {
        if (builder.tokenType !== CrystalTypes.WRAP_PLUS && builder.tokenType !== CrystalTypes.WRAP_MINUS) return true
        var step = -1
        var token = builder.rawLookup(step)
        while (token === TokenType.WHITE_SPACE) {
            step--
            token = builder.rawLookup(step)
        }
        if (token === CrystalTypes.NEWLINE || token == null) return true
        return token !in OPERAND_END_TOKENS
    }

    /**
     * Block-pass `&` needs a tight operand (`foo &block`, `foo &(blk)`):
     * after an operand on the same line a spaced `&` continues binary
     * (`size & (limit)`, `x & (y | z)`), and without whitespace before `&`
     * there is no argument boundary at all (`foo&bar`). Positions without a
     * preceding operand (`= &(blk)`, `(&blk)`, after `,` or an operator) keep
     * the block reading; newlines and anything unrecognized fail open to the
     * established behavior. (Compiler-verified spacing matrix: space-before
     * plus tight-after captures the block, every other arrangement reads
     * binary.)
     */
    @JvmStatic
    fun isBlockPassAllowed(
        builder: PsiBuilder,
        @Suppress("UNUSED_PARAMETER") level: Int,
    ): Boolean {
        if (builder.tokenType !== CrystalTypes.AMPERSAND) return true
        val after = builder.originalText.getOrNull(builder.currentOffset + 1)
        val tightAfter = after != null && after != ' ' && after != '\t' && after != '\r' && after != '\n'
        var step = -1
        var sawSpace = false
        while (true) {
            val token = builder.rawLookup(step) ?: return true
            if (token === TokenType.WHITE_SPACE) {
                sawSpace = true
                step--
                continue
            }
            if (token === CrystalTypes.NEWLINE) return true
            if (token !in OPERAND_END_TOKENS) return true
            return sawSpace && tightAfter
        }
    }

    /**
     * Keywords that can open a type/method/macro declaration at class or file
     * scope, and can never start an ordinary statement inside a statement list.
     */
    private val DECLARATION_RECOVERY_KEYWORDS = setOf(
        CrystalTypes.DEF,
        CrystalTypes.CLASS,
        CrystalTypes.MODULE,
        CrystalTypes.STRUCT,
        CrystalTypes.ENUM,
        CrystalTypes.LIB,
        CrystalTypes.MACRO,
        CrystalTypes.ANNOTATION,
        CrystalTypes.ALIAS,
        CrystalTypes.PRIVATE,
        CrystalTypes.PROTECTED,
        CrystalTypes.ABSTRACT,
    )

    /**
     * Tokens that close or transition an enclosing `statement_list` (blocks,
     * branches, clauses, methods) and must be left unconsumed for the parent
     * rule. Declaration keywords are included so an unclosed `def` or `if`
     * yields immediately before the next `def`/`class`/`module`/etc.
     */
    private val STATEMENT_LIST_CLOSERS = setOf(
        CrystalTypes.END,
        CrystalTypes.ELSE,
        CrystalTypes.ELSIF,
        CrystalTypes.WHEN,
        CrystalTypes.IN,
        CrystalTypes.RESCUE,
        CrystalTypes.ENSURE,
        CrystalTypes.RBRACE,
    ) + DECLARATION_RECOVERY_KEYWORDS

    private val STATEMENT_RECOVERY_STOP_TOKENS = STATEMENT_LIST_CLOSERS + setOf(
        CrystalTypes.NEWLINE,
        CrystalTypes.SEMICOLON,
    )

    private val CLASS_MEMBER_RECOVERY_STOP_TOKENS = DECLARATION_RECOVERY_KEYWORDS + setOf(
        CrystalTypes.NEWLINE,
        CrystalTypes.SEMICOLON,
        CrystalTypes.END,
    )

    private val TOP_LEVEL_RECOVERY_STOP_TOKENS = DECLARATION_RECOVERY_KEYWORDS + setOf(
        CrystalTypes.NEWLINE,
        CrystalTypes.SEMICOLON,
    )

    /**
     * Last-resort structural error recovery for `statement_or_separator`.
     * Never runs on valid statements (tried strictly last). Leaves enclosing
     * block/clause closers and declaration keywords untouched so parent rules
     * close or resync cleanly, while consuming any unexpected tokens up to the
     * next line/statement boundary into a `PsiErrorElement`.
     */
    @JvmStatic
    fun recoverStatement(
        builder: PsiBuilder,
        @Suppress("UNUSED_PARAMETER") level: Int,
    ): Boolean {
        val token = builder.tokenType ?: return false
        if (token in STATEMENT_LIST_CLOSERS) return false
        return consumeUnexpectedUntil(builder, STATEMENT_RECOVERY_STOP_TOKENS)
    }

    /**
     * Last-resort structural error recovery for `class_member`, `enum_member`,
     * and `lib_*_member`. Leaves `END` untouched for the enclosing definition
     * and consumes at least one offending token up to the next line or
     * declaration boundary into a `PsiErrorElement`.
     */
    @JvmStatic
    fun recoverClassMember(
        builder: PsiBuilder,
        @Suppress("UNUSED_PARAMETER") level: Int,
    ): Boolean {
        val token = builder.tokenType ?: return false
        if (token === CrystalTypes.END) return false
        return consumeUnexpectedUntil(builder, CLASS_MEMBER_RECOVERY_STOP_TOKENS)
    }

    /**
     * Last-resort structural error recovery for `top_level_statement`. Consumes
     * at least one unexpected token (including stray `end` at file scope) up to
     * the next line or declaration boundary into a `PsiErrorElement`, keeping
     * all subsequent top-level declarations intact.
     */
    @JvmStatic
    fun recoverTopLevelStatement(
        builder: PsiBuilder,
        @Suppress("UNUSED_PARAMETER") level: Int,
    ): Boolean {
        if (builder.eof()) return false
        return consumeUnexpectedUntil(builder, TOP_LEVEL_RECOVERY_STOP_TOKENS)
    }

    private fun consumeUnexpectedUntil(
        builder: PsiBuilder,
        stopTokens: Set<com.intellij.psi.tree.IElementType>,
    ): Boolean {
        val marker = builder.mark()
        val firstText = builder.tokenText
        val message = if (!firstText.isNullOrBlank()) {
            "Unexpected token '$firstText'"
        } else {
            "Unexpected token"
        }
        builder.advanceLexer()
        while (!builder.eof() && builder.tokenType !in stopTokens) {
            builder.advanceLexer()
        }
        marker.error(message)
        return true
    }
}
