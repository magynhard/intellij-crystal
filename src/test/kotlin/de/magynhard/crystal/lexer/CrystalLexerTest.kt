package de.magynhard.crystal.lexer

import com.intellij.psi.TokenType
import com.intellij.psi.tree.IElementType
import de.magynhard.crystal.psi.CrystalTypes
import org.junit.Assert.*
import org.junit.Test

class CrystalLexerTest {

    @Test
    fun testEqualsLeadingRegexDoesNotConsumeTheRestOfTheCall() {
        val tokens = nonWhitespaceTokens("add_text(node.location, node.name.sub(/=$/, \"\"), METHOD)\ntrue")
        assertEquals(listOf("/", "=$", "/"), tokens.filter {
            it.first in setOf(CrystalTypes.REGEX_BEGIN, CrystalTypes.REGEX_LITERAL, CrystalTypes.REGEX_END)
        }.map { it.second })
        assertEquals(CrystalTypes.TRUE to "true", tokens.last())
        assertFalse(tokens.any { it.first == CrystalTypes.SLASH_ASSIGN })
    }

    @Test
    fun testDivisionAssignmentRemainsAnOperator() {
        assertEquals(listOf(CrystalTypes.IDENTIFIER, CrystalTypes.SLASH_ASSIGN, CrystalTypes.INTEGER_LITERAL),
            nonWhitespaceTokens("value /= 2").map { it.first })
    }

    private fun tokenize(text: String): List<Pair<IElementType, String>> {
        val lexer = CrystalLexer(null)
        lexer.reset(text, 0, text.length, CrystalLexer.YYINITIAL)
        val tokens = mutableListOf<Pair<IElementType, String>>()
        var tokenType: IElementType? = lexer.advance()
        while (tokenType != null) {
            tokens.add(tokenType to text.substring(lexer.tokenStart, lexer.tokenEnd))
            tokenType = lexer.advance()
        }
        return tokens
    }

    private fun nonWhitespaceTokens(text: String): List<Pair<IElementType, String>> =
        tokenize(text).filter {
            it.first != TokenType.WHITE_SPACE && it.first != CrystalTypes.NEWLINE
        }

    @Test
    fun testKeywords() {
        val keywords = mapOf(
            "def" to CrystalTypes.DEF,
            "class" to CrystalTypes.CLASS,
            "module" to CrystalTypes.MODULE,
            "struct" to CrystalTypes.STRUCT,
            "enum" to CrystalTypes.ENUM,
            "if" to CrystalTypes.IF,
            "elsif" to CrystalTypes.ELSIF,
            "else" to CrystalTypes.ELSE,
            "end" to CrystalTypes.END,
            "while" to CrystalTypes.WHILE,
            "until" to CrystalTypes.UNTIL,
            "unless" to CrystalTypes.UNLESS,
            "case" to CrystalTypes.CASE,
            "when" to CrystalTypes.WHEN,
            "return" to CrystalTypes.RETURN,
            "yield" to CrystalTypes.YIELD,
            "begin" to CrystalTypes.BEGIN,
            "rescue" to CrystalTypes.RESCUE,
            "ensure" to CrystalTypes.ENSURE,
            "nil" to CrystalTypes.NIL,
            "true" to CrystalTypes.TRUE,
            "false" to CrystalTypes.FALSE,
            "self" to CrystalTypes.SELF,
            "super" to CrystalTypes.SUPER,
            "abstract" to CrystalTypes.ABSTRACT,
            "require" to CrystalTypes.REQUIRE,
            "include" to CrystalTypes.INCLUDE,
            "extend" to CrystalTypes.EXTEND,
            "macro" to CrystalTypes.MACRO,
            "is_a?" to CrystalTypes.IS_A,
            "nil?" to CrystalTypes.NIL_QUESTION,
            "responds_to?" to CrystalTypes.RESPONDS_TO,
            "as?" to CrystalTypes.AS_QUESTION,
            "as" to CrystalTypes.AS,
        )
        for ((text, expected) in keywords) {
            val tokens = nonWhitespaceTokens(text)
            assertEquals("Keyword '$text' should produce one token", 1, tokens.size)
            assertEquals("Keyword '$text'", expected, tokens[0].first)
        }
    }

    @Test
    fun testOnlyMacroDefinitionsEnterMacroBody() {
        val nonDefinitions = listOf(
            "filename.macro.location\nsource_filename = macro_source.try &.filename" to "source_filename",
            "getter macro : Macro\ndef initialize(@macro : Macro)\nend" to "def",
            "def macro(type)\n  Macro.new(type)\nend" to "Macro",
            "record FinishedHook, scope : ModuleType, macro : Macro\ngetter finished_hooks = [] of FinishedHook" to "getter",
        )

        for ((source, followingToken) in nonDefinitions) {
            val token = nonWhitespaceTokens(source).firstOrNull { it.second == followingToken }
            assertNotNull("'$followingToken' should be lexed after a non-definition macro", token)
            assertNotEquals("'$followingToken' must not become macro body content", CrystalTypes.MACRO_BODY_CONTENT, token?.first)
        }
    }

    @Test
    fun testLineLeadingMacroLabelsDoNotEnterMacroBody() {
        for (label in listOf("macro : Bool = false", "macro: false", "macro\t: Bool = false")) {
            val tokens = nonWhitespaceTokens("record MethodInfo,\n  $label,\n  doc : String? = nil\n")
            assertEquals("The label remains a keyword token in '$label'", CrystalTypes.MACRO,
                tokens.first { it.second == "macro" }.first)
            assertEquals("The next field must remain ordinary code in '$label'", CrystalTypes.IDENTIFIER,
                tokens.firstOrNull { it.second == "doc" }?.first)
            assertFalse("Labels must not start opaque macro bodies", tokens.any { it.first == CrystalTypes.MACRO_BODY_CONTENT })
        }
    }

    @Test
    fun testMultilineMacroHeaderWaitsForClosingParenthesis() {
        val tokens = nonWhitespaceTokens("""
            private macro build(
              name,
              type
            )
              {{ name }}
            end
        """.trimIndent())

        assertEquals(CrystalTypes.IDENTIFIER, tokens.first { it.second == "name" }.first)
        assertTrue(tokens.any { it.first == CrystalTypes.MACRO_INTERPOLATION_BEGIN })
    }

    @Test
    fun testRequireKeywordInExpressionLexerStates() {
        val inputs = listOf(
            "\"#{require \"./dependency\"}\"",
            "{{ require \"./dependency\" }}",
            "{% require \"./dependency\" %}",
        )

        for (input in inputs) {
            val requireToken = nonWhitespaceTokens(input).firstOrNull { it.second == "require" }
            assertNotNull("Should tokenize require in '$input'", requireToken)
            assertEquals("Require token in '$input'", CrystalTypes.REQUIRE, requireToken?.first)
        }
    }

    @Test
    fun testBangTildeIsOneTokenInExpressionLexerStates() {
        val inputs = listOf(
            "left !~ right",
            "\"#{left !~ right}\"",
            "{{ left !~ right }}",
            "{% if left !~ right %}",
        )

        for (input in inputs) {
            val tokens = nonWhitespaceTokens(input).filter { it.second == "!~" }
            assertEquals("Should emit one !~ token in '$input'", 1, tokens.size)
            assertEquals("!~ token in '$input'", CrystalTypes.BANG_TILDE, tokens.single().first)
        }
    }

    @Test
    fun testBareRegexArgumentAfterDotCall() {
        val tokens = nonWhitespaceTokens("range.match /(\\d{1,})-(\\d{0,})/")
        assertTrue(tokens.any { it.first == CrystalTypes.REGEX_BEGIN })
        assertTrue(tokens.any { it.first == CrystalTypes.REGEX_END })
        assertFalse(tokens.any { it.first == CrystalTypes.SLASH })
    }

    @Test
    fun testBareRegexArgumentAfterPlainIdentifier() {
        val tokens = nonWhitespaceTokens("y = match /abc/")
        assertTrue(tokens.any { it.first == CrystalTypes.REGEX_BEGIN })
        assertTrue(tokens.any { it.first == CrystalTypes.REGEX_END })
        assertFalse(tokens.any { it.first == CrystalTypes.SLASH })
    }

    @Test
    fun testNestedBareRegexArgumentAfterPlainIdentifier() {
        val tokens = nonWhitespaceTokens("foo a /b/")
        assertTrue(tokens.any { it.first == CrystalTypes.REGEX_BEGIN })
        assertTrue(tokens.any { it.first == CrystalTypes.REGEX_END })
        assertFalse(tokens.any { it.first == CrystalTypes.SLASH })
    }

    @Test
    fun testBareRegexArgumentAfterPredicateMethod() {
        val tokens = nonWhitespaceTokens("take save? /re/")
        assertTrue(tokens.any { it.first == CrystalTypes.REGEX_BEGIN })
        assertTrue(tokens.any { it.first == CrystalTypes.REGEX_END })
        assertFalse(tokens.any { it.first == CrystalTypes.SLASH })
    }

    @Test
    fun testSpacedDivisionKeepsDivision() {
        for (input in listOf("a / b / c", "x = 10 / 2 / 5")) {
            val tokens = nonWhitespaceTokens(input)
            assertEquals("Both slashes in '$input'", 2, tokens.count { it.first == CrystalTypes.SLASH })
            assertFalse("No regex in '$input'", tokens.any { it.first == CrystalTypes.REGEX_BEGIN })
        }
    }

    @Test
    fun testDigitPredecessorKeepsDivision() {
        val tokens = nonWhitespaceTokens("x = 12 /2")
        assertTrue(tokens.any { it.first == CrystalTypes.SLASH })
        assertFalse(tokens.any { it.first == CrystalTypes.REGEX_BEGIN })
    }

    @Test
    fun testConstantPredecessorKeepsDivision() {
        val tokens = nonWhitespaceTokens("Foo /bar/")
        assertTrue(tokens.any { it.first == CrystalTypes.SLASH })
        assertFalse(tokens.any { it.first == CrystalTypes.REGEX_BEGIN })
    }

    @Test
    fun testOperatorMethodDefinitionKeepsDivision() {
        val tokens = nonWhitespaceTokens("def /(scalar : Float64)")
        assertTrue(tokens.any { it.first == CrystalTypes.SLASH })
        assertFalse(tokens.any { it.first == CrystalTypes.REGEX_BEGIN })
    }

    @Test
    fun testInstanceVariableReceiverKeepsDivision() {
        val tokens = nonWhitespaceTokens("@x / scalar")
        assertTrue(tokens.any { it.first == CrystalTypes.SLASH })
        assertFalse(tokens.any { it.first == CrystalTypes.REGEX_BEGIN })
    }

    @Test
    fun testUnterminatedBareRegexStaysDivision() {
        val tokens = nonWhitespaceTokens("y = match /abc")
        assertTrue(tokens.any { it.first == CrystalTypes.SLASH })
        assertFalse(tokens.any { it.first == CrystalTypes.REGEX_BEGIN })
    }

    @Test
    fun testSlashAfterDotCallWithoutRegexTerminatorIsDivision() {
        val tokens = nonWhitespaceTokens("object.value /2")
        assertTrue(tokens.any { it.first == CrystalTypes.SLASH })
        assertFalse(tokens.any { it.first == CrystalTypes.REGEX_BEGIN })
    }

    @Test
    fun testChainedDivisionAfterDotCallRemainsDivision() {
        for (input in listOf("object.value / 2 / 3", "object.value / divisor / scale")) {
            val tokens = nonWhitespaceTokens(input)
            assertEquals("Both slashes in '$input'", 2, tokens.count { it.first == CrystalTypes.SLASH })
            assertFalse("No regex in '$input'", tokens.any { it.first == CrystalTypes.REGEX_BEGIN })
        }
    }

    @Test
    fun testEmptyDoubleSlashRegexLiteral() {
        // `"foo".index(//, 3)`, `x = //` (spec.cr _top_buf, expressions.cr):
        // an empty regex has no content or terminator, so only the preceding
        // token can decide — everywhere the single slash would lex a regex it
        // opens an empty one; after an operand end `//` stays integer division.
        val regexSites = listOf("p! (\"foo\".index(//, 3))", "empty = //\n", "foo(//)")
        for (text in regexSites) {
            val tokens = nonWhitespaceTokens(text)
            assertTrue("Begin in '$text'", tokens.any { it.first == CrystalTypes.REGEX_BEGIN })
            assertTrue("End in '$text'", tokens.any { it.first == CrystalTypes.REGEX_END })
        }
        val division = listOf("a // b", "a //b", "7 // 2", "x // y / z")
        for (input in division) {
            val tokens = nonWhitespaceTokens(input)
            assertTrue("Division in '$input'", tokens.any { it.first == CrystalTypes.DOUBLE_SLASH })
            assertFalse("No regex in '$input'", tokens.any { it.first == CrystalTypes.REGEX_BEGIN })
        }
        // Division stays division inside string interpolation.
        val interTokens = nonWhitespaceTokens("\"#{amount // 100}\"")
        assertTrue(interTokens.any { it.first == CrystalTypes.DOUBLE_SLASH })
        assertFalse(interTokens.any { it.first == CrystalTypes.REGEX_BEGIN })
    }

    @Test
    fun testMultilineBareRegexArgumentAfterDotCall() {
        val tokens = nonWhitespaceTokens("text.match /foo\nbar/")
        assertTrue(tokens.any { it.first == CrystalTypes.REGEX_BEGIN })
        assertTrue(tokens.any { it.first == CrystalTypes.REGEX_END })
        assertFalse(tokens.any { it.first == CrystalTypes.SLASH })
    }

    @Test
    fun testTightSlashAfterColonIsSymbolSlash() {
        // `run_op_tests ..., :/` (int_spec): a `/` tightly glued to `:` starts
        // the `:/` operator symbol, never a regex.
        for (input in listOf("foo(:/)", "foo(a, :/)")) {
            val tokens = nonWhitespaceTokens(input)
            assertTrue("Slash in '$input'", tokens.any { it.first == CrystalTypes.SLASH })
            assertFalse("No regex in '$input'", tokens.any { it.first == CrystalTypes.REGEX_BEGIN })
        }
    }

    @Test
    fun testTightSlashAfterLabelColonStaysRegex() {
        // `{a:/re/}`, `f(x:/re/)`: after an identifier label the tight `:/`
        // keeps the regex reading, exactly like the compiler.
        for (input in listOf("{a:/re/}", "f(x:/re/)")) {
            val tokens = nonWhitespaceTokens(input)
            assertTrue("Regex in '$input'", tokens.any { it.first == CrystalTypes.REGEX_BEGIN })
        }
    }

    @Test
    fun testDoubleBraceInStringInterpolatesOnlyInMacroCode() {
        // `"a {{ op }} b"` inside `{% for %}`: the braces interpolate.
        val macroTokens = nonWhitespaceTokens("{% for a in [1] %}\n  x = \"a {{ op }} b\"\n{% end %}\n")
        assertTrue(macroTokens.any { it.first == CrystalTypes.MACRO_INTERPOLATION_BEGIN })
        assertTrue(macroTokens.any { it.first == CrystalTypes.MACRO_INTERPOLATION_END })
        // Same text in plain code: braces stay literal string content.
        val plainTokens = nonWhitespaceTokens("x = \"a {{ op }} b\"\n")
        assertFalse(
            "No interpolation in plain strings",
            plainTokens.any { it.first == CrystalTypes.MACRO_INTERPOLATION_BEGIN },
        )
    }

    @Test
    fun testEscapedDoubleBraceInMacroStringStaysLiteral() {
        // `\{{` never opens interpolation, even with macro depth behind it.
        val tokens = nonWhitespaceTokens("{% for a in [1] %}\n  x = \"a \\{{ op }} b\"\n{% end %}\n")
        assertFalse(
            "Escaped braces stay literal",
            tokens.any { it.first == CrystalTypes.MACRO_INTERPOLATION_BEGIN },
        )
    }

    @Test
    fun testPostfixIfKeywordInExpressionLexerStates() {
        val inputs = listOf(
            "\"#{require \"./dependency\" if true}\"",
            "{{ require \"./dependency\" if true }}",
            "{% require \"./dependency\" if true %}",
        )

        for (input in inputs) {
            val ifToken = nonWhitespaceTokens(input).firstOrNull { it.second == "if" }
            assertNotNull("Should tokenize postfix if in '$input'", ifToken)
            assertEquals("Postfix if token in '$input'", CrystalTypes.IF, ifToken?.first)
        }
    }

    @Test
    fun testIdentifiers() {
        val cases = mapOf(
            "foo" to CrystalTypes.IDENTIFIER,
            "bar_baz" to CrystalTypes.IDENTIFIER,
            "empty?" to CrystalTypes.IDENTIFIER,
            "save!" to CrystalTypes.IDENTIFIER,
            "_private" to CrystalTypes.IDENTIFIER,
            "MyClass" to CrystalTypes.CONSTANT,
            "HTTP" to CrystalTypes.CONSTANT,
            "@name" to CrystalTypes.INSTANCE_VAR,
            "@@count" to CrystalTypes.CLASS_VAR,
        )
        for ((text, expected) in cases) {
            val tokens = nonWhitespaceTokens(text)
            assertEquals("'$text' should produce one token, got: $tokens", 1, tokens.size)
            assertEquals("'$text'", expected, tokens[0].first)
        }
    }

    @Test
    fun testNumbers() {
        val cases = listOf(
            "42" to CrystalTypes.INTEGER_LITERAL,
            "1_000_000" to CrystalTypes.INTEGER_LITERAL,
            "0xFF" to CrystalTypes.INTEGER_LITERAL,
            "0b1010" to CrystalTypes.INTEGER_LITERAL,
            "0o777" to CrystalTypes.INTEGER_LITERAL,
            "42_i64" to CrystalTypes.INTEGER_LITERAL,
            "3.14" to CrystalTypes.FLOAT_LITERAL,
            "1.0e10" to CrystalTypes.FLOAT_LITERAL,
            "1_f32" to CrystalTypes.FLOAT_LITERAL,
            "1_f64" to CrystalTypes.FLOAT_LITERAL,
            "1f32" to CrystalTypes.FLOAT_LITERAL,
            "1f64" to CrystalTypes.FLOAT_LITERAL,
        )
        for ((text, expected) in cases) {
            val tokens = nonWhitespaceTokens(text)
            assertEquals("Number '$text' should produce one token, got: $tokens", 1, tokens.size)
            assertEquals("Number '$text'", expected, tokens[0].first)
        }
    }

    @Test
    fun testSuffixedFloatWithoutUnderscoreInExpressionLexerStates() {
        val inputs = mapOf(
            "__pow_impl(__powisf2, 1f32, Float32)" to 1,
            "\"#{1f32}\"" to 1,
            "{{ 1f32 }}" to 1,
            "{% if 1f32 == 0 %}" to 1,
        )

        for ((input, expectedCount) in inputs) {
            val tokens = nonWhitespaceTokens(input).filter {
                it.first == CrystalTypes.FLOAT_LITERAL && (it.second == "1f32" || it.second == "1f64")
            }
            assertEquals(
                "Should emit $expectedCount suffixed float token(s) in '$input', got: ${nonWhitespaceTokens(input)}",
                expectedCount,
                tokens.size,
            )
        }
    }

    @Test
    fun testSuffixedFloatBoundaries() {
        val separated = nonWhitespaceTokens("1 f32")
        assertEquals(
            "Space-separated '1 f32' stays two tokens, got: $separated",
            listOf(CrystalTypes.INTEGER_LITERAL, CrystalTypes.IDENTIFIER),
            separated.map { it.first },
        )

        val integer = nonWhitespaceTokens("42")
        assertEquals(1, integer.size)
        assertEquals(CrystalTypes.INTEGER_LITERAL, integer.single().first)
    }

    @Test
    fun testStrings() {
        val tokens = nonWhitespaceTokens("\"hello\"")
        assertTrue("String tokens should all be STRING_LITERAL",
            tokens.all { it.first == CrystalTypes.STRING_LITERAL })
    }

    @Test
    fun testStringInterpolation() {
        val tokens = nonWhitespaceTokens("\"hello #{name}\"")
        val types = tokens.map { it.first }
        assertTrue("Should contain STRING_INTERPOLATION_BEGIN", types.contains(CrystalTypes.STRING_INTERPOLATION_BEGIN))
        assertTrue("Should contain STRING_INTERPOLATION_END", types.contains(CrystalTypes.STRING_INTERPOLATION_END))
        assertTrue("Should contain IDENTIFIER for interpolated var", types.contains(CrystalTypes.IDENTIFIER))
    }

    @Test
    fun testComments() {
        val tokens = nonWhitespaceTokens("# this is a comment")
        assertEquals(1, tokens.size)
        assertEquals(CrystalTypes.LINE_COMMENT, tokens[0].first)
    }

    @Test
    fun testSymbols() {
        val tokens = nonWhitespaceTokens(":my_symbol")
        assertEquals(1, tokens.size)
        assertEquals(CrystalTypes.SYMBOL_LITERAL, tokens[0].first)
    }

    @Test
    fun testSetterSymbolIsSingleToken() {
        // `:color=` is one symbol (delegate :color=, ...), not `:color` + `=`.
        val tokens = nonWhitespaceTokens(":color=")
        assertEquals(1, tokens.size)
        assertEquals(CrystalTypes.SYMBOL_LITERAL, tokens[0].first)
        assertEquals(":color=", tokens[0].second)
    }

    @Test
    fun testConstantSetterSymbolIsSingleToken() {
        val tokens = nonWhitespaceTokens(":Constant=")
        assertEquals(1, tokens.size)
        assertEquals(CrystalTypes.SYMBOL_LITERAL, tokens[0].first)
        assertEquals(":Constant=", tokens[0].second)
    }

    @Test
    fun testSymbolBeforeDoubleEqualsKeepsOperator() {
        // `:foo==` is `:foo` + `==`, never the symbol `:foo=`.
        val tokens = nonWhitespaceTokens(":foo==")
        assertEquals(2, tokens.size)
        assertEquals(CrystalTypes.SYMBOL_LITERAL, tokens[0].first)
        assertEquals(":foo", tokens[0].second)
        assertEquals(CrystalTypes.EQ, tokens[1].first)
    }

    @Test
    fun testQuestionAndBangSymbolsUnchanged() {
        val question = nonWhitespaceTokens(":color?")
        assertEquals(listOf(CrystalTypes.SYMBOL_LITERAL to ":color?"), question.map { it.first to it.second })
        val bang = nonWhitespaceTokens(":color!")
        assertEquals(listOf(CrystalTypes.SYMBOL_LITERAL to ":color!"), bang.map { it.first to it.second })
    }

    @Test
    fun testCharLiteral() {
        val tokens = nonWhitespaceTokens("'a'")
        assertEquals(1, tokens.size)
        assertEquals(CrystalTypes.CHAR_LITERAL, tokens[0].first)
    }

    @Test
    fun testCharLiteralInInterpolation() {
        val tokens = nonWhitespaceTokens("\"cat-#{rule_id.split('-').last.rjust(3, '0')}\"")
        val types = tokens.map { it.first }
        assertTrue("Should contain CHAR_LITERAL for '-'", tokens.any { it.first == CrystalTypes.CHAR_LITERAL && it.second == "'-'" })
        assertTrue("Should contain CHAR_LITERAL for '0'", tokens.any { it.first == CrystalTypes.CHAR_LITERAL && it.second == "'0'" })
        assertFalse("Interpolation with char literals must not produce BAD_CHARACTER",
            types.contains(TokenType.BAD_CHARACTER))
    }

    @Test
    fun testCharLiteralEscapeSequencesInInterpolation() {
        for (literal in listOf("'\\n'", "'\\t'", "'\\''", "'\\\\'")) {
            val tokens = nonWhitespaceTokens("\"#{$literal}\"")
            assertTrue("'${literal.replace("\\", "\\\\")}' inside interpolation should lex as CHAR_LITERAL, got: $tokens",
                tokens.any { it.first == CrystalTypes.CHAR_LITERAL })
            assertFalse(tokens.any { it.first == TokenType.BAD_CHARACTER })
        }
    }

    @Test
    fun testInvalidCharLiteralIsSingleBadCharacter() {
        // Top level
        val top = tokenize("'ab'")
        val badTop = top.filter { it.first == TokenType.BAD_CHARACTER }
        assertEquals("Multi-character single-quote literal should be one BAD_CHARACTER token at top level", 1, badTop.size)
        assertEquals("'ab'", badTop[0].second)

        // Inside interpolation
        val interpolated = tokenize("\"#{'ab'}\"")
        val badInterpolated = interpolated.filter { it.first == TokenType.BAD_CHARACTER }
        assertEquals("Multi-character single-quote literal should be one BAD_CHARACTER token inside interpolation", 1, badInterpolated.size)
        assertEquals("'ab'", badInterpolated[0].second)
    }

    @Test
    fun testCharLiteralInMacroControl() {
        val tokens = nonWhitespaceTokens("{% if x == 'a' %}")
        assertTrue("Macro control should lex the char comparison operand as CHAR_LITERAL, got: $tokens",
            tokens.any { it.first == CrystalTypes.CHAR_LITERAL && it.second == "'a'" })
        assertFalse(tokens.any { it.first == TokenType.BAD_CHARACTER })
    }

    @Test
    fun testOperators() {
        val cases = mapOf(
            "<=>" to CrystalTypes.SPACESHIP,
            "===" to CrystalTypes.CASE_EQ,
            "==" to CrystalTypes.EQ,
            "!=" to CrystalTypes.NEQ,
            "&&" to CrystalTypes.AND_AND,
            "||" to CrystalTypes.OR_OR,
            "->" to CrystalTypes.ARROW,
            "=>" to CrystalTypes.DOUBLE_ARROW,
            "::" to CrystalTypes.DOUBLE_COLON,
            ".." to CrystalTypes.DOTDOT,
            "..." to CrystalTypes.DOTDOTDOT,
            "**" to CrystalTypes.DOUBLE_STAR,
        )
        for ((text, expected) in cases) {
            val tokens = nonWhitespaceTokens(text)
            assertEquals("Operator '$text' should produce one token, got: $tokens", 1, tokens.size)
            assertEquals("Operator '$text'", expected, tokens[0].first)
        }
    }

    @Test
    fun testBlockPassProcPointerTokens() {
        val tokens = nonWhitespaceTokens("f &->@worker.run")
        assertEquals(
            "Block-pass proc pointer should lex as AMPERSAND, ARROW, INSTANCE_VAR, DOT, IDENTIFIER, got: $tokens",
            listOf(
                CrystalTypes.IDENTIFIER to "f",
                CrystalTypes.AMPERSAND to "&",
                CrystalTypes.ARROW to "->",
                CrystalTypes.INSTANCE_VAR to "@worker",
                CrystalTypes.DOT to ".",
                CrystalTypes.IDENTIFIER to "run"
            ),
            tokens
        )
    }

    @Test
    fun testComprehensiveFileHasNoBadCharacters() {
        val file = java.io.File("src/test/testData/lexer/comprehensive.cr")
        if (!file.exists()) return
        val text = file.readText()
        val tokens = tokenize(text)
        val badChars = tokens.filter { it.first == TokenType.BAD_CHARACTER }
        assertTrue(
            "Comprehensive test file should have no BAD_CHARACTER tokens, but found: ${badChars.map { "'${it.second}'" }}",
            badChars.isEmpty()
        )
    }

    @Test
    fun testPercentLiterals() {
        // %w(...)
        val tokens = nonWhitespaceTokens("%w(foo bar)")
        assertEquals("First token should be PERCENT_WORD_ARRAY_BEGIN", CrystalTypes.PERCENT_WORD_ARRAY_BEGIN, tokens[0].first)
        assertEquals("Last token should be PERCENT_WORD_ARRAY_END", CrystalTypes.PERCENT_WORD_ARRAY_END, tokens.last().first)

        // %W[...] (interpolating word array)
        val tokensW = nonWhitespaceTokens("%W[foo bar]")
        assertEquals(CrystalTypes.PERCENT_WORD_ARRAY_BEGIN, tokensW[0].first)
        assertEquals(CrystalTypes.PERCENT_WORD_ARRAY_END, tokensW.last().first)

        // %i[...]
        val tokens2 = nonWhitespaceTokens("%i[one two]")
        assertEquals(CrystalTypes.PERCENT_SYMBOL_BEGIN, tokens2[0].first)
        assertEquals(CrystalTypes.PERCENT_SYMBOL_END, tokens2.last().first)

        // %I[...] (interpolating symbol array)
        val tokensI = nonWhitespaceTokens("%I[one two]")
        assertEquals(CrystalTypes.PERCENT_SYMBOL_BEGIN, tokensI[0].first)
        assertEquals(CrystalTypes.PERCENT_SYMBOL_END, tokensI.last().first)

        // %(...)
        val tokens3 = nonWhitespaceTokens("%(hello world)")
        assertEquals(CrystalTypes.PERCENT_LITERAL_BEGIN, tokens3[0].first)
        assertEquals(CrystalTypes.PERCENT_LITERAL_END, tokens3.last().first)

        // %q(...) must NOT use the word-array tokens
        val tokensQ = nonWhitespaceTokens("%q(hello world)")
        assertEquals(CrystalTypes.PERCENT_LITERAL_BEGIN, tokensQ[0].first)
        assertEquals(CrystalTypes.PERCENT_LITERAL_END, tokensQ.last().first)
    }

    @Test
    fun testPercentLiteralNesting() {
        // Nested parentheses: %(hello (world))
        val tokens = nonWhitespaceTokens("%(hello (world))")
        assertEquals(CrystalTypes.PERCENT_LITERAL_BEGIN, tokens[0].first)
        assertEquals(CrystalTypes.PERCENT_LITERAL_END, tokens.last().first)
        // Should be exactly 2 non-string tokens (BEGIN and END), rest is content
        val nonContent = tokens.filter {
            it.first == CrystalTypes.PERCENT_LITERAL_BEGIN || it.first == CrystalTypes.PERCENT_LITERAL_END
        }
        assertEquals(2, nonContent.size)
    }

    @Test
    fun testPercentLiteralInStringInterpolation() {
        // `"#{ %(a) if b }"` (generate_grapheme_break_specs.cr): the `%(` must
        // open one percent literal instead of splitting into PERCENT + LPAREN.
        val tokens = nonWhitespaceTokens("\"#{ %(a) if b }\"")
        assertTrue(tokens.any { it.first == CrystalTypes.STRING_INTERPOLATION_BEGIN })
        val begin = tokens.first { it.first == CrystalTypes.PERCENT_LITERAL_BEGIN }
        assertEquals("%(", begin.second)
        val end = tokens.last { it.first == CrystalTypes.PERCENT_LITERAL_END }
        assertEquals(")", end.second)
        assertTrue(tokens.any { it.first == CrystalTypes.STRING_INTERPOLATION_END })
    }

    @Test
    fun testRawPercentLiteralInInterpolation() {
        // `"#{%q(a\tb\nc).inspect}"` (expectations_spec.cr): raw `%q(` must
        // open one percent literal instead of splitting into PERCENT, and the
        // backslashes stay literal content (no STRING_ESCAPE).
        val tokens = nonWhitespaceTokens("\"#{%q(a\\tb\\nc).inspect}\"")
        assertTrue(tokens.any { it.first == CrystalTypes.STRING_INTERPOLATION_BEGIN })
        val begin = tokens.first { it.first == CrystalTypes.PERCENT_LITERAL_BEGIN }
        assertEquals("%q(", begin.second)
        val end = tokens.last { it.first == CrystalTypes.PERCENT_LITERAL_END }
        assertEquals(")", end.second)
        assertFalse(tokens.any { it.first == CrystalTypes.STRING_ESCAPE })
        // The macro-interpolation mirror opens the same literal.
        val macroTokens = nonWhitespaceTokens("{{ %q(a\\tb) }}")
        val macroBegin = macroTokens.first { it.first == CrystalTypes.PERCENT_LITERAL_BEGIN }
        assertEquals("%q(", macroBegin.second)
        assertFalse(macroTokens.any { it.first == CrystalTypes.STRING_ESCAPE })
    }

    @Test
    fun testRegexLiteralInStringInterpolation() {
        // `"#{v.id.gsub(/_f32$/, "")}"` (shortest_spec.cr, formatter_spec.cr):
        // the `/` opens a regex literal so `$` stays pattern content instead of
        // becoming BAD_CHARACTER.
        val tokens = nonWhitespaceTokens("\"#{v.id.gsub(/_f32\$/,\"\")}\"")
        assertTrue(tokens.any { it.first == CrystalTypes.REGEX_BEGIN })
        assertTrue(tokens.any { it.first == CrystalTypes.REGEX_END })
        assertFalse(tokens.any { it.first == TokenType.BAD_CHARACTER })
        // Division stays division.
        val division = nonWhitespaceTokens("\"#{a / b}\"")
        assertTrue(division.any { it.first == CrystalTypes.SLASH })
        assertFalse(division.any { it.first == CrystalTypes.REGEX_BEGIN })
    }

    @Test
    fun testBacktickCommandInStringInterpolation() {
        // `"#{File.basename(`#{__DIR__}/x`)}"` (debug/driver.cr): the backtick
        // opens a command inside interpolation, and the command's own `#{}`
        // nests back into INTERPOLATION.
        val tokens = nonWhitespaceTokens("\"#{`#{__DIR__}/x`}\"")
        assertTrue(tokens.any { it.first == CrystalTypes.COMMAND_BEGIN })
        assertTrue(tokens.any { it.first == CrystalTypes.COMMAND_END })
        assertTrue(tokens.count { it.first == CrystalTypes.STRING_INTERPOLATION_BEGIN } >= 2)
        assertFalse(tokens.any { it.first == TokenType.BAD_CHARACTER })
    }

    @Test
    fun testWordArrayInMacroControlTag() {
        // `{% for op in %w(+ - * /) %}` (raytracer.cr): the `%w(` must open
        // one word array instead of splitting, or a later `/` after an
        // operator lexes as REGEX_BEGIN via isRegexAllowed and derails the tag.
        val tokens = nonWhitespaceTokens("{% for op in %w(+ - * /) %}")
        val begin = tokens.first { it.first == CrystalTypes.PERCENT_WORD_ARRAY_BEGIN }
        assertEquals("%w(", begin.second)
        val end = tokens.last { it.first == CrystalTypes.PERCENT_WORD_ARRAY_END }
        assertEquals(")", end.second)
        assertTrue(tokens.any { it.first == CrystalTypes.MACRO_CONTROL_BEGIN })
        assertTrue(tokens.any { it.first == CrystalTypes.MACRO_CONTROL_END })
        assertFalse(tokens.any { it.first == CrystalTypes.REGEX_BEGIN })
    }

    @Test
    fun testRawPercentLiteralInMacroControlTag() {
        // `%q(+ - * /)` family proof alongside `%w`: same opener mechanics.
        val tokens = nonWhitespaceTokens("{% if s == %q(+ - * /) %}")
        val begin = tokens.first { it.first == CrystalTypes.PERCENT_LITERAL_BEGIN }
        assertEquals("%q(", begin.second)
        assertFalse(tokens.any { it.first == CrystalTypes.REGEX_BEGIN })
    }

    @Test
    fun testSpacedPercentWordInMacroControlStaysSplit() {
        // `%w ==` (modulo plus variable) must not become a word array: the
        // opener requires a tight delimiter.
        val tokens = nonWhitespaceTokens("{% if a %w == b %}")
        assertTrue(tokens.any { it.first == CrystalTypes.PERCENT })
        assertFalse(tokens.any { it.first == CrystalTypes.PERCENT_WORD_ARRAY_BEGIN })
    }

    @Test
    fun testModuloInStringInterpolationStaysPercent() {
        // `"#{a % b}"`: spaced `%` remains the modulo operator, never a
        // percent literal opener.
        val tokens = nonWhitespaceTokens("\"#{a % b}\"")
        val percents = tokens.filter { it.first == CrystalTypes.PERCENT }
        assertEquals(1, percents.size)
        assertEquals("%", percents.single().second)
        assertFalse(tokens.any { it.first == CrystalTypes.PERCENT_LITERAL_BEGIN })
    }

    @Test
    fun testRawPercentLiteralBackslashDoesNotEscapeCloser() {
        // %q is raw (compiler allow_escapes: false): the backslash is literal
        // content and the `)` after it still closes the literal.
        val tokens = nonWhitespaceTokens("%q(\\)")
        assertEquals(CrystalTypes.PERCENT_LITERAL_BEGIN, tokens[0].first)
        assertEquals("%q(", tokens[0].second)
        assertEquals(CrystalTypes.PERCENT_LITERAL_END, tokens.last().first)
        assertEquals(")", tokens.last().second)
        val middle = tokens.subList(1, tokens.size - 1)
        assertEquals(listOf("\\"), middle.map { it.second })
        assertTrue(middle.all { it.first == CrystalTypes.STRING_LITERAL })
    }

    @Test
    fun testRawPercentLiteralBackslashBeforeOpenerStillNests() {
        // `%q(a\(b)` is `a\(b)`: the `\` is content, the `(` still nests, so
        // the first `)` is content and the second one closes.
        val tokens = nonWhitespaceTokens("%q(a\\(b))")
        assertEquals(CrystalTypes.PERCENT_LITERAL_BEGIN, tokens[0].first)
        assertEquals(CrystalTypes.PERCENT_LITERAL_END, tokens.last().first)
        assertEquals(")", tokens.last().second)
        val middle = tokens.subList(1, tokens.size - 1).map { it.second }.joinToString("")
        assertEquals("a\\(b)", middle)
    }

    @Test
    fun testInterpolatingPercentLiteralBackslashStillEscapes() {
        // %Q keeps escape semantics: `\\` is one escape token and does not
        // close the literal, which stays open until the final `)`.
        val tokens = nonWhitespaceTokens("%Q(\\\\a)")
        assertEquals(CrystalTypes.PERCENT_LITERAL_BEGIN, tokens[0].first)
        assertEquals(CrystalTypes.PERCENT_LITERAL_END, tokens.last().first)
        val middle = tokens.subList(1, tokens.size - 1)
        assertEquals(
            listOf(CrystalTypes.STRING_ESCAPE to "\\\\", CrystalTypes.STRING_LITERAL to "a"),
            middle.map { it.first to it.second }
        )
    }

    @Test
    fun testHeredoc() {
        val text = "<<-HEREDOC\n  hello\n  world\n  HEREDOC"
        val tokens = nonWhitespaceTokens(text)
        val types = tokens.map { it.first }
        assertTrue("Should contain HEREDOC_START", types.contains(CrystalTypes.HEREDOC_START))
        assertTrue("Should contain HEREDOC_CONTENT", types.contains(CrystalTypes.HEREDOC_CONTENT))
        assertTrue("Should contain HEREDOC_END", types.contains(CrystalTypes.HEREDOC_END))
    }




    @Test
    fun testPlainEolHeredocDoesNotDisturbFollowingCode() {
        // After a plain eol heredoc finished, subsequent code must lex normally
        val text = "<<-E\nx\nE\nlater = 1"
        val tokens = nonWhitespaceTokens(text)
        val laterIdx = tokens.indexOfFirst { it.second == "later" }
        assertEquals("'later' should be IDENTIFIER", CrystalTypes.IDENTIFIER, tokens[laterIdx].first)
    }

    @Test
    fun testHeredocRaw() {
        val text = "<<-'RAW'\n  no #{interpolation}\n  RAW"
        val tokens = nonWhitespaceTokens(text)
        val types = tokens.map { it.first }
        assertTrue("Should contain HEREDOC_START", types.contains(CrystalTypes.HEREDOC_START))
        assertTrue("Should contain HEREDOC_END", types.contains(CrystalTypes.HEREDOC_END))
    }

    @Test
    fun testStringInterpolationTokens() {
        val text = """"Example is #{1+1}""""
        val tokens = nonWhitespaceTokens(text)
        val types = tokens.map { it.first }
        assertTrue("Should contain STRING_INTERPOLATION_BEGIN", types.contains(CrystalTypes.STRING_INTERPOLATION_BEGIN))
        assertTrue("Should contain STRING_INTERPOLATION_END", types.contains(CrystalTypes.STRING_INTERPOLATION_END))
        // Verify the closing } is STRING_INTERPOLATION_END, not RBRACE
        val endIndex = tokens.indexOfFirst { it.first == CrystalTypes.STRING_INTERPOLATION_END }
        assertTrue("STRING_INTERPOLATION_END should be present", endIndex >= 0)
        assertEquals("STRING_INTERPOLATION_END should be '}'", "}", tokens[endIndex].second)
    }

    @Test
    fun testHeredocInterpolation() {
        val text = "<<-HEREDOC\n  hello #" + "{name}\n  HEREDOC"
        val tokens = nonWhitespaceTokens(text)
        val types = tokens.map { it.first }
        assertTrue("Should contain HEREDOC_START", types.contains(CrystalTypes.HEREDOC_START))
        assertTrue("Should contain HEREDOC_CONTENT", types.contains(CrystalTypes.HEREDOC_CONTENT))
        assertTrue("Should contain STRING_INTERPOLATION_BEGIN", types.contains(CrystalTypes.STRING_INTERPOLATION_BEGIN))
        assertTrue("Should contain STRING_INTERPOLATION_END", types.contains(CrystalTypes.STRING_INTERPOLATION_END))
        assertTrue("Should contain IDENTIFIER inside interpolation", types.contains(CrystalTypes.IDENTIFIER))
        assertTrue("Should contain HEREDOC_END", types.contains(CrystalTypes.HEREDOC_END))
    }

    @Test
    fun testHeredocInterpolationReturnsToHeredoc() {
        // After interpolation, remaining content should still be HEREDOC_CONTENT
        val text = "<<-HEREDOC\n  #" + "{x} world\n  HEREDOC"
        val tokens = nonWhitespaceTokens(text)
        val interpolationEnd = tokens.indexOfFirst { it.first == CrystalTypes.STRING_INTERPOLATION_END }
        assertTrue("Should have interpolation end", interpolationEnd >= 0)
        // Next token after interpolation end should be HEREDOC_CONTENT (the " world" part)
        val afterInterpolation = tokens[interpolationEnd + 1]
        assertEquals("After interpolation should be HEREDOC_CONTENT", CrystalTypes.HEREDOC_CONTENT, afterInterpolation.first)
    }

    @Test
    fun testHeredocRawNoInterpolation() {
        // <<-'RAW' should NOT interpolate
        val text = "<<-'RAW'\n  hello #" + "{name}\n  RAW"
        val tokens = nonWhitespaceTokens(text)
        val types = tokens.map { it.first }
        assertTrue("Should contain HEREDOC_START", types.contains(CrystalTypes.HEREDOC_START))
        assertTrue("Should contain HEREDOC_END", types.contains(CrystalTypes.HEREDOC_END))
        assertFalse("Should NOT contain STRING_INTERPOLATION_BEGIN", types.contains(CrystalTypes.STRING_INTERPOLATION_BEGIN))
    }

    @Test
    fun testHeredocMultipleInterpolations() {
        val text = "<<-HEREDOC\n  #" + "{a} and #" + "{b}\n  HEREDOC"
        val tokens = nonWhitespaceTokens(text)
        val interpolationBegins = tokens.count { it.first == CrystalTypes.STRING_INTERPOLATION_BEGIN }
        val interpolationEnds = tokens.count { it.first == CrystalTypes.STRING_INTERPOLATION_END }
        assertEquals("Should have 2 interpolation begins", 2, interpolationBegins)
        assertEquals("Should have 2 interpolation ends", 2, interpolationEnds)
    }

    @Test
    fun testStringInterpolationStillWorks() {
        // Ensure string interpolation still returns to STRING state correctly
        val text = "\"hello #" + "{name} world\""
        val tokens = nonWhitespaceTokens(text)
        val types = tokens.map { it.first }
        assertTrue("Should contain STRING_INTERPOLATION_BEGIN", types.contains(CrystalTypes.STRING_INTERPOLATION_BEGIN))
        assertTrue("Should contain STRING_INTERPOLATION_END", types.contains(CrystalTypes.STRING_INTERPOLATION_END))
        // After interpolation, should have STRING_LITERAL for " world"
        val endIdx = tokens.indexOfFirst { it.first == CrystalTypes.STRING_INTERPOLATION_END }
        val afterInterpolation = tokens[endIdx + 1]
        assertEquals("After interpolation should be STRING_LITERAL", CrystalTypes.STRING_LITERAL, afterInterpolation.first)
    }

    @Test
    fun testAdapterMarksMultiHeredocQueueNonRestartableUntilFinalTerminator() {
        val text = "f(<<-FIRST, <<-SECOND)\nbody one\nFIRST\nbody two\nSECOND\nafter = 1\n"
        val states = adapterTokenStates(text)

        val firstHeaderIdx = states.indexOfFirst { it.second == "<<-FIRST" }
        val commaIdx = states.indexOfFirst { it.second == "," }
        val secondBodyIdx = states.indexOfFirst { it.second.contains("body two") }
        val afterIdx = states.indexOfFirst { it.second == "after" }

        assertTrue(firstHeaderIdx >= 0 && commaIdx > firstHeaderIdx && secondBodyIdx > commaIdx && afterIdx > secondBodyIdx)
        assertEquals("Token before heredoc header should be restartable (state 0)", 0, states[firstHeaderIdx].third)
        assertNotEquals("Token while pendingHeredocs is non-empty must NOT be restartable", 0, states[commaIdx].third)
        assertNotEquals("Token inside second heredoc body must NOT be restartable", 0, states[secondBodyIdx].third)
        assertEquals("Token after final heredoc terminator must return to restartable state 0", 0, states[afterIdx].third)

        // Simulating an incremental restart from the last restartable token before `secondBodyIdx`
        // must reproduce identical tokens for the entire multi-heredoc chain.
        val restartIdx = (secondBodyIdx downTo 0).first { states[it].third == 0 }
        val restartOffset = states[restartIdx].fourth
        val relexed = adapterTokenStates(text, startOffset = restartOffset, initialState = 0)
        assertEquals(
            states.subList(restartIdx, states.size).map { it.first to it.second },
            relexed.map { it.first to it.second },
        )
    }

    @Test
    fun testAdapterRestartsFourBodyMixedRawAndInterpolatedHeredocChainIdentically() {
        val text = "x = 0\n" +
            "combine(<<-ONE, <<-'RAW_TWO', <<-THREE, <<-'RAW_FOUR')\n" +
            "hello #" + "{name}\n" +
            "ONE\n" +
            "literal #" + "{not_interp}\n" +
            "RAW_TWO\n" +
            "third #" + "{count}\n" +
            "THREE\n" +
            "fourth raw\n" +
            "RAW_FOUR\n" +
            "y = 1\n"
        val full = adapterTokenStates(text)

        val fourthBodyIdx = full.indexOfFirst { it.second.contains("fourth raw") }
        val rawTwoBodyIdx = full.indexOfFirst { it.second.contains("literal") }
        val yIdx = full.indexOfFirst { it.first == CrystalTypes.IDENTIFIER && it.second == "y" }

        assertTrue(rawTwoBodyIdx > 0 && fourthBodyIdx > rawTwoBodyIdx && yIdx > fourthBodyIdx)
        assertNotEquals("Raw second body must not be restartable", 0, full[rawTwoBodyIdx].third)
        assertNotEquals("Fourth body must not be restartable", 0, full[fourthBodyIdx].third)
        assertEquals("Code after fourth terminator must return to restartable state 0", 0, full[yIdx].third)

        // Incremental restart from the nearest restartable boundary before any body
        // must reproduce every token, including interpolation vs raw distinction.
        for (targetIdx in listOf(rawTwoBodyIdx, fourthBodyIdx)) {
            val restartIdx = (targetIdx downTo 0).first { full[it].third == 0 }
            val relexed = adapterTokenStates(text, startOffset = full[restartIdx].fourth, initialState = 0)
            assertEquals(
                full.subList(restartIdx, full.size).map { it.first to it.second },
                relexed.map { it.first to it.second },
            )
        }
    }

    @Test
    fun testAdapterResetsStaleContextOnCleanStart() {
        val adapter = CrystalLexerAdapter()
        // Leave the adapter mid-heredoc (unclosed) on the first buffer
        val unclosed = "f(<<-A, <<-B)\nbody\n"
        adapter.start(unclosed, 0, unclosed.length, 0)
        while (adapter.tokenType != null) {
            adapter.advance()
        }
        assertNotEquals("Unclosed heredoc should leave non-zero state", 0, adapter.state)

        // Starting a fresh buffer at state 0 must reset all auxiliary fields
        val fresh = "x = 1\ny = 2\n"
        adapter.start(fresh, 0, fresh.length, 0)
        val tokens = mutableListOf<Pair<IElementType, String>>()
        while (adapter.tokenType != null) {
            tokens.add(adapter.tokenType!! to fresh.substring(adapter.tokenStart, adapter.tokenEnd))
            assertEquals("Clean code must remain at restartable state 0", 0, adapter.state)
            adapter.advance()
        }
        assertEquals(
            listOf(CrystalTypes.IDENTIFIER, CrystalTypes.ASSIGN, CrystalTypes.INTEGER_LITERAL, CrystalTypes.IDENTIFIER, CrystalTypes.ASSIGN, CrystalTypes.INTEGER_LITERAL),
            tokens.filter { it.first != TokenType.WHITE_SPACE && it.first != CrystalTypes.NEWLINE }.map { it.first },
        )
    }

    @Test
    fun testAdapterMarksMultilinePercentLiteralAndMacroControlNonRestartable() {
        val text = "arr = %w(\n  alpha\n  beta\n)\n{% if true %}\nx = \"{{y}}\"\n{% end %}\ndone = 1\n"
        val states = adapterTokenStates(text)

        val percentContentIdx = states.indexOfFirst { it.first == CrystalTypes.STRING_LITERAL && it.second == "a" }
        val macroBodyVarIdx = states.indexOfFirst { it.first == CrystalTypes.IDENTIFIER && it.second == "x" }
        val macroStrIdx = states.indexOfFirst { it.first == CrystalTypes.MACRO_INTERPOLATION_BEGIN && it.second == "{{" }
        val doneIdx = states.indexOfFirst { it.first == CrystalTypes.IDENTIFIER && it.second == "done" }

        assertTrue(
            "Expected percent content, macro body var, macro interp, and done tokens: $percentContentIdx, $macroBodyVarIdx, $macroStrIdx, $doneIdx",
            percentContentIdx >= 0 && macroBodyVarIdx > percentContentIdx && macroStrIdx > macroBodyVarIdx && doneIdx > macroStrIdx,
        )
        assertNotEquals("Inside multiline %w literal must not be restartable", 0, states[percentContentIdx].third)
        assertNotEquals("YYINITIAL code inside {% if %} block must not be restartable", 0, states[macroBodyVarIdx].third)
        assertNotEquals("Macro interpolation inside string must not be restartable", 0, states[macroStrIdx].third)
        assertEquals("After {% end %} must return to restartable state 0", 0, states[doneIdx].third)
    }

    @Test
    fun testInterpolationKeywordsAndSelfQuestionBoundary() {
        val keywordCases = listOf(
            "\"#{self}\"" to (CrystalTypes.SELF to "self"),
            "\"#{true}\"" to (CrystalTypes.TRUE to "true"),
            "\"#{false}\"" to (CrystalTypes.FALSE to "false"),
            "\"#{nil}\"" to (CrystalTypes.NIL to "nil"),
            "\"#{super}\"" to (CrystalTypes.SUPER to "super"),
            "\"#{previous_def}\"" to (CrystalTypes.PREVIOUS_DEF to "previous_def"),
            "\"#{x.is_a?(Int32)}\"" to (CrystalTypes.IS_A to "is_a?"),
            "\"#{x.responds_to?(:size)}\"" to (CrystalTypes.RESPONDS_TO to "responds_to?"),
            "\"#{[1] of Int32}\"" to (CrystalTypes.OF to "of"),
            "\"#{typeof(x)}\"" to (CrystalTypes.TYPEOF to "typeof"),
            "\"#{sizeof(Int32)}\"" to (CrystalTypes.SIZEOF to "sizeof"),
            "\"#{pointerof(@x)}\"" to (CrystalTypes.POINTEROF to "pointerof"),
            "\"#{uninitialized Int32}\"" to (CrystalTypes.UNINITIALIZED to "uninitialized"),
            "\"#{return 1}\"" to (CrystalTypes.RETURN to "return"),
            "\"#{break}\"" to (CrystalTypes.BREAK to "break"),
            "\"#{next}\"" to (CrystalTypes.NEXT to "next"),
            "\"#{yield}\"" to (CrystalTypes.YIELD to "yield"),
            "\"#{if a then b elsif c else d end}\"" to (CrystalTypes.ELSE to "else"),
            "\"#{case x when 1 then 2 end}\"" to (CrystalTypes.CASE to "case"),
            "\"#{begin 1 ensure 2 end}\"" to (CrystalTypes.ENSURE to "ensure"),
        )
        for ((input, expected) in keywordCases) {
            val match = nonWhitespaceTokens(input).firstOrNull { it.second == expected.second }
            assertNotNull("Expected '${expected.second}' in '$input'", match)
            assertEquals("Token type for '${expected.second}' in '$input'", expected.first, match?.first)
        }

        // `self?` and excluded callee-sensitive keywords (`nil?`, `as`, `as?`) must stay IDENTIFIER.
        val identifierCases = listOf(
            "\"#{self?}\"" to "self?",
            "\"#{x.nil?}\"" to "nil?",
            "\"#{x.as(Int32)}\"" to "as",
            "\"#{x.as?(Int32)}\"" to "as?",
            "\"#{nil?}\"" to "nil?",
            "\"#{as}\"" to "as",
            "\"#{as?}\"" to "as?",
        )
        for ((input, text) in identifierCases) {
            val match = nonWhitespaceTokens(input).firstOrNull { it.second == text }
            assertNotNull("Expected '$text' in '$input'", match)
            assertEquals("'$text' in '$input' must lex as IDENTIFIER", CrystalTypes.IDENTIFIER, match?.first)
        }
    }

    private data class AdapterToken(
        val first: IElementType,
        val second: String,
        val third: Int,
        val fourth: Int,
    )

    private fun adapterTokenStates(
        text: String,
        startOffset: Int = 0,
        initialState: Int = 0,
    ): List<AdapterToken> {
        val adapter = CrystalLexerAdapter()
        adapter.start(text, startOffset, text.length, initialState)
        val result = mutableListOf<AdapterToken>()
        while (adapter.tokenType != null) {
            val stateBeforeToken = adapter.state
            result.add(
                AdapterToken(
                    adapter.tokenType!!,
                    text.substring(adapter.tokenStart, adapter.tokenEnd),
                    stateBeforeToken,
                    adapter.tokenStart,
                ),
            )
            adapter.advance()
        }
        return result
    }
}
