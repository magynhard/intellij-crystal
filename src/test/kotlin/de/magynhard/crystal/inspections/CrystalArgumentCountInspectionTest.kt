package de.magynhard.crystal.inspections

import com.intellij.testFramework.fixtures.BasePlatformTestCase

class CrystalArgumentCountInspectionTest : BasePlatformTestCase() {

    override fun setUp() {
        super.setUp()
        myFixture.enableInspections(CrystalArgumentCountInspection::class.java)
    }

    fun testEqualsLeadingRegexPreservesNestedCallArgumentsAndFollowingCode() {
        val file = myFixture.configureByText("semantic_tokens.cr", """
            class Object
            end
            class String
              def sub(pattern, replacement) : String
                self
              end
            end
            class Tokens
              def add_text(location, text, type)
              end
            end
            def visit(tokens : Tokens, name : String, depth : Int32)
              tokens.add_text(1, name.sub(/=$/, ""), depth > 0 ? 1 : 2)
              true
            end
            def following
              42
            end
        """.trimIndent())
        assertNull(com.intellij.psi.util.PsiTreeUtil.findChildOfType(file, com.intellij.psi.PsiErrorElement::class.java))
        assertTrue(com.intellij.psi.util.PsiTreeUtil.findChildrenOfType(
            file, de.magynhard.crystal.psi.CrystalMethodDefinition::class.java,
        ).any { it.name == "following" })
        myFixture.checkHighlighting()
    }

    fun testForwardingCallWithRequiredCompilerOverloadIsSilent() {
        checkCompilerForwarding(required = true)
    }

    fun testForwardingCallWithUnrequiredCompilerOverloadIsSilent() {
        checkCompilerForwarding(required = false)
    }

    private fun checkCompilerForwarding(required: Boolean) {
        myFixture.addFileToProject("compiler/semantic.cr", """
            struct Crystal::TypeDeclarationProcessor
              private def declare_meta_type_var(vars, owner, name, type : Type, location : Location? = nil, instance_var = false, freeze_type = true, annotations = nil)
              end
            end
        """.trimIndent())
        val require = if (required) "require \"./compiler/semantic\"" else ""
        myFixture.configureByText("ext.cr", """
            $require
            module Crystal
              struct TypeDeclarationProcessor
                private def declare_meta_type_var(vars, owner, name, info : TypeInfo, freeze_type = true)
                  declare_meta_type_var(vars, owner, name, info.type, freeze_type: freeze_type, location: info.location)
                end
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testPublishedButUnattachedStdlibMakesPoolUnprovable() {
        val root = myFixture.addFileToProject("sdk/prelude.cr", "").virtualFile.parent!!
        de.magynhard.crystal.sdk.CrystalStdlibResolver.installDiscoveryForTests(project, testRootDisposable) { root }
        de.magynhard.crystal.sdk.CrystalStdlibResolver.resolveStdlibPath(project)
        myFixture.configureByText("ext.cr", """
            struct Processor
              def run(value)
                run(value, location: 1)
              end
            end
        """.trimIndent())
        val call = com.intellij.psi.util.PsiTreeUtil.findChildOfType(
            myFixture.file, de.magynhard.crystal.psi.CrystalMethodCallExpression::class.java,
        )!!
        assertTrue(sameTypePoolMayBePartial(call) { p ->
            de.magynhard.crystal.analysis.CrystalRequireVisibility.stdlibMissingFromLibraryScope(p) { false }
        })
        assertFalse(sameTypePoolMayBePartial(call) { p ->
            de.magynhard.crystal.analysis.CrystalRequireVisibility.stdlibMissingFromLibraryScope(p) { true }
        })
    }

    fun testFourHeredocArgumentsCounted() {
        myFixture.configureByText("test.cr", """
            def assert_findings(a : String, b : String, c : String, d : String)
            end

            module M
              it "chained" do
                assert_findings(<<-A, <<-B, <<-C, <<-D)
                  one
                A
                  two
                B
                  three
                C
                  four
                D
              end
            end
        """.trimIndent())
        val highlights = myFixture.doHighlighting()
        assertFalse(
            "All four heredoc marker arguments must be counted",
            highlights.any { it.description?.contains("Missing required argument") == true })
    }

    fun testMultiHeredocArgumentsCounted() {
        myFixture.configureByText("test.cr", """
            def assert_diff(first : String, second : String)
            end

            module M
              it "compares" do
                assert_diff(<<-FIRST, <<-SECOND)
                  def hello
                    puts "hello"
                  end
                FIRST
                  def world
                    puts "world"
                  end
                SECOND
              end
            end
        """.trimIndent())
        val highlights = myFixture.doHighlighting()
        assertFalse(
            "Both heredoc marker arguments must be counted",
            highlights.any { it.description?.contains("Missing required argument") == true })
    }

    fun testMacroInterpolationArgCountSuppressed() {
        myFixture.configureByText("test.cr", """
            module Catalyst
              class CLI
                def self.run(args : Array(String)) : Int32
                  0
                end
              end
            end

            {{ run("a", "b", "c") }}
        """.trimIndent())
        val highlights = myFixture.doHighlighting()
        assertFalse(
            "Macro-context call argument counting must be suppressed",
            highlights.any { it.description?.contains("argument") == true
                && it.description?.contains("expected") ?: false })
    }

    fun testMacroSplicedDotCallNameKeepsOuterArguments() {
        // range/bsearch.cr: `to.to_f{{ p }}` / `from.to_f{{ p }}` are macro-spliced
        // method names. The tight interpolation must not bind as the dot-call's
        // bare argument and swallow the enclosing call's remaining arguments —
        // that produced false "Missing required argument(s)" on bsearch_internal.
        myFixture.configureByText("test.cr", """
            {% for p in [64, 32] %}
              private def bsearch_internal(from : Float{{ p }}, to, exclusive, &block)
                bsearch_internal from, to.to_f{{ p }}, exclusive do |value|
                  yield value
                end
              end

              private def bsearch_internal(from, to : Float{{ p }}, exclusive)
                bsearch_internal from.to_f{{ p }}, to, exclusive do |value|
                  yield value
                end
              end
            {% end %}
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testMacroSplicedOperatorArgumentIsNotCounted() {
        // crystal/compiler_rt.cr: `to_f32 {{ op.id }} other` expands to
        // `to_f32 + other` inside the generated operator bodies. The spliced
        // operator must not be counted as the zero-argument `to_f32`'s argument.
        myFixture.configureByText("test.cr", """
            {% for op in {"+", "-", "*", "fdiv"} %}
              struct Int128
                def to_f32 : Float32
                  0.0_f32
                end

                def {{ op.id }}(other : Float32) : Float32
                  to_f32 {{ op.id }} other
                end
              end
            {% end %}
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Closeless Heredoc Calls ====================

    fun testCloselessHeredocCallHasAllArguments() {
        // Real spec shape: `assert_finding(rule, <<-CRYSTAL)` with the call's `)`
        // folded into the literal — must count as two supplied arguments.
        myFixture.configureByText("test.cr", """
            def assert_finding(rule : String, code : String)
            end

            rule = "r"
            module Catalyst
              module Rules
                describe ExceptionToUnion do
                  it "detects raise" do
                    assert_finding(rule, <<-CRYSTAL)
                      def process(id : Int32) : String
                        raise ArgumentError.new("invalid id")
                      end
                    CRYSTAL
                  end
                end
              end
            end
        """.trimIndent())
        val highlights = myFixture.doHighlighting()
        assertFalse(
            "Complete closeless heredoc call must not be flagged missing args",
            highlights.any { it.description?.contains("Missing required argument") == true })
    }

    fun testCloselessHeredocCallMissingArgStillReported() {
        myFixture.configureByText("test.cr", """
            def assert_finding(rule : String, code : String)
            end

            rule = "r"
            <error descr="Missing required argument(s): 'code'">assert_finding</error>(rule, )
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Missing Required Arguments ====================

    fun testMissingOneRequiredArg() {
        myFixture.configureByText("test.cr", """
            def greet(name : String, age : Int32)
            end
            <error descr="Missing required argument(s): 'age'">greet</error>("Hans")
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testMissingAllRequiredArgs() {
        myFixture.configureByText("test.cr", """
            def greet(name : String, age : Int32)
            end
            <error descr="Missing required argument(s): 'name', 'age'">greet</error>()
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testNoArgsMissingWithDefaults() {
        myFixture.configureByText("test.cr", """
            def greet(name : String, age : Int32 = 30)
            end
            greet("Hans")
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testAllDefaultsNoArgsRequired() {
        myFixture.configureByText("test.cr", """
            def config(host : String = "localhost", port : Int32 = 8080)
            end
            config()
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Too Many Arguments ====================

    fun testTooManyArgs() {
        myFixture.configureByText("test.cr", """
            def greet(name : String)
            end
            greet("Hans", <error descr="Too many arguments: expected at most 1, got 2">"extra"</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testTooManyArgsMultipleExcess() {
        myFixture.configureByText("test.cr", """
            def greet(name : String)
            end
            greet("Hans", <error descr="Too many arguments: expected at most 1, got 3">"extra1"</error>, <error descr="Too many arguments: expected at most 1, got 3">"extra2"</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Splat Absorbs Extra Args ====================

    fun testSplatAcceptsAnyCount() {
        myFixture.configureByText("test.cr", """
            def variadic(*args)
            end
            variadic(1, 2, 3, 4, 5)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testAnnotatedStorageSplatAcceptsAnyCount() {
        myFixture.configureByText("test.cr", """
            annotation Tagged
            end
            def foo(@[Tagged] *@values : Int32)
            end
            foo(1, 2)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testSplatWithRequiredBefore() {
        myFixture.configureByText("test.cr", """
            def log(level : String, *messages)
            end
            log("info", "msg1", "msg2", "msg3")
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBareSplatNamedOnlyParameterRejectsPositional() {
        myFixture.configureByText("test.cr", """
            def configure(*, named : Int32)
            end
            <error descr="Missing required argument(s): 'named'">configure</error>(1)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBareSplatNamedOnlyParameterAcceptsNamed() {
        myFixture.configureByText("test.cr", """
            def configure(*, named : Int32)
            end
            configure(named: 1)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testSplatNamedOnlyParameterRejectsPositional() {
        myFixture.configureByText("test.cr", """
            def configure(*rest, named : Int32)
            end
            <error descr="Missing required argument(s): 'named'">configure</error>(1, 2)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testSplatNamedOnlyParameterAcceptsNamed() {
        myFixture.configureByText("test.cr", """
            def configure(*rest, named : Int32)
            end
            configure(1, 2, named: 3)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Named Arguments ====================

    fun testNamedArgSatisfiesRequired() {
        myFixture.configureByText("test.cr", """
            def greet(name : String, age : Int32)
            end
            greet(age: 30, name: "Hans")
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testUnknownNamedArg() {
        myFixture.configureByText("test.cr", """
            def greet(name : String)
            end
            greet(<error descr="Unknown named argument 'unknown'">unknown: "value"</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testDoubleSplatAcceptsAnyNamedArg() {
        myFixture.configureByText("test.cr", """
            def flexible(**kwargs)
            end
            flexible(foo: 1, bar: 2, baz: 3)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testDoubleSplatAcceptsKeywordNamedArgs() {
        myFixture.configureByText("test.cr", """
            def flexible(**kwargs)
            end
            flexible(for: 1)
            flexible for: 1
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Block Parameter Not Counted ====================

    fun testBlockParamNotCounted() {
        myFixture.configureByText("test.cr", """
            def each(arr : String, &block)
            end
            each("hello")
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Correct Argument Count ====================

    fun testExactArgCount() {
        myFixture.configureByText("test.cr", """
            def add(a : Int32, b : Int32)
            end
            add(1, 2)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testNoParamsNoArgs() {
        myFixture.configureByText("test.cr", """
            def hello
            end
            hello()
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Bare Calls ====================

    fun testBareCallMissingArg() {
        myFixture.configureByText("test.cr", """
            def greet(name : String, age : Int32)
            end
            <error descr="Missing required argument(s): 'age'">greet</error> "Hans"
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBareCallCorrect() {
        myFixture.configureByText("test.cr", """
            def greet(name : String)
            end
            greet "Hans"
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Argumentless Direct Calls ====================

    fun testArgumentlessDirectCallReportsRequiredParameters() {
        myFixture.configureByText("test.cr", """
            def process(untyped, typed : Int32, nilable : String?)
            end
            <error descr="Missing required argument(s): 'untyped', 'typed', 'nilable'">process</error>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessDirectCallAcceptsOptionalParameters() {
        myFixture.configureByText("test.cr", """
            def configure(value : String? = nil, *rest, **options)
            end
            configure
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessDirectCallReportsRequiredParametersAroundVariadics() {
        myFixture.configureByText("test.cr", """
            def configure(nilable : String?, optional = 1, *rest, named_required, named_optional = 2, **options)
            end
            <error descr="Missing required argument(s): 'nilable', 'named_required'">configure</error>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessDirectCallAcceptsMatchingOverload() {
        myFixture.configureByText("test.cr", """
            def process(value)
            end
            def process
            end
            process
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessDirectCallUsesUniquelyClosestOverload() {
        myFixture.configureByText("test.cr", """
            def process(value)
            end
            def process(first, second)
            end
            <error descr="Missing required argument(s): 'value'">process</error>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testEquallyCloseOverloadsRankMissingNamesDeterministically() {
        // Declared in reverse alphabetical order: the stable tie-break must
        // still pick 'b' rather than following collection order.
        myFixture.configureByText("test.cr", """
            def process(*rest, c)
            end
            def process(*rest, b)
            end
            <error descr="Missing required argument(s): 'b'">process</error>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessDirectCallInsideAssignmentIsChecked() {
        myFixture.configureByText("test.cr", """
            def load(path)
            end
            result = <error descr="Missing required argument(s): 'path'">load</error>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessDirectCallInsideReturnIsChecked() {
        myFixture.configureByText("test.cr", """
            def load(path)
            end
            def wrapper
              return <error descr="Missing required argument(s): 'path'">load</error>
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessDirectCallInsideCallArgumentIsCheckedOnce() {
        myFixture.configureByText("test.cr", """
            def load(path)
            end
            def consume(value)
            end
            consume(<error descr="Missing required argument(s): 'path'">load</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessDirectCallIsShadowedByPriorAssignment() {
        myFixture.configureByText("test.cr", """
            def refresh(required)
            end
            refresh = ->{ nil }
            refresh
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessDirectCallIsShadowedByParameter() {
        myFixture.configureByText("test.cr", """
            def callback(required)
            end
            def wrapper(callback)
              callback
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessDirectCallIsShadowedByBlockParameter() {
        myFixture.configureByText("test.cr", """
            def callback(required)
            end
            [1].each do |callback|
              callback
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessDirectCallIsShadowedByInternalParameterName() {
        myFixture.configureByText("test.cr", """
            def callback(required)
            end
            def wrapper(external callback)
              callback
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessDirectCallIsShadowedByDestructuredMethodParameter() {
        myFixture.configureByText("test.cr", """
            def callback(required)
            end
            def wrapper((callback, other))
              callback
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessDirectCallIsShadowedByDestructuredBlockParameter() {
        myFixture.configureByText("test.cr", """
            def callback(required)
            end
            pairs.each do |(callback, other)|
              callback
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessDirectCallIsShadowedByDestructuredMacroParameter() {
        myFixture.configureByText("test.cr", """
            def callback(required)
            end
            macro wrapper((callback, other))
              {{ callback }}
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testTypeDeclarationIsNotAnArgumentlessCall() {
        myFixture.configureByText("test.cr", """
            def callback(required)
            end
            callback : Proc(Int32, Nil)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessDirectCallIsSuppressedBySameNamedMacro() {
        myFixture.configureByText("test.cr", """
            def refresh(required)
            end
            macro refresh
            end
            refresh
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessDirectCallIgnoresUnrelatedEnclosedMethod() {
        myFixture.configureByText("test.cr", """
            class Other
              def refresh(required)
              end
            end
            refresh
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessDirectCallIgnoresSameLineDotReceiver() {
        myFixture.configureByText("test.cr", """
            def service(required)
            end
            service.fetch
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessDirectCallIgnoresMultilineDotReceiver() {
        myFixture.configureByText("test.cr", """
            def service(required)
            end
            service
              .fetch
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessDirectCallIgnoresNamespaceRoot() {
        myFixture.configureByText("test.cr", """
            def service(required)
            end
            service::Client.fetch
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testStandaloneTypeIsNotAnArgumentlessDirectCall() {
        myFixture.configureByText("test.cr", """
            class Service
            end
            Service
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testUnknownArgumentlessDirectCallHasNoError() {
        myFixture.configureByText("test.cr", "unknown_method")
        myFixture.checkHighlighting()
    }

    fun testExplicitCallsRemainOwnedByExistingVisitorPaths() {
        myFixture.configureByText("test.cr", """
            def greet(name)
            end
            <error descr="Missing required argument(s): 'name'">greet</error>()
            greet "Hans"
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== DOT-calls ====================

    fun testDotCallMissingArg() {
        myFixture.configureByText("test.cr", """
            class Foo
              def self.create(name : String, age : Int32)
              end
            end
            Foo.<error descr="Missing required argument(s): 'age'">create</error>("Hans")
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testDotCallCorrect() {
        myFixture.configureByText("test.cr", """
            class Foo
              def self.create(name : String)
              end
            end
            Foo.create("Hans")
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessClassMethodReportsRequiredParameter() {
        myFixture.configureByText("test.cr", """
            class Factory
              def self.create(name : String?)
              end
            end
            Factory.<error descr="Missing required argument(s): 'name'">create</error>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessKeywordClassMethodReportsRequiredParameter() {
        myFixture.configureByText("test.cr", """
            class Factory
              def self.class(name)
              end
            end
            Factory.<error descr="Missing required argument(s): 'name'">class</error>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessOperatorClassMethodReportsRequiredParameter() {
        myFixture.configureByText("test.cr", """
            class Factory
              def self.+(value)
              end
            end
            Factory.<error descr="Missing required argument(s): 'value'">+</error>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessAbsoluteDeeplyQualifiedClassMethodUsesExactReceiver() {
        myFixture.configureByText("test.cr", """
            module Outer
              module Inner
                class Factory
                  def self.create(name)
                  end
                end
              end
            end
            module Other
              class Factory
                def self.create
                end
              end
            end
            ::Outer::Inner::Factory.<error descr="Missing required argument(s): 'name'">create</error>
        """.trimIndent())
        myFixture.checkHighlighting()

    }

    fun testArgumentlessQualifiedClassMethodReportsRequiredParameter() {
        myFixture.configureByText("test.cr", """
            module Outer
              class Factory
                def self.create(name)
                end
              end
            end
            Outer::Factory.<error descr="Missing required argument(s): 'name'">create</error>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessSimpleClassReceiverResolvesInLexicalNamespace() {
        myFixture.configureByText("test.cr", """
            module Outer
              class Factory
                def self.create(name)
                end
              end
              Factory.<error descr="Missing required argument(s): 'name'">create</error>
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessSimpleClassReceiverResolvesInNestedLexicalNamespace() {
        myFixture.configureByText("test.cr", """
            module Outer
              module Inner
                class Factory
                  def self.create(name)
                  end
                end
                Factory.<error descr="Missing required argument(s): 'name'">create</error>
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessLexicalClassReceiverIgnoresUnrelatedNamespace() {
        myFixture.configureByText("test.cr", """
            module Outer
              class Factory
                def self.create(name)
                end
              end
              Factory.<error descr="Missing required argument(s): 'name'">create</error>
            end
            module Other
              class Factory
                def self.create
                end
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessSimpleClassReceiverUsesNearestLexicalIdentity() {
        myFixture.configureByText("test.cr", """
            module Outer
              class Factory
                def self.create(name)
                end
              end
              module Inner
                class Factory
                  def self.create(name)
                  end
                end
                Factory.<error descr="Missing required argument(s): 'name'">create</error>
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testMacroInterpolatedDotTargetIsNotAnArgumentlessStaticCall() {
        myFixture.configureByText("test.cr", """
            class Factory
              def self.create(name)
              end
            end
            macro invoke(method)
              Factory.{{ method }}
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessQualifiedClassMethodIgnoresUnrelatedQualifiedOverload() {
        myFixture.configureByText("test.cr", """
            module Outer
              class Factory
                def self.create(name)
                end
              end
            end
            module Other
              class Factory
                def self.create
                end
              end
            end
            Outer::Factory.<error descr="Missing required argument(s): 'name'">create</error>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessClassMethodIgnoresInstanceAndTopLevelMethods() {
        myFixture.configureByText("test.cr", """
            def create
            end
            class Factory
              def create
              end
              def self.create(name)
              end
            end
            Factory.<error descr="Missing required argument(s): 'name'">create</error>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessClassMethodAcceptsMatchingSelfOverload() {
        myFixture.configureByText("test.cr", """
            class Factory
              def self.create(name)
              end
              def self.create
              end
            end
            Factory.create
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessDotCallsResolveInheritanceAndSuppressUnsupportedReceivers() {
        myFixture.configureByText("test.cr", """
            class Parent
              def self.create(name)
              end
            end
            class Child < Parent
            end
            class Factory
              def self.create(name)
              end
            end
            factory = Factory.new
            factory.create
            Child.<error descr="Missing required argument(s): 'name'">create</error>
            Unknown.create
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessAmbiguousSimpleClassReceiverIsIgnored() {
        myFixture.configureByText("test.cr", """
            module Outer
              class Factory
                def self.create(name)
                end
              end
            end
            module Other
              class Factory
                def self.create(name)
                end
              end
            end
            Factory.create
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessConstructorAndInstanceCallReportRequiredParameters() {
        myFixture.configureByText("test.cr", """
            class Foos
              def initialize(age : Int32)
              end
              def dance(name : String)
              end
            end
            a = Foos.<error descr="Missing required argument(s): 'age'">new</error>
            a.<error descr="Missing required argument(s): 'name'">dance</error>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testConstructorFormsRespectRequiredDefaultAndNilableParameters() {
        myFixture.configureByText("test.cr", """
            class Required
              def initialize(value : String?)
              end
            end
            Required.<error descr="Missing required argument(s): 'value'">new</error>
            Required.<error descr="Missing required argument(s): 'value'">new</error>()
            Required.new nil

            class Optional
              def initialize(value : String? = nil)
              end
            end
            Optional.new
            Optional.new()
            Optional.new "value"
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testInstanceCallFormsUseExactReceiverMethods() {
        myFixture.configureByText("test.cr", """
            class Foos
              def first(value : Int32)
              end
            end
            a = Foos.new
            a.<error descr="Missing required argument(s): 'value'">first</error>
            a.<error descr="Missing required argument(s): 'value'">first</error>()
            a.first 1
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testTypedAndInferredReceiversUseExactInstanceMethods() {
        myFixture.configureByText("test.cr", """
            class Service
              def run(value)
              end
            end
            class Runner
              @typed : Service

              def initialize(@parameter_service : Service)
                @assigned = Service.new
              end

              def exercise(parameter : Service)
                parameter.<error descr="Missing required argument(s): 'value'">run</error>
                @parameter_service.<error descr="Missing required argument(s): 'value'">run</error>
                @typed.<error descr="Missing required argument(s): 'value'">run</error>
                @assigned.<error descr="Missing required argument(s): 'value'">run</error>
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testTransparentParenthesizedReceiversReportMissingArguments() {
        myFixture.configureByText("test.cr", """
            class Service
              def local_call(value)
              end

              def parameter_call(value)
              end

              def ivar_call(value)
              end

              def self.class_call(value)
              end
            end

            class Runner
              @service : Service

              def exercise(parameter : Service)
                local = Service.new
                (local).<error descr="Missing required argument(s): 'value'">local_call</error>
                ((parameter)).<error descr="Missing required argument(s): 'value'">parameter_call</error>
                (@service).<error descr="Missing required argument(s): 'value'">ivar_call</error>
                (Service).<error descr="Missing required argument(s): 'value'">class_call</error>
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testTransparentParenthesizedConstructorReportsMissingArguments() {
        myFixture.configureByText("test.cr", """
            class Service
              def initialize(value)
              end
            end
            (Service).<error descr="Missing required argument(s): 'value'">new</error>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testGroupedQualifiedAndAbsoluteReceiversReportMissingArguments() {
        myFixture.configureByText("test.cr", """
            class Service
              def self.absolute_call(value)
              end

              def initialize(global_value)
              end
            end

            module Outer
              class Service
                def self.qualified_call(value)
                end

                def self.nested_call(value)
                end

                def initialize(outer_value)
                end
              end
            end

            (Outer::Service).<error descr="Missing required argument(s): 'value'">qualified_call</error>
            ((Outer::Service)).<error descr="Missing required argument(s): 'value'">nested_call</error>
            (::Service).<error descr="Missing required argument(s): 'value'">absolute_call</error>
            (Outer::Service).<error descr="Missing required argument(s): 'outer_value'">new</error>
            ((Outer::Service)).<error descr="Missing required argument(s): 'outer_value'">new</error>
            (::Service).<error descr="Missing required argument(s): 'global_value'">new</error>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testGroupedQualifiedRecordCollisionUsesRecordPrecedence() {
        myFixture.configureByText("test.cr", """
            module Outer
              class Service
                def initialize(value)
                end
              end

              record Service, record_value : Int32
            end

            (Outer::Service).<error descr="Missing required argument(s): 'record_value'">new</error>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testGenericConstructorAssignmentUsesExactRootReceiver() {
        myFixture.configureByText("test.cr", """
            class Box(T)
              def unpack(value)
              end
            end
            value = Box(Int32).new
            value.<error descr="Missing required argument(s): 'value'">unpack</error>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testDirectGenericConstructorReportsMissingInitializeArgumentsForAllCallForms() {
        myFixture.configureByText("test.cr", """
            class Box(T)
              def initialize(first, second)
              end
            end
            Box(Int32).<error descr="Missing required argument(s): 'first', 'second'">new</error>
            Box(Int32).<error descr="Missing required argument(s): 'first', 'second'">new</error>()
            Box(Int32).<error descr="Missing required argument(s): 'second'">new</error> 1
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testDirectGenericConstructorCombinesSelfNewAndInitializeOverloads() {
        myFixture.configureByText("test.cr", """
            class Box(T)
              def self.new(first, second)
              end

              def initialize(first)
              end
            end
            Box(Int32).new 1
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testParameterlessGenericInitializerRemainsAvailableBesideSelfNewOverloads() {
        myFixture.configureByText("test.cr", """
            class Queue(T)
              def initialize
              end

              def initialize(initial_capacity : Int)
              end

              def self.new(array : Array(T))
                Queue(T).new(array.size)
              end
            end

            Queue(Int32).new
            Queue(Int32).new(16)
            Queue(Int32).new([1, 2, 3])
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testGenericHashStyleDefaultValueConstructorAfterNilableProcParameter() {
        myFixture.configureByText("test.cr", """
            class Dictionary(K, V)
              def initialize
              end

              def initialize(block : (Dictionary(K, V), K -> V)? = nil, *, initial_capacity = nil)
              end

              def self.new(default_value : V, initial_capacity = nil)
              end
            end

            counts = Dictionary(String, Int32).new(0)
            Dictionary(String, Int32).new(0, nil, <error descr="Too many arguments: expected at most 2, got 3">1</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testDirectGenericImplicitConstructorReportsExcessArgument() {
        myFixture.configureByText("test.cr", """
            class Box(T)
            end
            Box(Int32).new <error descr="Too many arguments: expected at most 0, got 1">1</error>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testDirectInexactGenericConstructorTargetsRemainSuppressed() {
        myFixture.configureByText("test.cr", """
            class Box(T)
              def initialize(value)
              end
            end
            Box(type_source()).new
            Box(Int32 | String).new
            Box(Int32?).new
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testNearestLocalAssignmentAndReassignmentControlResolution() {
        myFixture.configureByText("test.cr", """
            class First
              def run(first)
              end
            end
            class Second
              def run(second, extra)
              end
            end
            value = First.new
            value.<error descr="Missing required argument(s): 'first'">run</error>
            value = Second.new
            value.<error descr="Missing required argument(s): 'second', 'extra'">run</error>
            value = unknown
            value.run
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testInheritedMethodsInitializersAndCompleteOverloadsAreEvaluated() {
        myFixture.configureByText("test.cr", """
            class Parent
              def initialize(age)
              end
              def run(parent_value)
              end
            end
            class Child < Parent
              def run(child_value, extra)
              end
            end
            Child.<error descr="Missing required argument(s): 'age'">new</error>
            child = Child.new 1
            child.<error descr="Missing required argument(s): 'parent_value'">run</error>
            child.run 1

            class Overloaded
              def choose(value)
              end
              def choose
              end
            end
            overloaded = Overloaded.new
            overloaded.choose
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testConstructorCombinesExplicitNewAndInitializeDefinitionSets() {
        myFixture.configureByText("test.cr", """
            class Explicit
              def self.new(first, second)
              end
              def initialize(first)
              end
            end
            Explicit.new 1
            Explicit.<error descr="Missing required argument(s): 'first'">new</error>

            class Initialized
              def initialize(first, second)
              end
            end
            Initialized.<error descr="Missing required argument(s): 'second'">new</error> 1
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testStructAndImplicitConstructorsUseConstructorRules() {
        myFixture.configureByText("test.cr", """
            struct Point
              def initialize(x, y)
              end
            end
            Point.<error descr="Missing required argument(s): 'y'">new</error> 1

            class Empty
            end
            Empty.new
            Empty.new()
            Empty.new <error descr="Too many arguments: expected at most 0, got 1">1</error>
            Empty.new(<error descr="Too many arguments: expected at most 0, got 2">1</error>, <error descr="Too many arguments: expected at most 0, got 2">2</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testImplicitConstructorNamedArgumentIsExcess() {
        myFixture.configureByText("test.cr", """
            class Empty
            end
            Empty.new(value: <error descr="Too many arguments: expected at most 0, got 1">1</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testImplicitConstructorResolvedSplatIsExcessOnMethodName() {
        myFixture.configureByText("test.cr", """
            class Empty
            end
            values = {1, 2}
            Empty.<error descr="Too many arguments: expected at most 0, got 2">new</error>(*values)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testImplicitConstructorUnresolvedSplatIsSuppressed() {
        myFixture.configureByText("test.cr", """
            class Empty
            end
            Empty.new(*unknown_values)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testImplicitConstructorResolvedDoubleSplatIsExcessOnMethodName() {
        myFixture.configureByText("test.cr", """
            class Empty
            end
            options = {first: 1, second: 2}
            Empty.<error descr="Too many arguments: expected at most 0, got 2">new</error>(**options)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testImplicitConstructorUnresolvedDoubleSplatIsSuppressed() {
        myFixture.configureByText("test.cr", """
            class Empty
            end
            Empty.new(**unknown_options)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testImplicitConstructorBlockPassDoesNotCountAsArgument() {
        myFixture.configureByText("test.cr", """
            class Empty
            end
            block = ->{ nil }
            Empty.new(&block)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testResolvedDotCallPreservesSplatAndDoubleSplatSemantics() {
        myFixture.configureByText("test.cr", """
            class Service
              def run(first, second)
              end
              def configure(host, port)
              end
            end
            service = Service.new
            values = {1, 2}
            options = {host: "localhost", port: 8080}
            service.run(*values)
            service.configure(**options)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testInexactReceiversAndTargetsAreSuppressed() {
        myFixture.configureByText("test.cr", """
            class Service
              def run(value)
              end
            end
            class Other
              def run(unrelated)
              end
            end
            def unknown_receiver(value)
              value.run
            end
            def union_receiver(value : Service | Other)
              value.run
            end
            def nilable_receiver(value : Service?)
              value.run
            end
            class Conflicting
              def initialize(flag)
                @value = Service.new
                @value = Other.new if flag
              end
              def exercise
                @value.run
                @@value.run
              end
            end
            value = Service.new
            value = unresolved
            value.run
            Service.unknown
            Unknown.run
            Service.{{ method }}
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testNearestLexicalTargetResolvesWhileUnknownTargetsRemainSuppressed() {
        myFixture.configureByText("test.cr", """
            class Service
              def self.run(value)
              end
            end
            module Outer
              class Service
                def self.run(value)
                end
              end
              def self.exercise
                Service.<error descr="Missing required argument(s): 'value'">run</error>
              end
            end
            record Entry, value : Int32
            entry = Entry.new 1
            entry.run
            class Child < MissingParent
            end
            Child.new
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testNearerNestedClassConstructorTakesPrecedenceOverGlobalRecord() {
        myFixture.configureByText("test.cr", """
            record Config, record_value : Int32

            module Other
              class Config
                def initialize(class_value)
                end
              end

              def self.exercise
                Config.<error descr="Missing required argument(s): 'class_value'">new</error>
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testMacroControlledRecordDoesNotProduceArgumentDiagnostic() {
        myFixture.configureByText("test.cr", """
            {% if false %}
            record Config, hidden_value : Int32
            {% end %}

            Config.new

            {% if unresolved_flag %}
            record DynamicConfig, hidden_value : Int32
            {% end %}

            DynamicConfig.new
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testUnrelatedSameNamedMethodsDoNotAffectExactReceiver() {
        myFixture.configureByText("test.cr", """
            class Target
              def run(value)
              end
            end
            class Other
              def run
              end
            end
            target = Target.new
            target.<error descr="Missing required argument(s): 'value'">run</error>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testDotCallOwnershipProducesOneDiagnosticPerCallForm() {
        myFixture.configureByText("test.cr", """
            class Service
              def run(value)
              end
            end
            service = Service.new
            service.<error descr="Missing required argument(s): 'value'">run</error>
            service.<error descr="Missing required argument(s): 'value'">run</error>()
            service.run 1, <error descr="Too many arguments: expected at most 1, got 2">2</error>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentBearingClassDotCallsRemainSingleOwned() {
        myFixture.configureByText("test.cr", """
            class Factory
              def self.create(name)
              end
            end
            Factory.<error descr="Missing required argument(s): 'name'">create</error>()
            Factory.create "value"
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Overloads ====================

    fun testOverloadOneMatches() {
        myFixture.configureByText("test.cr", """
            def process(a : Int32)
            end
            def process(a : Int32, b : String)
            end
            process(42)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testOverloadNoneMatches() {
        myFixture.configureByText("test.cr", """
            def process(a : Int32, b : String)
            end
            def process(a : Int32, b : String, c : Float64)
            end
            <error descr="Missing required argument(s): 'b'">process</error>(42)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Mixed Named and Positional ====================

    fun testMixedNamedAndPositional() {
        myFixture.configureByText("test.cr", """
            def connect(host : String, port : Int32, ssl : Bool)
            end
            connect("localhost", ssl: true, port: 443)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Unknown Method (no false positive) ====================

    fun testUnknownMethodNoError() {
        myFixture.configureByText("test.cr", """
            unknown_method(1, 2, 3, 4, 5)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Splat Expansion ====================

    fun testSplatExpansionCorrectCount() {
        myFixture.configureByText("test.cr", """
            def add(a : Int32, b : Int32, c : Int32) : Int32
              a + b + c
            end
            args = {1, 2, 3}
            add(*args)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    private fun debugPsiTree(element: com.intellij.psi.PsiElement, depth: Int): String {
        val sb = StringBuilder()
        sb.append("  ".repeat(depth))
        sb.append(element.node.elementType.toString())
        if (element.children.isEmpty()) sb.append(" '${element.text.take(30)}'")
        sb.append("\n")
        for (child in element.children) {
            sb.append(debugPsiTree(child, depth + 1))
        }
        return sb.toString()
    }

    fun testSplatExpansionTooFew() {
        myFixture.configureByText("test.cr", """
            def add(a : Int32, b : Int32, c : Int32) : Int32
              a + b + c
            end
            args = {1, 2}
            <error descr="Missing required argument(s): 'c'">add</error>(*args)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testDoubleSplatExpansionCorrect() {
        myFixture.configureByText("test.cr", """
            def setup(host : String, port : Int32)
            end
            options = {host: "localhost", port: 8080}
            setup(**options)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testDoubleSplatExpansionMissingKey() {
        myFixture.configureByText("test.cr", """
            def setup(host : String, port : Int32)
            end
            options = {host: "localhost"}
            <error descr="Missing required argument(s): 'port'">setup</error>(**options)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testSplatUnresolvableNoWarning() {
        myFixture.configureByText("test.cr", """
            def add(a : Int32, b : Int32, c : Int32) : Int32
              a + b + c
            end
            add(*get_args())
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testSplatExpansionTooMany() {
        myFixture.configureByText("test.cr", """
            def add(a : Int32, b : Int32, c : Int32) : Int32
              a + b + c
            end
            args = {1, 2, 3, 4}
            <error descr="Too many arguments: expected at most 3, got 4">add</error>(*args)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testDoubleSplatExpansionUnknownKey() {
        myFixture.configureByText("test.cr", """
            def setup(host : String, port : Int32)
            end
            options = {host: "localhost", ort: 8080}
            <error descr="Unknown named argument(s): 'ort'">setup</error>(**options)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBlockPassNotCountedAsArgument() {
        myFixture.configureByText("test.cr", """
            def get(path : String, &block : ->)
            end
            def forward(path : String, &block : ->)
              get(path, &block)
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== .new Resolves to initialize ====================

    fun testNewResolvesToInitialize() {
        myFixture.configureByText("test.cr", """
            class Apfelsaft
              def initialize(cool : String, other : Int32)
                super
              end
            end
            a = Apfelsaft.new("lol", 123)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testNewTooManyArgsForInitialize() {
        myFixture.configureByText("test.cr", """
            class Foo
              def initialize(x : Int32)
              end
            end
            Foo.new(1, <error descr="Too many arguments: expected at most 1, got 2">2</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testNewMissingArgsForInitialize() {
        myFixture.configureByText("test.cr", """
            class Foo
              def initialize(x : Int32, y : String)
              end
            end
            Foo.<error descr="Missing required argument(s): 'y'">new</error>(1)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== .new Bare Call (no parens) ====================

    fun testNewBareCallResolvesToInitialize() {
        myFixture.configureByText("test.cr", """
            class Apfelsaft
              def initialize(cool : String, other : Int32)
              end
            end
            a = Apfelsaft.new "lol", 123
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testNewBareCallTooManyArgs() {
        myFixture.configureByText("test.cr", """
            class Foo
              def initialize(x : Int32)
              end
            end
            Foo.new 1, <error descr="Too many arguments: expected at most 1, got 2">2</error>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testNewBareCallMissingArgs() {
        myFixture.configureByText("test.cr", """
            class Foo
              def initialize(x : Int32, y : String)
              end
            end
            Foo.<error descr="Missing required argument(s): 'y'">new</error> 1
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== @param shorthand (instance var assignment) ====================

    fun testNewWithShorthandInstanceVar() {
        myFixture.configureByText("test.cr", """
            class Foo
              def initialize(@x : Int32, @y : String)
              end
            end
            Foo.new(1, "hi")
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testNewWithShorthandTooManyArgs() {
        myFixture.configureByText("test.cr", """
            class Foo
              def initialize(@x : Int32)
              end
            end
            Foo.new(1, <error descr="Too many arguments: expected at most 1, got 2">2</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testNewWithShorthandMissingArgs() {
        myFixture.configureByText("test.cr", """
            class Foo
              def initialize(@x : Int32, @y : String)
              end
            end
            Foo.<error descr="Missing required argument(s): 'y'">new</error>(1)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testMethodWithShorthandTooManyArgs() {
        myFixture.configureByText("test.cr", """
            def foo(@x : Int32)
            end
            foo(1, <error descr="Too many arguments: expected at most 1, got 2">2</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testExternalStorageParameterUsesCallSiteNameForNamedArguments() {
        myFixture.configureByText("test.cr", """
            class Foo
              def initialize(public_name @internal_name : Int32)
              end
            end

            Foo.new(public_name: 1)
            Foo.new(<error descr="Unknown named argument 'internal_name'">internal_name: 1</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testKeywordExternalParameterUsesCallSiteNameForNamedArguments() {
        myFixture.configureByText("test.cr", """
            def history(with entries = [] of Array(String))
            end

            history(with: ["a"])
            history(<error descr="Unknown named argument 'entries'">entries: ["a"]</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Record macro support ====================

    fun testRecordNewWithValidNamedArgs() {
        myFixture.configureByText("test.cr", """
            record Config, host : String, port : Int32 = 80, ssl : Bool = false
            Config.new(host: "localhost", port: 8080, ssl: true)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRecordNewWithTooManyArgs() {
        myFixture.configureByText("test.cr", """
            record Config, host : String, port : Int32 = 80
            Config.new(<error descr="Unknown named argument 'ssl'">ssl: true</error>, host: "localhost", port: 8080)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRecordNewWithMissingRequiredArg() {
        myFixture.configureByText("test.cr", """
            record Config, host : String, port : Int32 = 80
            Config.<error descr="Missing required argument(s): 'host'">new</error>(port: 8080)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessRecordFallbackReportsMissingRequiredField() {
        myFixture.configureByText("test.cr", """
            record Config, host : String, port : Int32 = 80
            Config.<error descr="Missing required argument(s): 'host'">new</error>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRecordNewWithPositionalArgs() {
        myFixture.configureByText("test.cr", """
            record Config, host : String, port : Int32 = 80
            Config.new("localhost", 8080)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRecordKeywordFieldIsRequiredAndCounted() {
        // `end` is a keyword token, not an IDENTIFIER: the field must still be
        // recognized so a two-argument `Span.new` is valid (signature_help.cr).
        myFixture.configureByText("test.cr", """
            record Span, start : Int32, end : Int32
            Span.new(1, 2)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRecordKeywordFieldMissingReportsItsName() {
        myFixture.configureByText("test.cr", """
            record Span, start : Int32, end : Int32
            Span.<error descr="Missing required argument(s): 'end'">new</error>(1)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRecordKeywordFieldCountsTowardsArity() {
        myFixture.configureByText("test.cr", """
            record Span, start : Int32, end : Int32
            Span.new(1, 2, 3)
        """.trimIndent())
        val highlights = myFixture.doHighlighting()
        assertTrue(
            "The `end` field must count towards the record arity, got: " +
                highlights.mapNotNull { it.description },
            highlights.any { it.description?.contains("expected at most 2, got 3") == true },
        )
    }

    fun testRecordInstanceVarShorthandFieldIsCountedAndNamed() {
        // `record Point, @x : Int32` stores the field as `@x`; the constructor
        // argument and its call-site name must use the bare `x`/`y`.
        myFixture.configureByText("test.cr", """
            record Point, @x : Int32, @@y : Int32
            Point.<error descr="Missing required argument(s): 'y'">new</error>(1)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRecordInstanceVarShorthandFieldNamedArgument() {
        myFixture.configureByText("test.cr", """
            record Point, @x : Int32, @@y : Int32
            Point.new(y: 2, x: 1)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRecordNewUnknownNamedArg() {
        myFixture.configureByText("test.cr", """
            record Config, host : String, port : Int32 = 80
            Config.new(<error descr="Unknown named argument 'unknown'">unknown: "value"</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRecordNewBareDotCallWithValidNamedArgs() {
        myFixture.configureByText("test.cr", """
            record Config, host : String, port : Int32 = 80, ssl : Bool = false
            Config.new host: "localhost", port: 8080, ssl: true
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRecordNewBareDotCallWithUnknownNamedArg() {
        myFixture.configureByText("test.cr", """
            record Config, host : String, port : Int32 = 80
            Config.new host: "localhost", port: 8080, <error descr="Unknown named argument 'unknown'">unknown: "value"</error>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRecordNewBareDotCallWithAssignment() {
        myFixture.configureByText("test.cr", """
            record Config, host : String, port : Int32 = 80, ssl : Bool = false
            config = Config.new host: "lol"
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRecordNewBareDotCallWithMissingRequiredArg() {
        myFixture.configureByText("test.cr", """
            record Config, host : String, port : Int32 = 80
            Config.<error descr="Missing required argument(s): 'host'">new</error> port: 8080
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRecordNewBareDotCallWithPositionalArgs() {
        myFixture.configureByText("test.cr", """
            record Config, host : String, port : Int32 = 80
            Config.new "localhost", 8080
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testMultiplicationInMethodCallArgs() {
        myFixture.configureByText("test.cr", """
            def add(a : Int32, b : Int32) : Int32
              a + b
            end
            add(2 * 3, 4 * 5)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testMultiplicationInStructNewCall() {
        myFixture.configureByText("test.cr", """
            struct Vector2D
              def initialize(@x : Float64, @y : Float64)
              end
            end
            Vector2D.new(1.0 * 2.0, 3.0 * 4.0)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testVariableMultiplicationInCallArgs() {
        myFixture.configureByText("test.cr", """
            def add(a : Int32, b : Int32) : Int32
              a + b
            end
            x = 2
            y = 3
            add(x, y)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBareDotCallWithBinaryMultiplication() {
        myFixture.configureByText("test.cr", """
            struct Vector2D
              def initialize(@x : Float64, @y : Float64)
              end
            end
            scalar = 2.0
            Vector2D.new x * scalar, y * scalar
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testParenthesizedDotCallWithBinaryMultiplication() {
        myFixture.configureByText("test.cr", """
            struct Vector2D
              def initialize(@x : Float64, @y : Float64)
              end
            end
            scalar = 2.0
            Vector2D.new(x * scalar, y * scalar)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBareDotCallWithNamedArgs() {
        myFixture.configureByText("test.cr", """
            record Config, host : String, port : Int32 = 80, ssl : Bool = false
            Config.new host: "localhost", port: 8080, ssl: true
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBareCallWithSplatArgument() {
        myFixture.configureByText("test.cr", """
            def add(a : Int32, b : Int32) : Int32
              a + b
            end
            args = {1, 2}
            add(*args)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Parameter variable shadowing ====================

    fun testParameterVariableNotConfusedWithMethod() {
        myFixture.configureByText("test.cr", """
            def dance(count : Int32)
              return count + 87
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testParameterVariableNotConfusedWithMethodInClass() {
        myFixture.configureByText("test.cr", """
            class Apfelsaft::Tools
              def self.dance(count : Int32)
                return count + 87
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testLocalVariableAssignmentNotConfusedWithMethod() {
        myFixture.configureByText("test.cr", """
            count = 42
            result = count + 87
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Binary Operators with Literals in Arguments ====================

    fun testPlusWithStringLiteralInCallArgs() {
        myFixture.configureByText("test.cr", """
            def add(a : String, b : String)
            end
            name = "file"
            add(name + ".ext", name + ".bak")
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testPlusWithPercentLiteralInCallArgs() {
        myFixture.configureByText("test.cr", """
            def write_to_second_line(file : String, line : String)
            end
            cmd_path_no_ext = "test"
            write_to_second_line(cmd_path_no_ext + ".ps1", %Q{not working})
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testPlusWithIntegerLiteralInCallArgs() {
        myFixture.configureByText("test.cr", """
            def add(a : Int32, b : Int32) : Int32
              a + b
            end
            x = 10
            add(x + 5, x + 3)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testMinusWithLiteralInCallArgs() {
        myFixture.configureByText("test.cr", """
            def sub(a : Int32, b : Int32) : Int32
              a - b
            end
            x = 10
            sub(x - 5, x - 3)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBinaryOpWithGroupedExpressionInCallArgs() {
        myFixture.configureByText("test.cr", """
            def add(a : Int32, b : Int32) : Int32
              a + b
            end
            x = 10
            add(x + (1), x + (2))
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBinaryOpWithArrayLiteralInCallArgs() {
        myFixture.configureByText("test.cr", """
            def process(a : String, b : String)
            end
            arr = ["hello"]
            process(arr[0] + "x", arr[0] + "y")
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBracketAccessAfterDotCallIsNotAnArrayArgument() {
        myFixture.configureByText("test.cr", """
            class Tools
              def self.config : NamedTuple
                {"envs" => ["int", "stage"]}
              end
            end

            if Tools.config["envs"].any? { |v| v.to_s == "int" }
              puts "ok"
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }
    // ==================== Require-graph visibility for unqualified calls ====================

    private val topLevelProcess = """
        def process(items : Int32) : Nil
        end
    """.trimIndent()

    fun testArgumentlessCallToUnrequiredTopLevelMethodStaysSilent() {
        myFixture.addFileToProject("mylib.cr", topLevelProcess)
        myFixture.configureByText("main.cr", """
            begin
              process
            rescue ex : ArgumentError | IndexError | KeyError | NilAssertionError | TypeCastError
              puts "Value error: #{"x"}"
            end
        """.trimIndent())
        // crystal run reports `undefined local variable or method 'process'` here —
        // the definition lives in an unrelated, unrequired file.
        myFixture.checkHighlighting()
    }

    fun testArgumentlessCallToRequiredTopLevelMethodReportsMissingArgs() {
        myFixture.addFileToProject("mylib.cr", topLevelProcess)
        myFixture.configureByText("main.cr", """
            require "./mylib"

            begin
              <error descr="Missing required argument(s): 'items'">process</error>
            rescue ex : ArgumentError | IndexError | KeyError | NilAssertionError | TypeCastError
              puts "Value error: #{"x"}"
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testCallWithArgumentsToUnrequiredFileStaysSilent() {
        myFixture.addFileToProject("mylib.cr", topLevelProcess)
        myFixture.configureByText("main.cr", "process(1, 5)")
        // Unrelated file: no overload set, no "too many arguments" false positive.
        myFixture.checkHighlighting()
    }

    fun testCallWithArgumentsToRequiredFileStillReportsTooMany() {
        myFixture.addFileToProject("mylib.cr", topLevelProcess)
        myFixture.configureByText("main.cr", """
            require "./mylib"

            process(1, <error descr="Too many arguments: expected at most 1, got 2">5</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }
    // ==================== private module inside class (generic constructor visibility) ====================

    fun testGenericConstructorAfterPrivateModuleIsCleanAndStillChecked() {
        myFixture.configureByText("test.cr", """
            class Channel(T)
              private module Internal
              end

              def initialize(capacity : Int32)
              end
            end

            Channel(Nil).new(3)

            Channel(Nil).<error descr="Missing required argument(s): 'capacity'">new</error>()
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== constructors behind setter definitions (uri.cr regression) ====================
    //
    // `def host=(...)` used to break the grammar, corrupting stub indexing of the
    // surrounding type so its `initialize` went missing and constructor calls fell
    // back to the zero-argument implicit-constructor rule ("expected at most 0").

    fun testConstructorAfterSetterDefinitionAcceptsPositionalArgs() {
        myFixture.configureByText("test.cr", """
            struct URI
              def initialize(@scheme = nil, host = nil, @port = nil)
              end

              def host=(host : String?)
                @host = host
              end
            end

            URI.new("http", "localhost", 9999)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testConstructorAfterSetterDefinitionStillFlagsExcessArguments() {
        myFixture.configureByText("test.cr", """
            struct URI
              def initialize(@scheme = nil, host = nil, @port = nil)
              end

              def host=(host : String?)
                @host = host
              end
            end

            URI.new("http", "localhost", 9999, <error descr="Too many arguments: expected at most 3, got 4">8080</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testConstructorInMacroGeneratingClassIsStillChecked() {
        myFixture.configureByText("test.cr", """
            class Channel
              {% for name in %w(open close) %}
                def {{name.id}}
                  nil
                end
              {% end %}

              def initialize(capacity : Int32)
              end
            end

            Channel.new(1)

            Channel.<error descr="Missing required argument(s): 'capacity'">new</error>()
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Type-shaped macro arguments (kemal regression) ====================

    fun testConstructorAfterTypeShapedMacroArgumentStillResolves() {
        // Reported in kemal spec/event_stream_spec.cr:72: `property
        // upgrade_handler : (IO ->)?` above the initialize made the whole
        // stdlib file fail to parse, the constructor dropped from indexing and
        // HTTP::Server::Response.new(io) fell back to the implicit
        // zero-argument constructor ("Too many arguments: expected at most 0,
        // got 1" highlighted on `io`).
        myFixture.configureByText("test.cr", """
            class HTTP::Server
              class Response < IO
                property upgrade_handler : (IO ->)?

                def initialize(@io : IO, @version = "HTTP/1.1")
                end
              end
            end

            io = IO::Memory.new
            HTTP::Server::Response.new(io)
        """.trimIndent())
        val highlights = myFixture.doHighlighting()
        assertFalse(
            "Constructor behind a type-shaped macro argument must still resolve",
            highlights.any { it.description?.contains("Too many arguments") == true })
    }

    fun testConstructorWithReopenedClassAndMacroControlledNestedType() {
        // The full kemal shape: the reopened class (no superclass, {% if %}
        // block with a nested class) must not blank the constructor pool.
        myFixture.configureByText("test.cr", """
            class HTTP::Server
              class Response < IO
                property upgrade_handler : (IO ->)?

                def initialize(@io : IO, @version = "HTTP/1.1")
                end
              end
            end

            class HTTP::Server::Response
              def headers_sent? : Bool
                wrote_headers?
              end

              {% if compare_versions(Crystal::VERSION, "1.3.0") < 0 %}
                class Output
                  def close
                    previous_def
                  end
                end
              {% end %}
            end

            io = IO::Memory.new
            HTTP::Server::Response.new(io)
        """.trimIndent())
        val highlights = myFixture.doHighlighting()
        assertFalse(
            "Reopen with macro-controlled nested class must keep the constructor resolvable",
            highlights.any { it.description?.contains("Too many arguments") == true })
    }

    fun testWhenRangeEntriesAreNotBareArgumentsOfDotCalls() {
        // ameba admonition.cr: the when-entry range `0.seconds..1.day` binds as
        // the binary range of `0.seconds`, never as a negated/leading bare
        // argument of the dot-call — the zero-arg Int#seconds check must not
        // fire on the range's DOTDOT.
        myFixture.configureByText("util.cr", """
            class Time
              def seconds : Int
                0
              end

              def day : Int
                0
              end
            end

            def colorize_markdown(diff : Time)
              past = case diff
                     when 0.seconds..1.day then "today is the day!"
                     when 1.day..2.days    then "1 day past"
                     else                       "\#{diff.total_days.to_i} days past"
                     end
              past
            end
        """.trimIndent())
        val highlights = myFixture.doHighlighting()
        assertFalse(
            "The when-entry ranges must not be flagged as zero-arg call arguments",
            highlights.any { it.description?.contains("expected at most 0") == true },
        )
    }

    fun testSpacedBinaryMinusAfterZeroArgumentDotCallIsNotAnArgument() {
        // WhenRangeEntries.cr:1 — `diff = Time.utc - date.to_utc`: the MINUS is
        // the spaced binary operator, never a negated bare argument of the
        // zero-argument `Time.utc` dot-call. Regression protects the full
        // chain parser → extractor → DOT resolver → argument count.
        myFixture.configureByText("test.cr", """
            class Time
              def self.utc : Time
                new
              end

              def to_utc : Time
                self
              end
            end

            date = Time.utc
            diff = Time.utc - date.to_utc
        """.trimIndent())
        val highlights = myFixture.doHighlighting()
        assertFalse(
            "The spaced binary minus must not be flagged as an argument of the zero-arg dot-call",
            highlights.any { it.description?.contains("Too many arguments") == true },
        )
    }

    fun testAnnotatedSourceArrayCommaBareCallCountsBothArguments() {
        // ameba annotated_source_spec.cr:146 — `AnnotatedSource.new [] of String,
        // [...]`: the grammar's array-comma alternative keeps the leading array
        // outside the bare argument list; the argument extraction must still
        // count it, so the `issues` overload is not reported as missing.
        myFixture.configureByText("annotated.cr", """
            class Issue
            end

            class AnnotatedSource
              def initialize(@lines, annotations : Enumerable({Int32, String, String}))
                @annotations = annotations
              end

              def initialize(@lines, issues : Enumerable(Issue))
                @issues = issues
              end
            end

            annotated_source = AnnotatedSource.new [] of String, [
              {2, "", "Annotation C"},
              {1, "", "Annotation B"},
              {1, "", "Annotation A"},
            ]
        """.trimIndent())
        val highlights = myFixture.doHighlighting()
        assertFalse(
            "Both arguments must be counted for the two-overload constructor",
            highlights.any { it.description?.contains("Missing required argument") == true },
        )
        assertFalse(
            "No too-many-arguments report on the array-comma call",
            highlights.any { it.description?.contains("Too many arguments") == true },
        )
    }

    fun testLooseArrayArgumentCountsForQualifiedCall() {
        // ameba cmd_spec.cr:238 — `CLI.parse_args [...]` (whitespace-separated,
        // no comma): the array is the call's only argument, not an index postfix.
        myFixture.configureByText("cmd.cr", """
            class Path
            end

            class CLI
              def self.parse_args(args, opts = nil, output = nil)
                args
              end
            end

            opts = CLI.parse_args [
              Path["a"].to_s,
              Path["b"].to_s,
            ]
        """.trimIndent())
        val highlights = myFixture.doHighlighting()
        assertFalse(
            "The loose array argument satisfies the args parameter",
            highlights.any { it.description?.contains("Missing required argument") == true },
        )
        assertFalse(
            "No index-postfix misparse on the loose array",
            highlights.any { it.description?.contains("Too many arguments") == true },
        )
    }

    fun testTightBracketAfterQualifiedCallIsStillIndex() {
        myFixture.configureByText("idx.cr", """
            class Holder
              def values
                [] of String
              end
            end

            h = Holder.new
            first = h.values[0]
        """.trimIndent())
        val highlights = myFixture.doHighlighting()
        assertFalse(
            "The tight bracket stays an index postfix (no array-argument report)",
            highlights.any { it.description?.contains("argument") == true },
        )
    }

    fun testMacroCallArgumentsAreNotCheckedAsDirectCalls() {
        // kemal config.cr:24 — `property ... logging ...` inside `class Config`
        // met the top-level `def logging(status)` from the program closure: the
        // macro call's arguments are macro syntax, never runtime calls.
        myFixture.configureByText("helpers.cr", """
            def logging(status)
              status
            end

            def public_folder(path)
              path
            end

            macro property(names)
              names
            end
        """.trimIndent())
        myFixture.configureByText("config.cr", """
            require "./helpers"

            class Config
              property app_name, logging, public_folder
            end
        """.trimIndent())
        val highlights = myFixture.doHighlighting()
        assertFalse(
            "Macro arguments must not be measured against same-named defs",
            highlights.any { it.description?.contains("Missing required argument") == true },
        )
    }

    fun testProcLiteralParameterIsNotCheckedAsDirectCall() {
        // kemal config.cr:149 — `error` inside `handler.call(context, error)` is
        // the proc literal's own parameter, but the parameter lookup stopped at
        // the enclosing method boundary while the program closure made the
        // top-level `def error(status_code, &block)` visible.
        myFixture.configureByText("dsl.cr", """
            def error(status_code, &block)
              status_code
            end
        """.trimIndent())
        myFixture.configureByText("handler.cr", """
            require "./dsl"

            class Handler
              def call(context)
                context
              end
            end

            def add_error_handler(status_code, &handler)
              ERROR_HANDLERS[status_code] = ->(context : String, error : String) { handler.call(context, error).to_s }
            end
        """.trimIndent())
        val highlights = myFixture.doHighlighting()
        assertFalse(
            "The proc literal's parameter is a local declaration, not a call",
            highlights.any { it.description?.contains("Missing required argument") == true },
        )
    }

    fun testIndexedFirstArgumentKeepsSecondArgumentOfQualifiedCall() {
        // kemal static_file_handler_spec.cr:135 — the array-literal-comma
        // alternative of dot_call_access used to bind `["Etag"], "gzip"` as the
        // arguments of `.headers`, so etag_with_coding saw one argument and
        // reported "Missing required argument(s): 'coding'". The tight bracket
        // after the method name is the receiver's index postfix.
        myFixture.configureByText("etag.cr", """
            module Kemal
              module Utils
                def self.etag_with_coding(etag, coding)
                  etag
                end
              end
            end

            class Header
              def [](key)
                1
              end
            end

            class Response
              def headers
                Header.new
              end
            end

            class Spec
              def should(x)
                x
              end
            end

            r1 = Response.new
            r2 = Response.new
            r1.headers["Etag"].should eq Kemal::Utils.etag_with_coding(r2.headers["Etag"], "gzip")
        """.trimIndent())
        val highlights = myFixture.doHighlighting()
        assertFalse(
            "Both call arguments must reach the overload check",
            highlights.any { it.description?.contains("Missing required argument") == true },
        )
        assertFalse(
            "No swallowed-comma failure from the index postfix",
            highlights.any { it.description?.contains("Too many arguments") == true },
        )
    }

    fun testMacroBlockBodyNamedArgumentsAreNotDiagnosed() {
        // ameba typos.cr:22 — `properties do bin_path nil, as: String? end`:
        // the macro reads its block statements via prop.named_args, and `as:` is
        // the documented DSL form for the property type annotation. The named
        // argument has no method parameter and the call is never executed.
        myFixture.configureByText("props.cr", """
            macro properties(&block)
              {{ block.body }}
            end

            macro enabled(value)
              value
            end
        """.trimIndent())
        myFixture.configureByText("typos.cr", """
            require "./props"

            class Typos
              properties do
                since_version "1.6.0"
                enabled false

                bin_path nil, as: String?
              end
            end
        """.trimIndent())
        val highlights = myFixture.doHighlighting()
        assertFalse(
            "Macro block bodies hold macro data, not runtime calls",
            highlights.any { it.description?.contains("Unknown named argument") == true },
        )
        assertFalse(
            "No missing-argument report from the DSL block",
            highlights.any { it.description?.contains("Missing required argument") == true },
        )
    }

    fun testRegularMethodBlockKeepsArgumentDiagnostics() {
        // A block owned by a real method keeps ordinary diagnostics.
        myFixture.configureByText("helper.cr", """
            class Aggregator
              def each(&block)
                block
              end
            end

            class Runner
              def bin_path
                1
              end
            end
        """.trimIndent())
        myFixture.configureByText("use.cr", """
            require "./helper"

            r = Runner.new
            a = Aggregator.new
            a.each do
              r.bin_path nil, as: String?
            end
        """.trimIndent())
    }

    fun testBareCallHeredocArgumentCountsAgainstDef() {
        // ameba variable_spec.cr:102 — `scope = Scope.new as_node <<-CRYSTAL ...`:
        // the bare call's argument list holds the heredoc header marker, but
        // extractArguments only dispatched the paren form of
        // CrystalBareMethodCallExpression, so as_node saw zero arguments and
        // reported "Missing required argument(s): 'source'".
        myFixture.configureByText("helper.cr", """
            def as_node(source, *, wants_doc = false)
              source
            end

            class Scope
              def initialize(node)
                @node = node
              end

              def add_variable(v)
                v
              end
            end
        """.trimIndent())
        myFixture.configureByText("spec.cr", """
            require "./helper"

            it "returns falsy if the variable is not captured by the block" do
              scope = Scope.new as_node <<-CRYSTAL
                def method
                  a = 1
                end
                CRYSTAL

              scope.add_variable(1)
            end
        """.trimIndent())
        val highlights = myFixture.doHighlighting()
        assertFalse(
            "The heredoc marker argument satisfies the source parameter",
            highlights.any { it.description?.contains("Missing required argument") == true },
        )
    }

    fun testStringNamedArgumentLabelMatchesParameter() {
        myFixture.configureByText("test.cr", """
            def with_env(foo : String)
            end

            with_env("foo": "bar")
            with_env "foo": "bar"
        """.trimIndent())
        val highlights = myFixture.doHighlighting()
        assertFalse(
            "String labels must match parameters by their unquoted name",
            highlights.any { it.description?.contains("Unknown named argument") == true },
        )
    }

    fun testGenericStaticOverloadsAllContribute() {
        // Guards the array.cr:156 shape (`Pointer(T).malloc(size, value)`)
        // against a stale headless-audit finding: the binary overload must be
        // in the resolved pool. Needs the real pointer.cr plus index refresh;
        // without the require the receiver does not resolve at all.
        val src = java.io.File("/usr/lib/crystal")
        if (!src.isDirectory) return
        de.magynhard.crystal.CrystalTestVfsRoots.ensureStdlibRootAllowed()
        myFixture.addFileToProject("real-stdlib/pointer.cr", java.io.File(src, "pointer.cr").readText())
        de.magynhard.crystal.sdk.CrystalStdlibResolver.installDiscoveryForTests(project, testRootDisposable) {
            myFixture.addFileToProject("real-stdlib/.keep", "").virtualFile.parent
        }
        de.magynhard.crystal.sdk.CrystalStdlibResolver.installVersionForTests(project, testRootDisposable) { "Crystal 1.21.0" }
        de.magynhard.crystal.sdk.CrystalStdlibResolver.clearCachedStdlibPath(project)
        val rootVFile = de.magynhard.crystal.sdk.CrystalStdlibResolver.resolveStdlibPath(project)
        de.magynhard.crystal.sdk.CrystalStdlibIndexRefresher.refresh(
            project,
            emptyList(),
            de.magynhard.crystal.sdk.CrystalStdlibRoots.enumerate(rootVFile!!),
        )
        myFixture.configureByText("test.cr", """
            require "./real-stdlib/pointer"

            class Box(T)
              def initialize(size : Int32, value : T)
                @buffer = Pointer(T).malloc(size, value)
              end
            end
        """.trimIndent())
        val nothingFlagged = myFixture.doHighlighting().none {
            it.description?.contains("Too many arguments") == true
        }
        assertTrue(
            "The binary malloc overload must accept the call (array.cr:156 shape)",
            nothingFlagged,
        )
    }

    fun testGenericStaticOverloadExcessStillFlagged() {
        // Control for the overload test above: three arguments exceed every
        // malloc overload, so the inspection must still report.
        val src = java.io.File("/usr/lib/crystal")
        if (!src.isDirectory) return
        de.magynhard.crystal.CrystalTestVfsRoots.ensureStdlibRootAllowed()
        myFixture.addFileToProject("real-stdlib/pointer.cr", java.io.File(src, "pointer.cr").readText())
        de.magynhard.crystal.sdk.CrystalStdlibResolver.installDiscoveryForTests(project, testRootDisposable) {
            myFixture.addFileToProject("real-stdlib/.keep", "").virtualFile.parent
        }
        de.magynhard.crystal.sdk.CrystalStdlibResolver.installVersionForTests(project, testRootDisposable) { "Crystal 1.21.0" }
        de.magynhard.crystal.sdk.CrystalStdlibResolver.clearCachedStdlibPath(project)
        val rootVFile = de.magynhard.crystal.sdk.CrystalStdlibResolver.resolveStdlibPath(project)
        de.magynhard.crystal.sdk.CrystalStdlibIndexRefresher.refresh(
            project,
            emptyList(),
            de.magynhard.crystal.sdk.CrystalStdlibRoots.enumerate(rootVFile!!),
        )
        myFixture.configureByText("test.cr", """
            require "./real-stdlib/pointer"

            Pointer(Int32).malloc(1, 2, 3)
        """.trimIndent())
        val highlights = myFixture.doHighlighting()
        assertTrue(
            "Three arguments exceed every malloc overload and must be flagged",
            highlights.any { it.description?.contains("Too many arguments") == true },
        )
    }

    fun testLooseGroupedFirstArgCountsTrailingBareTail() {
        // `restrict (X), context` parses as call_args plus a trailing bare
        // tail outside the parens; both halves must count, or the present
        // second argument is reported missing (restrictions.cr:989 shape).
        myFixture.configureByText("test.cr", """
            def restrict(other, context)
            end

            restrict (flag || other), context
        """.trimIndent())
        val highlights = myFixture.doHighlighting()
        assertFalse(
            "Both arguments are present and must be counted",
            highlights.any {
                it.description?.contains("Too many arguments") == true ||
                    it.description?.contains("Missing required argument") == true
            },
        )
    }

    fun testMultipleTrailingBareArgsCounted() {
        myFixture.configureByText("test.cr", """
            def take(a, b, c, d)
            end

            take((a), b, c, d)
        """.trimIndent())
        val highlights = myFixture.doHighlighting()
        assertFalse(
            "All four arguments are present and must be counted",
            highlights.any {
                it.description?.contains("Too many arguments") == true ||
                    it.description?.contains("Missing required argument") == true
            },
        )
    }

    fun testGenuineUnderArityStillReported() {
        myFixture.configureByText("test.cr", """
            def take(a, b)
            end

            take((a))
        """.trimIndent())
        val highlights = myFixture.doHighlighting()
        assertTrue(
            "A genuinely missing argument must still be reported",
            highlights.any { it.description?.contains("Missing required argument") == true },
        )
    }

    fun testBareNewWithLeadingArrayCountsAgainstInitialize() {
        // ast.cr: `new [name], global` forwards to `initialize(@names, @global)`,
        // so both arguments are consumed and no arity diagnostic may fire.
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
        val highlights = myFixture.doHighlighting()
        assertTrue(
            "Forwarded bare `new` calls must not flag argument counts, got: " +
                highlights.mapNotNull { it.description },
            highlights.none {
                it.description?.contains("Too many arguments") == true ||
                    it.description?.contains("Missing required argument") == true
            },
        )
    }

    fun testWrapPlusAfterBareCallIsBinary() {
        // bigint.cr: `size &+ s.size` is a binary wrapping add, not a call
        // `size(...)` with a unary argument — no arity diagnostic may fire.
        myFixture.configureByText("test.cr", """
            class Vec
              def size : Int32
                0
              end
              def capacity : Int32
                0
              end
              def try_extend(s) : Bool
                if size &+ s.size <= capacity
                  true
                else
                  false
                end
              end
            end
        """.trimIndent())
        val highlights = myFixture.doHighlighting()
        assertTrue(
            "Binary wrapping operators must not flag argument counts, got: " +
                highlights.mapNotNull { it.description },
            highlights.none {
                it.description?.contains("Too many arguments") == true ||
                    it.description?.contains("Missing required argument") == true
            },
        )
    }

    fun testGenuineExtraArgumentStillReported() {
        myFixture.configureByText("test.cr", """
            def size : Int32
              0
            end

            size(<error descr="Too many arguments: expected at most 0, got 2">1</error>, <error descr="Too many arguments: expected at most 0, got 2">2</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testHeredocMarkerCommaBodyKeepsArity() {
        // ast.cr/spec shape: `assert_error <<-CRYSTAL,` + body + trailing arg.
        // The body interrupts the argument list but is not an argument itself,
        // so both call arguments are counted and no arity diagnostic may fire.
        myFixture.configureByText("test.cr", """
            def assert_error(data, message)
            end

            exc = assert_error <<-CRYSTAL,
              body line
              CRYSTAL
              "must be implemented"
        """.trimIndent())
        val highlights = myFixture.doHighlighting()
        assertTrue(
            "Interrupted heredoc bodies must not disturb argument counts, got: " +
                highlights.mapNotNull { it.description },
            highlights.none {
                it.description?.contains("Too many arguments") == true ||
                    it.description?.contains("Missing required argument") == true
            },
        )
    }

    fun testMacroSplatFragmentParameterSuppressesCountDiagnostics() {
        myFixture.configureByText("test.cr", """
            def generated({{ items.splat }})
            end

            generated(1, 2)
        """.trimIndent())
        val highlights = myFixture.doHighlighting()
        assertFalse(
            "A macro splat fragment expands to unknown arity and must not flag argument counts",
            highlights.any {
                it.description?.contains("Too many arguments") == true ||
                    it.description?.contains("Missing required argument") == true
            },
        )
    }

    fun testTightMultiplicationInNamedArgumentKeepsAllArguments() {
        // reply's expression_editor.cr: `move_abs_cursor(x: indent*2, y: @y + 1)`.
        // The tight `*` must stay binary; otherwise `indent` greedily binds
        // `*2, y: ...` as its own bare arguments and the enclosing call reports
        // the present `y` as missing.
        myFixture.configureByText("test.cr", """
            class Editor
              private def move_abs_cursor(@x, @y)
              end

              def insert_new_line(indent)
                move_abs_cursor(x: indent*2, y: @y + 1)
              end
            end
        """.trimIndent())
        val highlights = myFixture.doHighlighting()
        assertTrue(
            "A tight binary `*` in a named argument must not strand later arguments, got: " +
                highlights.mapNotNull { it.description },
            highlights.none {
                it.description?.contains("Missing required argument") == true ||
                    it.description?.contains("Too many arguments") == true
            },
        )
    }

    // ==================== Bracket calls (`Foo[]`, `Foo[1]`) ====================

    fun testBracketCallMissingArgumentIsReported() {
        myFixture.configureByText("test.cr", """
            class Foo
              def self.[](x)
                x
              end
            end
            Foo<error descr="Missing required argument(s): 'x'">[]</error>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBracketCallExcessArgumentIsReported() {
        myFixture.configureByText("test.cr", """
            class Foo
              def self.[](x)
                x
              end
            end
            Foo[1, <error descr="Too many arguments: expected at most 1, got 2">2</error>]
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBracketCallExactArityStaysClean() {
        myFixture.configureByText("test.cr", """
            class Foo
              def self.[]
                42
              end
              def self.[](x)
                x
              end
            end
            Foo[]
            Foo[1]
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBracketCallMacroBackedStaysClean() {
        myFixture.configureByText("test.cr", """
            Int64[]
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBracketCallUnknownReceiverStaysClean() {
        myFixture.configureByText("test.cr", """
            Nope[]
            Nope[1]
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBracketCallInstanceMissingArgumentIsReported() {
        myFixture.configureByText("test.cr", """
            class Cfg
              def [](x)
                x
              end
            end
            c = Cfg.new
            c<error descr="Missing required argument(s): 'x'">[]</error>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBracketCallInstanceExactArityStaysClean() {
        myFixture.configureByText("test.cr", """
            class Box
              def [](i : Int32)
                i
              end
            end
            b = Box.new
            b[0]
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBracketCallInstanceWithoutTargetStaysClean() {
        myFixture.configureByText("test.cr", """
            arr = [1, 2, 3]
            arr[0]
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testNarrowedReceiverEnablesArgumentDiagnostic() {
        myFixture.configureByText("test.cr", """
            class Service
              def run(arg)
              end
            end
            def execute(value : Service?)
              if value
                value.<error descr="Missing required argument(s): 'arg'">run</error>
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRemainingUnionReceiverStaysSilent() {
        myFixture.configureByText("test.cr", """
            class Service
              def run(arg)
              end
            end
            def execute(value : Service?)
              value.run
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Lib fun calls ====================

    fun testLibFunMissingArgumentIsReported() {
        myFixture.configureByText("test.cr", """
            lib LibC
              fun exit(status : Int32) : NoReturn
            end
            LibC.<error descr="Missing required argument(s): 'status'">exit</error>()
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testLibFunExcessArgumentIsReported() {
        myFixture.configureByText("test.cr", """
            lib LibC
              fun exit(status : Int32) : NoReturn
            end
            LibC.exit(1, <error descr="Too many arguments: expected at most 1, got 2">2</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testLibFunExactArityStaysClean() {
        myFixture.configureByText("test.cr", """
            lib LibC
              fun exit(status : Int32) : NoReturn
              fun getpid() : Int32
            end
            LibC.exit(1)
            LibC.getpid()
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testLibFunUnnamedMissingUsesCountMessage() {
        myFixture.configureByText("test.cr", """
            lib TestLib
              fun pack(Int32, Int32)
            end
            TestLib.<error descr="wrong number of arguments for 'TestLib#pack' (given 0, expected 2)">pack</error>()
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testLibFunUnnamedPartialUsesCountMessage() {
        myFixture.configureByText("test.cr", """
            lib TestLib
              fun pack(Int32, Int32)
            end
            TestLib.<error descr="wrong number of arguments for 'TestLib#pack' (given 1, expected 2)">pack</error>(1)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testLibFunUnnamedExcessIsReported() {
        myFixture.configureByText("test.cr", """
            lib TestLib
              fun pack(Int32, Int32)
            end
            TestLib.pack(1, 2, <error descr="Too many arguments: expected at most 2, got 3">3</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testLibFunNamedMissingIsReported() {
        myFixture.configureByText("test.cr", """
            lib TestLib
              fun add(a : Int32, b : Int32) : Int32
            end
            TestLib.<error descr="Missing required argument(s): 'b'">add</error>(a: 1)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testLibFunUnknownNamedIsReported() {
        myFixture.configureByText("test.cr", """
            lib TestLib
              fun add(a : Int32, b : Int32) : Int32
            end
            TestLib.add(a: 1, <error descr="Unknown named argument 'z'">z: 2</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testLibFunEmptyParensEnforcesZeroArity() {
        myFixture.configureByText("test.cr", """
            lib TestLib
              fun nop()
            end
            TestLib.nop()
            TestLib.nop(<error descr="Too many arguments: expected at most 0, got 1">1</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testLibFunVariadicStaysClean() {
        myFixture.configureByText("test.cr", """
            lib TestLib
              fun flex(x : Int32, ...)
            end
            TestLib.flex(1)
            TestLib.flex(1, 2, 3)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testLibFunWithoutParameterListStaysClean() {
        myFixture.configureByText("test.cr", """
            lib TestLib
              fun getch = GetChar
            end
            TestLib.getch(1)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testLibFunUnknownStaysClean() {
        myFixture.configureByText("test.cr", """
            Nope.exit(1)
            lib LibC
              fun exit(status : Int32) : NoReturn
            end
            LibC.nope(1)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Macro calls (joint method+macro pool) ====================

    fun testMacroOnlyMissingIsReported() {
        myFixture.configureByText("test.cr", """
            macro bar(a, b)
            end
            <error descr="Missing required argument(s): 'b'">bar</error>(1)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testMacroOnlyExactAndDefaultsAndSplatStayClean() {
        myFixture.configureByText("test.cr", """
            macro bar(a, b)
            end
            macro with_default(a, b = 1)
            end
            macro splatty(*args)
            end
            bar(1, 2)
            with_default(1)
            with_default(1, 2)
            splatty(1, 2, 3)
            splatty()
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testMacroOnlyExcessIsReported() {
        myFixture.configureByText("test.cr", """
            macro bar(a, b)
            end
            bar(1, 2, <error descr="Too many arguments: expected at most 2, got 3">3</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testMacroOnlyUnknownNamedIsReported() {
        myFixture.configureByText("test.cr", """
            macro named(a = 1)
            end
            named(1)
            named(a: 2)
            named(<error descr="Unknown named argument 'zzz'">zzz: 1</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testMacroWithBlockStaysClean() {
        myFixture.configureByText("test.cr", """
            macro wrap(a)
              {{ yield }}
            end
            wrap(1) do
              2
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testJointPoolMacroAcceptanceSuppressesDefExcess() {
        myFixture.configureByText("test.cr", """
            macro bar(a, b)
            end
            def bar(a)
            end
            bar(1)
            bar(1, 2)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testJointPoolBlameStaysWithDefs() {
        myFixture.configureByText("test.cr", """
            macro bar(a, b)
            end
            def bar(a)
            end
            bar(1, <error descr="Too many arguments: expected at most 1, got 3">2</error>, <error descr="Too many arguments: expected at most 1, got 3">3</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testUnrequiredMacroStaysSilent() {
        myFixture.addFileToProject("ffi.cr", """
            macro bar(a, b)
            end
        """.trimIndent())
        myFixture.configureByText("test.cr", """
            bar(1)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRequiredMacroIsChecked() {
        myFixture.addFileToProject("ffi.cr", """
            macro bar(a, b)
            end
        """.trimIndent())
        myFixture.configureByText("test.cr", """
            require "./ffi"

            <error descr="Missing required argument(s): 'b'">bar</error>(1)
            bar(1, 2)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testTypeOwnedMacroIsInvisibleAtTopLevel() {
        myFixture.configureByText("test.cr", """
            class Foo
              macro bar(a)
              end
            end
            bar(1)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testDotCallJointPoolMacroAcceptanceSuppressesDefExcess() {
        myFixture.configureByText("test.cr", """
            class Foo
              macro bar(a, b)
              end
              def self.bar(a)
              end
            end
            Foo.bar(1, 2)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testDotCallWithoutMacroStillReportsExcess() {
        myFixture.configureByText("test.cr", """
            class Foo
              def self.bar(a)
              end
            end
            Foo.bar(1, <error descr="Too many arguments: expected at most 1, got 2">2</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Chained calls ====================

    private fun chainedFixture(): String = """
        class Response
          def status(code : Symbol) : Response
            self
          end
          def json(payload : String)
          end
        end
        env = Response.new
    """.trimIndent()

    fun testChainedCallBadOuterArgIsReported() {
        myFixture.configureByText("test.cr", """
            ${chainedFixture()}
            env.status(:not_found).json("a", <error descr="Too many arguments: expected at most 1, got 2">"b"</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testChainedCallCleanStaysClean() {
        myFixture.configureByText("test.cr", """
            ${chainedFixture()}
            env.status(:not_found).json("ok")
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testChainedCallMissingOuterArgIsReported() {
        myFixture.configureByText("test.cr", """
            ${chainedFixture()}
            env.status(:not_found).<error descr="Missing required argument(s): 'payload'">json</error>()
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testChainedCallUntypedPredecessorStaysClean() {
        myFixture.configureByText("test.cr", """
            class Response
              def status(code)
                self
              end
              def json(payload : String)
              end
            end
            env = Response.new
            env.status(:not_found).json(42)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testChainedCallAmbiguousPredecessorStaysClean() {
        myFixture.configureByText("test.cr", """
            class Response
              def status(code : Symbol) : Response
                self
              end
              def status(code : Symbol, flag = true) : String
                ""
              end
              def json(payload : String)
              end
            end
            env = Response.new
            env.status(:not_found).json(42)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testChainedCallBrokenInnerReportsInnerOnly() {
        myFixture.configureByText("test.cr", """
            ${chainedFixture()}
            env.status(:a, <error descr="Too many arguments: expected at most 1, got 2">:b</error>).json("ok")
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testChainedCallUnionReturnStaysClean() {
        myFixture.configureByText("test.cr", """
            class Response
              def status(code : Symbol) : Response | Nil
                self
              end
              def json(payload : String)
              end
            end
            env = Response.new
            env.status(:not_found).json(42)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testChainedCallThreeLinks() {
        myFixture.configureByText("test.cr", """
            class Store
              def fetch(key : Symbol) : Response
                Response.new
              end
            end
            ${chainedFixture()}
            store = Store.new
            store.fetch(:k).status(:not_found).json("a", <error descr="Too many arguments: expected at most 1, got 2">"b"</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testChainedCallArgumentlessInnerLink() {
        myFixture.configureByText("test.cr", """
            ${chainedFixture()}
            class Mid
              def wrap : Response
                Response.new
              end
            end
            mid = Mid.new
            mid.wrap.json("a", <error descr="Too many arguments: expected at most 1, got 2">"b"</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Callee-filling macro parameters ====================

    /**
     * stdlib concurrent.cr shape: the `spawn` macro receives the compiler's
     * call node as its leading `call` parameter, which no call site ever
     * spells. Measuring the macro parameter list as a call-argument contract
     * reported "Missing required argument(s): 'call'" on every `spawn { … }`.
     */
    fun testMacroWithCalleeParameterStaysClean() {
        myFixture.configureByText("test.cr", """
            macro spawn(call, *, name = nil, same_thread = false, &block)
              {{ call }}
            end
            spawn { 1 }
            spawn(name: "worker") { 1 }
            spawn 1
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testMacroWithCalleeParameterAndMethodStaysClean() {
        myFixture.configureByText("test.cr", """
            macro spawn(call, *, name = nil, same_thread = false, &block)
              {{ call }}
            end
            def spawn(*, name : String? = nil, same_thread = false, &block)
            end
            spawn { 1 }
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testMacroWithoutCalleeParameterStillReportsMissing() {
        myFixture.configureByText("test.cr", """
            macro bar(a, b)
            end
            <error descr="Missing required argument(s): 'b'">bar</error>(1)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testDefCalleeNamedParameterStaysRequired() {
        myFixture.configureByText("test.cr", """
            def foo(call)
            end
            <error descr="Missing required argument(s): 'call'">foo</error>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testMacroWithCalleeParameterStillReportsMissingNamedOnly() {
        // Compiler (crystal eval): `macro m(call, *, name); m` →
        // "missing arguments: call, name". The `call` slot is compiler-bound
        // (unreportable), the named-only `name` stays checkable. Parenthesized
        // form: an argumentless bare name stays silent whenever a macro of that
        // name exists (pre-existing rule).
        myFixture.configureByText("test.cr", """
            macro needs(call, *, name)
            end
            <error descr="Missing required argument(s): 'name'">needs</error>()
            needs(name: "x")
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testMacroWithCalleeParameterStillReportsUnknownNamed() {
        myFixture.configureByText("test.cr", """
            macro spawnish(call, *, name = nil)
            end
            spawnish(<error descr="Unknown named argument 'zzz'">zzz: 1</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Macro-hook-generated constructors ====================

    /**
     * stdlib LSP shape (`module Initializer` with `macro included` defining
     * `self.new(**args)` for every includer): no written `initialize` exists,
     * but the implicit zero-argument constructor must not apply — the hook
     * may generate constructors invisibly.
     */
    fun testMacroIncludedHookSuppressesImplicitConstructor() {
        myFixture.configureByText("test.cr", """
            module Initializer
              macro included
                def generated_helper
                end
              end
            end
            class Request
              include Initializer
            end
            Request.new(id: 0)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testMacroIncludedHookSuppressesImplicitStructConstructor() {
        myFixture.configureByText("test.cr", """
            module Initializer
              macro included
                def generated_helper
                end
              end
            end
            struct Params
              include Initializer
            end
            Params.new(token: "x")
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testMacroInheritedHookSuppressesImplicitConstructor() {
        myFixture.configureByText("test.cr", """
            class Base
              macro inherited
                def generated_helper
                end
              end
            end
            class Child < Base
            end
            Child.new(id: 0)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testEmptyMacroHookKeepsImplicitConstructor() {
        myFixture.configureByText("test.cr", """
            module EmptyHook
              macro included
              end
            end
            class UsesEmpty
              include EmptyHook
            end
            UsesEmpty.new(<error descr="Too many arguments: expected at most 0, got 1">1</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testPropertyOnlyClassKeepsImplicitConstructor() {
        myFixture.configureByText("test.cr", """
            class WithProp
              property x : Int32
            end
            WithProp.new(<error descr="Too many arguments: expected at most 0, got 1">1</error>)
            WithProp.new
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Overloads across reopened types ====================

    /**
     * crystalline ext/compiler.cr shape: a reopened struct adds an overload
     * that forwards to a wider overload (with a `location:` named argument)
     * from another declaration of the same type. The call must resolve
     * against the union of all overloads.
     */
    fun testReopenedTypeOverloadsShareOnePoolSameFile() {
        myFixture.configureByText("test.cr", """
            struct Widget
              private def run(vars, owner, name, info, freeze_type = true)
              end
              private def run(vars, owner, name, type, location = nil, freeze_type = true)
              end
            end
            struct Widget
              private def run(vars, owner, name, info, freeze_type = true)
                run(vars, owner, name, info, freeze_type: freeze_type, location: 1)
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testReopenedTypeOverloadsShareOnePoolAcrossRequire() {
        myFixture.addFileToProject("base.cr", """
            struct Widget
              private def run(vars, owner, name, info, freeze_type = true)
              end
              private def run(vars, owner, name, type, location = nil, freeze_type = true)
              end
            end
        """.trimIndent())
        myFixture.configureByText("test.cr", """
            require "./base"

            struct Widget
              private def run(vars, owner, name, info, freeze_type = true)
                run(vars, owner, name, info, freeze_type: freeze_type, location: 1)
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testReopenedNamespacedTypeOverloadsShareOnePool() {
        myFixture.addFileToProject("base.cr", """
            module Crystal
              struct Widget
                private def run(vars, owner, name, info, freeze_type = true)
                end
                private def run(vars, owner, name, type, location = nil, freeze_type = true)
                end
              end
            end
        """.trimIndent())
        myFixture.configureByText("test.cr", """
            require "./base"

            module Crystal
              struct Widget
                private def run(vars, owner, name, info, freeze_type = true)
                  run(vars, owner, name, info, freeze_type: freeze_type, location: 1)
                end
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testStandaloneReopenedTypeWithUnavailableOverloadsStaysSuppressed() {
        myFixture.addFileToProject("base.cr", """
            struct Widget
              private def run(vars, owner, name, info, freeze_type = true)
              end
              private def run(vars, owner, name, type, location = nil, freeze_type = true)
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
              private def run(vars, owner, name, info, freeze_type = true)
                run(vars, owner, name, info, freeze_type: freeze_type, location: 1)
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== R1.1 Reopened record + custom self.new ====================

    fun testReopenedRecordWithCustomSelfNewAcceptsBothCustomAndSynthesizedOverloads() {
        myFixture.configureByText("token.cr", """
            class Object
            end
            struct Value < Object
            end
            abstract struct Struct < Value
            end
            record DelimiterState,
              kind : Symbol,
              nest : Int32,
              end : Char,
              open_count : Int32 = 0,
              payload

            struct DelimiterState
              def self.new(kind : Symbol, nest : Int32, end_char : Char)
                new(kind, nest, end_char, 0, nil)
              end

              def self.new(kind : Symbol, end_char : Char)
                new(kind, 0, end_char, 0, nil)
              end
            end

            DelimiterState.new(:string, '"')
            DelimiterState.new(:string, 1, '"')
            DelimiterState.new(:heredoc, 0, '>', 1, "EOF")
            DelimiterState.<error descr="Missing required argument(s): 'end_char'">new</error>(:string)
            DelimiterState.new(:string, 0, <error descr="Too many arguments: expected at most 2, got 6">'>'</error>, <error descr="Too many arguments: expected at most 2, got 6">1</error>, <error descr="Too many arguments: expected at most 2, got 6">"EOF"</error>, <error descr="Too many arguments: expected at most 2, got 6">99</error>)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== R1.2 Receiver-less `new` ====================

    fun testBareNewInsideExplicitReceiverMethodUsesOwnerConstructorNotGlobalNew() {
        myFixture.addFileToProject("pull_parser.cr", """
            class PullParser
              def initialize(input : String)
              end
            end
        """.trimIndent())
        myFixture.configureByText("from_json.cr", """
            require "./pull_parser"

            class Array(T)
              def initialize
              end
              def initialize(size : Int32, value : T)
              end
            end

            def Array.from_json(pull : PullParser)
              ary = new
              ary2 = new(4, 0)
              new(1, 2, <error descr="Too many arguments: expected at most 2, got 3">3</error>)
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBareNewInsideSelfNewAndConstantInitializerUsesOwnerConstructor() {
        myFixture.configureByText("location.cr", """
            class PullParser
              def initialize(input : String, strict : Bool)
              end
            end
            class Location
              UTC = new("UTC")
              BAD = <error descr="Missing required argument(s): 'name'">new</error>()

              def initialize(@name : String)
              end

              def self.from_default
                new("default")
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Round 3: Object polymorphic bare new & cross-file private top-level ====================

    fun testPolymorphicBareNewInsideObjectFromJsonDoesNotReportAgainstObjectNew() {
        myFixture.configureByText("from_json.cr", """
            class Object
              def initialize
              end
            end

            class PullParser
            end

            def Object.from_json(pull : PullParser)
              new(pull)
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testArgumentlessImplicitSelfCallIgnoresCrossFilePrivateTopLevelWhileVisibleTopLevelStillWarns() {
        myFixture.addFileToProject("other.cr", """
            private def parse_scalar(ctx, node, type)
            end

            def need_arg(x)
            end
        """.trimIndent())
        myFixture.configureByText("parser.cr", """
            require "./other"

            module YAML
              class Parser
                protected def parse_scalar
                end

                def parse_node
                  parse_scalar
                end
              end
            end

            def caller
              <error descr="Missing required argument(s): 'x'">need_arg</error>
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testPolymorphicBareNewInsideAbstractRootTypeNumberStaysClean() {
        myFixture.configureByText("number_from_form.cr", """
            struct Number
            end

            def Number.from_www_form(value : String)
              new value, whitespace: false
            end

            class Concrete
              def self.make(value : String)
                new(<error descr="Too many arguments: expected at most 0, got 1">value</error>)
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBareArgumentTernaryIsNotMisreadAsNamedArgument() {
        myFixture.configureByText("tracing_ternary.cr", """
            def write(ch : Char)
            end

            def emit(flag : Bool)
              write flag ? '1' : '0'
              write <error descr="Unknown named argument 'bogus'">bogus: '1'</error>
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBlockPassInBareCallDoesNotSwallowOuterCommaArgument() {
        myFixture.configureByText("parser_try.cr", """
            def parse_description(desc, video_id)
            end

            def parse(renderer, video_id)
              parse_description(renderer.try &.dig?("attributedDescription"), video_id)
              <error descr="Missing required argument(s): 'video_id'">parse_description</error>(renderer.try &.dig?("attributedDescription"))
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }
}
