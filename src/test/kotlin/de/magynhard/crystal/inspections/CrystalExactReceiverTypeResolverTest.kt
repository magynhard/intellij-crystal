package de.magynhard.crystal.inspections

import com.intellij.psi.PsiElement
import com.intellij.psi.PsiErrorElement
import com.intellij.psi.PsiWhiteSpace
import com.intellij.psi.search.GlobalSearchScope
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import com.intellij.testFramework.PsiTestUtil
import com.intellij.openapi.vfs.LocalFileSystem
import de.magynhard.crystal.analysis.CrystalTypeSetResolver
import de.magynhard.crystal.analysis.CrystalRequireGraphService
import de.magynhard.crystal.analysis.CrystalRequirePathResolver
import de.magynhard.crystal.psi.CrystalAssignment
import de.magynhard.crystal.psi.CrystalDotCallAccess
import de.magynhard.crystal.psi.CrystalGroupedExpression
import de.magynhard.crystal.psi.CrystalPsiUtils
import de.magynhard.crystal.psi.CrystalReceiverExpression
import de.magynhard.crystal.psi.CrystalTypes
import de.magynhard.crystal.stubs.CrystalIndexService
import java.io.File
import java.nio.file.Files

class CrystalExactReceiverTypeResolverTest : BasePlatformTestCase() {

    override fun setUp() {
        super.setUp()
        de.magynhard.crystal.CrystalTestVfsRoots.ensureStdlibRootAllowed()
        CrystalRequireGraphService.installForTests(
            project,
            CrystalRequirePathResolver(project) { null },
            testRootDisposable,
        )
    }

    fun testNeutralHelperNormalizesTransparentReceiverForms() {
        val calls = receiverCalls(
            """
                class Foo
                end
                module Outer
                  class Foo
                  end
                end
                class Runner
                  @value : Foo

                  def execute(parameter : Foo)
                    local = Foo.new
                    Foo.direct
                    (Foo).grouped
                    ((Foo)).nested
                    Outer::Foo.qualified
                    (Outer::Foo).grouped_qualified
                    (::Foo).absolute
                    local.local_call
                    (parameter).parameter_call
                    (@value).ivar_call
                  end
                end
            """.trimIndent()
        )

        assertNormalizedReceiver(calls, "direct", "Foo", "Foo")
        assertNormalizedReceiver(calls, "grouped", "Foo", "Foo")
        assertNormalizedReceiver(calls, "nested", "Foo", "Foo")
        assertNormalizedReceiver(calls, "qualified", "::Foo", "Outer::Foo")
        assertNormalizedReceiver(calls, "grouped_qualified", "Outer::Foo", "Outer::Foo")
        assertNormalizedReceiver(calls, "absolute", "::Foo", "::Foo")
        assertNormalizedReceiver(calls, "local_call", "local", null)
        assertNormalizedReceiver(calls, "parameter_call", "parameter", null)
        assertNormalizedReceiver(calls, "ivar_call", "@value", null)
    }

    fun testNeutralHelperRejectsNonTransparentReceiverForms() {
        val calls = receiverCalls(
            """
                class Foo
                end
                class Bar
                end
                value = Foo
                (value = Foo).assignment
                [Foo, Bar].multiple
                (condition ? Foo : Bar).conditional
                ({{ receiver }}).macro
            """.trimIndent()
        )

        listOf("assignment", "multiple", "conditional", "macro").forEach { methodName ->
            assertNull(CrystalReceiverExpression.extractExactConstantTypeRoot(calls.getValue(methodName)))
        }

        val file = myFixture.configureByText("descendant.cr", "value = identity(Foo.new)")
        assertNull(PsiTreeUtil.findChildOfType(file, PsiErrorElement::class.java))
        val expression = PsiTreeUtil.findChildOfType(file, CrystalAssignment::class.java)?.expression
        assertNull(CrystalReceiverExpression.extractExactConstantTypeRoot(requireNotNull(expression)))
    }

    fun testNeutralHelperDoesNotUnwrapLegalMultiExpressionGroup() {
        val receiver = receiverCalls("(value = Foo).run").getValue("run")
        assertTrue(receiver is CrystalGroupedExpression)
        receiver as CrystalGroupedExpression
        assertEquals(2, receiver.expressionList.size)

        assertSame(receiver, CrystalReceiverExpression.unwrapTransparent(receiver))
    }

    fun testNeutralHelperRejectsLowercaseNamespaceRoot() {
        val receiver = receiverCalls("value::Foo.run").getValue("run")

        assertNull(CrystalReceiverExpression.extractExactConstantTypeRoot(receiver))
    }

    fun testNeutralHelperExtractsGenericConstantRootDirectly() {
        val receiver = receiverCalls("Box(Int32).run").getValue("run")

        // The generic owner arguments stay in the root text: the constructor
        // result is the parameterized identity, and parameter compatibility
        // compares parameterized forms. Name lookups normalize them away.
        assertEquals("Box(Int32)", CrystalReceiverExpression.extractExactConstantTypeRoot(receiver))
    }

    fun testResolvesNearestPrecedingLocalConstructorAssignment() {
        assertResolved(
            """
                module Outer
                  class Service
                  end
                end
                value = Outer::Service.new
                value.run
            """.trimIndent(),
            ExactReceiverType("Service", "Outer::Service")
        )
    }

    fun testResolvesSimpleConstructorInExactLexicalNamespace() {
        assertResolved(
            """
                module Outer
                  class Service
                  end

                  def execute
                    value = Service.new
                    value.run
                  end
                end
                module Other
                  class Service
                  end
                end
            """.trimIndent(),
            ExactReceiverType("Service", "Outer::Service")
        )
    }

    fun testLaterLocalAssignmentDoesNotAffectCall() {
        assertResolved(
            """
                class First
                end
                class Second
                end
                value = First.new
                value.run
                value = Second.new
            """.trimIndent(),
            ExactReceiverType("First", "First")
        )
    }

    fun testNearestUnsupportedReassignmentSuppressesOlderType() {
        assertUnresolved(
            """
                class Service
                end
                value = Service.new
                value = unknown_source
                value.run
            """.trimIndent()
        )
    }

    fun testConditionalConstructorExpressionWithNilBranchIsUnresolved() {
        assertUnresolved(
            """
                class Service
                end
                value = if condition
                  Service.new
                else
                  nil
                end
                value.run
            """.trimIndent()
        )
    }

    fun testConditionalConstructorExpressionWithUnknownBranchIsUnresolved() {
        assertUnresolved(
            """
                class Service
                end
                value = if condition
                  Service.new
                else
                  unknown_source
                end
                value.run
            """.trimIndent()
        )
    }

    fun testCompositeExpressionContainingConstructorIsUnresolved() {
        assertUnresolved(
            """
                class Service
                end
                value = [Service.new]
                value.run
            """.trimIndent()
        )
    }

    fun testBinaryExpressionEndingInConstructorIsUnresolved() {
        assertUnresolved(
            """
                class Service
                end
                value = unknown || Service.new
                value.run
            """.trimIndent()
        )
    }

    fun testTernaryExpressionEndingInConstructorIsUnresolved() {
        assertUnresolved(
            """
                class Service
                end
                value = condition ? unknown : Service.new
                value.run
            """.trimIndent()
        )
    }

    fun testUnaryConstructorExpressionIsUnresolved() {
        assertUnresolved(
            """
                class Service
                end
                value = +Service.new
                value.run
            """.trimIndent()
        )
    }

    fun testCallWrapperContainingConstructorIsUnresolved() {
        assertUnresolved(
            """
                class Service
                end
                value = identity(Service.new)
                value.run
            """.trimIndent()
        )
    }

    fun testGroupedConstructorExpressionIsExact() {
        assertResolved(
            """
                class Service
                end
                value = (Service.new)
                value.run
            """.trimIndent(),
            ExactReceiverType("Service", "Service")
        )
    }

    fun testSequentialAssignmentsInBeginUseNearestAssignment() {
        assertResolved(
            """
                class First
                end
                class Second
                end
                begin
                  value = First.new
                  value = Second.new
                end
                value.run
            """.trimIndent(),
            ExactReceiverType("Second", "Second")
        )
    }

    fun testConditionalAssignmentsInBeginAreAmbiguous() {
        assertUnresolved(
            """
                class First
                end
                class Second
                end
                begin
                  if condition
                    value = First.new
                  else
                    value = Second.new
                  end
                end
                value.run
            """.trimIndent()
        )
    }

    fun testUnconditionalAssignmentAfterBeginResolves() {
        // `value = Final.new` runs on every path, so the receiver is exactly
        // Final — verified against the compiler (`undefined method 'run' for
        // Final`). The old pin documented the evidence mechanism's limit.
        assertResolved(
            """
                class First
                end
                class Second
                end
                class Final
                end
                begin
                  if condition
                    value = First.new
                  else
                    value = Second.new
                  end
                  value = Final.new
                end
                value.run
            """.trimIndent(),
            ExactReceiverType("Final", "Final")
        )
    }

    fun testDirectIfAssignmentIsUnresolved() {
        assertUnresolved(controlFlowAssignment("if condition", "end"))
    }

    fun testAssignmentInSiblingConditionalBranchSuppressesTypedParameter() {
        assertUnresolved(
            """
                class Service
                end
                def execute(value : Service)
                  if condition
                    value = unknown_source
                  else
                    value.run
                  end
                end
            """.trimIndent()
        )
    }

    fun testDirectUnlessAssignmentIsUnresolved() {
        assertUnresolved(controlFlowAssignment("unless condition", "end"))
    }

    fun testDirectWhileAssignmentIsUnresolved() {
        assertUnresolved(controlFlowAssignment("while condition", "end"))
    }

    fun testDirectUntilAssignmentIsUnresolved() {
        assertUnresolved(controlFlowAssignment("until condition", "end"))
    }

    fun testDirectForAssignmentIsUnresolved() {
        assertUnresolved(
            """
                class Service
                end
                for item in items
                  value = Service.new
                end
                value.run
            """.trimIndent()
        )
    }

    fun testDirectCaseAssignmentIsUnresolved() {
        assertUnresolved(
            """
                class Service
                end
                case condition
                when true
                  value = Service.new
                end
                value.run
            """.trimIndent()
        )
    }

    fun testDirectSelectAssignmentResolves() {
        // The select branch always runs before the code after it (or blocks
        // forever), so the receiver is exactly Service — verified against the
        // compiler (`undefined method 'run' for Service`).
        assertResolved(
            """
                class Service
                end
                select
                when condition
                  value = Service.new
                end
                value.run
            """.trimIndent(),
            ExactReceiverType("Service", "Service")
        )
    }

    fun testBlockAssignmentIsUnresolved() {
        assertUnresolved(
            """
                class Service
                end
                [1].each do
                  value = Service.new
                end
                value.run
            """.trimIndent()
        )
    }

    fun testBeginWithRescueAssignmentIsUnresolved() {
        assertUnresolved(
            """
                class Service
                end
                begin
                  value = Service.new
                rescue
                  nil
                end
                value.run
            """.trimIndent()
        )
    }

    fun testBeginWithElseAssignmentResolvesTryBranch() {
        // `else` without `rescue` is rejected by the compiler (`'else' is
        // useless without 'rescue'`), so any resolution here is best-effort;
        // the try branch is the only meaningful path.
        assertResolved(
            """
                class Service
                end
                begin
                  value = Service.new
                else
                  nil
                end
                value.run
            """.trimIndent(),
            ExactReceiverType("Service", "Service")
        )
    }

    fun testBeginWithEnsureAssignmentResolves() {
        // On the exception path the code after `begin` is unreachable, so the
        // receiver is exactly Service — verified against the compiler
        // (`undefined method 'run' for Service`).
        assertResolved(
            """
                class Service
                end
                begin
                  value = Service.new
                ensure
                  nil
                end
                value.run
            """.trimIndent(),
            ExactReceiverType("Service", "Service")
        )
    }

    fun testConditionalLocalAssignmentsAreAmbiguous() {
        assertUnresolved(
            """
                class Service
                end
                value = Service.new if condition
                value.run
            """.trimIndent()
        )
    }

    fun testLocalAssignmentDoesNotCrossSiblingMethodBoundary() {
        assertUnresolved(
            """
                class Service
                end
                class Runner
                  def prepare
                    value = Service.new
                  end

                  def execute
                    value.run
                  end
                end
            """.trimIndent()
        )
    }

    fun testLocalAssignmentDoesNotCrossNestedTypeBoundary() {
        assertUnresolved(
            """
                class Service
                end
                class Nested
                  value = Service.new
                end
                value.run
            """.trimIndent()
        )
    }

    fun testResolvesExactMethodParameterByInternalName() {
        assertResolved(
            """
                module Outer
                  class Service
                  end
                end
                def execute(external value : Outer::Service)
                  value.run
                end
            """.trimIndent(),
            ExactReceiverType("Service", "Outer::Service")
        )
    }

    fun testResolvesExternalStorageParameterByLocalName() {
        assertResolved(
            """
                module Outer
                  class Service
                  end
                end
                def execute(external @value : Outer::Service)
                  value.run
                end
            """.trimIndent(),
            ExactReceiverType("Service", "Outer::Service")
        )
    }

    fun testResolvesExactBlockParameter() {
        assertResolved(
            """
                class Service
                end
                def execute(&value : Service)
                  value.run
                end
            """.trimIndent(),
            ExactReceiverType("Service", "Service")
        )
    }

    fun testNilableAndUnionParametersAreUnresolved() {
        assertUnresolved(
            """
                class Service
                end
                def execute(value : Service?)
                  value.run
                end
            """.trimIndent()
        )
        assertUnresolved(
            """
                class Service
                end
                class Other
                end
                def execute(value : Service | Other)
                  value.run
                end
            """.trimIndent()
        )
    }

    // ==================== Narrowed receivers ====================

    fun testCaseSubclassNarrowingOverridesExactBaseParameter() {
        assertResolved("""
            class Message
            end
            class Request < Message
            end
            def execute(message : Message)
              case message
              when Request
                message.run
              end
            end
        """.trimIndent(), ExactReceiverType("Request", "Request"))
    }

    fun testCaseSubclassNarrowingReachesCapturedParameterInBlock() {
        assertResolved("""
            class Message
            end
            class Request < Message
            end
            def synchronize
              yield
            end
            def execute(message : Message)
              case message
              when Request
                synchronize { message.run }
              end
            end
        """.trimIndent(), ExactReceiverType("Request", "Request"))
    }

    fun testMacroGeneratedCaseTypeDoesNotFallBackToBaseOrUnrelatedType() {
        assertUnresolved("""
            class Request
            end
            module LSP
              class Message
              end
              macro finished
                {{ nil }}
                class Request < Message
                end
              end
            end
            def execute(message : LSP::Message)
              case message
              when LSP::Request
                message.run
              end
            end
        """.trimIndent())
    }

    fun testIsASubclassNarrowingOverridesConstructorEvidence() {
        assertResolved("""
            class Message
            end
            class Request < Message
            end
            message = Message.new
            if message.is_a?(Request)
              message.run
            end
        """.trimIndent(), ExactReceiverType("Request", "Request"))
    }

    fun testSubclassNarrowingDoesNotOverrideReassignment() {
        assertResolved("""
            class Message
            end
            class Request < Message
            end
            def execute(message : Message)
              case message
              when Request
                message = Message.new
                message.run
              end
            end
        """.trimIndent(), ExactReceiverType("Message", "Message"))
    }

    fun testSubclassNarrowingDoesNotLeakIntoShadowingBlockParameter() {
        assertUnresolved("""
            class Message
            end
            class Request < Message
            end
            def execute(message : Message)
              case message
              when Request
                items.each do |message|
                  message.run
                end
              end
            end
        """.trimIndent())
    }

    fun testIfTruthinessNarrowsNilableReceiver() {
        assertResolved(
            """
                class Service
                end
                def execute(value : Service?)
                  if value
                    value.run
                  end
                end
            """.trimIndent(),
            ExactReceiverType("Service", "Service")
        )
    }

    fun testIfElseKeepsNilBranchUnresolved() {
        assertUnresolved(
            """
                class Service
                end
                def execute(value : Service?)
                  if value
                    1
                  else
                    value.run
                  end
                end
            """.trimIndent()
        )
    }

    fun testUnlessNilCheckNarrowsReceiver() {
        assertResolved(
            """
                class Service
                end
                def execute(value : Service?)
                  unless value.nil?
                    value.run
                  end
                end
            """.trimIndent(),
            ExactReceiverType("Service", "Service")
        )
    }

    fun testIfNilCheckElseNarrowsReceiver() {
        assertResolved(
            """
                class Service
                end
                def execute(value : Service?)
                  if value.nil?
                    1
                  else
                    value.run
                  end
                end
            """.trimIndent(),
            ExactReceiverType("Service", "Service")
        )
    }

    fun testIsANarrowsUnionReceiver() {
        assertResolved(
            """
                class Service
                end
                class Other
                end
                def execute(value : Service | Other)
                  if value.is_a?(Service)
                    value.run
                  end
                end
            """.trimIndent(),
            ExactReceiverType("Service", "Service")
        )
    }

    fun testIsAElseNarrowsToRemainder() {
        assertResolved(
            """
                class Service
                end
                class Other
                end
                def execute(value : Service | Other)
                  if value.is_a?(Service)
                    1
                  else
                    value.run
                  end
                end
            """.trimIndent(),
            ExactReceiverType("Other", "Other")
        )
    }

    fun testCaseWhenNarrowsReceiver() {
        assertResolved(
            """
                class Service
                end
                class Other
                end
                def execute(value : Service | Other)
                  case value
                  when Service
                    value.run
                  end
                end
            """.trimIndent(),
            ExactReceiverType("Service", "Service")
        )
    }

    fun testEarlyReturnGuardNarrowsReceiver() {
        assertResolved(
            """
                class Service
                end
                def execute(value : Service?)
                  return if value.nil?
                  value.run
                end
            """.trimIndent(),
            ExactReceiverType("Service", "Service")
        )
    }

    fun testReassignmentAfterGuardStaysUnresolved() {
        assertUnresolved(
            """
                class Service
                end
                def execute(value : Service?)
                  if value
                    value = nil
                    value.run
                  end
                end
            """.trimIndent()
        )
    }

    fun testConditionalAssignmentNarrowsReceiver() {
        assertResolved(
            """
                class Service
                end
                def execute(other : Service)
                  if value = other
                    value.run
                  end
                end
            """.trimIndent(),
            ExactReceiverType("Service", "Service")
        )
    }

    fun testUnrecognizedConditionKeepsUnionUnresolved() {
        assertUnresolved(
            """
                class Service
                end
                def execute(value : Service?, flag : Bool)
                  if flag
                    value.run
                  end
                end
            """.trimIndent()
        )
    }

    fun testResolvesParenthesizedExactParameterRestriction() {
        assertResolved(
            """
                class Service
                end
                def execute(value : (Service))
                  value.run
                end
            """.trimIndent(),
            ExactReceiverType("Service", "Service")
        )
    }

    fun testResolvesExactGenericParameterRestrictionToRootIdentity() {
        assertResolved(
            """
                class Array(T)
                end
                def execute(value : Array(Int32))
                  value.run
                end
            """.trimIndent(),
            ExactReceiverType("Array", "Array")
        )
    }

    fun testResolvesParenthesizedExactGenericParameterRestrictionToRootIdentity() {
        assertResolved(
            """
                class Array(T)
                end
                def execute(value : (Array(Int32)))
                  value.run
                end
            """.trimIndent(),
            ExactReceiverType("Array", "Array")
        )
    }

    fun testRejectsNonExactStructuralTypeRestrictions() {
        val declarations = """
            class Service
            end
            class Other
            end
        """.trimIndent()
        assertUnresolved("$declarations\ndef execute(value : (Service, Other))\n  value.run\nend")
        assertUnresolved("$declarations\ndef execute(value : Service -> Other)\n  value.run\nend")
        assertUnresolved("$declarations\ndef execute(value : Service.class)\n  value.run\nend")
        assertUnresolved("$declarations\ndef execute(value : *Service)\n  value.run\nend")
    }

    fun testUntypedBlockParameterSuppressesOuterLocalType() {
        assertUnresolved(
            """
                class Service
                end
                value = Service.new
                [1].each do |value|
                  value.run
                end
            """.trimIndent()
        )
    }

    fun testResolvesExplicitlyTypedInstanceVariable() {
        assertResolved(
            """
                module Outer
                  class Service
                  end
                end
                class Runner
                  @value : Outer::Service

                  def execute
                    @value.run
                  end
                end
            """.trimIndent(),
            ExactReceiverType("Service", "Outer::Service")
        )
    }

    fun testResolvesTypedInstanceVariableParameter() {
        assertResolved(
            """
                class Service
                end
                class Runner
                  def initialize(@value : Service)
                  end

                  def execute
                    @value.run
                  end
                end
            """.trimIndent(),
            ExactReceiverType("Service", "Service")
        )
    }

    fun testExactInstanceVariableDeclarationTakesPrecedenceOverAssignments() {
        assertResolved(
            """
                class Service
                end
                class Other
                end
                class Runner
                  @value : Service
                  @value = Other.new
                  @value = unknown_source

                  def execute
                    @value.run
                  end
                end
            """.trimIndent(),
            ExactReceiverType("Service", "Service")
        )
    }

    fun testResolvesConsistentInstanceVariableAssignmentsAcrossBranchesAndOrder() {
        assertResolved(
            """
                class Service
                end
                class Runner
                  def initialize(flag)
                    if flag
                      @value = Service.new
                    else
                      @value = Service.new
                    end
                  end

                  def execute
                    @value.run
                  end

                  def replace
                    @value = Service.new
                  end
                end
            """.trimIndent(),
            ExactReceiverType("Service", "Service")
        )
    }

    fun testNestedTypeAssignmentsDoNotAffectInstanceVariable() {
        assertResolved(
            """
                class Service
                end
                class Other
                end
                class Runner
                  @value = Service.new

                  class Nested
                    @value = Other.new
                  end

                  def execute
                    @value.run
                  end
                end
            """.trimIndent(),
            ExactReceiverType("Service", "Service")
        )
    }

    fun testConflictingOrUnknownInstanceVariableAssignmentSuppressesType() {
        assertUnresolved(
            """
                class Service
                end
                class Other
                end
                class Runner
                  @value = Service.new
                  @value = Other.new

                  def execute
                    @value.run
                  end
                end
            """.trimIndent()
        )
        assertUnresolved(
            """
                class Service
                end
                class Runner
                  @value = Service.new
                  @value = unknown_source

                  def execute
                    @value.run
                  end
                end
            """.trimIndent()
        )
        assertUnresolved(
            """
                class Service
                end
                class Runner
                  @value : Service?

                  def execute
                    @value.run
                  end
                end
            """.trimIndent()
        )
    }

    fun testUnknownLocalClassVariableAndAmbiguousTypeIdentityAreUnresolved() {
        assertUnresolved("unknown.run")
        assertUnresolved(
            """
                class Runner
                  @@value = unknown_source
                  @@value.run
                end
            """.trimIndent()
        )
        assertUnresolved(
            """
                module One
                  class Service
                  end
                end
                module Two
                  class Service
                  end
                end
                def execute(value : Service)
                  value.run
                end
            """.trimIndent()
        )
    }

    fun testAssignmentsInUnrelatedFileDoNotDetermineLocalReceiver() {
        myFixture.addFileToProject(
            "other.cr",
            """
                class Service
                end
                value = Service.new
            """.trimIndent()
        )
        assertUnresolved("value.run")
    }

    fun testQualifiedDeclarationResolvesTypedParameterThroughOuterNamespacePrefix() {
        assertResolved(
            """
                module Outer
                  class Service
                  end
                end
                module Other
                  class Service
                  end
                end
                class Outer::Runner
                  def execute(value : Service)
                    value.run
                  end
                end
            """.trimIndent(),
            ExactReceiverType("Service", "Outer::Service")
        )
    }

    fun testQualifiedDeclarationResolvesLocalConstructorThroughOuterNamespacePrefix() {
        assertResolved(
            """
                module Outer
                  class Service
                  end
                end
                module Other
                  class Service
                  end
                end
                class Outer::Runner
                  def execute
                    value = Service.new
                    value.run
                  end
                end
            """.trimIndent(),
            ExactReceiverType("Service", "Outer::Service")
        )
    }

    fun testQualifiedDeclarationResolvesInstanceVariableThroughOuterNamespacePrefix() {
        assertResolved(
            """
                module Outer
                  class Service
                  end
                end
                module Other
                  class Service
                  end
                end
                class Outer::Runner
                  @value : Service

                  def execute
                    @value.run
                  end
                end
            """.trimIndent(),
            ExactReceiverType("Service", "Outer::Service")
        )
    }

    fun testExcludesTypedParameterAndLocalConstructorFromUnrequiredLibraryScope() {
        val tempDir = Files.createTempDirectory("crystal-exact-receiver-library")
        Files.writeString(tempDir.resolve("library_service.cr"), "class LibraryService; end")
        val root = requireNotNull(
            LocalFileSystem.getInstance().refreshAndFindFileByNioFile(tempDir)
        )
        val library = PsiTestUtil.addProjectLibrary(
            module,
            "exact-receiver-library",
            emptyList(),
            listOf(root)
        )
        try {
            assertEmpty(
                CrystalIndexService.findTypes(
                    "LibraryService",
                    project,
                    GlobalSearchScope.projectScope(project)
                ).toList()
            )
            assertEquals(
                listOf("LibraryService"),
                CrystalIndexService.findTypes(
                    "LibraryService",
                    project,
                    GlobalSearchScope.allScope(project)
                ).mapNotNull(CrystalPsiUtils::buildQualifiedName)
            )

            assertUnresolved(
                """
                    def execute(value : LibraryService)
                      value.run
                    end
                """.trimIndent()
            )
            assertUnresolved(
                """
                    value = LibraryService.new
                    value.run
                """.trimIndent()
            )
        } finally {
            PsiTestUtil.removeLibrary(module, library)
            File(tempDir.toString()).deleteRecursively()
        }
    }

    // ==================== Class variable receivers ====================

    fun testResolvesExactDeclaredClassVariableReceiver() {
        assertResolved(
            """
                class Service
                end
                class Registry
                  @@service : Service = Service.new

                  def self.execute
                    @@service.run
                  end
                end
            """.trimIndent(),
            ExactReceiverType("Service", "Service")
        )
    }

    fun testResolvesExactAssignedClassVariableWithoutTypeAnnotation() {
        assertResolved(
            """
                class Service
                end
                class Registry
                  @@service = Service.new

                  def execute
                    @@service.run
                  end
                end
            """.trimIndent(),
            ExactReceiverType("Service", "Service")
        )
    }

    fun testResolvesTypedClassVariableStorageParameter() {
        assertResolved(
            """
                class Service
                end
                class Registry
                  def initialize(@@service : Service)
                  end

                  def execute
                    @@service.run
                  end
                end
            """.trimIndent(),
            ExactReceiverType("Service", "Service")
        )
    }

    fun testConflictingOrNilableOrCompoundClassVariableWritesStayUnresolved() {
        assertUnresolved(
            """
                class Service
                end
                class Other
                end
                class Registry
                  @@service = Service.new
                  def self.swap
                    @@service = Other.new
                  end
                  def execute
                    @@service.run
                  end
                end
            """.trimIndent()
        )
        assertUnresolved(
            """
                class Service
                end
                class Registry
                  @@service : Service? = nil
                  def execute
                    @@service.run
                  end
                end
            """.trimIndent()
        )
        assertUnresolved(
            """
                class Service
                end
                class Registry
                  def self.get
                    @@service ||= Service.new
                    @@service.run
                  end
                end
            """.trimIndent()
        )
    }

    fun testMacroControlledClassVariableStaysUnresolved() {
        assertUnresolved(
            """
                class Service
                end
                class Registry
                  @@service : Service = Service.new
                  {% if flag?(:alt) %}
                    @@service = unknown_source
                  {% end %}
                  def execute
                    @@service.run
                  end
                end
            """.trimIndent()
        )
    }

    fun testNestedTypeClassVariableDoesNotLeakIntoEnclosingType() {
        assertResolved(
            """
                class Service
                end
                class Other
                end
                class Outer
                  @@service : Service = Service.new
                  class Inner
                    @@service : Other = Other.new
                  end
                  def execute
                    @@service.run
                  end
                end
            """.trimIndent(),
            ExactReceiverType("Service", "Service")
        )
    }

    // ==================== Inherited instance variable receivers ====================

    fun testResolvesInheritedParentDeclaredInstanceVariable() {
        assertResolved(
            """
                class Service
                end
                class Base
                  @service : Service = Service.new
                end
                class Child < Base
                  def execute
                    @service.run
                  end
                end
            """.trimIndent(),
            ExactReceiverType("Service", "Service")
        )
    }

    fun testResolvesIncludedModuleInstanceVariableDeclarationAndAssignment() {
        assertResolved(
            """
                class Service
                end
                module HasService
                  def setup
                    @service = Service.new
                  end
                end
                class Consumer
                  include HasService
                  def execute
                    @service.run
                  end
                end
            """.trimIndent(),
            ExactReceiverType("Service", "Service")
        )
    }

    fun testInheritedInstanceVariableSuppressesConflictingChildDeclarationOrWrite() {
        assertUnresolved(
            """
                class Service
                end
                class Other
                end
                class Base
                  @service : Service = Service.new
                end
                class Child < Base
                  @service : Other = Other.new
                  def execute
                    @service.run
                  end
                end
            """.trimIndent()
        )
        assertUnresolved(
            """
                class Service
                end
                class Other
                end
                class Base
                  def init_base
                    @service = Service.new
                  end
                end
                class Child < Base
                  def init_child
                    @service = Other.new
                  end
                  def execute
                    @service.run
                  end
                end
            """.trimIndent()
        )
    }

    fun testInheritedInstanceVariableSuppressesIncompleteHierarchyAndCrossFileReopening() {
        assertUnresolved(
            """
                class Service
                end
                class Child < MissingParent
                  def setup
                    @service = Service.new
                  end
                  def execute
                    @service.run
                  end
                end
            """.trimIndent()
        )
        myFixture.addFileToProject(
            "reopened_base.cr",
            """
                class Service
                end
                class Base
                  @service : Service = Service.new
                end
            """.trimIndent()
        )
        assertUnresolved(
            """
                require "./reopened_base"
                class Base
                end
                class Child < Base
                  def execute
                    @service.run
                  end
                end
            """.trimIndent()
        )
    }

    private fun assertResolved(source: String, expected: ExactReceiverType) {
        assertEquals(expected, resolve(source))
    }

    private fun receiverCalls(source: String): Map<String, PsiElement> {
        val file = myFixture.configureByText("test.cr", source)
        assertNull(PsiTreeUtil.findChildOfType(file, PsiErrorElement::class.java))
        return PsiTreeUtil.findChildrenOfType(file, CrystalDotCallAccess::class.java).associate { call ->
            val descriptor = requireNotNull(CrystalCallExtractor.extractDotCall(call))
            descriptor.methodName to descriptor.receiver
        }
    }

    private fun assertNormalizedReceiver(
        calls: Map<String, PsiElement>,
        methodName: String,
        normalizedText: String,
        exactTypeRoot: String?
    ) {
        val receiver = calls.getValue(methodName)
        assertEquals(normalizedText, CrystalReceiverExpression.normalize(receiver).text.filterNot(Char::isWhitespace))
        assertEquals(exactTypeRoot, CrystalReceiverExpression.extractExactConstantTypeRoot(receiver))
    }

    private fun assertUnresolved(source: String) {
        assertNull(resolve(source))
    }

    private fun controlFlowAssignment(opening: String, closing: String): String = """
        class Service
        end
        $opening
          value = Service.new
        $closing
        value.run
    """.trimIndent()

    private fun resolve(source: String): ExactReceiverType? {
        val file = myFixture.configureByText("test.cr", source)
        assertNull(PsiTreeUtil.findChildOfType(file, PsiErrorElement::class.java))
        val call = PsiTreeUtil.findChildrenOfType(file, CrystalDotCallAccess::class.java)
            .single { CrystalCallExtractor.extractMethodName(it) == "run" }
        val receiver = previousSignificantSibling(call)
        return CrystalExactReceiverTypeResolver.resolve(receiver, call, CrystalTypeSetResolver.session(call))
    }

    private fun previousSignificantSibling(element: PsiElement): PsiElement {
        var sibling = element.prevSibling
        while (sibling is PsiWhiteSpace || sibling?.node?.elementType == CrystalTypes.NEWLINE) {
            sibling = sibling.prevSibling
        }
        return requireNotNull(sibling)
    }

}
