package de.magynhard.crystal

import com.intellij.psi.PsiElement
import com.intellij.psi.PsiNameIdentifierOwner
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import de.magynhard.crystal.psi.*

/**
 * Tests for Go to Definition (CrystalReference resolution) and CrystalNamedElement.
 */
class CrystalReferenceTest : BasePlatformTestCase() {

    /** Find the first non-empty reference on the element (covers both intrinsic and contributed). */
    private fun findReference(element: PsiElement) =
        element.references.firstOrNull { it is CrystalReference }

    // ==================== CrystalNamedElement ====================

    fun testClassDefinitionHasName() {
        val file = myFixture.configureByText("test.cr", "class Foo\nend")
        val classDef = PsiTreeUtil.findChildOfType(file, CrystalClassDefinition::class.java)
        assertNotNull("Should find class definition", classDef)
        assertEquals("Foo", classDef!!.name)
        assertNotNull("Should have name identifier", classDef.nameIdentifier)
    }

    fun testModuleDefinitionHasName() {
        val file = myFixture.configureByText("test.cr", "module Bar\nend")
        val moduleDef = PsiTreeUtil.findChildOfType(file, CrystalModuleDefinition::class.java)
        assertNotNull(moduleDef)
        assertEquals("Bar", moduleDef!!.name)
    }

    fun testMethodDefinitionHasName() {
        val file = myFixture.configureByText("test.cr", "def hello\nend")
        val methodDef = PsiTreeUtil.findChildOfType(file, CrystalMethodDefinition::class.java)
        assertNotNull(methodDef)
        assertEquals("hello", methodDef!!.name)
    }

    fun testStructDefinitionHasName() {
        val file = myFixture.configureByText("test.cr", "struct Point\nend")
        val structDef = PsiTreeUtil.findChildOfType(file, CrystalStructDefinition::class.java)
        assertNotNull(structDef)
        assertEquals("Point", structDef!!.name)
    }

    fun testEnumDefinitionHasName() {
        val file = myFixture.configureByText("test.cr", "enum Color\nend")
        val enumDef = PsiTreeUtil.findChildOfType(file, CrystalEnumDefinition::class.java)
        assertNotNull(enumDef)
        assertEquals("Color", enumDef!!.name)
    }

    fun testMacroDefinitionHasName() {
        val file = myFixture.configureByText("test.cr", "macro my_macro\nend")
        val macroDef = PsiTreeUtil.findChildOfType(file, CrystalMacroDefinition::class.java)
        assertNotNull(macroDef)
        assertEquals("my_macro", macroDef!!.name)
    }

    // ==================== Reference Resolution ====================

    fun testGroupedAssignmentResolvesInLaterLogicalOperands() {
        for (operator in listOf("&&", "||")) {
            myFixture.configureByText("query.cr", """
                def methods_for(type_name, methods)
                  if methods.empty? $operator (base_name = type_name.split('(').first?) $operator base_<caret>name != type_name
                    puts base_name
                  end
                end
            """.trimIndent())
            val target = myFixture.file.findReferenceAt(myFixture.caretOffset)!!.resolve()
            assertNotNull("A preceding grouped assignment must bind in a later $operator operand", target)
            assertEquals(myFixture.file.text.indexOf("base_name ="), target!!.textOffset)
        }
    }

    fun testLaterGroupedAssignmentDoesNotBindAnEarlierOperand() {
        myFixture.configureByText("query.cr", "def collect(value)\nif base_<caret>name && (base_name = value)\nend\nend")
        assertNull(myFixture.file.findReferenceAt(myFixture.caretOffset)!!.resolve())
    }

    fun testGroupedAssignmentDoesNotBindItsOwnRightHandSide() {
        myFixture.configureByText("query.cr", "def collect(value)\nif value && (base_name = base_<caret>name)\nend\nend")
        assertNull(myFixture.file.findReferenceAt(myFixture.caretOffset)!!.resolve())
    }

    fun testGroupedConditionAssignmentDoesNotLeakIntoAnotherMethod() {
        myFixture.configureByText("query.cr", """
            def collect(value)
              if value && (base_name = value)
                puts base_name
              end
            end
            def other
              base_<caret>name
            end
        """.trimIndent())
        assertNull(myFixture.file.findReferenceAt(myFixture.caretOffset)!!.resolve())
    }

    fun testConditionalAssignmentUseResolvesToConditionTarget() {
        myFixture.configureByText("test.cr", "def collect(channel)\nif ucid = channel.receive\nuci<caret>d\nend\nend")
        val target = myFixture.file.findReferenceAt(myFixture.caretOffset)!!.resolve()
        assertNotNull(target)
        assertEquals(myFixture.file.text.indexOf("ucid ="), target!!.textOffset)
    }

    fun testConditionalAssignmentsResolveAcrossConditionKinds() {
        for (keyword in listOf("if", "unless", "while", "until")) {
            myFixture.configureByText("test.cr", "def collect(channel)\n$keyword ucid = channel.receive\nuci<caret>d\nend\nend")
            val target = myFixture.file.findReferenceAt(myFixture.caretOffset)!!.resolve()
            assertNotNull("$keyword must bind its condition target", target)
            assertEquals(myFixture.file.text.indexOf("ucid ="), target!!.textOffset)
        }
    }

    fun testConditionalAssignmentDoesNotBindItsOwnRightHandSide() {
        myFixture.configureByText("test.cr", "def collect\nif ucid = uci<caret>d\nend\nend")
        assertNull(myFixture.file.findReferenceAt(myFixture.caretOffset)!!.resolve())
    }

    fun testConditionalAssignmentDoesNotLeakIntoAnotherMethod() {
        myFixture.configureByText("test.cr", "def collect(channel)\nif ucid = channel.receive\nend\nend\ndef other\nuci<caret>d\nend")
        assertNull(myFixture.file.findReferenceAt(myFixture.caretOffset)!!.resolve())
    }

    fun testBangPropertyPlainAndQueryReadersResolveToDeclaration() {
        val file = myFixture.configureByText("test.cr", """
            class Entry
              property! cycles : Int32
              def use
                cycles
                cycles?
              end
            end
        """.trimIndent())
        val usages = PsiTreeUtil.findChildrenOfType(file, CrystalVariableReference::class.java)
            .filter { it.text == "cycles" || it.text == "cycles?" }
            .filter { PsiTreeUtil.getParentOfType(it, CrystalMethodDefinition::class.java) != null }
        assertEquals(2, usages.size)
        val targets = usages.map { findReference(it)?.resolve() }
        assertNotNull(targets.first())
        assertEquals(targets.first(), targets.last())
        assertTrue(targets.first()!!.text.startsWith("cycles"))
    }

    fun testLocalParameterStillShadowsBangPropertyReader() {
        val file = myFixture.configureByText("test.cr", """
            class Entry
              property! cycles : Int32
              def use(cycles : Int32)
                cycles
              end
            end
        """.trimIndent())
        val usage = PsiTreeUtil.findChildrenOfType(file, CrystalVariableReference::class.java)
            .single { it.text == "cycles" && PsiTreeUtil.getParentOfType(it, CrystalMethodDefinition::class.java) != null }
        assertTrue(findReference(usage)?.resolve() is CrystalParameter)
    }

    fun testNestedTypeReferencePrefersLexicalNamespace() {
        myFixture.configureByText("test.cr", """
            class Hash
              struct Entry(K, V)
              end
            end
            module Benchmark
              module IPS
                class Job
                  def report
                    <caret>Entry.new
                  end
                end
                class Entry
                end
              end
            end
        """.trimIndent())
        val usage = PsiTreeUtil.getParentOfType(
            myFixture.file.findElementAt(myFixture.caretOffset), CrystalVariableReference::class.java
        )!!
        val resolved = findReference(usage)?.resolve()
        assertNotNull(resolved)
        assertEquals("Benchmark::IPS::Entry", CrystalPsiUtils.buildQualifiedName(resolved!!))
        val documentationTarget = de.magynhard.crystal.documentation.CrystalDocumentationProvider()
            .getCustomDocumentationElement(
                myFixture.editor, myFixture.file,
                myFixture.file.findElementAt(myFixture.caretOffset), myFixture.caretOffset
            )
        assertEquals("Documentation and navigation must agree", resolved, documentationTarget)
    }

    fun testLexicalTypeReferenceResolvesRequiredNamespace() {
        myFixture.addFileToProject("entry.cr", """
            module Outer
              class Entry
              end
            end
        """.trimIndent())
        myFixture.configureByText("test.cr", """
            require "./entry"
            class Entry
            end
            module Outer
              class Job
                def report
                  <caret>Entry
                end
              end
            end
        """.trimIndent())
        val usage = PsiTreeUtil.getParentOfType(
            myFixture.file.findElementAt(myFixture.caretOffset), CrystalVariableReference::class.java
        )!!
        val resolved = findReference(usage)?.resolve()
        assertNotNull(resolved)
        assertEquals("Outer::Entry", CrystalPsiUtils.buildQualifiedName(resolved!!))
        assertEquals("entry.cr", resolved.containingFile.name)
    }

    fun testLexicalTypeReferenceFallsBackToGlobalNotUnrequiredNamespace() {
        myFixture.addFileToProject("unrequired.cr", """
            module Outer
              class Entry
              end
            end
        """.trimIndent())
        myFixture.configureByText("test.cr", """
            class Entry
            end
            module Outer
              class Job
                def report
                  <caret>Entry
                end
              end
            end
        """.trimIndent())
        val usage = PsiTreeUtil.getParentOfType(
            myFixture.file.findElementAt(myFixture.caretOffset), CrystalVariableReference::class.java
        )!!
        val resolved = findReference(usage)?.resolve()
        assertNotNull(resolved)
        assertEquals("Entry", CrystalPsiUtils.buildQualifiedName(resolved!!))
    }

    fun testNestedTypeReferenceDoesNotResolveUnrelatedNamespace() {
        myFixture.configureByText("test.cr", """
            class Hash
              struct Entry(K, V)
              end
            end
            <caret>Entry
        """.trimIndent())
        val usage = PsiTreeUtil.getParentOfType(
            myFixture.file.findElementAt(myFixture.caretOffset), CrystalVariableReference::class.java
        )!!
        assertNull(findReference(usage)?.resolve())
    }

    fun testTypeReferencePrefersNearestNamespaceOverGlobal() {
        myFixture.configureByText("test.cr", """
            class Entry
            end
            module Outer
              class Entry
              end
              class Job
                class Entry
                end
                def report
                  <caret>Entry
                end
              end
            end
        """.trimIndent())
        val usage = PsiTreeUtil.getParentOfType(
            myFixture.file.findElementAt(myFixture.caretOffset), CrystalVariableReference::class.java
        )!!
        val resolved = findReference(usage)?.resolve()
        assertNotNull(resolved)
        assertEquals("Outer::Job::Entry", CrystalPsiUtils.buildQualifiedName(resolved!!))
    }

    fun testVariableReferenceResolvesToMethod() {
        // "greet" without args is parsed as variable_reference
        val file = myFixture.configureByText("test.cr", """
            def greet
            end
            greet
        """.trimIndent())
        val varRefs = PsiTreeUtil.findChildrenOfType(file, CrystalVariableReference::class.java)
        // Find the standalone "greet" usage (not inside method_name)
        val greetRef = varRefs.find { ref ->
            ref.text == "greet" &&
            ref.parent?.parent !is CrystalMethodDefinition
        }
        assertNotNull("Should find 'greet' variable reference", greetRef)
        val reference = findReference(greetRef!!)
        assertNotNull("variable_reference should have a CrystalReference", reference)
        val resolved = reference!!.resolve()
        assertNotNull("Should resolve to the method definition", resolved)
        assertTrue("Should resolve to CrystalMethodDefinition",
            resolved is CrystalMethodDefinition)
        assertEquals("greet", (resolved as CrystalMethodDefinition).name)
    }

    fun testExternalStorageParameterLocalNameResolvesToParameter() {
        val file = myFixture.configureByText("test.cr", """
            def use(public_name @internal_name : String)
              internal_name
            end
        """.trimIndent())
        val usage = PsiTreeUtil.findChildrenOfType(file, CrystalVariableReference::class.java)
            .single { it.text == "internal_name" }

        val resolved = findReference(usage)?.resolve()
        assertTrue(resolved is CrystalParameter)
        assertEquals("public_name @internal_name : String", resolved!!.text)
    }

    fun testMethodCallResolvesToMethod() {
        // "greet(x)" with args is parsed as method_call_expression
        val file = myFixture.configureByText("test.cr", """
            def greet(name)
            end
            greet("world")
        """.trimIndent())
        val calls = PsiTreeUtil.findChildrenOfType(file, CrystalMethodCallExpression::class.java)
        val greetCall = calls.find { it.text.startsWith("greet(\"world\")") }
        assertNotNull("Should find method call expression", greetCall)
        val reference = findReference(greetCall!!)
        assertNotNull("method_call_expression should have a CrystalReference", reference)
        val resolved = reference!!.resolve()
        assertNotNull("Should resolve to the method definition", resolved)
        assertTrue("Should resolve to CrystalMethodDefinition",
            resolved is CrystalMethodDefinition)
    }

    fun testInternalParameterNameResolvesToParameter() {
        val file = myFixture.configureByText("test.cr", """
            def wrapper(external callback)
              callback
            end
        """.trimIndent())
        val callbackRef = PsiTreeUtil.findChildrenOfType(file, CrystalVariableReference::class.java)
            .single { it.text == "callback" }
        val resolved = findReference(callbackRef)?.resolve()

        assertTrue("Internal parameter name should resolve to CrystalParameter", resolved is CrystalParameter)
        val parameter = resolved as PsiNameIdentifierOwner
        assertEquals("callback", parameter.name)
        assertEquals("callback", parameter.nameIdentifier?.text)
    }

    fun testKeywordParameterReferenceResolvesToParameter() {
        val file = myFixture.configureByText("test.cr", """
            def declare_class_var(node, var, uninitialized)
              TypeDeclarationWithLocation.new(node, var, uninitialized, nil)
            end
        """.trimIndent())
        val usage = PsiTreeUtil.findChildrenOfType(file, CrystalVariableReference::class.java)
            .single { it.text == "uninitialized" }

        val resolved = findReference(usage)?.resolve() as? PsiNameIdentifierOwner
        assertNotNull("Keyword parameter should resolve", resolved)
        assertEquals("uninitialized", resolved!!.name)
        assertEquals("uninitialized", resolved.nameIdentifier?.text)
    }

    fun testKeywordAssignmentReferenceResolvesToAssignment() {
        val file = myFixture.configureByText("test.cr", """
            def build
              union = 1
              union
            end
        """.trimIndent())
        val usage = PsiTreeUtil.findChildrenOfType(file, CrystalVariableReference::class.java)
            .single { it.text == "union" }

        val resolved = findReference(usage)?.resolve() as? PsiNameIdentifierOwner
        assertNotNull("Keyword assignment should resolve", resolved)
        assertEquals("union", resolved!!.name)
        assertEquals("union", resolved.nameIdentifier?.text)
    }

    fun testKeywordAssignmentUsageFoundByReferencesSearch() {
        val file = myFixture.configureByText("test.cr", """
            def build
              union = 1
              union
            end
        """.trimIndent())
        val usage = PsiTreeUtil.findChildrenOfType(file, CrystalVariableReference::class.java)
            .single { it.text == "union" }
        val target = findReference(usage)?.resolve() ?: error("Keyword assignment should resolve")

        val refs = com.intellij.psi.search.searches.ReferencesSearch.search(target).findAll()
        assertTrue(
            "ReferencesSearch should find the keyword usage",
            refs.any { it.element === usage },
        )
    }

    fun testKeywordUsageHandleElementRenameUsesIdentifierToken() {
        val file = myFixture.configureByText("test.cr", """
            def build
              union = 1
              union
            end
        """.trimIndent())
        val usage = PsiTreeUtil.findChildrenOfType(file, CrystalVariableReference::class.java)
            .single { it.text == "union" }
        val reference = findReference(usage) ?: error("Keyword usage should have a reference")

        com.intellij.openapi.command.WriteCommandAction.runWriteCommandAction(project) {
            reference.handleElementRename("merged")
        }

        assertEquals("merged", usage.text)
        assertEquals(CrystalTypes.IDENTIFIER, usage.node.findChildByType(CrystalTypes.IDENTIFIER)?.elementType)
    }

    fun testDestructuredMethodParameterResolvesLocally() {
        val file = myFixture.configureByText("test.cr", """
            def wrapper((callback, other))
              callback
            end
        """.trimIndent())
        val callbackRef = PsiTreeUtil.findChildrenOfType(file, CrystalVariableReference::class.java)
            .single { it.text == "callback" }

        val resolved = (findReference(callbackRef) as CrystalReference).resolveLocalDeclaration()

        assertEquals("callback", resolved?.text)
    }

    fun testDestructuredBlockParameterResolvesLocally() {
        val file = myFixture.configureByText("test.cr", """
            pairs.each do |(callback, other)|
              callback
            end
        """.trimIndent())
        val callbackRef = PsiTreeUtil.findChildrenOfType(file, CrystalVariableReference::class.java)
            .single { it.text == "callback" }

        val resolved = (findReference(callbackRef) as CrystalReference).resolveLocalDeclaration()

        assertEquals("callback", resolved?.text)
    }

    fun testDestructuredMacroParameterResolvesLocally() {
        val file = myFixture.configureByText("test.cr", """
            macro wrapper((callback, other))
              {{ callback }}
            end
        """.trimIndent())
        val callbackRef = PsiTreeUtil.findChildrenOfType(file, CrystalVariableReference::class.java)
            .single { it.text == "callback" }

        val resolved = (findReference(callbackRef) as CrystalReference).resolveLocalDeclaration()

        assertEquals("callback", resolved?.text)
    }

    fun testMacroExternalParameterResolvesOnlyByInternalNameLocally() {
        val file = myFixture.configureByText("test.cr", """
            macro wrapper(external callback)
              {{ external }}
              {{ callback }}
            end
        """.trimIndent())
        val references = PsiTreeUtil.findChildrenOfType(file, CrystalVariableReference::class.java)
        val externalRef = references.single { it.text == "external" }
        val callbackRef = references.single { it.text == "callback" }

        assertNull((findReference(externalRef) as CrystalReference).resolveLocalDeclaration())
        val resolved = (findReference(callbackRef) as CrystalReference).resolveLocalDeclaration()
        assertTrue(resolved is CrystalParameter)
        assertEquals("callback", (resolved as PsiNameIdentifierOwner).name)
    }

    fun testTypePathResolvesToClass() {
        // In "Foo.new", Foo is parsed as variable_reference (CONSTANT), not type_path
        val file = myFixture.configureByText("test.cr", """
            class Foo
            end
            x = Foo.new
        """.trimIndent())
        val varRefs = PsiTreeUtil.findChildrenOfType(file, CrystalVariableReference::class.java)
        val fooRef = varRefs.find { it.text == "Foo" }
        assertNotNull("Should find Foo variable reference", fooRef)
        val reference = findReference(fooRef!!)
        assertNotNull("Foo should have a CrystalReference", reference)
        val resolved = reference!!.resolve()
        assertNotNull("Should resolve to class definition", resolved)
        assertTrue("Should resolve to CrystalClassDefinition",
            resolved is CrystalClassDefinition)
    }

    // ==================== No self-reference ====================

    fun testDefinitionNameHasNoReference() {
        val file = myFixture.configureByText("test.cr", "class Foo\nend")
        val classDef = PsiTreeUtil.findChildOfType(file, CrystalClassDefinition::class.java)
        assertNotNull(classDef)
        // The class definition itself should not have a CrystalReference
        val ref = findReference(classDef!!)
        assertNull("Definition should not have a self-reference", ref)
    }

    // ==================== Forward reference ====================

    fun testResolvesMethodDefinedAfterUsage() {
        val file = myFixture.configureByText("test.cr", """
            greet
            def greet
            end
        """.trimIndent())
        val varRefs = PsiTreeUtil.findChildrenOfType(file, CrystalVariableReference::class.java)
        val greetRef = varRefs.find { ref ->
            ref.text == "greet" &&
            ref.parent?.parent !is CrystalMethodDefinition
        }
        assertNotNull(greetRef)
        val reference = findReference(greetRef!!)
        assertNotNull("Should have reference", reference)
        val resolved = reference!!.resolve()
        assertNotNull("Should resolve forward reference", resolved)
        assertTrue(resolved is CrystalMethodDefinition)
    }

    /**
     * Regression test for a bug where Ctrl+B on a top-level bare method call
     * (e.g. `sahne` after `def sahne(bonbon : String) … end`) froze the IDE for
     * tens of seconds with a "Resolving reference..." popup.
     *
     * Root cause: CrystalReference.resolveLocal() walked scope.parent upward
     * without stopping at the file boundary. Once `scope` reached PsiFile.parent
     * (= PsiDirectory), prevSibling traversal recursed into every sibling file
     * via findAssignmentWithName() → element.children → PsiFileImpl.getChildren()
     * → lazy-parse of each file (including .sh build scripts via the Shell plugin).
     *
     * This test reproduces the trigger (top-level def followed by a bare call,
     * with several preceding statements so the walk has siblings to scan) and
     * asserts resolution still terminates and finds the method. The test reuses
     * the shared BasePlatformTestCase project, so a regression that escapes
     * the file boundary would walk the entire test data tree and time out.
     */
    fun testTopLevelBareCallResolvesWithoutEscapingFileBoundary() {
        val file = myFixture.configureByText("test.cr", """
            arr = [1, 2, 3, 4]
            a = arr[..2]
            b = arr[2..]
            puts "a: #{a}"
            puts "b: #{b}"

            def sahne(bonbon : String)
              return bonbon
            end

            sahne
        """.trimIndent())
        val varRefs = PsiTreeUtil.findChildrenOfType(file, CrystalVariableReference::class.java)
        val sahneRef = varRefs.find { ref ->
            ref.text == "sahne" &&
            ref.parent?.parent !is CrystalMethodDefinition
        }
        assertNotNull("Should find 'sahne' variable reference (the bare call)", sahneRef)
        val reference = findReference(sahneRef!!)
        assertNotNull("variable_reference should have a CrystalReference", reference)
        val resolved = reference!!.resolve()
        assertNotNull("Should resolve sahne to the method definition", resolved)
        assertEquals("Should resolve to CrystalMethodDefinition",
            true,
            resolved is CrystalMethodDefinition)
        assertEquals("sahne", (resolved as CrystalMethodDefinition).name)
    }

    // ==================== R1.2 Receiver-less `new` resolution ====================

    fun testBareNewInsideSelfNewResolvesToInitialize() {
        myFixture.configureByText("node.cr", """
            class Node
              def initialize(value : Int32)
              end

              def self.new
                ne<caret>w(1)
              end
            end
        """.trimIndent())
        val ref = myFixture.file.findReferenceAt(myFixture.caretOffset) as com.intellij.psi.PsiPolyVariantReference
        val targets = ref.multiResolve(false).mapNotNull { it.element as? CrystalMethodDefinition }
        assertTrue(
            "Expected initialize among constructor targets, got ${targets.map { it.name }}",
            targets.any { it.name == "initialize" && it.textOffset == myFixture.file.text.indexOf("initialize(value") },
        )
    }

    fun testBareNewInsideExplicitReceiverMethodResolvesToOwnerConstructor() {
        myFixture.configureByText("from_json.cr", """
            class PullParser
              def initialize(input : String)
              end
            end
            class Array(T)
              def initialize
              end
            end
            def Array.from_json(pull : PullParser)
              ne<caret>w
            end
        """.trimIndent())
        val target = myFixture.file.findReferenceAt(myFixture.caretOffset)!!.resolve()
        assertTrue("Expected CrystalMethodDefinition, got $target", target is CrystalMethodDefinition)
        assertEquals("initialize", (target as CrystalMethodDefinition).name)
        assertEquals(myFixture.file.text.indexOf("initialize\n"), target.textOffset)
    }

    fun testBareNewInsideConstantInitializerResolvesToOwnerConstructor() {
        myFixture.configureByText("location.cr", """
            class Location
              UTC = ne<caret>w("UTC")
              def initialize(@name : String)
              end
            end
        """.trimIndent())
        val target = myFixture.file.findReferenceAt(myFixture.caretOffset)?.resolve()
        assertTrue("Expected CrystalMethodDefinition, got $target", target is CrystalMethodDefinition)
        assertEquals("initialize", (target as CrystalMethodDefinition).name)
        assertEquals(myFixture.file.text.indexOf("initialize(@name"), target.textOffset)
    }

    fun testBareNewOutsideStaticContextDoesNotResolveToUnrelatedConstructor() {
        myFixture.configureByText("other.cr", """
            class Unrelated
              def self.new
              end
            end
            class InstanceCaller
              def run
                ne<caret>w
              end
            end
        """.trimIndent())
        assertNull(myFixture.file.findReferenceAt(myFixture.caretOffset)?.resolve())

        myFixture.configureByText("top.cr", """
            class Unrelated
              def self.new
              end
            end
            def helper
              ne<caret>w
            end
        """.trimIndent())
        assertNull(myFixture.file.findReferenceAt(myFixture.caretOffset)?.resolve())
    }

    // ==================== R3.1 Duplicate accessor resolution ====================

    fun testImplicitSelfGetterResolvesDeterministicallyAcrossProjectAndStdlibDuplicate() {
        installSyntheticStdlib(project, myFixture, testRootDisposable)
        myFixture.addFileToProject(
            ".synthetic-stdlib/time/location.cr",
            """
                class Time
                  class Location
                    getter zones : Array(Int32)
                  end
                end
            """.trimIndent(),
        )
        val projectFile = myFixture.addFileToProject(
            "src/time/location.cr",
            """
                class Time
                  class Location
                    getter zones : Array(Int32)

                    def zone_at(i : Int32)
                      zon<caret>es[i]
                    end
                  end
                end
            """.trimIndent(),
        )
        myFixture.configureFromExistingVirtualFile(projectFile.virtualFile)
        val target = myFixture.file.findReferenceAt(myFixture.caretOffset)?.resolve()
        assertNotNull("zones should resolve deterministically to project getter argument", target)
        assertEquals(projectFile.virtualFile, target!!.containingFile.virtualFile)
    }

    // ==================== R3.3 Chained setter assignment ====================

    fun testChainedAssignmentOnSetterRhsResolvesInnerLocal() {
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
              puts e<caret>x
            end
        """.trimIndent())
        val target = myFixture.file.findReferenceAt(myFixture.caretOffset)?.resolve()
        assertNotNull("ex should resolve to chained assignment target", target)
        assertEquals(myFixture.file.text.indexOf("ex = ExceptionHandler"), target!!.textOffset)
    }
}
