package de.magynhard.crystal

import com.intellij.psi.PsiErrorElement
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import de.magynhard.crystal.analysis.CrystalRequireGraphService
import de.magynhard.crystal.analysis.CrystalRequirePathResolver
import de.magynhard.crystal.analysis.CrystalResolvedType
import de.magynhard.crystal.analysis.CrystalTypeIdentity
import de.magynhard.crystal.analysis.CrystalTypeResolution
import de.magynhard.crystal.analysis.CrystalTypeSetResolver
import de.magynhard.crystal.inspections.CrystalUnresolvedNameInspection
import de.magynhard.crystal.psi.CrystalDotCallAccess
import de.magynhard.crystal.psi.CrystalExpressionStatement
import de.magynhard.crystal.psi.CrystalPropertyDeclaration
import de.magynhard.crystal.psi.CrystalVariableReference

class CrystalCrystallineRegressionTest : BasePlatformTestCase() {

    override fun setUp() {
        super.setUp()
        CrystalRequireGraphService.installForTests(
            project,
            CrystalRequirePathResolver(project) { null },
            testRootDisposable,
        )
        myFixture.enableInspections(CrystalUnresolvedNameInspection::class.java)
    }

    // ==================== FP-3: Relative qualified paths in enclosing namespace ====================

    fun testRelativeQualifiedTypeResolvesInsideEnclosingNamespace() {
        myFixture.addFileToProject(
            "symbols_visitor.cr",
            """
            class Object
            end
            module Crystalline::Analysis
              class DocumentSymbolsVisitor < Object
                def symbols
                end
              end
            end
            """.trimIndent(),
        )
        val file = myFixture.configureByText(
            "workspace.cr",
            """
            require "./symbols_visitor"
            module Crystalline
              class Workspace
                def document_symbols
                  Analysis::DocumentSymbolsVisitor.new.symbols
                end
              end
            end
            """.trimIndent(),
        )
        myFixture.checkHighlighting()
        assertNull(PsiTreeUtil.findChildOfType(myFixture.file, PsiErrorElement::class.java))
    }

    fun testRelativeQualifiedAliasResolvesInsideEnclosingNamespace() {
        myFixture.addFileToProject(
            "alias_target.cr",
            """
            class Object
            end
            class String < Object
            end
            module Crystalline::Analysis
              class RealVisitor < Object
                def run : String
                  "ok"
                end
              end
              alias VisitorAlias = RealVisitor
            end
            """.trimIndent(),
        )
        val file = myFixture.configureByText(
            "workspace.cr",
            """
            require "./alias_target"
            module Crystalline
              class Workspace
                def build
                  Analysis::VisitorAlias.new.run
                end
              end
            end
            """.trimIndent(),
        )
        myFixture.checkHighlighting()
        assertNull(PsiTreeUtil.findChildOfType(file, PsiErrorElement::class.java))

        val insideWorkspace = PsiTreeUtil.findChildOfType(file, CrystalDotCallAccess::class.java)!!
        val session = CrystalTypeSetResolver.session(insideWorkspace)
        assertEquals(
            CrystalTypeIdentity("RealVisitor", "Crystalline::Analysis::RealVisitor"),
            session.resolveType("Analysis::VisitorAlias", insideWorkspace),
        )
        val callExpr = PsiTreeUtil.findChildrenOfType(file, CrystalExpressionStatement::class.java)
            .last().expressionList.first()
        assertEquals(
            CrystalTypeResolution.Known(listOf(CrystalResolvedType("String"))),
            CrystalTypeSetResolver.resolve(callExpr),
        )
    }

    fun testAbsoluteAndUnrelatedQualifiedPathsDoNotResolveLexically() {
        myFixture.addFileToProject(
            "symbols_visitor.cr",
            """
            class Object
            end
            module Crystalline::Analysis
              class DocumentSymbolsVisitor < Object
              end
            end
            """.trimIndent(),
        )
        val file = myFixture.configureByText(
            "workspace.cr",
            """
            require "./symbols_visitor"
            module Crystalline
              class Workspace
                def document_symbols
                  ::<warning descr="Cannot find 'Analysis'">Analysis</warning>::<warning descr="Cannot find 'DocumentSymbolsVisitor'">DocumentSymbolsVisitor</warning>.new
                  <warning descr="Cannot find 'Other'">Other</warning>::<warning descr="Cannot find 'DocumentSymbolsVisitor'">DocumentSymbolsVisitor</warning>.new
                end
              end
            end
            """.trimIndent(),
        )
        myFixture.checkHighlighting()
        val insideWorkspace = PsiTreeUtil.findChildOfType(
            myFixture.file,
            de.magynhard.crystal.psi.CrystalDotCallAccess::class.java,
        )!!
        val session = CrystalTypeSetResolver.session(insideWorkspace)
        assertNotNull(session.resolveType("Analysis::DocumentSymbolsVisitor", insideWorkspace))
        assertNull(session.resolveType("::Analysis::DocumentSymbolsVisitor", insideWorkspace))
        assertNull(session.resolveType("Other::DocumentSymbolsVisitor", insideWorkspace))
    }

    // ==================== FP-5: Ternary (? :) branch narrowing ====================

    fun testTernaryRespondsToNarrowsOnlyPositiveBranch() {
        myFixture.addFileToProject(
            "ast.cr",
            """
            class Object
            end
            module Crystal
              class ASTNode < Object
                def to_s
                end
              end
            end
            """.trimIndent(),
        )
        myFixture.configureByText(
            "symbols_visitor.cr",
            """
            require "./ast"
            def create_symbol(node : Crystal::ASTNode)
              ok = node.responds_to?(:name) ? node.name.to_s : node.to_s
              bad_else = node.responds_to?(:name) ? node.to_s : node.<warning descr="Cannot find 'name'">name</warning>
              outside = node.<warning descr="Cannot find 'name'">name</warning>
            end
            """.trimIndent(),
        )
        myFixture.checkHighlighting()
    }

    fun testTernaryIsAAndNilAndTruthinessAndAndChains() {
        myFixture.addFileToProject(
            "ast.cr",
            """
            class Object
            end
            class String < Object
              def upcase
              end
            end
            module Crystal
              class ASTNode < Object
                def to_s
                end
              end
              class Var < ASTNode
                getter name : String
              end
              class Assign < ASTNode
                getter target : ASTNode
              end
            end
            """.trimIndent(),
        )
        val file = myFixture.configureByText(
            "narrowing.cr",
            """
            require "./ast"
            def inspect_nodes(var : Crystal::ASTNode, subject : Crystal::ASTNode, maybe : String?, flag : Bool, lines : Array(String))
              a = var.is_a?(Crystal::Var) ? var.name : nil
              b = subject.is_a?(Crystal::Assign) ? subject.target : subject
              c = var.is_a?(Crystal::Var) ? var.to_s : var.<warning descr="Cannot find 'name'">name</warning>
              d = maybe.nil? ? "none" : maybe.upcase
              e = maybe.nil? ? maybe : maybe.<warning descr="Cannot find 'missing_method'">missing_method</warning>
              f = maybe ? maybe.upcase : "none"
              g = var.is_a?(Crystal::Var) && flag ? var.name : nil
              h = var.is_a?(Crystal::Var) ? (subject.is_a?(Crystal::Assign) ? var.name : subject.to_s) : var.<warning descr="Cannot find 'name'">name</warning>
              i = lines[0]? ? lines[0].upcase : ""
            end
            """.trimIndent(),
        )
        myFixture.checkHighlighting()
        assertNull(PsiTreeUtil.findChildOfType(file, PsiErrorElement::class.java))

        val session = CrystalTypeSetResolver.session(file)
        val nilThenOffset = file.text.indexOf("e = maybe.nil? ? ") + "e = maybe.nil? ? ".length
        val maybeInNilThen = PsiTreeUtil.getParentOfType(
            file.findElementAt(nilThenOffset),
            CrystalVariableReference::class.java,
            false,
        )!!
        val maybeNilThenTypes = (session.resolve(maybeInNilThen) as? CrystalTypeResolution.Known)?.types?.map { it.name }
        assertEquals(listOf("Nil"), maybeNilThenTypes)
    }

    // ==================== FP-6: Parenthesized assignment (x = rhs).is_a?(T) ====================

    fun testParenthesizedAssignmentIsAGuardNarrowsInAndAndIfBody() {
        myFixture.addFileToProject(
            "ast.cr",
            """
            class Object
            end
            class String < Object
            end
            module Crystal
              class ASTNode < Object
              end
              class Var < ASTNode
                getter name : String
              end
              class Assign < ASTNode
                getter target : ASTNode
              end
            end
            """.trimIndent(),
        )
        val file = myFixture.configureByText(
            "inference.cr",
            """
            require "./ast"
            def collect(node : Crystal::Assign, untyped : Array(Crystal::Var), types : Hash(String, Array(String)))
              if (target = node.target).is_a?(Crystal::Var) && untyped.any? { |u| u.name == target.name }
                types[target.name] = [] of String
              end
              if (target2 = node.target).is_a? Crystal::Var && target2.name
                target2.name
              end
              if (target3 = node.target).responds_to?(:name) && target3.name
                target3.name
              end
              if (bad = node.target).is_a?(Crystal::Var)
                bad.<warning descr="Cannot find 'missing_member'">missing_member</warning>
              end
              unless (not_var = node.target).is_a?(Crystal::Var)
                not_var.<warning descr="Cannot find 'name'">name</warning>
              end
              if (leaked = node.target).is_a?(Crystal::Var)
                leaked.name
              end
              after_if = leaked
              if (or_rhs = node.target).is_a?(Crystal::Var) || or_rhs.<warning descr="Cannot find 'name'">name</warning>
              end
            end
            """.trimIndent(),
        )
        myFixture.checkHighlighting()
        val afterIfRef = PsiTreeUtil.findChildrenOfType(file, CrystalVariableReference::class.java)
            .last { it.text == "leaked" }
        val afterIfTypes = (CrystalTypeSetResolver.resolve(afterIfRef) as? CrystalTypeResolution.Known)
            ?.types?.map { it.name }.orEmpty()
        assertTrue("Expected non-narrowed ASTNode after if, got $afterIfTypes", "Crystal::ASTNode" in afterIfTypes)
    }

    // ==================== FP-7: Typed local variable declaration (node : Type = expr) ====================

    fun testTypedLocalVariableDeclarationBindsNameAndType() {
        myFixture.addFileToProject(
            "lsp.cr",
            """
            class Object
            end
            module LSP
              class SelectionRange < Object
                getter range : Int32
                getter parent : SelectionRange?
              end
            end
            """.trimIndent(),
        )
        val file = myFixture.configureByText(
            "selection_range_spec.cr",
            """
            require "./lsp"
            def chain_tuples(chain : LSP::SelectionRange)
              node : LSP::SelectionRange? = chain
              while node
                node.range
                node = node.parent
              end
              strict : LSP::SelectionRange = chain
              strict.range
              strict.<warning descr="Cannot find 'missing_method'">missing_method</warning>
            end

            def forward_and_scope_check(chain : LSP::SelectionRange)
              <warning descr="Cannot find 'late'">late</warning>
              late : LSP::SelectionRange? = chain
              <warning descr="Cannot find 'strict'">strict</warning>
            end
            """.trimIndent(),
        )
        myFixture.checkHighlighting()
        assertNull(PsiTreeUtil.findChildOfType(myFixture.file, PsiErrorElement::class.java))

        val decl = PsiTreeUtil.findChildrenOfType(file, CrystalPropertyDeclaration::class.java).first()
        val whileRef = PsiTreeUtil.findChildrenOfType(file, CrystalVariableReference::class.java)
            .first { it.text == "node" && it.textOffset > decl.textOffset }
        val resolvedTarget = whileRef.reference?.resolve()
        assertNotNull("Expected 'node' in 'while node' to resolve to its declaration", resolvedTarget)
        assertTrue(decl.textRange.contains(resolvedTarget!!.textRange))

        val session = CrystalTypeSetResolver.session(whileRef)
        val nodeType = session.resolve(whileRef) as? CrystalTypeResolution.Known
        assertEquals(listOf("LSP::SelectionRange", "Nil"), nodeType?.types?.map { it.name })
    }

    // ==================== FP-9: Stdlib primitives.cr numeric conversion methods ====================

    fun testPrimitivesNumericConversionsResolveWithExactTypes() {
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
            struct Char < Value
            end
            struct Int8
            end
            struct Int16
            end
            struct Int32
            end
            struct Int64
            end
            struct Int128
            end
            struct UInt8
            end
            struct UInt16
              def to_s : String
              end
            end
            struct UInt32
            end
            struct UInt64
            end
            struct UInt128
            end
            struct Float32
            end
            struct Float64
            end
            class String < Object
              def size : Int32
              end
            end
            """.trimIndent(),
        )
        val file = myFixture.configureByText(
            "prelude_index.cr",
            """
            require "./primitives"
            require "./types"
            def encode(s : String)
              u16 = s.size.to_u16
              u8 = s.size.to_u8
              i64 = s.size.to_i64
              u8_bang = s.size.to_u8!
              f32 = s.size.to_f32
              ch = s.size.unsafe_chr
              chained = s.size.to_u16.to_s
              missing = s.size.<warning descr="Cannot find 'to_nonexistent'">to_nonexistent</warning>
              float_chr = 3.14.<warning descr="Cannot find 'unsafe_chr'">unsafe_chr</warning>
              {u16, u8, i64, u8_bang, f32, ch}
            end
            """.trimIndent(),
        )
        myFixture.checkHighlighting()

        val session = CrystalTypeSetResolver.session(file)
        fun typeOfVar(name: String): List<String>? {
            val ref = PsiTreeUtil.findChildrenOfType(file, CrystalVariableReference::class.java)
                .last { it.text == name }
            return (session.resolve(ref) as? CrystalTypeResolution.Known)?.types?.map { it.name }
        }
        assertEquals(listOf("UInt16"), typeOfVar("u16"))
        assertEquals(listOf("UInt8"), typeOfVar("u8"))
        assertEquals(listOf("Int64"), typeOfVar("i64"))
        assertEquals(listOf("UInt8"), typeOfVar("u8_bang"))
        assertEquals(listOf("Float32"), typeOfVar("f32"))
        assertEquals(listOf("Char"), typeOfVar("ch"))
    }

    fun testNumericConversionsNotSynthesizedWithoutPrimitivesFile() {
        myFixture.addFileToProject(
            "types.cr",
            """
            class Object
            end
            struct Int32 < Object
            end
            """.trimIndent(),
        )
        myFixture.configureByText(
            "no_primitives.cr",
            """
            require "./types"
            1.<warning descr="Cannot find 'to_u16'">to_u16</warning>
            """.trimIndent(),
        )
        myFixture.checkHighlighting()
    }

    // ==================== FP-10: Untyped local/block param shadows top-level method ====================

    fun testUntypedLocalAndBlockParamShadowPreludeMethod() {
        myFixture.addFileToProject(
            "call_stack.cr",
            """
            class Object
            end
            class Array(T) < Object
              def first
              end
            end
            def caller : Array(String)
            end
            """.trimIndent(),
        )
        val file = myFixture.configureByText(
            "inference.cr",
            """
            require "./call_stack"
            def run(pending, items)
              pending.each do |caller, calls|
                caller.body
              end
              items.each do |caller|
                caller.body
              end
              proc = ->(caller : Int32) { caller }
              untyped_proc = ->(caller) { caller.body }
              local_unknown = items.first
              caller = local_unknown
              caller.body
            end

            def non_local_caller
              caller.first
              caller.<warning descr="Cannot find 'nonexistent'">nonexistent</warning>
            end
            """.trimIndent(),
        )
        myFixture.checkHighlighting()

        val blockCaller = PsiTreeUtil.findChildrenOfType(file, CrystalVariableReference::class.java)
            .first { it.text == "caller" }
        assertEquals(CrystalTypeResolution.Unknown, CrystalTypeSetResolver.resolve(blockCaller))

        val nonLocalCaller = PsiTreeUtil.findChildrenOfType(file, CrystalVariableReference::class.java)
            .last { it.text == "caller" }
        val nonLocalTypes = (CrystalTypeSetResolver.resolve(nonLocalCaller) as? CrystalTypeResolution.Known)
            ?.types?.map { it.name }
        assertEquals(listOf("Array(String)"), nonLocalTypes)
    }

    // ==================== Ternary isolation & bare-argument ternaries ====================

    fun testTernaryThenBranchAssignmentDoesNotLeakIntoElseBranch() {
        myFixture.addFileToProject(
            "types.cr",
            """
            class Object
            end
            class String < Object
              def upcase
              end
            end
            struct Int32 < Object
              def abs
              end
            end
            """.trimIndent(),
        )
        val file = myFixture.configureByText(
            "ternary_isolation.cr",
            """
            require "./types"
            def log(value)
            end

            def test_isolation(flag : Bool)
              a : String = "hi"
              flag ? (a = 42) : a.upcase

              b : String = "hi"
              flag ? (b = 42) : b.<warning descr="Cannot find 'abs'">abs</warning>

              c : String = "hi"
              log flag ? (c = 42) : c.<warning descr="Cannot find 'abs'">abs</warning>

              y : String | Nil = "hi"
              flag ? (y = 42) : y.upcase
            end
            """.trimIndent(),
        )
        myFixture.checkHighlighting()
        assertNull(PsiTreeUtil.findChildOfType(file, PsiErrorElement::class.java))

        val yInElse = PsiTreeUtil.findChildrenOfType(file, CrystalVariableReference::class.java)
            .last { it.text == "y" }
        val yElseTypes = (CrystalTypeSetResolver.resolve(yInElse) as? CrystalTypeResolution.Known)
            ?.types?.map { it.name }
        assertEquals(listOf("String", "Nil"), yElseTypes)
    }

    fun testBareArgumentTernaryBranchNarrowing() {
        myFixture.addFileToProject(
            "ast.cr",
            """
            class Object
            end
            class String < Object
            end
            module Crystal
              class ASTNode < Object
                def to_s
                end
              end
              class Var < ASTNode
                getter name : String
              end
            end
            """.trimIndent(),
        )
        val file = myFixture.configureByText(
            "bare_ternary.cr",
            """
            require "./ast"
            def log(value)
            end
            def log(key)
            end

            def inspect_bare(node : Crystal::ASTNode, var : Crystal::ASTNode)
              log node.responds_to?(:name) ? node.name.to_s : node.to_s
              log key: var.is_a?(Crystal::Var) ? var.name : nil
              log node.responds_to?(:name) ? node.to_s : node.<warning descr="Cannot find 'name'">name</warning>
              log key: var.is_a?(Crystal::Var) ? var.to_s : var.<warning descr="Cannot find 'name'">name</warning>
              log key: var.<warning descr="Cannot find 'name'">name</warning>
              log key: var.is_a?(Crystal::Var) ? (captured = var.name) : (captured = nil)
              captured
            end
            """.trimIndent(),
        )
        myFixture.checkHighlighting()
        assertNull(PsiTreeUtil.findChildOfType(file, PsiErrorElement::class.java))

        val capturedRef = PsiTreeUtil.findChildrenOfType(file, CrystalVariableReference::class.java)
            .last { it.text == "captured" }
        val capturedTypes = (CrystalTypeSetResolver.resolve(capturedRef) as? CrystalTypeResolution.Known)
            ?.types?.map { it.name }
        assertEquals(listOf("String", "Nil"), capturedTypes)
    }

    fun testGuardedAssignmentWithPostfixModifierDoesNotDropRescueNil() {
        myFixture.addFileToProject(
            "types.cr",
            """
            class Object
            end
            class String < Object
              def upcase
              end
            end
            def get_val : String
              "ok"
            end
            """.trimIndent(),
        )
        val file = myFixture.configureByText(
            "guarded_postfix.cr",
            """
            require "./types"
            def check_rescue_nil
              if (x = get_val rescue nil)
                then_x = x
              else
                else_x = x
                else_x
              end
              after_x = x
              after_x

              if (plain = get_val)
                plain.upcase
              end
            end
            """.trimIndent(),
        )
        myFixture.checkHighlighting()
        assertNull(PsiTreeUtil.findChildOfType(file, PsiErrorElement::class.java))

        fun resolvedTypeNames(varName: String): List<String>? {
            val ref = PsiTreeUtil.findChildrenOfType(file, CrystalVariableReference::class.java)
                .last { it.text == varName }
            return (CrystalTypeSetResolver.resolve(ref) as? CrystalTypeResolution.Known)
                ?.types?.map { it.name }
        }

        assertEquals(CrystalTypeResolution.Unknown, CrystalTypeSetResolver.resolve(
            PsiTreeUtil.findChildrenOfType(file, CrystalVariableReference::class.java)
                .last { it.text == "else_x" },
        ))
        assertEquals(CrystalTypeResolution.Unknown, CrystalTypeSetResolver.resolve(
            PsiTreeUtil.findChildrenOfType(file, CrystalVariableReference::class.java)
                .last { it.text == "after_x" },
        ))
        assertEquals(listOf("String"), resolvedTypeNames("plain"))
    }
}
