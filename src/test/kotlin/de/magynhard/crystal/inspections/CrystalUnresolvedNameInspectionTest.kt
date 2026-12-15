package de.magynhard.crystal.inspections

import com.intellij.testFramework.fixtures.BasePlatformTestCase

class CrystalUnresolvedNameInspectionTest : BasePlatformTestCase() {

    override fun setUp() {
        super.setUp()
        myFixture.enableInspections(CrystalUnresolvedNameInspection::class.java)
    }

    // ==================== Bare identifiers ====================

    fun testTopLevelFunParametersResolveInsideBody() {
        myFixture.configureByText("divmod128.cr", """
            fun __divti3(a : Int128, b : Int128) : Int128
              puts a
              puts b
              puts <warning descr="Cannot find 'missing_local'">missing_local</warning>
              a
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testInheritedNestedTypeFromSuperclassStaysCleanWhileMissingStillWarns() {
        myFixture.configureByText("udp_socket.cr", """
            class Socket
              enum Family
                INET
              end
            end

            class IPSocket < Socket
            end

            class UDPSocket < IPSocket
              def initialize(family : Family = Family::INET)
                puts family
                <warning descr="Cannot find 'MissingNested'">MissingNested</warning>.new
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testOutArgumentDeclaresLocalVariableForFollowingReads() {
        myFixture.configureByText("pcre_out.cr", """
            lib LibPCRE
              fun compile(pattern : UInt8*, errptr : UInt8**, erroffset : Int32*) : Void*
            end

            def parse(source : String)
              LibPCRE.compile(source.to_unsafe, out errptr, out erroffset)
              puts errptr
              puts erroffset
              puts <warning descr="Cannot find 'undeclared_out'">undeclared_out</warning>
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testQualifiedMacroCallOnModuleStaysClean() {
        myFixture.configureByText("qualified_macro.cr", """
            module Fast
              macro try_it(x)
                {{x}}
              end
            end

            def run
              Fast.try_it 1
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testEnumNewWithIntegerValueStaysClean() {
        myFixture.configureByText("status.cr", """
            enum Status
              Ok       = 200
              NotFound = 404
            end

            def make(code : Int32)
              Status.new(code)
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testGroupedAssignmentInAndConditionBindsTargetAndLaterReads() {
        myFixture.configureByText("query.cr", """
            def methods_for(type_name, methods)
              if methods.empty? && (base_name = type_name.split('(').first?) && base_name != type_name
                puts base_name
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testIfConditionAssignmentBindsInsideNestedBlock() {
        myFixture.configureByText("channels.cr", """
            def get_batch_channels(finished_channel, channels)
              final = [] of String
              channels.size.times do
                if ucid = finished_channel.receive
                  final << ucid
                end
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testGeneratedTypeNamesAsCallArgumentsStayClean() {
        myFixture.configureByText("big_int.cr", """
            def to_primitive_u(type)
            end
            def to_primitive_u!(type)
            end
            {% for n in [8, 16, 32, 64, 128] %}
              def to_u{{n}} : UInt{{n}}
                to_primitive_u(UInt{{n}})
              end
              def to_u{{n}}! : UInt{{n}}
                to_primitive_u!(UInt{{n}})
              end
            {% end %}
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testForallConstantsUsedAsDotReceiversStayClean() {
        myFixture.configureByText("big_int.cr", """
            private def to_primitive_i_positive(type : T.class) : T forall T
              mask = T::MAX >> 1
              mask
            end
            private def to_primitive_i_negative(type : T.class) : T forall T
              limit = T::MIN.abs_unsigned
              limit
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testMacroArgumentWithWhitespaceDoesNotHideUnknownCallee() {
        myFixture.configureByText("test.cr", """
            def consume(type)
            end
            consume(<warning descr="Cannot find 'UInt'">UInt</warning> {{8}})
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testForallDoesNotHealAbsoluteOrOutOfScopeConstantPaths() {
        myFixture.configureByText("test.cr", """
            def convert(type : T.class) forall T
              T::MAX
              ::<warning descr="Cannot find 'T'">T</warning>::MAX
            end
            <warning descr="Cannot find 'T'">T</warning>::MIN
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testMacroInterpolatedReturnTypeDoesNotReportItsStaticPrefix() {
        myFixture.configureByText("big_int.cr", """
            {% for n in [8, 16, 32, 64, 128] %}
              def to_u{{n}} : UInt{{n}}
              end
            {% end %}
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testForallTypeParameterIsKnownInSignatureAndBody() {
        myFixture.configureByText("big_int.cr", """
            struct BigInt
              private def to_primitive_i(type : T.class) : T forall T
                value : T
                T.zero
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testForallTypeParametersDoNotLeakToOtherMethodsOrTopLevel() {
        myFixture.configureByText("test.cr", """
            def convert(type : T.class) : T forall T
            end
            def other(type : <warning descr="Cannot find 'T'">T</warning>.class) : <warning descr="Cannot find 'T'">T</warning>
            end
            value : <warning descr="Cannot find 'T'">T</warning>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testForallBindsEveryDeclaredNameButNotUnknownTypes() {
        myFixture.configureByText("test.cr", """
            def convert(left : T.class, right : U.class) : U forall T, U
              value : <warning descr="Cannot find 'MissingType'">MissingType</warning>
              U.zero
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testNonInterpolatedTypesStillWarnInsideMacroLoops() {
        myFixture.configureByText("test.cr", """
            {% for n in [8, 16] %}
              def generated{{n}} : UInt{{n}}
              end
              def fixed : <warning descr="Cannot find 'UInt'">UInt</warning>
              end
            {% end %}
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testConditionalFfiAliasConstructorReceiverStaysClean() {
        myFixture.addFileToProject("lib_gmp.cr", """
            lib LibGMP
              {% if flag?(:win32) %}
                alias MpLimb = UInt64
              {% else %}
                alias MpLimb = UInt32
              {% end %}
            end
        """.trimIndent())
        myFixture.configureByText("big_int.cr", """
            require "./lib_gmp"
            struct BigInt
              def self.build(num : Int32)
                LibGMP::MpLimb.new!(num)
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testFfiAliasInOtherLibraryDoesNotHealReceiver() {
        myFixture.addFileToProject("libs.cr", "lib LibGMP\nend\nlib Other\nalias MpLimb = UInt64\nend")
        myFixture.configureByText("main.cr", """
            require "./libs"
            LibGMP::<warning descr="Cannot find 'MpLimb'">MpLimb</warning>.new!(1)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testUnrequiredFfiAliasDoesNotHealReceiver() {
        myFixture.addFileToProject("lib_gmp.cr", "lib LibGMP\nalias MpLimb = UInt64\nend")
        myFixture.configureByText("main.cr", """
            <weak_warning descr="Cannot find 'LibGMP'">LibGMP</weak_warning>::<warning descr="Cannot find 'MpLimb'">MpLimb</warning>.new!(1)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testLexicalFfiAliasReceiverStaysClean() {
        myFixture.addFileToProject("lib_gmp.cr", "module Big\nlib LibGMP\nalias MpLimb = UInt64\nend\nend")
        myFixture.configureByText("main.cr", """
            require "./lib_gmp"
            module Big
              LibGMP::MpLimb.new!(1)
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testAbsoluteFfiAliasReceiverBypassesLexicalLibrary() {
        myFixture.addFileToProject("lib_gmp.cr", """
            lib LibGMP
              alias MpLimb = UInt64
            end
            module Big
              lib LibGMP
              end
            end
        """.trimIndent())
        myFixture.configureByText("main.cr", """
            require "./lib_gmp"
            module Big
              ::LibGMP::MpLimb.new!(1)
              LibGMP::<warning descr="Cannot find 'MpLimb'">MpLimb</warning>.new!(1)
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBangPropertiesExposePlainReadersInBenchmarkStatistics() {
        myFixture.configureByText("test.cr", """
            module Benchmark
              module IPS
                class Entry
                  property! cycles : Int32
                  property! mean : Float64
                  property! variance : Float64
                  property! stddev : Float64
                  property! slower : Float64

                  def calculate
                    @cycles = 1 if cycles <= 0
                    @variance = mean ** 2
                    @stddev = variance
                    @relative_stddev = 100.0 * (stddev / mean)
                    iteration_time = 1.0 / mean
                    if slower == 1.0
                      "fastest"
                    else
                      sprintf "%5.2f× slower", slower
                    end
                  end
                end
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBangGetterAndPropertyExposePlainAndQueryReaders() {
        myFixture.configureByText("test.cr", """
            class Entry
              getter! cycles : Int32
              property! mean : Float64
              def use
                puts cycles
                puts cycles?
                puts mean
                puts mean?
              end
              def use_other(other : Entry)
                puts other.cycles
                puts other.cycles?
                puts other.mean
                puts other.mean?
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testSetterAndQueryOnlyMacrosDoNotDeclarePlainReader() {
        myFixture.configureByText("test.cr", """
            class Entry
              setter cycles : Int32
              getter? ready : Bool
              def use
                puts <warning descr="Cannot find 'cycles'">cycles</warning>
                puts <warning descr="Cannot find 'ready'">ready</warning>
                puts ready?
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBangPropertyInUnrelatedTypeDoesNotHealMissingName() {
        myFixture.configureByText("test.cr", """
            class Other
              property! cycles : Int32
            end
            class Entry
              def use
                puts <warning descr="Cannot find 'cycles'">cycles</warning>
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testCompilerAnnotationsStayKnownWithoutSdk() {
        myFixture.configureByText("test.cr", """
            @[Deprecated("Use another method")]
            @[AlwaysInline]
            def run
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testMisspelledAnnotationWarns() {
        myFixture.configureByText("test.cr", """
            @[<warning descr="Cannot find 'Deprecatted'">Deprecatted</warning>]
            def run
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testIncompleteAnnotationDoesNotReportMissingName() {
        myFixture.configureByText("test.cr", "@[Deprecatted(")
        assertFalse(myFixture.doHighlighting().any { it.description?.startsWith("Cannot find") == true })
    }

    fun testNamespacedBuiltinSpellingIsNotAutomaticallyKnown() {
        myFixture.configureByText("test.cr", """
            @[Other::<warning descr="Cannot find 'Deprecated'">Deprecated</warning>]
            class Job
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testAnnotationArgumentsAreNotOrdinaryNameReads() {
        myFixture.configureByText("test.cr", """
            annotation Mark
            end
            @[Mark(UnknownMetadata, unknown_metadata(), MissingType.new)]
            class Job
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRequiredQualifiedAnnotationStaysClean() {
        myFixture.addFileToProject("marks.cr", "module Outer\nannotation Mark\nend\nend")
        myFixture.configureByText("test.cr", """
            require "./marks"
            @[Outer::Mark]
            class Job
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testUnrequiredAnnotationIsWeakWarning() {
        myFixture.addFileToProject("marks.cr", "annotation Mark\nend")
        myFixture.configureByText("test.cr", """
            @[<weak_warning descr="Cannot find 'Mark'">Mark</weak_warning>]
            class Job
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testOrdinaryTypeDoesNotHideUnknownAnnotation() {
        myFixture.configureByText("test.cr", """
            class Mark
            end
            @[<warning descr="Cannot find 'Mark'">Mark</warning>]
            class Job
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testKnownNamespaceDoesNotHideUnknownAnnotationMember() {
        myFixture.configureByText("test.cr", """
            module Outer
            end
            @[Outer::<warning descr="Cannot find 'Missing'">Missing</warning>]
            class Job
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testLexicallyVisibleNestedConstructorStaysClean() {
        myFixture.configureByText("test.cr", """
            class Hash
              struct Entry(K, V)
              end
            end
            module Benchmark
              module IPS
                class Job
                  def report(label, action) : Benchmark::IPS::Entry
                    Entry.new(label, action)
                  end
                end
                class Entry
                  def initialize(@label : String, @action : ->)
                  end
                end
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testUnrequiredLexicalConstructorStillWarns() {
        myFixture.addFileToProject("entry.cr", """
            module Benchmark
              module IPS
                class Entry
                end
              end
            end
        """.trimIndent())
        myFixture.configureByText("test.cr", """
            module Benchmark
              module IPS
                class Job
                  def report
                    <weak_warning descr="Cannot find 'Entry'">Entry</weak_warning>.new
                  end
                end
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testUnknownBareIdentifierIsWarning() {
        myFixture.configureByText("test.cr", """
            puts <warning descr="Cannot find 'abc'">abc</warning>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testUnknownConstantIsWarning() {
        myFixture.configureByText("test.cr", """
            puts <warning descr="Cannot find 'CBA'">CBA</warning>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testUnknownCallWithArgumentsIsWarning() {
        myFixture.configureByText("test.cr", """
            <warning descr="Cannot find 'frobnicate'">frobnicate</warning>(1, 2)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testLocalsParametersAndPreludeStayClean() {
        myFixture.configureByText("test.cr", """
            def greet(name)
              local_var = name
              puts local_var
              puts name
              puts "literal"
              pp local_var
              puts sizeof(Int32)
              puts __DIR__
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testForLoopRescueMultiAndGroupedBindingsStayClean() {
        myFixture.configureByText("test.cr", """
            for item in [1, 2]
              puts item
            end

            begin
              raise "boom"
            rescue error
              puts error
            end

            first, second = [1, 2]
            puts first
            puts second

            (grouped = 1)
            puts grouped

            [1, 2].each do |block_param|
              puts block_param
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testSameFileConstantAssignmentStaysClean() {
        myFixture.configureByText("test.cr", """
            CBA = 42
            puts CBA
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testForwardMethodReferenceStaysClean() {
        myFixture.configureByText("test.cr", """
            foo
            def foo
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testHashKeysAndSymbolsStayClean() {
        myFixture.configureByText("test.cr", """
            data = {error: "x", ok: true}
            puts data
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRecordAndAccessorMacrosStayClean() {
        myFixture.configureByText("test.cr", """
            record Config, host : String

            class Service
              getter name : String

              def show
                puts name
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testMacroContextStaysClean() {
        myFixture.configureByText("test.cr", """
            {{ not_a_real_name }}

            macro my_macro
              not_a_real_name
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Require visibility ====================

    fun testRequiredShardSymbolStaysClean() {
        myFixture.addFileToProject("helper.cr", """
            class Helper
            end

            def helper_method
            end
        """.trimIndent())
        myFixture.configureByText("main.cr", """
            require "./helper"

            x = Helper.new
            helper_method
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testUnrequiredShardSymbolIsWeakWarning() {
        myFixture.addFileToProject("helper.cr", """
            class Hidden
            end

            def hidden_helper
            end
        """.trimIndent())
        myFixture.configureByText("main.cr", """
            x = <weak_warning descr="Cannot find 'Hidden'">Hidden</weak_warning>.new
            <weak_warning descr="Cannot find 'hidden_helper'">hidden_helper</weak_warning>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testUnrequiredShardReceiverIsWeakWarning() {
        myFixture.addFileToProject("widget.cr", """
            class Widget
              def render
              end
            end
        """.trimIndent())
        myFixture.configureByText("main.cr", """
            <weak_warning descr="Cannot find 'Widget'">Widget</weak_warning>.new
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testSameFileRecordNewStaysClean() {
        myFixture.configureByText("test.cr", """
            record Config, host : String

            Config.new(host: "localhost")
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRequiredGenericNewStaysClean() {
        myFixture.addFileToProject("box.cr", """
            class Box(T)
            end
        """.trimIndent())
        myFixture.configureByText("main.cr", """
            require "./box"

            Box(Int32).new
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRequiredConstantStaysClean() {
        myFixture.addFileToProject("a.cr", "KODORRA = 123\n")
        myFixture.configureByText("b.cr", """
            require "./a"

            puts KODORRA
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testUnrequiredConstantIsWarning() {
        myFixture.addFileToProject("a.cr", "KODORRA = 123\n")
        myFixture.configureByText("b.cr", """
            puts <weak_warning descr="Cannot find 'KODORRA'">KODORRA</weak_warning>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testPrivateConstantAcrossFilesIsWarning() {
        myFixture.addFileToProject("a.cr", "private SEKRIT = 1\n")
        myFixture.configureByText("b.cr", """
            require "./a"

            puts <weak_warning descr="Cannot find 'SEKRIT'">SEKRIT</weak_warning>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testPrivateConstantSameFileStaysClean() {
        myFixture.configureByText("test.cr", """
            private SEKRIT = 1
            puts SEKRIT
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRequiredLibNamespaceInBigFloatParameterStaysClean() {
        myFixture.addFileToProject("big/lib_gmp.cr", "lib LibGMP\n  struct MPF\n  end\nend")
        myFixture.addFileToProject("big.cr", "require \"./big/lib_gmp\"")
        myFixture.configureByText("big_float.cr", """
            require "./big"
            struct BigFloat < Float
              def initialize(@mpf : LibGMP::MPF)
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testUnrequiredLibNamespaceInParameterIsWarning() {
        myFixture.addFileToProject("lib_gmp.cr", "lib LibGMP\n  struct MPF\n  end\nend")
        myFixture.configureByText("big_float.cr", """
            struct BigFloat < Float
              def initialize(@mpf : <weak_warning descr="Cannot find 'LibGMP'">LibGMP</weak_warning>::MPF)
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testUnknownLibNamespaceInParameterIsWarning() {
        myFixture.configureByText("big_float.cr", """
            struct BigFloat < Float
              def initialize(@mpf : <warning descr="Cannot find 'LibMissing'">LibMissing</warning>::MPF)
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testUnrelatedLibNamespaceDoesNotHealParameterRoot() {
        myFixture.addFileToProject("other.cr", """
            module Other
              lib LibGMP
                struct MPF
                end
              end
            end
        """.trimIndent())
        myFixture.configureByText("big_float.cr", """
            require "./other"
            struct BigFloat < Float
              def initialize(@mpf : <weak_warning descr="Cannot find 'LibGMP'">LibGMP</weak_warning>::MPF)
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testLexicallyNestedLibNamespaceInParameterStaysClean() {
        myFixture.addFileToProject("lib_gmp.cr", """
            module Big
              lib LibGMP
                struct MPF
                end
              end
            end
        """.trimIndent())
        myFixture.configureByText("big_float.cr", """
            require "./lib_gmp"
            struct Big::BigFloat
              def initialize(@mpf : LibGMP::MPF)
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testAbsoluteLibNamespaceDoesNotFallBackToLexicalLib() {
        myFixture.addFileToProject("lib_gmp.cr", """
            module Big
              lib LibGMP
                struct MPF
                end
              end
            end
        """.trimIndent())
        myFixture.configureByText("big_float.cr", """
            require "./lib_gmp"
            struct Big::BigFloat
              def initialize(@mpf : ::<weak_warning descr="Cannot find 'LibGMP'">LibGMP</weak_warning>::MPF)
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testPrivateTypeConstantInQualifiedReopeningStaysClean() {
        myFixture.addFileToProject("hasher.cr", """
            struct Crystal::Hasher
              private HASH_MODULUS = 7
            end
        """.trimIndent())
        myFixture.configureByText("decimal.cr", """
            require "./hasher"
            struct Crystal::Hasher
              def self.reduce_num
                value = HASH_MODULUS
                value + HASH_MODULUS
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testPrivateTypeConstantDoesNotLeakToUnrelatedOwner() {
        myFixture.addFileToProject("hasher.cr", """
            struct Crystal::Hasher
              private HASH_MODULUS = 7
            end
        """.trimIndent())
        myFixture.configureByText("other.cr", """
            require "./hasher"
            struct Other::Hasher
              def self.reduce_num
                <weak_warning descr="Cannot find 'HASH_MODULUS'">HASH_MODULUS</weak_warning>
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testPrivateTypeConstantInUnrequiredReopeningIsWarning() {
        myFixture.addFileToProject("hasher.cr", """
            struct Crystal::Hasher
              private HASH_MODULUS = 7
            end
        """.trimIndent())
        myFixture.configureByText("other.cr", """
            struct Crystal::Hasher
              def self.reduce_num
                <weak_warning descr="Cannot find 'HASH_MODULUS'">HASH_MODULUS</weak_warning>
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testPrivateTypeConstantInNestedQualifiedReopeningStaysClean() {
        myFixture.addFileToProject("owner.cr", """
            module Owner
              private SECRET = 7
            end
        """.trimIndent())
        myFixture.configureByText("nested.cr", """
            require "./owner"
            struct Owner::Nested
              def self.value
                SECRET
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testPrivateTypeConstantInSubclassStaysClean() {
        myFixture.addFileToProject("parent.cr", """
            class Object
            end
            class Parent
              private SECRET = 7
            end
        """.trimIndent())
        myFixture.configureByText("child.cr", """
            require "./parent"
            class Child < Parent
              def self.value
                SECRET
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testPrivateTypeConstantInIncludedModuleStaysClean() {
        myFixture.addFileToProject("owner.cr", """
            class Object
            end
            module Owner
              private SECRET = 7
            end
        """.trimIndent())
        myFixture.configureByText("including.cr", """
            require "./owner"
            class Including
              include Owner
              def self.value
                SECRET
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRequiredMemberConstantStaysClean() {
        myFixture.addFileToProject("a.cr", """
            class Owner
              MEMBER = 1
            end
        """.trimIndent())
        myFixture.configureByText("b.cr", """
            require "./a"

            puts Owner::MEMBER
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testUnrequiredMemberConstantFlagsRoot() {
        myFixture.addFileToProject("a.cr", """
            class Owner
              MEMBER = 1
            end
        """.trimIndent())
        myFixture.configureByText("b.cr", """
            puts <weak_warning descr="Cannot find 'Owner'">Owner</weak_warning>::MEMBER
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== DOT calls ====================

    fun testCaseNarrowedRequestParamsInsideBlocksStayKnown() {
        myFixture.configureByText("controller.cr", """
            class Object
            end
            module LSP
              class RequestMessage(Result) < Object
              end
              class DocumentFormattingRequest < RequestMessage(Nil)
                property params : Int32
              end
              class HoverRequest < RequestMessage(Nil)
                property params : String
              end
            end
            def synchronize
              yield
            end
            def on_request(message : LSP::RequestMessage)
              message.<warning descr="Cannot find 'params'">params</warning>
              case message
              when LSP::DocumentFormattingRequest
                synchronize { puts message.params }
                message.<warning descr="Cannot find 'missing'">missing</warning>
              when LSP::HoverRequest
                synchronize do
                  puts message.params
                end
              else
                message.<warning descr="Cannot find 'params'">params</warning>
              end
              message.params
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testCaseRequestDeclaredByFinishedMacroDoesNotUseBaseMembers() {
        myFixture.configureByText("controller.cr", """
            class Object
            end
            module LSP
              class RequestMessage(Result) < Object
              end
              macro finished
                class DocumentFormattingRequest < RequestMessage(Nil)
                  property params : Int32
                end
              end
            end
            def synchronize
              yield
            end
            def on_request(message : LSP::RequestMessage)
              case message
              when LSP::DocumentFormattingRequest
                synchronize { puts message.params }
              else
                message.<warning descr="Cannot find 'params'">params</warning>
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testCaseNotificationParamsInsideRescuedMethodStayKnown() {
        myFixture.configureByText("controller.cr", """
            class Object
            end
            module LSP
              class NotificationMessage < Object
              end
              class DidOpenNotification < NotificationMessage
                property params : Int32
              end
            end
            def synchronize
              yield
            end
            def on_notification(message : LSP::NotificationMessage)
              case message
              when LSP::DidOpenNotification
                synchronize { puts message.params }
              end
            rescue
              nil
            ensure
              nil
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testUnknownDotMethodWithExactReceiverIsWarning() {
        myFixture.configureByText("test.cr", """
            class Apfel
              def essen
              end
            end

            a = Apfel.new
            a.<warning descr="Cannot find 'verschenken'">verschenken</warning>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testKnownDotMethodStaysClean() {
        myFixture.configureByText("test.cr", """
            class Apfel
              def essen
              end
            end

            a = Apfel.new
            a.essen
            Apfel.new
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testMacroOnlyDotCallStaysClean() {
        myFixture.configureByText("test.cr", """
            class Apfel
              macro essen(a)
              end
            end
            Apfel.essen(1)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testChainedCallUnknownOuterMethodIsWarning() {
        myFixture.configureByText("test.cr", """
            class Response
              def status(code : Symbol) : Response
                self
              end
            end
            env = Response.new
            env.status(:not_found).<warning descr="Cannot find 'nope'">nope</warning>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testChainedCallUnknownInnerFlagsInnerOnly() {
        myFixture.configureByText("test.cr", """
            class Response
              def status(code : Symbol) : Response
                self
              end
              def json(payload : String)
              end
            end
            env = Response.new
            env.<warning descr="Cannot find 'bogus'">bogus</warning>.json("ok")
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testUnknownDotReceiverFlagsReceiver() {
        myFixture.configureByText("test.cr", """
            <warning descr="Cannot find 'Missing'">Missing</warning>.new
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testUnknownDynamicReceiverStaysSilent() {
        myFixture.configureByText("test.cr", """
            def fetch(key)
              store = {} of String => String
              store[key]
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testKnownLibFunCallStaysClean() {
        myFixture.configureByText("test.cr", """
            lib LibC
              fun exit(status : Int32) : NoReturn
            end
            LibC.exit(1)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Aliases ====================

    fun testPreludeAliasReceiverBytesStaysClean() {
        myFixture.configureByText("test.cr", """
            bytes = Bytes.new(4)
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testSameFileAliasReceiverStaysClean() {
        myFixture.configureByText("test.cr", """
            alias Foo = String

            foo = Foo.new
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRequiredAliasReceiverStaysClean() {
        myFixture.addFileToProject("aliases.cr", """
            alias Foo = String
        """.trimIndent())
        myFixture.configureByText("main.cr", """
            require "./aliases"

            foo = Foo.new
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testUnrequiredAliasReceiverIsWeakWarning() {
        myFixture.addFileToProject("aliases.cr", """
            alias Foo = String
        """.trimIndent())
        myFixture.configureByText("main.cr", """
            foo = <weak_warning descr="Cannot find 'Foo'">Foo</weak_warning>.new
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testSameFileAliasTypeAnnotationStaysClean() {
        myFixture.configureByText("test.cr", """
            alias Foo = String

            def render(value : Foo) : Foo
              value
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Namespaces ====================

    fun testUnknownNamespaceRootIsWarning() {
        myFixture.configureByText("test.cr", """
            puts <warning descr="Cannot find 'Missing'">Missing</warning>::Thing
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testKnownNamespaceRootStaysSilent() {
        myFixture.configureByText("test.cr", """
            enum Color
              Red
              Green
            end

            puts Color::Red
            puts Color::Typo
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Type paths ====================

    fun testUnrequiredTypeInAnnotationIsWeakWarning() {        myFixture.addFileToProject("widget.cr", """
            class Widget
            end
        """.trimIndent())
        myFixture.configureByText("main.cr", """
            def render(view : <weak_warning descr="Cannot find 'Widget'">Widget</weak_warning>)
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRequiredTypeInAnnotationStaysClean() {
        myFixture.addFileToProject("widget.cr", """
            class Widget
            end
        """.trimIndent())
        myFixture.configureByText("main.cr", """
            require "./widget"

            def render(view : Widget) : Widget
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testStdlibTypeInAnnotationStaysClean() {
        myFixture.configureByText("test.cr", """
            def render(view : String) : Int32
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testUnrequiredConstantIsWeakWarning() {
        myFixture.addFileToProject("config.cr", """
            WIDGET_SIZE = 42
        """.trimIndent())
        myFixture.configureByText("main.cr", """
            puts <weak_warning descr="Cannot find 'WIDGET_SIZE'">WIDGET_SIZE</weak_warning>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testUnknownAndUnrequiredSeveritiesSideBySide() {
        myFixture.addFileToProject("helper.cr", """
            def helper_method
            end
        """.trimIndent())
        myFixture.configureByText("main.cr", """
            <warning descr="Cannot find 'typo_name'">typo_name</warning>
            <weak_warning descr="Cannot find 'helper_method'">helper_method</weak_warning>
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Postfix if/unless guards ====================

    fun testPostfixIfRespondsToSuppressesUnresolvedMethodWarning() {
        myFixture.configureByText("test.cr", """
            class BaseType
            end

            class Visitor
              def process(type : BaseType)
                type.accept(self) if type.responds_to? :accept
                type.accept(self) if type.responds_to?(:accept)
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testPostfixRespondsToDoesNotLeakToNextLineOrUnless() {
        myFixture.configureByText("test.cr", """
            class BaseType
            end

            class Visitor
              def process(type : BaseType)
                type.accept(self) if type.responds_to? :accept
                type.<warning descr="Cannot find 'accept'">accept</warning>(self)
                type.<warning descr="Cannot find 'accept'">accept</warning>(self) unless type.responds_to? :accept
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testPostfixIfIsAAndUnlessNilNarrowGuardedBody() {
        myFixture.configureByText("test.cr", """
            class BaseType
            end

            class SubType < BaseType
              def sub_only
              end
            end

            def run(type : BaseType, maybe : SubType?)
              type.sub_only if type.is_a?(SubType)
              maybe.sub_only unless maybe.nil?
              maybe.sub_only if maybe
              type.<warning descr="Cannot find 'sub_only'">sub_only</warning>
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== R1.2 Receiver-less `new` ====================

    fun testBareNewInsideStaticAndConstantContextStaysClean() {
        myFixture.configureByText("from_json.cr", """
            class Object
            end
            class PullParser
              def initialize(input : String)
              end
            end
            class Array(T) < Object
              def initialize
              end
            end
            def Array.from_json(pull : PullParser)
              new
            end
            class Location < Object
              UTC = new("UTC")
              def initialize(@name : String)
              end
              def self.new
                new("default")
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBareNewInsideInstanceOrTopLevelMethodWithoutNewRemainsUnresolved() {
        myFixture.configureByText("test.cr", """
            class Unrelated
              def self.new
              end
            end
            class Caller
              def instance_method
                <warning descr="Cannot find 'new'">new</warning>
              end
            end
            def top_level_helper
              <warning descr="Cannot find 'new'">new</warning>
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== R2.1 Type parameters, self interpolation, @[Flags] None/All ====================

    fun testEnclosingAndExplicitReceiverTypeParametersAndSelfInterpolationStayClean() {
        myFixture.configureByText("hexfloat.cr", """
            struct Hexfloat(F, U)
              def parse
                inf = F::INFINITY
                raw = U.new(0)
                "#{self} #{inf} #{raw}"
              end
              class Nested
                def bad
                  <warning descr="Cannot find 'F'">F</warning>::INFINITY
                end
              end
            end
            class Array(T)
            end
            def Array.from_json
              T.new
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testFlagsEnumNoneAndAllInFlagsEnumAndEnumMacroConditional() {
        myFixture.configureByText("flags.cr", """
            @[Flags]
            enum Permissions
              Read
              Write
              def has_none?
                self == None || self == All
              end
            end

            enum Plain
              Alpha
              def bad
                <warning descr="Cannot find 'None'">None</warning>
              end
            end

            struct Enum
              def self.from_json
                {% if @type.annotation(Flags) %}
                  value = None
                  all = All
                  {value, all}
                {% end %}
              end
            end

            def top_level
              <warning descr="Cannot find 'None'">None</warning>
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== R2.2 Implicit-self enum predicates ====================

    fun testImplicitSelfEnumPredicatesInsideEnumMethods() {
        myFixture.configureByText("enums.cr", """
            enum ScalarStyle
              SingleQuoted
              I8

              def quoted?
                single_quoted? || i8? || <warning descr="Cannot find 'bogus?'">bogus?</warning>
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== R2.3 Lib member types & LibC::SizeT ====================

    fun testLibMemberTypesAndLibCSizeTStayCleanWhileMissingLibMemberWarns() {
        de.magynhard.crystal.installSyntheticStdlib(project, myFixture, testRootDisposable)
        myFixture.addFileToProject(".synthetic-stdlib/lib_c/c/stddef.cr", "lib LibC\n  alias SizeT = UInt64\nend")
        myFixture.configureByText("yaml_builder.cr", """
            lib LibC
            end
            lib LibYAML
              struct Event
              end
            end
            lib LibOther
            end

            e = LibYAML::Event.new
            s = LibC::SizeT.new(0)
            bad1 = <warning descr="Cannot find 'LibMissing'">LibMissing</warning>::<warning descr="Cannot find 'Foo'">Foo</warning>.new
            bad2 = LibOther::<warning descr="Cannot find 'Foo'">Foo</warning>.new
            {e, s, bad1, bad2}
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== R2.4 Primitives, abstract conversions, Pointer#value, user 5.seconds ====================

    fun testIntegerUnsafePrimitivesAbstractNumericConversionsAndPointerValue() {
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
                struct Float < Number
                end
                struct Int32 < Int
                end
                struct UInt64 < Int
                end
                struct Float64 < Float
                end
                struct Pointer(T) < Value
                end
            """.trimIndent(),
        )
        myFixture.addFileToProject(
            "time/span.cr",
            """
                struct Number
                  def seconds
                    self
                  end
                end
            """.trimIndent(),
        )
        myFixture.configureByText("user.cr", """
            require "./primitives"
            require "./types"

            def calc(n : Number, i : Int, f : Float, u : UInt64, p : Pointer(Int32))
              a = u.unsafe_div(2)
              b = u.unsafe_mod(2)
              c = u.unsafe_shl(1)
              d = u.unsafe_shr(1)
              x = {i.to_i, i.to_i64, i.to_u32, i.to_u64, f.to_f, f.to_f32, f.to_f64, n.to_i64, n.to_f64}
              v = p.value
              p.value = 42
              bad_chr = 3.14.<warning descr="Cannot find 'unsafe_chr'">unsafe_chr</warning>
              bad_div = 3.14.<warning descr="Cannot find 'unsafe_div'">unsafe_div</warning>(2)
              bad_sec = 5.<warning descr="Cannot find 'seconds'">seconds</warning>
              {a, b, c, d, x, v, bad_chr, bad_div, bad_sec}
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== R3.1 Implicit-self getter index receiver with duplicate stdlib ====================

    fun testImplicitSelfGetterIndexReceiverWithDuplicateStdlibFile() {
        de.magynhard.crystal.installSyntheticStdlib(project, myFixture, testRootDisposable)
        myFixture.addFileToProject(
            ".synthetic-stdlib/time/location.cr",
            """
                class Object
                end
                class Time
                  class Location < Object
                    getter zones : Array(Int32)
                  end
                end
            """.trimIndent(),
        )
        val projectFile = myFixture.addFileToProject(
            "src/time/location.cr",
            """
                class Object
                end
                class Time
                  class Location < Object
                    getter zones : Array(Int32)

                    def zone_at(i : Int32)
                      z = zones[i]
                      bad = <warning descr="Cannot find 'missing_zones'">missing_zones</warning>[i]
                      {z, bad}
                    end
                  end
                end
            """.trimIndent(),
        )
        myFixture.configureFromExistingVirtualFile(projectFile.virtualFile)
        myFixture.checkHighlighting()
    }

    // ==================== R3.2 Splat parameter typed as Tuple ====================

    fun testSplatParameterSupportsTupleEnumerableMethods() {
        myFixture.addFileToProject(
            "tuple_stdlib.cr",
            """
                class Object
                end
                struct Value < Object
                end
                module Enumerable(T)
                  def map(&block : T -> U) forall U
                  end
                  def to_a
                  end
                end
                struct Tuple(*T) < Value
                  include Enumerable(T)
                end
                class IO < Object
                end
            """.trimIndent(),
        )
        myFixture.configureByText("multi_writer.cr", """
            require "./tuple_stdlib"

            def write(*args : IO)
              mapped = args.map { |io| io }
              arr = args.to_a
              {mapped, arr}
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== R3.3 Chained assignment on setter RHS ====================

    fun testChainedAssignmentOnSetterRhsDeclaresInnerLocal() {
        myFixture.configureByText("parser.cr", """
            class ExceptionHandler
            end
            class Atomic
              def value=(v)
                v
              end
            end
            def run(atomic : Atomic)
              atomic.value = ex = ExceptionHandler.new
              puts ex
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== R3.5 Partially macro-interpolated DOT method name ====================

    fun testPartiallyInterpolatedDotMethodNameIsSuppressedWhileInterpolatedArgWarns() {
        myFixture.configureByText("from_json.cr", """
            class Key
              def present
              end
            end
            def read_key(key : Key, method, x)
              a = key.to_{{method.id}}?
              b = key.<warning descr="Cannot find 'missing'">missing</warning>({{x}})
              {a, b}
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== R3.6 Body def-generating macro ====================

    fun testBodyDefGeneratingMacroSuppressesDeclaringTypeWithoutPoisoningSubclassesOrDefEquals() {
        myFixture.configureByText("parser.cr", """
            class Object
            end
            macro def_equals(*fields)
              def ==(other : self)
                true
              end
            end
            class Parser < Object
              macro parse_operator(name, op)
                def {{name.id}}
                  {{op}}
                end
              end
              parse_operator :parse_or, :|
              def_equals @tokens

              def parse
                parse_or
              end
            end
            class SubParser < Parser
              def run
                <warning descr="Cannot find 'parse_or'">parse_or</warning>
              end
            end
            class Model < Object
              def_equals @id
              def run
                <warning descr="Cannot find 'bogus'">bogus</warning>
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Round 3 regression tests ====================

    fun testPointerShorthandValueAndGenericRecordFromCharsResultT() {
        myFixture.configureByText("from_chars.cr", """
            class Object
            end
            struct Value < Object
            end
            abstract struct Struct < Value
            end
            struct Pointer(T) < Value
            end
            struct UInt8 < Value
            end
            struct Int32 < Value
            end

            record FromCharsResultT(UC), ptr : UC*, ec : Int32

            struct Reader(UC)
              def read(p : UInt8*, first : UC*)
                v1 = p.value
                p.value = 1_u8
                v2 = first.value
                bad = p.<warning descr="Cannot find 'bogus'">bogus</warning>
                {v1, v2, bad}
              end
            end

            def make_result(p : UInt8*)
              r = FromCharsResultT(UInt8).new(p, 0)
              bad = FromCharsResultT(UInt8).<warning descr="Cannot find 'bogus'">bogus</warning>
              {r, bad}
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testDistributionNumberSecondsOnIntAndFloatInsideDistributionVsUserProject() {
        myFixture.addFileToProject("crystal-dist/src/prelude.cr", "")
        myFixture.addFileToProject(
            "crystal-dist/src/number.cr",
            """
                class Object
                end
                struct Value < Object
                end
                struct Number < Value
                end
                struct Int < Number
                end
                struct Float < Number
                end
                struct Int32 < Int
                end
                struct Float64 < Float
                end
            """.trimIndent(),
        )
        myFixture.addFileToProject(
            "crystal-dist/src/time/span.cr",
            """
                struct Int
                  def seconds
                    self
                  end
                end
                struct Float
                  def seconds
                    self
                  end
                end
            """.trimIndent(),
        )
        val distFile = myFixture.addFileToProject(
            "crystal-dist/src/io/file_descriptor.cr",
            """
                require "../prelude"
                require "../number"

                def wait_for(n : Number)
                  s = n.seconds
                  b = n.<warning descr="Cannot find 'bogus'">bogus</warning>
                  {s, b}
                end
            """.trimIndent(),
        )
        val userFile = myFixture.addFileToProject(
            "user_app/main.cr",
            """
                require "../crystal-dist/src/number"

                def wait_user(n : Number)
                  n.<warning descr="Cannot find 'seconds'">seconds</warning>
                end
            """.trimIndent(),
        )
        myFixture.configureFromExistingVirtualFile(distFile.virtualFile)
        myFixture.checkHighlighting()
        myFixture.configureFromExistingVirtualFile(userFile.virtualFile)
        myFixture.checkHighlighting()
    }

    fun testIntrinsicTInsideTupleNamedTupleUnionNewStaysCleanWhileStringWarns() {
        myFixture.configureByText("intrinsic_t.cr", """
            struct Tuple
            end
            struct NamedTuple
            end
            struct Union
            end
            class String
            end

            def Tuple.new
              T
            end
            def NamedTuple.new
              T
            end
            def Union.new
              T
            end
            def String.foo
              <warning descr="Cannot find 'T'">T</warning>
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testCaseWhenTupleWildcardUnderscoreStaysCleanWhileBodyUnderscoreWarns() {
        myFixture.configureByText("tuple_wildcard.cr", """
            case {1, "hello"}
            when {Int32, _}
              "int"
            when {_, _}
              <warning descr="Cannot find '_'">_</warning>
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testUnqualifiedEnumConstantsInsideEnclosingEnumResolveAndMissingWarns() {
        myFixture.configureByText("enum_members.cr", """
            enum Color
              Red
              Yellow

              def warm?
                self == <caret>Red || self == Yellow || self == <warning descr="Cannot find 'Purple'">Purple</warning>
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
        val ref = myFixture.getReferenceAtCaretPositionWithAssertion()
        val target = ref.resolve()
        assertNotNull("Red inside enum Color must resolve to its enum member", target)
        assertTrue(target is de.magynhard.crystal.psi.CrystalEnumConstant)
        assertEquals("Red", target!!.text.trim())
    }
}
