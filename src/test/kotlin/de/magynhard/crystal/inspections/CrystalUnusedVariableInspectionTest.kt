package de.magynhard.crystal.inspections

import com.intellij.testFramework.fixtures.BasePlatformTestCase
import de.magynhard.crystal.sdk.AmebaBinary
import de.magynhard.crystal.sdk.CrystalSettings

class CrystalUnusedVariableInspectionTest : BasePlatformTestCase() {

    private var savedAmebaEnabled = false

    override fun setUp() {
        super.setUp()
        // This class pins the built-in behavior: the Ameba overlap gate must
        // not silence it, regardless of any ameba binary on the test machine.
        val state = CrystalSettings.getInstance(project).state
        savedAmebaEnabled = state.amebaEnabled
        state.amebaEnabled = false
        AmebaBinary.clearCache(project)
        myFixture.enableInspections(CrystalUnusedVariableInspection::class.java)
    }

    override fun tearDown() {
        try {
            CrystalSettings.getInstance(project).state.amebaEnabled = savedAmebaEnabled
            AmebaBinary.clearCache(project)
        } finally {
            super.tearDown()
        }
    }

    // ==================== Basic Unused Variables ====================

    fun testUnusedVariable() {
        myFixture.configureByText("test.cr", """
            def foo
              <weak_warning descr="Variable 'x' is never used">x</weak_warning> = 42
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testUsedVariable() {
        myFixture.configureByText("test.cr", """
            def foo
              x = 42
              puts x
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testUnderscorePrefixNoWarning() {
        myFixture.configureByText("test.cr", """
            def foo
              _unused = 42
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Reassignment ====================

    fun testReassignmentFirstUnused() {
        myFixture.configureByText("test.cr", """
            def foo
              <weak_warning descr="Value assigned to 'x' is never used">x</weak_warning> = 1
              x = 2
              puts x
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testReassignmentLastUnused() {
        myFixture.configureByText("test.cr", """
            def foo
              x = 1
              puts x
              <weak_warning descr="Value assigned to 'x' is never used">x</weak_warning> = 2
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testReassignmentBothUsed() {
        myFixture.configureByText("test.cr", """
            def foo
              x = 1
              puts x
              x = 2
              puts x
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Compound Assignment ====================

    fun testCompoundAssignmentNoWarning() {
        myFixture.configureByText("test.cr", """
            def foo
              x = 0
              x += 1
              puts x
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Method Parameters ====================

    fun testMethodParameterNoWarning() {
        myFixture.configureByText("test.cr", """
            def foo(x : Int32, y : String)
              puts x
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Instance/Class Vars ====================

    fun testInstanceVarNotChecked() {
        myFixture.configureByText("test.cr", """
            def foo
              @name = "hello"
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testClassVarNotChecked() {
        myFixture.configureByText("test.cr", """
            def foo
              @@count = 0
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Variable Used in Branch ====================

    fun testVariableUsedInIfBranch() {
        myFixture.configureByText("test.cr", """
            def foo
              x = 42
              if true
                puts x
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Multiple Unused Variables ====================

    fun testMultipleUnusedVariables() {
        myFixture.configureByText("test.cr", """
            def foo
              <weak_warning descr="Variable 'a' is never used">a</weak_warning> = 1
              <weak_warning descr="Variable 'b' is never used">b</weak_warning> = 2
              c = 3
              puts c
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Top-Level Variables ====================

    fun testTopLevelUnusedVariable() {
        myFixture.configureByText("test.cr", """
            <weak_warning descr="Variable 'f' is never used">f</weak_warning> = "hello"
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testTopLevelUsedVariable() {
        myFixture.configureByText("test.cr", """
            f = "hello"
            puts f
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Variable Used in Expression ====================

    fun testVariableUsedInArithmeticExpression() {
        myFixture.configureByText("test.cr", """
            def foo
              local_var = "local"
              p = local_var + "sdf"
              puts "a:#{p}"
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testVariableUsedInArithmeticExpressionTopLevel() {
        myFixture.configureByText("test.cr", """
            local_var = "local"
            p = local_var + "sdf"
            puts "a:#{p}"
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testVariableUsedInAddition() {
        myFixture.configureByText("test.cr", """
            def foo
              x = 1
              y = x + 2
              puts y
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testVariableUsedInStringConcat() {
        myFixture.configureByText("test.cr", """
            def foo
              name = "world"
              greeting = "hello " + name
              puts greeting
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testVariableUsedInStringInterpolation() {
        myFixture.configureByText("test.cr", """
            def foo
              name = "world"
              puts "hello #{name}"
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Variable Used in Own Reassignment ====================

    fun testVariableUsedInOwnReassignment() {
        myFixture.configureByText("test.cr", """
            def foo
              abc = "string"
              abc = abc.upcase
              puts abc
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Conditional Branch False Positives ====================

    fun testInitialAssignWithConditionalReassignInIf() {
        myFixture.configureByText("test.cr", """
            def foo
              x = ""
              if true
                x = "override"
              end
              puts x
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testInitialAssignWithConditionalReassignInUnless() {
        myFixture.configureByText("test.cr", """
            def foo
              x = ""
              unless true
                x = "override"
              end
              puts x
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testNonRaisingReassignBeforeRescueSupersedesInitialValue() {
        myFixture.configureByText("test.cr", """
            def foo
              <weak_warning descr="Value assigned to 'x' is never used">x</weak_warning> = ""
              begin
                x = "override"
              rescue
              end
              puts x
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testInitialAssignWithConditionalReassignInWhile() {
        myFixture.configureByText("test.cr", """
            def foo
              x = ""
              while false
                x = "override"
              end
              puts x
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testInitialAssignWithConditionalReassignInUntil() {
        myFixture.configureByText("test.cr", """
            def foo
              x = ""
              until true
                x = "override"
              end
              puts x
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testInitialAssignWithConditionalReassignInFor() {
        myFixture.configureByText("test.cr", """
            def foo
              x = ""
              for item in [] of String
                x = item
              end
              puts x
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testInitialAssignWithConditionalReassignInCase() {
        myFixture.configureByText("test.cr", """
            def foo
              x = ""
              case 1
              when 1
                x = "one"
              end
              puts x
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testInitialAssignWithNestedConditionals() {
        myFixture.configureByText("test.cr", """
            def foo
              x = ""
              if true
                if false
                  x = "deep"
                end
              end
              puts x
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testInitialAssignWithConditionalAndUnconditionalOverwrite() {
        myFixture.configureByText("test.cr", """
            def foo
              <weak_warning descr="Value assigned to 'x' is never used">x</weak_warning> = ""
              if true
                <weak_warning descr="Value assigned to 'x' is never used">x</weak_warning> = "override"
              end
              x = "final"
              puts x
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBeginWithoutRescueStillWarns() {
        myFixture.configureByText("test.cr", """
            def foo
              <weak_warning descr="Value assigned to 'x' is never used">x</weak_warning> = ""
              begin
                x = "override"
              end
              puts x
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testConditionalAssignInElsifChain() {
        myFixture.configureByText("test.cr", """
            def foo
              x = ""
              if true
                x = "one"
              elsif false
                x = "two"
              end
              puts x
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testConditionalAssignInIfElse() {
        myFixture.configureByText("test.cr", """
            def foo
              <weak_warning descr="Value assigned to 'x' is never used">x</weak_warning> = ""
              if true
                x = "one"
              else
                x = "two"
              end
              puts x
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Real-World Def-Use Regression Cases ====================

    fun testDotReceiverCountsAsRead() {
        myFixture.configureByText("test.cr", """
            def run
              server = HTTP::Server.new
              server.each_address { |address| puts address }
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testNilCheckAndTryReceiverCountAsReads() {
        myFixture.configureByText("test.cr", """
            def parse(headers)
              content_type = headers["Content-Type"]?
              return unless content_type
              content_type.try(&.starts_with?("application/json"))
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testCompoundAssignmentsAndPostfixConditionReadsInsideBlock() {
        myFixture.configureByText("test.cr", """
            def parse(range)
              max_ranges = 16
              requested_bytes = 0_i64
              parts = 0
              range.split(',') do |part|
                parts += 1
                return if parts > max_ranges
                requested_bytes += part.size
                return if requested_bytes > 1024
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testCapturedBlockWriteDoesNotKillOuterFallback() {
        myFixture.configureByText("test.cr", """
            def run
              handler_ran = false
              register do
                handler_ran = true
              end
              dispatch
              puts handler_ran
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testNestedCallbackWriteDoesNotKillOuterFallback() {
        myFixture.configureByText("test.cr", """
            def parse
              test_option = nil
              configure do |parser|
                parser.on("--test") do |value|
                  test_option = value
                end
              end
              puts test_option
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRepeatedBlockWriteReachesNextIterationRead() {
        myFixture.configureByText("test.cr", """
            def build(handlers)
              current_handler = handlers.first
              handlers.each do |handler|
                current_handler.next = handler
                current_handler = handler
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBlockParameterShadowsOuterLocal() {
        myFixture.configureByText("test.cr", """
            def run(items)
              <weak_warning descr="Variable 'item' is never used">item</weak_warning> = "outer"
              items.each do |item|
                puts item
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testNewBlockLocalDoesNotLeakIntoOuterScope() {
        myFixture.configureByText("test.cr", """
            def run(items)
              items.each do |item|
                local = item
                puts local
              end
              <weak_warning descr="Variable 'local' is never used">local</weak_warning> = "outer"
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testOpaqueMacroMayReadVisibleLocals() {
        myFixture.configureByText("test.cr", """
            macro render(path)
              ECR.embed({{path}})
            end

            def show
              name = "world"
              render "hello.ecr"
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRegularMethodDoesNotReadEveryVisibleLocal() {
        myFixture.configureByText("test.cr", """
            def render(path)
            end

            def show
              <weak_warning descr="Variable 'name' is never used">name</weak_warning> = "world"
              render "hello.ecr"
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testCapturedReadMayObserveLaterAssignment() {
        myFixture.configureByText("test.cr", """
            def run
              value = 1
              register do
                puts value
              end
              value = 2
              dispatch
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testCompoundAssignmentRhsAndNegatedDotCallWithBlock() {
        myFixture.configureByText("test.cr", """
            def run(config)
              server = config.server ||= HTTP::Server.new(config.handlers)
              if !server.each_address { |_| break true }
                server.bind_tcp(config.host, config.port)
              end
              display(config, server)
              server.listen
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testOptionalIndexResultUsedByNilCheckAndAbbreviatedProc() {
        myFixture.configureByText("test.cr", """
            def raw_body(request)
              content_type = request.headers["Content-Type"]?
              return "" if content_type.nil?
              if content_type.try(&.starts_with?("form")) || content_type.try(&.starts_with?("json"))
                read_body
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testIndexedReceiverBlockCompoundReadsAndPostfixReturn() {
        myFixture.configureByText("test.cr", """
            private def parse_ranges(range_header : String?, file_size : Int64) : Array({Int64, Int64})
              return [] of {Int64, Int64} unless range_header
              ranges = [] of {Int64, Int64}
              return ranges unless range_header.starts_with?("bytes=")
              max_ranges = config.max_ranges
              requested_bytes = 0_i64
              parts = 0
              range_header[6..].split(",") do |range|
                parts += 1
                return [] if parts > max_ranges
                requested_bytes += range.size
                return [] if requested_bytes > file_size
                if match = range.match /(\d{1,})-(\d{0,})/
                  startb = match[1].to_i64 { 0_i64 }
                  endb = match[2].to_i64 { 0_i64 }
                  puts startb, endb
                end
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBlockLocalUsedByPostfixNextWithBareArguments() {
        myFixture.configureByText("test.cr", """
            def send_file(env)
              File.open("file") do |file|
                if env.has_key?("Range")
                  ranges = parse_ranges(env["Range"]?, file.size)
                  next multipart(file, env, ranges) unless ranges.empty?
                end
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRescueMayReadAssignmentMadeBeforeException() {
        myFixture.configureByText("test.cr", """
            def process
              value = "initial"
              begin
                value = compute
                fail
              rescue
                puts value
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRescueVariableShadowsOuterBinding() {
        myFixture.configureByText("test.cr", """
            def process
              <weak_warning descr="Variable 'error' is never used">error</weak_warning> = "outer"
              begin
                fail
              rescue error
                puts error
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testEnsureReadsValueOnReturnPath() {
        myFixture.configureByText("test.cr", """
            def process
              value = compute
              begin
                return
              ensure
                puts value
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testMethodEnsureReadsValueOnReturnPath() {
        myFixture.configureByText("test.cr", """
            def process
              value = compute
              return
            ensure
              puts value
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBlockEnsureReadsBlockLocalOnReturnPath() {
        myFixture.configureByText("test.cr", """
            def process
              transaction do
                value = compute
                return
              ensure
                puts value
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testShortCircuitWriteDoesNotKillFallback() {
        myFixture.configureByText("test.cr", """
            def process(condition)
              value = "fallback"
              condition && (value = compute)
              puts value
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testTernaryWritesMergeAtFollowingRead() {
        myFixture.configureByText("test.cr", """
            def process(condition)
              <weak_warning descr="Value assigned to 'value' is never used">value</weak_warning> = "fallback"
              condition ? (value = first) : (value = second)
              puts value
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testCaseAlternativeGuardDoesNotUnconditionallyOverwrite() {
        myFixture.configureByText("test.cr", """
            def process
              value = "fallback"
              case
              when ready?, (value = compute)
                puts value
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testSelectBranchesMergeAtFollowingRead() {
        myFixture.configureByText("test.cr", """
            def process(channel)
              <weak_warning descr="Value assigned to 'value' is never used">value</weak_warning> = "fallback"
              select
              when channel.receive
                value = "received"
              else
                value = "ready"
              end
              puts value
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testAssignmentValuedPostfixReturnPreservesFallthrough() {
        myFixture.configureByText("test.cr", """
            def process(condition)
              value = "fallback"
              return <weak_warning descr="Value assigned to 'value' is never used">value</weak_warning> = compute if condition
              puts value
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testEveryMultiValueReturnExpressionIsRead() {
        myFixture.configureByText("test.cr", """
            def values
              first = 1
              second = 2
              return first, second
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testEveryMultiValueBreakAndNextExpressionIsRead() {
        myFixture.configureByText("test.cr", """
            def values
              break_first = 1
              break_second = 2
              loop do
                break break_first, break_second
              end
              next_first = 3
              next_second = 4
              1.times do
                next next_first, next_second
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testReturnedHeredocInterpolationReadsLocal() {
        myFixture.configureByText("test.cr", """
            def message
              name = "Crystal"
              return <<-MSG
                Hello #{name}
                MSG
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testMultiValueReturnEvaluatesHeredocBeforeFollowingAssignment() {
        myFixture.configureByText("test.cr", """
            def message
              name = "old"
              return @message = <<-MSG, <weak_warning descr="Value assigned to 'name' is never used">name</weak_warning> = "new"
                #{name}
                MSG
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testPostfixIndexedAssignmentKeepsSkippedRhsDefinitionReachable() {
        myFixture.configureByText("test.cr", """
            def update(values, flag)
              x = "old"
              values[0] = x = 1 if flag
              puts x
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testShortCircuitIndexedAssignmentKeepsSkippedRhsDefinitionReachable() {
        myFixture.configureByText("test.cr", """
            def update(values)
              x = "old"
              values[0] ||= x = 1
              puts x
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testAndShortCircuitIndexedAssignmentKeepsSkippedRhsDefinitionReachable() {
        myFixture.configureByText("test.cr", """
            def update(values)
              x = "old"
              values[0] &&= x = 1
              puts x
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testPostfixAssignmentConditionDefinitionReachesLaterRead() {
        myFixture.configureByText("test.cr", """
            def update
              <weak_warning descr="Value assigned to 'condition' is never used">condition</weak_warning> = "old"
              <weak_warning descr="Variable 'value' is never used">value</weak_warning> = 1 if condition = true
              puts condition
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testPostfixAssignmentRescueKeepsBothDefinitionsReachable() {
        myFixture.configureByText("test.cr", """
            def update
              fallback = "old"
              <weak_warning descr="Variable 'value' is never used">value</weak_warning> = danger rescue fallback = 2
              puts fallback
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testPostfixAssignmentRescueReadsOnlyDefinitionBeforeFailedAssignment() {
        myFixture.configureByText("test.cr", """
            def update
              x = 0
              <weak_warning descr="Value assigned to 'x' is never used">x</weak_warning> = danger rescue puts x
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testNonRaisingPostfixAssignmentDoesNotReachRescueDefinition() {
        myFixture.configureByText("test.cr", """
            def update
              <weak_warning descr="Variable 'value' is never used">value</weak_warning> = 1 rescue fallback = 2
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testGroupedLiteralDoesNotReachPostfixRescueDefinition() {
        myFixture.configureByText("test.cr", """
            def update
              <weak_warning descr="Variable 'value' is never used">value</weak_warning> = (1) rescue fallback = 2
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testScalarAndPlainStringLiteralsDoNotReachPostfixRescueDefinitions() {
        myFixture.configureByText("test.cr", """
            def update
              <weak_warning descr="Variable 'float_value' is never used">float_value</weak_warning> = 1.5 rescue float_fallback = 1
              <weak_warning descr="Variable 'char_value' is never used">char_value</weak_warning> = 'x' rescue char_fallback = 1
              <weak_warning descr="Variable 'symbol_value' is never used">symbol_value</weak_warning> = :safe rescue symbol_fallback = 1
              <weak_warning descr="Variable 'true_value' is never used">true_value</weak_warning> = true rescue true_fallback = 1
              <weak_warning descr="Variable 'false_value' is never used">false_value</weak_warning> = false rescue false_fallback = 1
              <weak_warning descr="Variable 'nil_value' is never used">nil_value</weak_warning> = nil rescue nil_fallback = 1
              <weak_warning descr="Variable 'string_value' is never used">string_value</weak_warning> = "safe" rescue string_fallback = 1
              <weak_warning descr="Variable 'symbol_string_value' is never used">symbol_string_value</weak_warning> = :"safe" rescue symbol_string_fallback = 1
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testPlainHeredocDoesNotReachPostfixRescueDefinition() {
        myFixture.configureByText("test.cr", """
            def update
              <weak_warning descr="Variable 'value' is never used">value</weak_warning> = <<-TEXT rescue (fallback = 2)
                safe
                TEXT
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testFailedNestedAssignmentDoesNotReachPostfixRescue() {
        myFixture.configureByText("test.cr", """
            def update
              y = 0
              <weak_warning descr="Variable 'value' is never used">value</weak_warning> = (<weak_warning descr="Value assigned to 'y' is never used">y</weak_warning> = danger) rescue puts y
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testCompletedNestedAssignmentReachesLaterPostfixRescueFailure() {
        myFixture.configureByText("test.cr", """
            def update
              <weak_warning descr="Value assigned to 'x' is never used">x</weak_warning> = 0
              <weak_warning descr="Variable 'value' is never used">value</weak_warning> = (x = 1) && danger rescue puts x
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testProtectedBodyNewlinesDoNotPreserveSupersededDefinition() {
        myFixture.configureByText("test.cr", """
            def update
              <weak_warning descr="Value assigned to 'x' is never used">x</weak_warning> = 0
              begin
                x = 1
                danger
              rescue
                puts x
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testLocalReadDoesNotMakeRescueReachable() {
        myFixture.configureByText("test.cr", """
            def update
              <weak_warning descr="Variable 'z' is never used">z</weak_warning> = 0
              x = 1
              begin
                <weak_warning descr="Variable 'y' is never used">y</weak_warning> = x
              rescue
                puts z
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testOverwrittenDefinitionDoesNotReachLaterRescueFailure() {
        myFixture.configureByText("test.cr", """
            def update
              x = 0
              begin
                <weak_warning descr="Value assigned to 'x' is never used">x</weak_warning> = danger1
                x = 2
                danger2
              rescue
                puts x
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testDotCallKeepsRescueReachable() {
        myFixture.configureByText("test.cr", """
            def update
              x = 0
              begin
                self.danger
              rescue
                puts x
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testConditionalDefinitionDominatesFailureInSameBranch() {
        myFixture.configureByText("test.cr", """
            def update(flag)
              <weak_warning descr="Value assigned to 'x' is never used">x</weak_warning> = 0
              begin
                if flag
                  x = 1
                  danger
                end
              rescue
                puts x
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testCompoundAssignmentFailureSeesCompletedRhsDefinition() {
        myFixture.configureByText("test.cr", """
            def update
              x = 1
              <weak_warning descr="Value assigned to 'y' is never used">y</weak_warning> = 0
              begin
                x += (y = 1)
              rescue
                puts y
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testHeredocDefinitionReachesLaterInterpolationFailure() {
        myFixture.configureByText("test.cr", """
            def update
              <weak_warning descr="Value assigned to 'x' is never used">x</weak_warning> = 0
              <weak_warning descr="Variable 'value' is never used">value</weak_warning> = <<-TEXT rescue (puts x)
                #{(x = 1)}
                #{danger}
                TEXT
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testInterpolatedSymbolCanReachPostfixRescue() {
        myFixture.configureByText("test.cr", """
            def update
              x = 0
              <weak_warning descr="Variable 'value' is never used">value</weak_warning> = :"#{danger}" rescue puts x
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testInterpolatedStringCanReachPostfixRescue() {
        myFixture.configureByText("test.cr", """
            def update
              x = 0
              <weak_warning descr="Variable 'value' is never used">value</weak_warning> = "#{danger}" rescue puts x
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testInterpolatedHeredocCanReachPostfixRescue() {
        myFixture.configureByText("test.cr", """
            def update
              x = 0
              <weak_warning descr="Variable 'value' is never used">value</weak_warning> = <<-TEXT rescue (x)
                #{danger}
                TEXT
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testPostfixRescueReturnKeepsSuccessfulAndHandledDefinitionsReachable() {
        myFixture.configureByText("test.cr", """
            def update
              x = "old"
              begin
                return danger rescue x = 1
              ensure
                puts x
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testPostfixRescueBreakKeepsSuccessfulAndHandledDefinitionsReachable() {
        myFixture.configureByText("test.cr", """
            def update
              x = "old"
              loop do
                break danger rescue x = 1
              end
              puts x
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testPostfixRescueNextKeepsSuccessfulAndHandledDefinitionsReachable() {
        myFixture.configureByText("test.cr", """
            def update
              x = "old"
              1.times do
                next danger rescue x = 1
              end
              puts x
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testIndexedAssignmentRescueSeesDefinitionsReachedBeforeFailure() {
        myFixture.configureByText("test.cr", """
            def update(values)
              <weak_warning descr="Value assigned to 'x' is never used">x</weak_warning> = "old"
              values[consume(x = 1)] = danger rescue puts x
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testBreakAndNextHeredocInterpolationsReadDistinctLocals() {
        myFixture.configureByText("test.cr", """
            def messages
              break_name = "break"
              loop do
                break <<-MSG
                  #{break_name}
                  MSG
              end
              next_name = "next"
              1.times do
                next <<-MSG
                  #{next_name}
                  MSG
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testParenthesizedReturnMakesFollowingAssignmentUnreachable() {
        myFixture.configureByText("test.cr", """
            def process
              (return)
              unreachable = compute
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testElsifConditionWriteReachesElseRead() {
        myFixture.configureByText("test.cr", """
            def process(condition)
              if condition
                puts "first"
              elsif value = nil
                puts "second"
              else
                puts value
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testForIteratorWriteDoesNotReadOverwrittenOuterValue() {
        myFixture.configureByText("test.cr", """
            def process(items)
              <weak_warning descr="Value assigned to 'item' is never used">item</weak_warning> = "outer"
              for item in items
                puts item
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testCaptureDoesNotKeepAlreadyOverwrittenDefinitionLive() {
        myFixture.configureByText("test.cr", """
            def process
              <weak_warning descr="Value assigned to 'value' is never used">value</weak_warning> = 1
              value = 2
              register { puts value }
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testTypeBodiesAreIndependentScopes() {
        myFixture.configureByText("test.cr", """
            class Example
              <weak_warning descr="Variable 'class_value' is never used">class_value</weak_warning> = 2
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }


    // ==================== Accessor-macro declaration arguments ====================

    fun testAccessorDeclarationArgumentsAreNeverUnused() {
        // `property autocorrect = false` binds its default through the
        // bare-argument assignment alternative; the declaration is API surface —
        // Crystal never warns, and the consumer (instances, other files) is not
        // a local read.
        myFixture.configureByText("accessors.cr", """
            class Config
              property autocorrect = false
              property foo, bar, baz
              property? powered_by_header : Bool = false
              getter! config
              class_property timeout : Int32 = 30
            end
        """.trimIndent())
        val highlights = myFixture.doHighlighting()
        assertTrue(
            "The accessor declarations are not reported as unused",
            highlights.none { it.description?.contains("never used") == true },
        )
    }

    fun testPlainAssignmentsInsideTheSameClassStillReport() {
        // Real locals in method bodies keep the regular diagnosis.
        myFixture.configureByText("accessors.cr", """
            class Config
              property foo = false

              def warm
                <weak_warning descr="Variable 'ignored' is never used">ignored</weak_warning> = 17
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testRecordDeclarationDefaultsAreNeverUnused() {
        // `record Result, sources = [] of Source, ...` — every field argument is
        // a FIELD DECLARATION (macro data): the field is consumed through the
        // generated methods/deserial, never as a local-variable read.
        myFixture.configureByText("records.cr", """
            class Source
            end

            class Summary
            end

            record Result,
              sources = [] of Source,
              metadata = Summary.new,
              summary = Summary.new do
              def name
                1
              end
            end
        """.trimIndent())
        val highlights = myFixture.doHighlighting()
        assertTrue(
            "Record field declarations are not reported as unused",
            highlights.none { it.description?.contains("never used") == true },
        )
    }

    fun testRecordInMethodBodyUnrelatedLocalsStillReport() {
        myFixture.configureByText("records.cr", """
            class Point
            end

            record Bundled, v = Point.new

            def work
              <weak_warning descr="Variable 'local' is never used">local</weak_warning> = Point.new
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Destructuring assignments ====================

    fun testDestructuringUnusedSecondTarget() {
        myFixture.configureByText("test.cr", """
            def foo
              x, <weak_warning descr="Variable 'y' is never used">y</weak_warning> = [1, 2]
              puts x
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testDestructuringBothTargetsUsed() {
        myFixture.configureByText("test.cr", """
            def foo
              x, y = [1, 2]
              puts x
              puts y
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testDestructuringUnderscoreTargetNoWarning() {
        myFixture.configureByText("test.cr", """
            def foo
              x, _ = [1, 2]
              puts x
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testDestructuringSplatTargetUnused() {
        myFixture.configureByText("test.cr", """
            def foo
              x, *<weak_warning descr="Variable 'rest' is never used">rest</weak_warning> = [1, 2, 3]
              puts x
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testDestructuringSplatTargetUsed() {
        myFixture.configureByText("test.cr", """
            def foo
              x, *rest = [1, 2, 3]
              puts x
              puts rest
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testDestructuringJoinsPlainAssignmentSymbol() {
        myFixture.configureByText("test.cr", """
            def foo
              y = 0
              puts y
              x, y = [1, 2]
              puts x
              puts y
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testDestructuringOverwritesPlainAssignment() {
        myFixture.configureByText("test.cr", """
            def foo
              <weak_warning descr="Value assigned to 'x' is never used">x</weak_warning> = 1
              x, y = [1, 2]
              puts x
              puts y
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testDestructuringReadsRhsBeforeWrites() {
        myFixture.configureByText("test.cr", """
            def foo
              a = 1
              b = 2
              a, b = b, a
              puts a
              puts b
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testDestructuringIndexedTargetBindsNothing() {
        myFixture.configureByText("test.cr", """
            def foo
              arr = [0, 0]
              arr[0], x = [1, 2]
              puts arr
              puts x
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testDestructuringMemberTargetBindsNothing() {
        myFixture.configureByText("test.cr", """
            def foo(a)
              a.bar, x = [1, 2]
              puts x
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testDestructuringWithPostfixCondition() {
        myFixture.configureByText("test.cr", """
            def foo(c)
              x, y = [1, 2] if c
              puts x
              puts y
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== case...in patterns ====================

    fun testInBareIdentifierPatternDoesNotReadOuterLocal() {
        // `in y` binds nothing and reads nothing (the compiler rejects bare
        // identifier patterns), so it must not mark the outer `y` as used.
        myFixture.configureByText("test.cr", """
            def foo(c)
              <weak_warning descr="Variable 'y' is never used">y</weak_warning> = 1
              case c
              in String
                puts 1
              in y
                puts 2
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testInGuardReadCountsAsUse() {
        myFixture.configureByText("test.cr", """
            def foo(c)
              x = 1
              case c
              in String if x == 1
                puts 1
              else
                puts 2
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testInNestedCallReadsStillCount() {
        myFixture.configureByText("test.cr", """
            def foo(c)
              limit = 1
              case c
              in String
                puts 1
              in foo(limit)
                puts 2
              end
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== Indexed assignment receivers ====================

    fun testIndexedAssignmentOnDotChainReceiverReadsLocalVariable() {
        myFixture.configureByText("test.cr", """
            def record_var(type, name, value)
              summary_type = ensure_type(type.to_s)
              summary_type.instance_vars[name] = value
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testSimpleIndexedAssignmentReadsReceiverIndexAndValue() {
        myFixture.configureByText("test.cr", """
            def update
              arr = [0, 0]
              i = 1
              v = 42
              arr[i] = v
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testShortCircuitAndChainedIndexedAssignmentReadsReceiversAndPreservesFallback() {
        myFixture.configureByText("test.cr", """
            def update
              arr = [nil] of Int32?
              i = 0
              v = 1
              arr[i] ||= v

              a = [nil] of Int32?
              b = [0]
              x = "old"
              a[0] ||= b[0] = x = 1
              puts x
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testKeywordVariableIndexedAssignmentReceiverCountsAsRead() {
        myFixture.configureByText("test.cr", """
            def update
              out = [0]
              out[0] = 1
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testIndexedAssignmentDotMemberDoesNotReadSameNamedUnusedLocal() {
        myFixture.configureByText("test.cr", """
            def record_var(type, name, value)
              <weak_warning descr="Variable 'instance_vars' is never used">instance_vars</weak_warning> = {} of String => String
              <weak_warning descr="Variable 'unused' is never used">unused</weak_warning> = 1
              summary_type = ensure_type(type.to_s)
              summary_type.instance_vars[name] = value
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testIndexedAssignmentReceiverReassignmentStillWarnsOnOverwrittenDefinition() {
        myFixture.configureByText("test.cr", """
            def record_var(type, name, value)
              <weak_warning descr="Value assigned to 'summary_type' is never used">summary_type</weak_warning> = ensure_type("other")
              summary_type = ensure_type(type.to_s)
              summary_type.instance_vars[name] = value
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    // ==================== R3.4 Nested indexed assignment & R5 true-positive guards ====================

    fun testNestedIndexedOrAssignOnAssignmentRhsMarksTargetAndKeyAsUsed() {
        myFixture.configureByText("to_s.cr", """
            def collect(map, k)
              pragmas = map[k] ||= [] of Int32
              puts pragmas
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testNestedIndexedOrAssignStillFlagsUnusedOuterVariableOnly() {
        myFixture.configureByText("to_s.cr", """
            def collect(map, k)
              <weak_warning descr="Variable 'pragmas' is never used">pragmas</weak_warning> = map[k] ||= [] of Int32
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testImmediatelyOverwrittenLocalRemainsReported() {
        myFixture.configureByText("lexer.cr", """
            def next_token
              <weak_warning descr="Value assigned to 'char' is never used">char</weak_warning> = current_char
              char = next_char
              puts char
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testVariableOverwrittenInBothBranchesRemainsReported() {
        myFixture.configureByText("parser.cr", """
            def parse_module_def(flag)
              <weak_warning descr="Value assigned to 'end_location' is never used">end_location</weak_warning> = nil
              if flag
                end_location = token_location
              else
                end_location = last_location
              end
              end_location
            end
        """.trimIndent())
        myFixture.checkHighlighting()
    }

    fun testLargeSequentialTableBlockPreservesUsedAndUnusedTracking() {
        val source = buildString {
            appendLine("module Table")
            appendLine("  private def self.put(arr, val)")
            appendLine("    arr << val")
            appendLine("  end")
            appendLine("  DATA = begin")
            appendLine("    data = [] of UInt64")
            appendLine("    <weak_warning descr=\"Variable 'dead' is never used\">dead</weak_warning> = 1")
            repeat(300) { i -> appendLine("    put(data, ${i}_u64)") }
            appendLine("    data")
            appendLine("  end")
            appendLine("end")
        }
        myFixture.configureByText("table.cr", source)
        myFixture.checkHighlighting()
    }
}
