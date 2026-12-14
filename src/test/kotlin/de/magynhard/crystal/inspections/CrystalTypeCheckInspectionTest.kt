package de.magynhard.crystal.inspections

import com.intellij.testFramework.fixtures.BasePlatformTestCase
import de.magynhard.crystal.installSyntheticStdlib

class CrystalTypeCheckInspectionTest : BasePlatformTestCase() {

    override fun setUp() {
        super.setUp()
        installSyntheticStdlib(project, myFixture, testRootDisposable)
        myFixture.enableInspections(CrystalTypeCheckInspection::class.java)
    }

    // ==================== Basic Type Mismatches ====================

    fun testIntLiteralWhereStringExpected() {
        myFixture.configureByText("test.cr", """
            def greet(name : String)
            end
            greet(<error descr="Type mismatch: expected 'String', got 'Int32'">123</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testStringLiteralWhereIntExpected() {
        myFixture.configureByText("test.cr", """
            def add(x : Int32)
            end
            add(<error descr="Type mismatch: expected 'Int32', got 'String'">"hello"</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBoolWhereStringExpected() {
        myFixture.configureByText("test.cr", """
            def greet(name : String)
            end
            greet(<error descr="Type mismatch: expected 'String', got 'Bool'">true</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testLiteralMatchesAnnotation() {
        myFixture.configureByText("test.cr", """
            def add(x : Int32)
            end
            add(42)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testKeywordNamedArgsDoNotBindToPositionalParameters() {
        myFixture.configureByText("test.cr", """
            def flexible(value : String = "", **kwargs)
            end
            flexible(for: 1)
            flexible for: 1
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testStringLiteralMatchesString() {
        myFixture.configureByText("test.cr", """
            def greet(name : String)
            end
            greet("world")
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Nil and Nilable ====================

    fun testNilWhereNonNilExpected() {
        myFixture.configureByText("test.cr", """
            def add(x : Int32)
            end
            add(<error descr="Type mismatch: expected 'Int32', got 'Nil'">nil</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testNilWhereNilableExpected() {
        myFixture.configureByText("test.cr", """
            def maybe(x : Int32?)
            end
            maybe(nil)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testNilWhereUnionWithNilExpected() {
        myFixture.configureByText("test.cr", """
            def maybe(x : Int32 | Nil)
            end
            maybe(nil)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Union Types ====================

    fun testUnionAcceptsMember() {
        myFixture.configureByText("test.cr", """
            def flex(x : Int32 | String)
            end
            flex("hello")
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testUnionRejectsMismatch() {
        myFixture.configureByText("test.cr", """
            def flex(x : Int32 | String)
            end
            flex(<error descr="Type mismatch: expected 'Int32 | String', got 'Bool'">true</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== No Annotation → No Check ====================

    fun testNoAnnotationNoError() {
        myFixture.configureByText("test.cr", """
            def duck(x)
            end
            duck(123)
            duck("anything")
            duck(true)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Overloads ====================

    fun testOverloadCompatible() {
        myFixture.configureByText("test.cr", """
            def process(x : Int32)
            end
            def process(x : String)
            end
            process("hello")
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testAllOverloadsIncompatible() {
        myFixture.configureByText("test.cr", """
            def process(x : Int32)
            end
            def process(x : String)
            end
            process(<error descr="Type mismatch: expected 'Int32' or 'String', got 'Bool'">true</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Numeric Autocasting ====================

    fun testUnsuffixedIntToInt64Autocast() {
        myFixture.configureByText("test.cr", """
            def big(x : Int64)
            end
            big(123)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testUnsuffixedIntToFloat64Autocast() {
        myFixture.configureByText("test.cr", """
            def calc(x : Float64)
            end
            calc(42)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testUnsuffixedRadixIntegersAutocastToFloatAndWiderIntegers() {
        myFixture.configureByText("test.cr", """
            def float_value(x : Float64)
            end
            def wide_value(x : Int64)
            end
            float_value(0xff)
            float_value(0o77)
            float_value(0b1010)
            wide_value(0xff)
            wide_value(0o77)
            wide_value(0b1010)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testSuffixedRadixIntegerDoesNotUseUnsuffixedFloatAutocast() {
        myFixture.configureByText("test.cr", """
            def float_value(x : Float64)
            end
            float_value(<error descr="Type mismatch: expected 'Float64', got 'Int64'">0xff_i64</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testSuffixedIntMatchesExactType() {
        myFixture.configureByText("test.cr", """
            def big(x : Int64)
            end
            big(123_i64)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testSuffixedIntAutocastToLarger() {
        myFixture.configureByText("test.cr", """
            def big(x : Int64)
            end
            big(123_i32)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testFloat32ToFloat64Autocast() {
        myFixture.configureByText("test.cr", """
            def calc(x : Float64)
            end
            calc(1.5_f32)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Multiple Parameters ====================

    fun testMultipleParamsSecondMismatch() {
        myFixture.configureByText("test.cr", """
            def pair(a : Int32, b : String)
            end
            pair(1, <error descr="Type mismatch: expected 'String', got 'Int32'">2</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Unknown Type → No Error ====================

    fun testUnknownTypeNoError() {
        myFixture.configureByText("test.cr", """
            def process(x : MyCustomClass)
            end
            process(123)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Splat Parameters ====================

    fun testSplatParameterSkipped() {
        myFixture.configureByText("test.cr", """
            def variadic(*args)
            end
            variadic(1, "hello", true)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testAnnotatedStorageSplatIsMatchedAsSplat() {
        myFixture.configureByText("test.cr", """
            annotation Tagged
            end
            def foo(@[Tagged] *@values : Int32)
            end
            foo("two")
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Default Values ====================

    fun testFewerArgsThanParamsWithDefaults() {
        myFixture.configureByText("test.cr", """
            def greet(name : String, greeting : String = "Hello")
            end
            greet("World")
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testConstructorNamedArgumentMatchesInstanceVariableParameter() {
        myFixture.configureByText("test.cr", """
            class Boo
              def initialize(@age : Int32)
              end
            end

            Boo.new age: <error descr="Type mismatch: expected 'Int32', got 'String'">"some string"</error>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testConstructorNamedArgumentMatchesExternalStorageParameter() {
        myFixture.configureByText("test.cr", """
            class Boo
              def initialize(public_age @age : Int32)
              end
            end

            Boo.new public_age: <error descr="Type mismatch: expected 'Int32', got 'String'">"some string"</error>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testExternalStorageLocalIsNotMistakenForBareCall() {
        myFixture.configureByText("test.cr", """
            def count(value : String)
            end

            def calculate(label @count : Int32)
              count + 87
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Record macro type checking ====================

    fun testRecordNewWithCorrectTypes() {
        myFixture.configureByText("test.cr", """
            record Config, host : String, port : Int32 = 80, ssl : Bool = false
            Config.new(host: "localhost", port: 8080, ssl: true)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRecordNewWithStringTypeMismatch() {
        myFixture.configureByText("test.cr", """
            record Config, host : String, port : Int32 = 80
            Config.new(host: <error descr="Type mismatch: expected 'String', got 'Int32'">123</error>, port: 8080)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRecordNewWithIntTypeMismatch() {
        myFixture.configureByText("test.cr", """
            record Config, host : String, port : Int32 = 80
            Config.new(host: "localhost", port: <error descr="Type mismatch: expected 'Int32', got 'String'">"wrong"</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRecordNewWithPositionalArgsCorrectTypes() {
        myFixture.configureByText("test.cr", """
            record Config, host : String, port : Int32
            Config.new("localhost", 8080)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRecordNewWithPositionalArgsTypeMismatch() {
        myFixture.configureByText("test.cr", """
            record Config, host : String, port : Int32
            Config.new(<error descr="Type mismatch: expected 'String', got 'Int32'">123</error>, 8080)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRecordKeywordFieldTypeIsChecked() {
        // The `end` field name is a keyword token; its type annotation must
        // still participate in positional argument type checking.
        myFixture.configureByText("test.cr", """
            record Span, start : Int32, end : Int32
            Span.new(1, <error descr="Type mismatch: expected 'Int32', got 'String'">"wrong"</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRecordNewBareDotCallWithCorrectTypes() {
        myFixture.configureByText("test.cr", """
            record Config, host : String, port : Int32 = 80, ssl : Bool = false
            Config.new host: "localhost", port: 8080, ssl: true
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRecordNewBareDotCallWithStringTypeMismatch() {
        myFixture.configureByText("test.cr", """
            record Config, host : String, port : Int32 = 80
            Config.new host: <error descr="Type mismatch: expected 'String', got 'Int32'">123</error>, port: 8080
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Bare DOT-call type checking ====================

    fun testBareDotCallTypeMismatch() {
        myFixture.configureByText("test.cr", """
            def hika(name : String)
            end
            class Foo
              def self.bar(x : String)
              end
            end
            puts Foo.bar <error descr="Type mismatch: expected 'String', got 'Int32'">123</error>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBareDotCallCorrectType() {
        myFixture.configureByText("test.cr", """
            def hika(name : String)
            end
            class Foo
              def self.bar(x : String)
              end
            end
            puts Foo.bar "hello"
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Scalar Literal Inference (Regression Guards) ====================

    fun testIntLiteralWhereStringExpectedStillWorks() {
        myFixture.configureByText("test.cr", """
            def greet(name : String)
            end
            greet(<error descr="Type mismatch: expected 'String', got 'Int32'">123</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testStringLiteralWhereStringExpectedNoError() {
        myFixture.configureByText("test.cr", """
            def greet(name : String)
            end
            greet("hello")
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testNilLiteralWhereNilableExpectedNoError() {
        myFixture.configureByText("test.cr", """
            def greet(name : String?)
            end
            greet(nil)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Bare DOT-call type checking ====================

    fun testBareDotCallAfterMethodCallTypeMismatch() {
        myFixture.configureByText("test.cr", """
            class RvmCli
              class Tools
                def self.hello(name : String)
                end
              end
            end
            puts RvmCli::Tools.hello <error descr="Type mismatch: expected 'String', got 'Int32'">123</error>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Trivial Expression Types ====================

    fun testRegexLiteralMatchesRegexType() {
        myFixture.configureByText("test.cr", """
            def foo(r : Regex)
            end
            foo(/pattern/)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRegexLiteralMismatchString() {
        myFixture.configureByText("test.cr", """
            def foo(s : String)
            end
            foo(<error descr="Type mismatch: expected 'String', got 'Regex'">/pattern/</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testCommandExpressionMatchesStringType() {
        myFixture.configureByText("test.cr", """
            def foo(s : String)
            end
            foo(`ls`)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testCommandExpressionMismatchInt() {
        myFixture.configureByText("test.cr", """
            def foo(n : Int32)
            end
            foo(<error descr="Type mismatch: expected 'Int32', got 'String'">`ls`</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Macro context (v13) ====================

    fun testMacroInterpolationCallNotTypeChecked() {
        // Catalyst shape: top-level {{ run("…") }} must resolve to the builtin
        // macro run(filename, *args) — NOT to Catalyst::CLI.run(Array(String)).
        myFixture.configureByText("test.cr", """
            module Catalyst
              class CLI
                def self.run(args : Array(String)) : Int32
                  0
                end
              end
            end

            {{ run("../scripts/generate_rules_require.cr") }}
        """.trimIndent())
        val highlights = myFixture.doHighlighting()
        assertFalse(
            "Macro-context call must not be type-checked against ordinary methods",
            highlights.any { it.description?.contains("Type mismatch") == true
                || it.description?.contains("Missing required argument") == true
                || it.description?.contains("Too many arguments") == true })
    }

    fun testQualifiedMethodCallTypeMismatchStillReported() {
        myFixture.configureByText("test.cr", """
            module Catalyst
              class CLI
                def self.run(args : Array(String)) : Int32
                  0
                end
              end
            end

            Catalyst::CLI.run(<error descr="Type mismatch: expected 'Array(String)', got 'String'">"str"</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testHeredocLiteralMatchesStringType() {
        myFixture.configureByText("test.cr", """
            def foo(s : String)
            end
            foo(<<-HEREDOC
            hello
            HEREDOC
            )
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testHeredocLiteralMismatchInt() {
        myFixture.configureByText("test.cr", """
            def foo(n : Int32)
            end
            foo(<error descr="Type mismatch: expected 'Int32', got 'String'"><<-HEREDOC</error>
            hello
            HEREDOC
            )
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testSizeofExpressionMatchesInt32Type() {
        myFixture.configureByText("test.cr", """
            def foo(n : Int32)
            end
            foo(sizeof(Int32))
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testSizeofExpressionMismatchString() {
        myFixture.configureByText("test.cr", """
            def foo(s : String)
            end
            foo(<error descr="Type mismatch: expected 'String', got 'Int32'">sizeof(Int32)</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Array Literal Inference ====================

    fun testArrayLiteralOfTypeAnnotation() {
        myFixture.configureByText("test.cr", """
            def foo(a : Array(Int32))
            end
            foo([] of Int32)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArrayLiteralHomogeneousNoError() {
        myFixture.configureByText("test.cr", """
            def foo(a : Array(Int32))
            end
            foo([1, 2, 3])
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArrayLiteralHeterogeneousNoError() {
        myFixture.configureByText("test.cr", """
            def foo(a : Array(Int32 | String))
            end
            foo([1, "hi"])
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArrayLiteralTypeMismatch() {
        myFixture.configureByText("test.cr", """
            def foo(a : Array(Int32))
            end
            foo(<error descr="Type mismatch: expected 'Array(Int32)', got 'Array(String)'">["hello"]</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArrayLiteralWhereStringExpected() {
        myFixture.configureByText("test.cr", """
            def foo(s : String)
            end
            foo(<error descr="Type mismatch: expected 'String', got 'Array(Int32)'">[1, 2]</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Hash Literal Inference ====================

    fun testHashLiteralOfTypeAnnotation() {
        myFixture.configureByText("test.cr", """
            def foo(h : Hash(String, Int32))
            end
            foo({} of String => Int32)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // {a: 1} is a NamedTuple literal in crystal — it does NOT satisfy Hash(Symbol, Int32).
    fun testNamedTupleLiteralAgainstHashParameterIsReported() {
        myFixture.configureByText("test.cr", """
            def foo(h : Hash(Symbol, Int32))
            end
            foo(<error descr="Type mismatch: expected 'Hash(Symbol, Int32)', got 'NamedTuple(a: Int32)'">{a: 1}</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testHashLiteralArrowNoError() {
        myFixture.configureByText("test.cr", """
            def foo(h : Hash(String, Int32))
            end
            foo({"a" => 1})
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testHashLiteralTypeMismatch() {
        myFixture.configureByText("test.cr", """
            def foo(h : Hash(String, Int32))
            end
            foo(<error descr="Type mismatch: expected 'Hash(String, Int32)', got 'Hash(String, String)'">{"a" => "b"}</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testHashLiteralWhereStringExpected() {
        myFixture.configureByText("test.cr", """
            def foo(s : String)
            end
            foo(<error descr="Type mismatch: expected 'String', got 'NamedTuple(a: Int32)'">{a: 1}</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Tuple Literal Inference ====================

    fun testTupleLiteralNoError() {
        myFixture.configureByText("test.cr", """
            def foo(t : Tuple(Int32, String))
            end
            foo({1, "hi"})
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testTupleLiteralTypeMismatch() {
        myFixture.configureByText("test.cr", """
            def foo(t : Tuple(Int32, String))
            end
            foo(<error descr="Type mismatch: expected 'Tuple(Int32, String)', got 'Tuple(String, Int32)'">{"hi", 1}</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testTupleLiteralWhereStringExpected() {
        myFixture.configureByText("test.cr", """
            def foo(s : String)
            end
            foo(<error descr="Type mismatch: expected 'String', got 'Tuple(Int32, Int32)'">{1, 2}</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Control-Flow Union Inference ====================

    fun testTernaryExpressionType() {
        myFixture.configureByText("test.cr", """
            def foo(n : Int32?)
            end
            foo(true ? 1 : nil)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Operator Result Type Inference ====================

    fun testIntegerAdditionType() {
        myFixture.configureByText("test.cr", """
            def foo(n : Int32)
            end
            foo(1 + 2)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testComparisonType() {
        myFixture.configureByText("test.cr", """
            def foo(b : Bool)
            end
            foo(1 == 2)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testStringConcatType() {
        myFixture.configureByText("test.cr", """
            def foo(s : String)
            end
            foo("a" + "b")
        """.trimIndent())
        myFixture.checkHighlighting()
    }
    // ==================== Shared-resolver migration (no name-only fallback) ====================

    fun testSplatTupleCallOnGenericStructIsClean() {
        myFixture.configureByText("test.cr", """
            struct Event(*Args)
              @args : Tuple(*Args)

              def initialize(*args : *Args)
                @args = args
              end

              def call(handler : Proc(*Args, Nil))
                handler.call(*@args)
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testLowercaseReceiverWithKnownTypeReportsRealMismatch() {
        myFixture.configureByText("test.cr", """
            class Handler
              def call(payload : Int32)
              end
            end

            h = Handler.new
            h.call(<error descr="Type mismatch: expected 'Int32', got 'String'">"not an int"</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testUnknownLowercaseReceiverStaysSilentDespiteNameCollisions() {
        myFixture.configureByText("test.cr", """
            class Handler
              def call(payload : Int32)
              end
            end

            mystery.call("whatever")
        """.trimIndent())
        // `mystery` has no assignment evidence: resolution is suppressed and the
        // inspection must stay silent instead of falling back to name-only lookup.
        myFixture.checkHighlighting()
    }
    // ==================== Require-graph visibility for unqualified calls ====================

    fun testTypeCheckAgainstUnrequiredFileStaysSilent() {
        myFixture.addFileToProject("mylib.cr", "def shout(x : String)\nend")
        myFixture.configureByText("main.cr", "shout(123)")
        // crystal: undefined method — must not report Int32/String mismatch.
        myFixture.checkHighlighting()
    }

    fun testTypeCheckAgainstRequiredFileStillReportsMismatch() {
        myFixture.addFileToProject("mylib.cr", "def shout(x : String)\nend")
        myFixture.configureByText("main.cr", """
            require "./mylib"

            shout(<error descr="Type mismatch: expected 'String', got 'Int32'">123</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }
    // ==================== NamedTuple literal vs {k: T} parameter notation ====================

    fun testNamedTupleLiteralMatchesBraceTupleParameter() {
        myFixture.configureByText("test.cr", """
            def greet(user : {name: String, title: String})
              puts "Hello, #{"x"}!"
            end

            greet({name: "Smith", title: "Dr."})
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testNamedTupleLiteralWithWrongValueTypesIsReported() {
        myFixture.configureByText("test.cr", """
            def greet(user : {name: String, title: String})
              puts "Hello"
            end

            greet(<error descr="Type mismatch: expected '{name: String, title: String}', got 'NamedTuple(name: Int32, title: Int32)'">{name: 1, title: 2}</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }
    // ==================== Splat / double-splat expansion ====================

    fun testTupleSplatExpansionMatchesParameters() {
        myFixture.configureByText("test.cr", """
            def add(a : Int32, b : Int32, c : Int32) : Int32
              a + b + c
            end

            args = {1, 2, 3}
            result = add(*args)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testTupleSplatElementMismatchIsReported() {
        myFixture.configureByText("test.cr", """
            def add(a : Int32, b : Int32, c : Int32) : Int32
              a + b + c
            end

            args = {1, 2, 3}
            result = add(*<error descr="Type mismatch: expected 'Int32', got 'String'">args</error>)
        """.trimIndent().replace("{1, 2, 3}", "{1, \"x\", 3}"))
        myFixture.checkHighlighting()
    }

    fun testDoubleSplatExpansionMatchesNamedParameters() {
        myFixture.configureByText("test.cr", """
            def setup(host : String, port : Int32)
            end

            options = {host: "localhost", port: 8080}
            setup(**options)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testDoubleSplatValueMismatchIsReported() {
        myFixture.configureByText("test.cr", """
            def setup(host : String, port : Int32)
            end

            options = {host: 8080, port: 8080}
            setup(**<error descr="Type mismatch: expected 'String', got 'Int32'">options</error>)
        """.trimIndent())
        // The host slot's value type (Int32) mismatches its named parameter.
        myFixture.checkHighlighting()
    }

    fun testDotCallWithTupleSplatIsClean() {
        myFixture.configureByText("test.cr", """
            class Calc
              def add(a : Int32, b : Int32, c : Int32) : Int32
                a + b + c
              end
            end

            calc = Calc.new
            args = {1, 2, 3}
            calc.add(*args)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRestParameterAbsorbsExpandedTuple() {
        myFixture.configureByText("test.cr", """
            def g(a : Int32, *rest)
              a
            end

            values = {1, 2, 3}
            g(*values)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testNonTupleSplatStaysSilent() {
        myFixture.configureByText("test.cr", """
            def f(x : Int32)
              x
            end

            f(*"not a tuple")
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testTrailingBareTailArgumentIsTypeChecked() {
        myFixture.configureByText("test.cr", """
            def take(x : Int32, y : Int32)
            end
            take((1), <error descr="Type mismatch: expected 'Int32', got 'String'">"s"</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Bare `new` with leading array ====================

    fun testBareNewWithLeadingArrayUsesInitializeOverload() {
        // ast.cr: `def self.new(name : String, ...)` calls `new [name], global`.
        // The receiver-less `new` resolves to the implicit constructor
        // (`initialize(@names : Array, ...)`), not to the `self.new` overloads.
        myFixture.configureByText("test.cr", """
            class DocPath
              def initialize(@names : Array(String), @global : Bool = false)
              end
              def self.new(name : String, global = false)
                new [name], global
              end
              def self.new(name1 : String, name2 : String, global = false)
                new [name1, name2], global
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBareNewWithGenuineMismatchStillReports() {
        // The constructor pool must not swallow real mismatches: `123` fits
        // neither `self.new(name : String, ...)` nor `initialize(@names : Array, ...)`.
        myFixture.configureByText("test.cr", """
            class DocPath
              def initialize(@names : Array(String), @global : Bool = false)
              end
              def self.new(name : String, global = false)
                new <error descr="Type mismatch: expected 'String' or 'Array(String)', got 'Int32'">123</error>, global
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testAstCrPathForwardingNewHasNoMismatch() {
        // Real-file canary for ast.cr (`Path.new [name], global`): extracts the
        // `Path` class region up to the second `def self.new` from the installed
        // compiler sources, preserving the exact annotations (bare `@names : Array`).
        // Skips gracefully when no local Crystal distribution is found.
        val ast = findCompilerFile("compiler/crystal/syntax/ast.cr") ?: return
        val region = extractPathRegion(ast.readLines()) ?: return
        // The region ends after the second `def self.new`; close the class and
        // the module wrapper around it. The `ASTNode` superclass is stubbed so
        // the constructor-hierarchy traversal completes exactly as in the real
        // project, where `ASTNode` is declared in the same file.
        myFixture.configureByText(
            "ast_path_region.cr",
            "module Crystal\nclass ASTNode\nend\n$region\nend\nend\n",
        )
        myFixture.checkHighlighting()
    }

    fun testArrayElementIndexIsNotMismatchedAgainstElementParameter() {
        // crystalline's broken_source_fixer.cr: `line = lines[line_index]`
        // extracts a String element, so passing it to a String parameter must
        // not report a mismatch against the Array(String) receiver type.
        myFixture.configureByText("test.cr", """
            def self.line_keyword(line : String) : String?
            end

            def self.line_indent(line : String) : Int32?
            end

            def self.balance!(lines : Array(String))
              line_index = 0
              while line_index < lines.size
                line = lines[line_index]
                line_keyword(line)
                line_indent(line)
                line_index += 1
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testNilableGenericReturnIndexIsNotMismatchedAgainstElementParameter() {
        // crystalline's lightweight/query.cr: `parts` comes from a method whose
        // return annotation is `Array(String)?`; `parts[0]`/`parts[1]` must
        // resolve to the String element, not the nilable Array receiver.
        myFixture.configureByText("test.cr", """
            def self.resolve_type_name_deep(type_name : String) : String?
            end

            def self.parts_of(name : String) : Array(String)?
            end

            def self.resolve_deep(name : String)
              if (parts = parts_of(name)) && parts.size == 2
                resolve_type_name_deep(parts[0])
                resolve_type_name_deep(parts[1])
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    private fun findCompilerFile(name: String): java.io.File? =
        listOf("/usr/lib/crystal", "/usr/local/lib/crystal", "/opt/crystal/lib/crystal")
            .map { java.io.File(it, name) }
            .firstOrNull { it.isFile }

    private fun extractPathRegion(lines: List<String>): String? {
        val region = mutableListOf<String>()
        var inRegion = false
        var defDepth = 0
        var selfNewSeen = 0
        for (line in lines) {
            if (!inRegion) {
                if (line.trim() == "class Path < ASTNode") inRegion = true else continue
            }
            region.add(line)
            val trimmed = line.trim()
            if (trimmed.startsWith("def ")) {
                defDepth++
                if (trimmed.startsWith("def self.new")) selfNewSeen++
            } else if (trimmed == "end") {
                defDepth--
                if (selfNewSeen >= 2 && defDepth == 0) return region.joinToString("\n")
            }
        }
        return null
    }

    // ==================== Bracket calls (`Foo[]`, `Foo[1]`) ====================

    fun testBracketCallTypeMismatchIsReported() {
        myFixture.configureByText("test.cr", """
            class Foo
              def self.[](x : Int32)
                x
              end
            end
            Foo[<error descr="Type mismatch: expected 'Int32', got 'String'">"a"</error>]
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBracketCallMatchingTypeStaysClean() {
        myFixture.configureByText("test.cr", """
            class Foo
              def self.[](x : Int32)
                x
              end
            end
            Foo[1]
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBracketCallMacroBackedStaysClean() {
        myFixture.configureByText("test.cr", """
            Int64[1]
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBracketCallUnknownReceiverStaysClean() {
        myFixture.configureByText("test.cr", """
            Nope["a"]
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBracketCallInstanceReceiverStaysClean() {
        myFixture.configureByText("test.cr", """
            arr = [1, 2, 3]
            arr["a"]
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBracketCallOverloadAcceptsMatching() {
        myFixture.configureByText("test.cr", """
            class Foo
              def self.[](x : Int32)
                x
              end
              def self.[](x : String)
                x
              end
            end
            Foo["a"]
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Lib fun calls ====================

    fun testLibFunTypeMismatchIsReported() {
        myFixture.configureByText("test.cr", """
            lib TestLib
              fun add(a : Int32, b : Int32) : Int32
            end
            TestLib.add(1, <error descr="Type mismatch: expected 'Int32', got 'String'">"x"</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testLibFunMatchingTypesStayClean() {
        myFixture.configureByText("test.cr", """
            lib TestLib
              fun add(a : Int32, b : Int32) : Int32
            end
            TestLib.add(1, 2)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testLibFunStringToCharPointerStaysClean() {
        myFixture.configureByText("test.cr", """
            lib LibC
              alias Char = UInt8
              fun getenv(name : Char*) : Char*
            end
            LibC.getenv("hello")
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testLibFunStringToCharPointerWithoutAliasIsReported() {
        myFixture.configureByText("test.cr", """
            lib TestLib
              fun getenv(name : Char*) : Char*
            end
            TestLib.getenv(<error descr="Type mismatch: expected 'Char*', got 'String'">"hello"</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testLibFunNilToPointerStaysClean() {
        myFixture.configureByText("test.cr", """
            lib TestLib
              fun foo(x : Int32*) : Int32
            end
            TestLib.foo(nil)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testLibFunNilToNonPointerIsReported() {
        myFixture.configureByText("test.cr", """
            lib TestLib
              fun add(a : Int32, b : Int32) : Int32
            end
            TestLib.add(<error descr="Type mismatch: expected 'Int32', got 'Nil'">nil</error>, 2)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testLibFunUnnamedTypeMismatchIsReported() {
        myFixture.configureByText("test.cr", """
            lib TestLib
              fun pack(Int32, Int32)
            end
            TestLib.pack(1, <error descr="Type mismatch: expected 'Int32', got 'String'">"x"</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testLibFunVariadicPrefixIsChecked() {
        myFixture.configureByText("test.cr", """
            lib TestLib
              fun flex(x : Int32, ...)
            end
            TestLib.flex(<error descr="Type mismatch: expected 'Int32', got 'String'">"x"</error>)
            TestLib.flex(1, "anything", :whatever)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testLibFunUnknownStaysClean() {
        myFixture.configureByText("test.cr", """
            Nope.add("x")
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Chained calls ====================

    fun testChainedCallTypeMismatchIsReported() {
        myFixture.configureByText("test.cr", """
            class Response
              def status(code : Symbol) : Response
                self
              end
              def json(payload : String)
              end
            end
            env = Response.new
            env.status(:not_found).json(<error descr="Type mismatch: expected 'String', got 'Int32'">42</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testChainedCallMatchingTypeStaysClean() {
        myFixture.configureByText("test.cr", """
            class Response
              def status(code : Symbol) : Response
                self
              end
              def json(payload : String)
              end
            end
            env = Response.new
            env.status(:not_found).json("ok")
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Partial same-type pools ====================

    fun testPartialPoolSuppressesTypeMismatch() {
        myFixture.addFileToProject("base.cr", """
            struct Widget
              private def run(vars : Int32, owner, name, info, freeze_type = true)
              end
              private def run(vars : Int32, owner, name, type, location = nil, freeze_type = true)
              end
            end
        """.trimIndent())
        myFixture.addFileToProject("requires.cr", """
            require "./base"
        """.trimIndent())
        myFixture.addFileToProject("main.cr", """
            require "./requires"
            require "./ext/*"
        """.trimIndent())
        myFixture.configureByText("ext.cr", """
            struct Widget
              private def run(vars : Int32, owner, name, info, freeze_type = true)
                run("s", owner, name, info, freeze_type: freeze_type, location: 1)
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testCompletePoolStillReportsTypeMismatch() {
        myFixture.addFileToProject("base.cr", """
            struct Widget
              private def run(vars : Int32, owner, name, info, freeze_type = true)
              end
              private def run(vars : Int32, owner, name, type, location = nil, freeze_type = true)
              end
            end
        """.trimIndent())
        myFixture.configureByText("test.cr", """
            require "./base"

            struct Widget
              private def run(vars : Int32, owner, name, info, freeze_type = true)
                run(<error descr="Type mismatch: expected 'Int32', got 'String'">"s"</error>, owner, name, info, freeze_type: freeze_type, location: 1)
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Complete-call overload evaluation ====================

    fun testCompleteCallRejectsSplitOverloadMismatch() {
        myFixture.configureByText("test.cr", """
            def pair(a : Int32, b : String)
            end

            def pair(a : String, b : Int32)
            end

            pair(1, <error descr="Type mismatch: expected 'String', got 'Int32'">2</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testCompleteCallAcceptsSingleMatchingOverload() {
        myFixture.configureByText("test.cr", """
            def pair(a : Int32, b : String)
            end

            def pair(a : String, b : Int32)
            end

            pair("ok", 2)
            pair(1, "ok")
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testCompleteCallRejectsGenericConstructorSplitOverload() {
        myFixture.configureByText("test.cr", """
            class Box(T)
              def initialize(initial_capacity : Int32 = 0)
              end

              def initialize(size : Int32, value : T)
              end

              def initialize(items : Array(T))
              end
            end

            Box(Int32).new(<error descr="Type mismatch: expected 'Int32', got 'Array(Int32)'">[1]</error>, 2)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testCompleteCallRejectsNamedAndSplatSplitOverload() {
        myFixture.configureByText("test.cr", """
            def cfg(host : String, port : Int32)
            end

            def cfg(host : Int32, port : String)
            end

            cfg(host: "localhost", port: <error descr="Type mismatch: expected 'Int32', got 'String'">"8080"</error>)
            args = {1, 2}
            cfg(*args)
        """.trimIndent().replace("cfg(*args)", "cfg(*<error descr=\"Type mismatch: expected 'String', got 'Int32'\">args</error>)"))
        myFixture.checkHighlighting()
    }

    // ==================== R1.1 Reopened record + custom self.new ====================

    fun testReopenedRecordWithCustomSelfNewChecksKeywordAndCustomOverloadTypes() {
        myFixture.configureByText("token.cr", """
            record DelimiterState,
              kind : Symbol,
              nest : Int32,
              end : Char,
              open_count : Int32 = 0,
              payload

            struct DelimiterState
              def self.new(kind : Symbol, end_char : Char)
                new(kind, 0, end_char, 0, nil)
              end
            end

            DelimiterState.new(:string, '"')
            DelimiterState.new(:heredoc, 0, '>', 1, "EOF")
            DelimiterState.new(:string, <error descr="Type mismatch: expected 'Char', got 'String'">"not_a_char"</error>)
            DelimiterState.new(:heredoc, <error descr="Type mismatch: expected 'Int32', got 'String'">"bad_nest"</error>, '>', 1, "EOF")
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== R1.2 Bare `new` in explicit-receiver / static methods ====================

    fun testBareNewInsideExplicitReceiverMethodChecksOwnerConstructorTypes() {
        myFixture.configureByText("from_json.cr", """
            class Box(T)
              def initialize(capacity : Int32)
              end
            end

            def Box.from_json
              new(16)
              new(<error descr="Type mismatch: expected 'Int32', got 'String'">"sixteen"</error>)
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== R1.3a LibC::Char* vs String ====================

    fun testLibFunStringToExplicitLibCCharPointerStaysClean() {
        myFixture.configureByText("builder.cr", """
            lib LibC
              alias Char = UInt8
            end
            lib LibYAML
              fun yaml_alias_event_initialize(event : Int32*, anchor : LibC::Char*) : Int32
            end
            LibYAML.yaml_alias_event_initialize(nil, "anchor")
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testLibFunStringToStdlibExcludedLibCCharPointerStaysClean() {
        // Synthetic stdlib is installed in setUp(), modeling stdlib where lib_c/ is excluded from indexing.
        myFixture.configureByText("builder.cr", """
            lib LibYAML
              fun yaml_alias_event_initialize(event : Int32*, anchor : LibC::Char*) : Int32
            end
            LibYAML.yaml_alias_event_initialize(nil, "anchor")
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testLibFunStringToLibXNonCharPointerIsReported() {
        myFixture.configureByText("builder.cr", """
            lib LibX
              alias NonChar = Int32
              fun emit(anchor : LibX::NonChar*) : Int32
            end
            LibX.emit(<error descr="Type mismatch: expected 'LibX::NonChar*', got 'String'">"anchor"</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== R1.3b Hash union overload multidispatch ====================

    fun testHashUnionMatchesOverloadedNamedTupleOrWideHashUnion() {
        myFixture.configureByText("client.cr", """
            module URI
              struct Params
                def self.encode(form : NamedTuple)
                end
                def self.encode(form : Hash(String, String | Array(String)))
                end
              end
            end

            def send_form(
              valid : Hash(String, String) | NamedTuple,
              invalid : Hash(String, String) | Int32
            )
              URI::Params.encode(valid)
              URI::Params.encode(<error descr="Type mismatch: expected 'Hash(String, String | Array(String))' or 'NamedTuple', got 'Hash(String, String) | Int32'">invalid</error>)
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== R2.4 Integer unsafe_* with UInt32 / UInt64 args ====================

    fun testIntegerUnsafePrimitivesAcceptUnsignedIntArguments() {
        myFixture.addFileToProject(
            "primitives.cr",
            """
                {% nums = %w(Int8 Int16 Int32 Int64 Int128 UInt8 UInt16 UInt32 UInt64 UInt128 Float32 Float64) %}
                {% for num in nums %}
                  struct {{num.id}}
                  end
                {% end %}
            """.trimIndent(),
        )
        myFixture.addFileToProject(
            "types.cr",
            """
                class Object
                end
                struct Value < Object
                end
                struct Number < Value
                end
                struct Int < Number
                end
                struct UInt32 < Int
                end
                struct UInt64 < Int
                end
                struct Int64 < Int
                end
            """.trimIndent(),
        )
        myFixture.configureByText("fast_float.cr", """
            require "./primitives"
            require "./types"

            def shift(a : UInt64, b : UInt32, c : Int64)
              a.unsafe_div(b)
              a.unsafe_mod(b)
              a.unsafe_shl(b)
              c.unsafe_shr(a)
              a.unsafe_div(<error descr="Type mismatch: expected 'Int', got 'String'">"bad"</error>)
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Round 3: Parenthesized unions & Pointer shorthand ====================

    fun testParenthesizedUnionParameterAcceptsMembersAndRejectsInt32() {
        myFixture.configureByText("location.cr", """
            def f(x : (Char | String))
            end

            f('a')
            f("b")
            f(<error descr="Type mismatch: expected '(Char | String)', got 'Int32'">1</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testPointerShorthandAndPointerGenericAreBidirectionallyCompatible() {
        myFixture.configureByText("pointer_compat.cr", """
            struct UInt8
            end
            struct Pointer(T)
            end

            def take(p : Pointer(UInt8))
            end

            def take_ptr(p : UInt8*)
            end

            def check(shorthand : UInt8*, generic : Pointer(UInt8))
              take(shorthand)
              take_ptr(generic)
              take(<error descr="Type mismatch: expected 'Pointer(UInt8)', got 'String'">"bad"</error>)
              take_ptr(<error descr="Type mismatch: expected 'UInt8*', got 'String'">"bad"</error>)
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testPointerArithmeticCompoundAssignmentKeepsPointerType() {
        myFixture.configureByText("pointer_arith.cr", """
            struct Int32
            end
            struct Pointer(T)
              def +(offset : Int) : self
              end
            end

            def take(p : UC*) forall UC
            end

            def walk(p : UC*, pend : UC*) forall UC
              p += 1
              take(p)
              p = p + 1
              take(p)
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testOutArgumentPreservesPositionalAlignmentForSubsequentArguments() {
        myFixture.configureByText("gc_out.cr", """
            lib LibGC
              struct ProfStats
                heap_size : UInt64
              end
              fun get_prof_stats(stats : ProfStats*, size : Int32) : Int32
            end

            def read_stats
              LibGC.get_prof_stats(out stats, sizeof(LibGC::ProfStats))
              LibGC.get_prof_stats(out stats2, <error descr="Type mismatch: expected 'Int32', got 'String'">"bad"</error>)
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testLibFunAcceptsUInt8PointerForCharAliasPointerAndRejectsInt32Pointer() {
        myFixture.configureByText("sha1_lib.cr", """
            lib LibCrypto
              alias Char = UInt8
              fun sha1(d : Char*, n : Int32) : Char*
            end

            def digest(data : UInt8*, bad : Int32*)
              LibCrypto.sha1(data, 4)
              LibCrypto.sha1(<error descr="Type mismatch: expected 'Char*', got 'Pointer(Int32)'">bad</error>, 4)
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testLibLocalAliasesUnwrapForLibFunParameterTypeCheck() {
        myFixture.configureByText("llvm_bool_alias.cr", """
            lib LibLLVM
              alias Bool = Int32
              fun set_flag(v : Bool) : Void
            end

            def configure
              LibLLVM.set_flag(1)
              LibLLVM.set_flag(<error descr="Type mismatch: expected 'Bool', got 'String'">"bad"</error>)
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testReopenedLibAliasesAndUnsuffixedLiteralsWorkAcrossFiles() {
        myFixture.addFileToProject("lib_types.cr", """
            lib LibLLVM
              alias Bool = Int32
              alias UInt = UInt32
            end
        """.trimIndent())
        myFixture.addFileToProject("lib_core.cr", """
            require "./lib_types"
            lib LibLLVM
              fun set_opt(flag : Bool, count : UInt) : Void
            end
        """.trimIndent())
        myFixture.configureByText("caller.cr", """
            require "./lib_core"
            def configure
              LibLLVM.set_opt(1, 0)
              LibLLVM.set_opt(<error descr="Type mismatch: expected 'Bool', got 'String'">"bad"</error>, 0)
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testNestedGenericIncludeEdgeAcceptsTupleOfArrayForIndexableOfIndexable() {
        myFixture.configureByText("nested_indexable.cr", """
            module Indexable(T)
            end
            struct Tuple(*T)
              include Indexable(T)
            end
            class Array(T)
              include Indexable(T)
            end

            def take(xs : Indexable(Indexable))
            end

            def take_strings(xs : Indexable(String))
            end

            def forward(*arrays : Array)
              take(arrays)
            end

            def reject(*nums : Int32)
              take_strings(<error descr="Type mismatch: expected 'Indexable(String)', got 'Tuple(Int32)'">nums</error>)
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBlockReassignedOuterNilVariableNarrowsUnderTruthinessGuard() {
        myFixture.configureByText("path_memo.cr", """
            def take_int(n : Int32)
            end

            def each_part(&)
              yield 1
            end

            def walk
              pos_memo = nil
              each_part do |n|
                if pos_memo
                  take_int(pos_memo)
                end
                pos_memo = n
              end
              always_nil = nil
              take_int(<error descr="Type mismatch: expected 'Int32', got 'Nil'">always_nil</error>)
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testLibFunAcceptsNilForCallbackProcParameter() {
        myFixture.configureByText("lib_xml.cr", """
            lib LibXML
              alias GenericErrorFunc = (Void*, UInt8*) -> Void
              fun xmlSetGenericErrorFunc(ctx : Void*, handler : GenericErrorFunc) : Void
            end

            def clear_handler
              LibXML.xmlSetGenericErrorFunc(nil, nil)
              LibXML.xmlSetGenericErrorFunc(nil, <error descr="Type mismatch: expected 'GenericErrorFunc', got 'Int32'">123</error>)
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testZeroArgDotCallFiltersRequiredArgOverloadsOnNullableUnion() {
        myFixture.configureByText("param_parser.cr", """
            class IO
            end

            class String
              def to_s : String
                self
              end

              def to_s(io : IO) : Nil
              end
            end

            struct Nil
              def to_s : String
                ""
              end

              def to_s(io : IO) : Nil
              end
            end

            def parse(raw : String)
            end

            def parse_part(part : String?)
              parse(part.to_s)
              parse part.to_s
              parse(<error descr="Type mismatch: expected 'String', got 'String | Nil'">part</error>)
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testPositionalTupleShorthandMatchesTupleGenericInBothDirections() {
        myFixture.configureByText("tuple_shorthand.cr", """
            def take_braces(pairs : Array({String, String}))
            end

            def take_tuple(pairs : Array(Tuple(String, String)))
            end

            def run(a : Array(Tuple(String, String)), b : Array({String, String}), bad : Array(Tuple(String, Int32)))
              take_braces(a)
              take_tuple(b)
              take_braces(<error descr="Type mismatch: expected 'Array({String, String})', got 'Array(Tuple(String, Int32))'">bad</error>)
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }
}
