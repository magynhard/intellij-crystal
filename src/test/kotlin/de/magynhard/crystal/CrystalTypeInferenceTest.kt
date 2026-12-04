package de.magynhard.crystal

import com.intellij.testFramework.fixtures.BasePlatformTestCase
import de.magynhard.crystal.completion.CrystalTypeInference

class CrystalTypeInferenceTest : BasePlatformTestCase() {

    /**
     * The cursor_visitor.cr shape: `def visit(node)` is untyped, so the base
     * projection is unknown ("Any"); inside a type-guarded branch the hover
     * must document the guarded class itself, not "Any".
     */
    fun testHoverNarrowsTypeInsideTypeGuardedCondition() {
        myFixture.addFileToProject("decls.cr", """
            module Crystal
              class ASTNode < Object
              end
              module ExpandableNode
                property expanded : Crystal::ASTNode?
              end
              {% for name in %w(Union Require Call) %}
                class {{ name.id }} include ExpandableNode end
              {% end %}
            end
        """.trimIndent())
        myFixture.configureByText("cursor.cr", """
            require "./decls"
            def visit(node)
              if node.is_a? Crystal::Require
                node.expanded.try &.accept(self)
              elsif node.is_a? Crystal::Call && node.expanded && node.expanded_macro
                node.block.try &.accept(self)
              end
            end
        """.trimIndent())
        val text = myFixture.file.text
        assertEquals("Crystal::Require", hoverType("node.expanded.try", text))
        assertEquals("Crystal::Call", hoverType("node.block.try", text))
    }

    private fun hoverType(marker: String, text: String): String? {
        val at = text.indexOf(marker)
        val leaf = myFixture.file.findElementAt(at)!!
        return CrystalTypeInference.inferType("node", leaf, project)
    }

    fun testInferIntegerLiteral() {
        myFixture.configureByText("test.cr", "x = 1")
        val type = CrystalTypeInference.inferType("x", myFixture.file, project)
        assertEquals("Int32", type)
    }

    fun testInferSuffixedIntegerLiteral() {
        myFixture.configureByText("test.cr", "x = 1_i64")
        val type = CrystalTypeInference.inferType("x", myFixture.file, project)
        assertEquals("Int64", type)
    }

    fun testInferFloatLiteral() {
        myFixture.configureByText("test.cr", "x = 1.0")
        val type = CrystalTypeInference.inferType("x", myFixture.file, project)
        assertEquals("Float64", type)
    }

    fun testInferSuffixedFloatLiteral() {
        myFixture.configureByText("test.cr", "x = 1_f32")
        val type = CrystalTypeInference.inferType("x", myFixture.file, project)
        assertEquals("Float32", type)
    }

    fun testInferStringLiteral() {
        myFixture.configureByText("test.cr", "x = \"hello\"")
        val type = CrystalTypeInference.inferType("x", myFixture.file, project)
        assertEquals("String", type)
    }

    fun testInferCharLiteral() {
        myFixture.configureByText("test.cr", "x = 'a'")
        val type = CrystalTypeInference.inferType("x", myFixture.file, project)
        assertEquals("Char", type)
    }

    fun testInferCharLiteralWithEscapeSequences() {
        myFixture.configureByText("test.cr", "x = '\\n'")
        val type = CrystalTypeInference.inferType("x", myFixture.file, project)
        assertEquals("Char", type)
    }

    fun testInferCharLiteralWithHexEscape() {
        myFixture.configureByText("test.cr", "x = '\\x41'")
        val type = CrystalTypeInference.inferType("x", myFixture.file, project)
        assertEquals("Char", type)
    }

    fun testInferCharLiteralWithBackslashEscape() {
        myFixture.configureByText("test.cr", "x = '\\\\'")
        val type = CrystalTypeInference.inferType("x", myFixture.file, project)
        assertEquals("Char", type)
    }

    fun testInferSymbolLiteral() {
        myFixture.configureByText("test.cr", "x = :foo")
        val type = CrystalTypeInference.inferType("x", myFixture.file, project)
        assertEquals("Symbol", type)
    }

    fun testInferOperatorSymbolLiteral() {
        myFixture.configureByText("test.cr", "x = :+")
        val type = CrystalTypeInference.inferType("x", myFixture.file, project)
        assertEquals("Symbol", type)
    }

    fun testInferTrueLiteral() {
        myFixture.configureByText("test.cr", "x = true")
        val type = CrystalTypeInference.inferType("x", myFixture.file, project)
        assertEquals("Bool", type)
    }

    fun testInferFalseLiteral() {
        myFixture.configureByText("test.cr", "x = false")
        val type = CrystalTypeInference.inferType("x", myFixture.file, project)
        assertEquals("Bool", type)
    }

    fun testInferNilLiteral() {
        myFixture.configureByText("test.cr", "x = nil")
        val type = CrystalTypeInference.inferType("x", myFixture.file, project)
        assertEquals("Nil", type)
    }

    fun testInferArrayLiteralWithOfType() {
        myFixture.configureByText("test.cr", "x = [] of Int32")
        val type = CrystalTypeInference.inferType("x", myFixture.file, project)
        assertEquals("Array(Int32)", type)
    }

    fun testInferArrayLiteralHomogeneous() {
        myFixture.configureByText("test.cr", "x = [1, 2, 3]")
        val type = CrystalTypeInference.inferType("x", myFixture.file, project)
        assertEquals("Array(Int32)", type)
    }

    fun testLegacyAdapterNormalizesAnnotatedOuterGenericBase() {
        myFixture.configureByText("test.cr", "def use(value : Array(Int32))\n  value\nend")
        val value = myFixture.file.text.indexOf("value\nend")
        val context = myFixture.file.findElementAt(value)!!
        assertEquals("Array", CrystalTypeInference.inferType("value", context, project))
    }

    fun testLegacyAdapterUsesFirstAnnotatedUnionArm() {
        myFixture.configureByText("test.cr", "def use(value : Int32 | String)\n  value\nend")
        val value = myFixture.file.text.indexOf("value\nend")
        val context = myFixture.file.findElementAt(value)!!
        assertEquals("Int32", CrystalTypeInference.inferType("value", context, project))
    }

    fun testAssignmentReplacesTypedParameterAnnotationProvenance() {
        myFixture.configureByText(
            "test.cr",
            "def use(value : Array(String))\n  value = [1, 2]\n  value\nend"
        )
        val offset = myFixture.file.text.lastIndexOf("value\nend")
        val context = myFixture.file.findElementAt(offset)!!

        assertEquals("Array(Int32)", CrystalTypeInference.inferType("value", context, project))
    }

    fun testInferInstanceVariableFromAssignment() {
        myFixture.configureByText("test.cr", "@x = \"hello\"")
        val type = CrystalTypeInference.inferType("@x", myFixture.file, project)
        assertEquals("String", type)
    }

    fun testInferInstanceVariableFromIntegerAssignment() {
        myFixture.configureByText("test.cr", "@count = 42")
        val type = CrystalTypeInference.inferType("@count", myFixture.file, project)
        assertEquals("Int32", type)
    }

    fun testInferHashLiteral() {
        myFixture.configureByText("test.cr", "x = {\"a\" => 1}")
        val type = CrystalTypeInference.inferType("x", myFixture.file, project)
        assertEquals("Hash(String, Int32)", type)
    }

    fun testInferNamedTupleLiteralShorthand() {
        // {a: 1} is crystal NamedTuple syntax, not a Hash with symbol keys.
        myFixture.configureByText("test.cr", "x = {a: 1}")
        val type = CrystalTypeInference.inferType("x", myFixture.file, project)
        assertEquals("NamedTuple(a: Int32)", type)
    }

    fun testInferNamedTupleLiteralMixedValues() {
        myFixture.configureByText("test.cr", "x = {name: \"Smith\", title: \"Dr.\", age: 40}")
        val type = CrystalTypeInference.inferType("x", myFixture.file, project)
        assertEquals("NamedTuple(name: String, title: String, age: Int32)", type)
    }

    fun testInferArrowLiteralRemainsHash() {
        myFixture.configureByText("test.cr", "x = {1 => \"one\"}")
        val type = CrystalTypeInference.inferType("x", myFixture.file, project)
        assertEquals("Hash(Int32, String)", type)
    }

    fun testInferTupleLiteral() {
        myFixture.configureByText("test.cr", "x = {1, \"hi\"}")
        val type = CrystalTypeInference.inferType("x", myFixture.file, project)
        assertEquals("Tuple(Int32, String)", type)
    }

    fun testInferDestructuredArrayElementUnion() {
        myFixture.configureByText("test.cr", "x, y = [1, \"other\"]")
        assertEquals("Int32 | String", CrystalTypeInference.inferType("x", myFixture.file, project))
        assertEquals("Int32 | String", CrystalTypeInference.inferType("y", myFixture.file, project))
    }

    fun testInferDestructuredTuplePositional() {
        myFixture.configureByText("test.cr", "x, y = {1, \"other\"}")
        assertEquals("Int32", CrystalTypeInference.inferType("x", myFixture.file, project))
        assertEquals("String", CrystalTypeInference.inferType("y", myFixture.file, project))
    }

    fun testInferDestructuredSplatRestArray() {
        myFixture.configureByText("test.cr", "a, *b = [1, \"x\", 2]")
        assertEquals("Array(Int32 | String)", CrystalTypeInference.inferType("b", myFixture.file, project))
    }

    fun testInferDestructuredMismatchStaysUntyped() {
        myFixture.configureByText("test.cr", "x, y = 1, 2, 3")
        assertNull(CrystalTypeInference.inferType("y", myFixture.file, project))
    }

    fun testInferDestructuredTargetAtDeclaration() {
        myFixture.configureByText("test.cr", "x, y = {1, \"s\"}")
        val file = myFixture.file
        assertEquals("Int32", CrystalTypeInference.inferType("x", file.findElementAt(0)!!, project))
        assertEquals("String", CrystalTypeInference.inferType("y", file.findElementAt(3)!!, project))
    }

    fun testInferDestructuredArrayTargetAtDeclaration() {
        myFixture.configureByText("test.cr", "x, y = [1, \"s\"]")
        val file = myFixture.file
        assertEquals("Int32 | String", CrystalTypeInference.inferType("x", file.findElementAt(0)!!, project))
    }

    fun testInferWordArrayLiteral() {
        myFixture.configureByText("test.cr", "x = %w[test fest]")
        val type = CrystalTypeInference.inferType("x", myFixture.file, project)
        assertEquals("Array(String)", type)
    }

    fun testInferEmptyWordArrayLiteral() {
        myFixture.configureByText("test.cr", "x = %w[]")
        val type = CrystalTypeInference.inferType("x", myFixture.file, project)
        assertEquals("Array(String)", type)
    }

    fun testInferInterpolatedWordArrayLiteral() {
        myFixture.configureByText("test.cr", "x = %W[a #{b}]")
        val type = CrystalTypeInference.inferType("x", myFixture.file, project)
        assertEquals("Array(String)", type)
    }

    fun testInferSymbolArrayLiteral() {
        myFixture.configureByText("test.cr", "x = %i[one two]")
        val type = CrystalTypeInference.inferType("x", myFixture.file, project)
        assertEquals("Array(Symbol)", type)
    }

    fun testInferInterpolatedSymbolArrayLiteral() {
        myFixture.configureByText("test.cr", "x = %I[a #{b}]")
        val type = CrystalTypeInference.inferType("x", myFixture.file, project)
        assertEquals("Array(Symbol)", type)
    }

    fun testInferPercentStringLiteral() {
        myFixture.configureByText("test.cr", "x = %q{hello}")
        val type = CrystalTypeInference.inferType("x", myFixture.file, project)
        assertEquals("String", type)
    }

    fun testInferPercentRegexLiteral() {
        myFixture.configureByText("test.cr", "x = %r{a+b}")
        val type = CrystalTypeInference.inferType("x", myFixture.file, project)
        assertEquals("Regex", type)
    }

    fun testInferTernarySameType() {
        myFixture.configureByText("test.cr", "x = true ? 1 : 2")
        val type = CrystalTypeInference.inferType("x", myFixture.file, project)
        assertEquals("Int32", type)
    }

    fun testInferTernaryDifferentTypes() {
        myFixture.configureByText("test.cr", "x = true ? 1 : nil")
        val type = CrystalTypeInference.inferType("x", myFixture.file, project)
        assertEquals("Int32 | Nil", type)
    }

    fun testInferTernaryWithVariableElement() {
        val file = myFixture.configureByText("test.cr", """
a = true ? 1 : 2
puts a
""".trimIndent())
        // Find the variable reference 'a' in 'puts a' (mimics hover context)
        val putsOffset = file.text.indexOf("puts")
        val aOffset = file.text.indexOf("a", putsOffset)
        val elementAtOffset = file.findElementAt(aOffset)
        val type = CrystalTypeInference.inferType("a", elementAtOffset!!, project)
        assertEquals("Int32", type)
    }

    fun testInferMethodReturnTypeFromReturn() {
        myFixture.configureByText("test.cr", """
def sahne(bonbon : String)
  return bonbon
end
ret = sahne "gogo"
""".trimIndent())
        val retOffset = myFixture.file.text.indexOf("ret =")
        val contextElement = myFixture.file.findElementAt(retOffset)
        val type = CrystalTypeInference.inferType("ret", contextElement!!, project)
        assertEquals("String", type)
    }

    fun testInferMethodReturnTypeFromImplicitReturn() {
        myFixture.configureByText("test.cr", """
def bohne(age : Int32)
  7 + age
end
bet = bohne 22
""".trimIndent())
        val betOffset = myFixture.file.text.indexOf("bet =")
        val contextElement = myFixture.file.findElementAt(betOffset)
        val type = CrystalTypeInference.inferType("bet", contextElement!!, project)
        assertEquals("Int32", type)
    }

    // Hermetic fixture of the compiler-imposed primitive chain (Int64 -> Int ->
    // Number) — see CrystalMethodHierarchy.IMPLICIT_PRIMITIVE_SUPERCLASSES. The
    // declarations live in the SAME file because resolution filters to the
    // require-effective source set.
    private fun configureTypeFixture(code: String) {
        myFixture.configureByText(
            "test.cr",
            """
            struct Number
            end
            struct Int
            end
            struct Int64
            end
            struct Float
            end
            struct Float64
            end
            class Env
            end
            $code
            """.trimIndent()
        )
    }

    fun testInferNumberTypedBracketCallEmpty() {
        configureTypeFixture("x = Int64[]")
        // `Int64[]` is the Number#[] class macro with zero arguments — Array(Int64)
        assertEquals("Array(Int64)", CrystalTypeInference.inferType("x", myFixture.file, project))
    }

    fun testInferNumberTypedBracketCallWithElements() {
        configureTypeFixture("x = Int64[1, 2, 3]")
        // Elements are cast to the receiver type, so the result stays Array(Int64)
        assertEquals("Array(Int64)", CrystalTypeInference.inferType("x", myFixture.file, project))
    }

    fun testInferFloatTypedBracketCallEmpty() {
        configureTypeFixture("x = Float64[]")
        assertEquals("Array(Float64)", CrystalTypeInference.inferType("x", myFixture.file, project))
    }

    fun testNonNumberTypedBracketCallStaysUnknown() {
        configureTypeFixture("x = Env[]")
        // `Env#[]` requires a key argument in real Crystal; a type object like Env
        // with a Number-unrelated family gets no bracket-call typing.
        assertEquals("Unknown", CrystalTypeInference.inferType("x", myFixture.file, project))
    }

    fun testUnknownVariableTypedBracketCallStaysUnknown() {
        configureTypeFixture("y = not_resolvable()\nx = y[]")
        assertEquals("Unknown", CrystalTypeInference.inferType("x", myFixture.file, project))
    }

    // Hermetic Slice/StaticArray declarations: the bracket-call gates match the
    // exact top-level names, so local stand-ins exercise the same path the
    // stdlib declarations take through the require-effective source set.
    private fun configureSliceFixture(code: String) {
        myFixture.configureByText(
            "test.cr",
            """
            class Slice
            end
            class StaticArray
            end
            $code
            """.trimIndent()
        )
    }

    fun testInferSliceBracketCallHomogeneous() {
        configureSliceFixture("x = Slice[1, 2]")
        assertEquals("Slice(Int32)", CrystalTypeInference.inferType("x", myFixture.file, project))
    }

    fun testInferSliceBracketCallMixedSortsUnion() {
        configureSliceFixture("x = Slice[1, \"a\"]")
        assertEquals("Slice(Int32 | String)", CrystalTypeInference.inferType("x", myFixture.file, project))
        configureSliceFixture("x = Slice[\"a\", 1]")
        assertEquals("Slice(Int32 | String)", CrystalTypeInference.inferType("x", myFixture.file, project))
    }

    fun testInferStaticArrayBracketCallIncludesLength() {
        configureSliceFixture("x = StaticArray[1, 2]")
        assertEquals("StaticArray(Int32, 2)", CrystalTypeInference.inferType("x", myFixture.file, project))
        configureSliceFixture("x = StaticArray[\"a\", 1]")
        assertEquals("StaticArray(Int32 | String, 2)", CrystalTypeInference.inferType("x", myFixture.file, project))
    }

    fun testSliceReadOnlyOptionExcludedFromElements() {
        configureSliceFixture("x = Slice[1, 2, read_only: true]")
        assertEquals("Slice(Int32)", CrystalTypeInference.inferType("x", myFixture.file, project))
    }

    fun testEmptySliceFamilyStaysUnknown() {
        configureSliceFixture("x = Slice[]")
        assertEquals("Unknown", CrystalTypeInference.inferType("x", myFixture.file, project))
        configureSliceFixture("x = StaticArray[]")
        assertEquals("Unknown", CrystalTypeInference.inferType("x", myFixture.file, project))
    }

    fun testSliceSplatArgumentStaysUnknown() {
        configureSliceFixture("xs = {1, 2}\nx = Slice[*xs]")
        assertEquals("Unknown", CrystalTypeInference.inferType("x", myFixture.file, project))
    }

    fun testStaticArrayNamedArgumentStaysUnknown() {
        configureSliceFixture("x = StaticArray[1, read_only: true]")
        assertEquals("Unknown", CrystalTypeInference.inferType("x", myFixture.file, project))
    }

    fun testSliceIndexReadKeepsElementType() {
        configureSliceFixture("x = Slice[1]\ny = x[0]")
        assertEquals("Int32", CrystalTypeInference.inferType("y", myFixture.file, project))
    }

    fun testStringIndexOverloadsDistinguishCharAndSubstring() {
        myFixture.configureByText(
            "test.cr",
            """
                s = "hello"
                c_int = s[0]
                c_char = s['e']
                sub_re = s[/l+/]
                sub_str = s["el"]
                sub_opt = s[/l+/]?
                sub_range = s[0..2]
                sub_pair = s[0, 2]
            """.trimIndent()
        )
        assertEquals("Char", CrystalTypeInference.inferType("c_int", myFixture.file, project))
        assertEquals("Char", CrystalTypeInference.inferType("c_char", myFixture.file, project))
        assertEquals("String", CrystalTypeInference.inferType("sub_re", myFixture.file, project))
        assertEquals("String", CrystalTypeInference.inferType("sub_str", myFixture.file, project))
        assertEquals("String | Nil", CrystalTypeInference.inferType("sub_opt", myFixture.file, project))
        assertEquals("String", CrystalTypeInference.inferType("sub_range", myFixture.file, project))
        assertEquals("String", CrystalTypeInference.inferType("sub_pair", myFixture.file, project))
    }

    fun testRangeAndMultiArgIndexUseAnnotatedOverloadBeforeContainerFastPaths() {
        configureSliceFixture(
            """
                class SliceView
                end
                class CustomBuf
                  def [](range : Range) : SliceView
                    SliceView.new
                  end
                end
                class PlainBuf
                end
                sl = Slice[1, 2, 3]
                sl_range = sl[0..1]
                sl_pair = sl[0, 2]
                sa = StaticArray[1, 2, 3]
                sa_range = sa[0..1]
                cb = CustomBuf.new
                cb_range = cb[0..1]
                pb = PlainBuf.new
                pb_range = pb[0..1]
            """.trimIndent()
        )
        assertEquals("Slice(Int32)", CrystalTypeInference.inferType("sl_range", myFixture.file, project))
        assertEquals("Slice(Int32)", CrystalTypeInference.inferType("sl_pair", myFixture.file, project))
        assertEquals("Unknown", CrystalTypeInference.inferType("sa_range", myFixture.file, project))
        assertEquals("SliceView", CrystalTypeInference.inferType("cb_range", myFixture.file, project))
        assertEquals("Unknown", CrystalTypeInference.inferType("pb_range", myFixture.file, project))
    }

    fun testOutOfBoundsTupleLiteralIndexStaysUnknown() {
        myFixture.configureByText(
            "test.cr",
            """
                t = {1, "hi"}
                ok = t[1]
                oob = t[5]
                neg_oob = t[-3]
            """.trimIndent()
        )
        assertEquals("String", CrystalTypeInference.inferType("ok", myFixture.file, project))
        assertEquals("Unknown", CrystalTypeInference.inferType("oob", myFixture.file, project))
        assertEquals("Unknown", CrystalTypeInference.inferType("neg_oob", myFixture.file, project))
    }

    fun testCompoundIndexedAssignmentInference() {
        myFixture.configureByText(
            "test.cr",
            """
                arr = [1, 2]
                inc = (arr[0] += 3)
                inc_direct = arr[0] += 3
                h = {"a" => 1}
                or_val = (h["b"] ||= 2)
                and_val = (h["a"] &&= 3)
                rescued = (arr[0] += 1 rescue "err")
                guarded = (arr[0] += 1 if true)
            """.trimIndent()
        )
        assertEquals("Int32", CrystalTypeInference.inferType("inc", myFixture.file, project))
        assertEquals("Int32", CrystalTypeInference.inferType("inc_direct", myFixture.file, project))
        assertEquals("Int32", CrystalTypeInference.inferType("or_val", myFixture.file, project))
        assertEquals("Int32 | Nil", CrystalTypeInference.inferType("and_val", myFixture.file, project))
        assertEquals("Int32 | String", CrystalTypeInference.inferType("rescued", myFixture.file, project))
        assertEquals("Int32 | Nil", CrystalTypeInference.inferType("guarded", myFixture.file, project))
    }
}
