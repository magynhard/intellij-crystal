package de.magynhard.crystal

import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import de.magynhard.crystal.inspections.CrystalUnresolvedNameInspection
import de.magynhard.crystal.psi.CrystalAliasDefinition
import de.magynhard.crystal.psi.CrystalTypePath

class CrystalNamespaceAndMacroEnumInspectionTest : BasePlatformTestCase() {

    override fun setUp() {
        super.setUp()
        myFixture.enableInspections(CrystalUnresolvedNameInspection::class.java)
    }

    // ==================== FP-2: Implicit parent namespaces ====================

    fun testQualifiedClassDeclarationMakesParentNamespaceVisibleInRequireClosure() {
        myFixture.addFileToProject(
            "src/crystalline/broken_source_fixer.cr",
            """
            class Crystalline::BrokenSourceFixer
              def self.fix(source : String) : String
                source
              end
            end
            """.trimIndent(),
        )
        myFixture.addFileToProject(
            "src/crystalline/lightweight/folding_range.cr",
            """
            module Crystalline::Lightweight
              class FoldingRange
              end
            end
            """.trimIndent(),
        )
        val specFile = myFixture.addFileToProject(
            "spec/broken_source_fixer_spec.cr",
            """
            require "../src/crystalline/broken_source_fixer"
            require "../src/crystalline/lightweight/folding_range"

            def check_fixer(x : Crystalline::BrokenSourceFixer, y : Crystalline)
              puts Crystalline::BrokenSourceFixer
              puts Crystalline::Lightweight::FoldingRange
              puts Crystalline
              Crystalline.to_s
              Crystalline::BrokenSourceFixer.fix("ok")
            end
            """.trimIndent(),
        )
        myFixture.configureFromExistingVirtualFile(specFile.virtualFile)
        myFixture.checkHighlighting()
    }

    fun testUnrequiredQualifiedClassParentNamespaceStillWarnsWeakly() {
        myFixture.addFileToProject(
            "src/crystalline/broken_source_fixer.cr",
            """
            class Crystalline::BrokenSourceFixer
            end
            """.trimIndent(),
        )
        val specFile = myFixture.addFileToProject(
            "spec/other_spec.cr",
            """
            puts <weak_warning descr="Cannot find 'Crystalline'">Crystalline</weak_warning>::BrokenSourceFixer
            puts <weak_warning descr="Cannot find 'Crystalline'">Crystalline</weak_warning>
            x : <weak_warning descr="Cannot find 'Crystalline'">Crystalline</weak_warning>
            <weak_warning descr="Cannot find 'Crystalline'">Crystalline</weak_warning>.to_s
            """.trimIndent(),
        )
        myFixture.configureFromExistingVirtualFile(specFile.virtualFile)
        myFixture.checkHighlighting()
    }

    fun testMultiSegmentImplicitNamespacesAndLexicalNesting() {
        myFixture.addFileToProject(
            "nested.cr",
            """
            class Alpha::Beta::Gamma
            end

            module Outer
              class Inner::Leaf
              end
            end
            """.trimIndent(),
        )
        myFixture.configureByText(
            "main.cr",
            """
            require "./nested"

            Alpha::Beta.to_s
            Alpha::Beta::Gamma.new
            puts Alpha::Beta::Gamma

            module Outer
              puts Inner::Leaf
              Inner.to_s
              ::<warning descr="Cannot find 'Inner'">Inner</warning>::Leaf
            end

            puts <warning descr="Cannot find 'Inner'">Inner</warning>::Leaf
            """.trimIndent(),
        )
        myFixture.checkHighlighting()
    }

    fun testNestedSameNamedModuleDoesNotLeakAsTopLevelImplicitNamespace() {
        myFixture.addFileToProject(
            "outer.cr",
            """
            module Outer
              module Crystalline
                class Inner
                end
              end
            end
            """.trimIndent(),
        )
        myFixture.configureByText(
            "main.cr",
            """
            require "./outer"

            puts Outer::Crystalline::Inner
            puts <warning descr="Cannot find 'Crystalline'">Crystalline</warning>::Inner
            """.trimIndent(),
        )
        myFixture.checkHighlighting()
    }

    fun testTrulyUnknownNamespaceRootStillWarnsStrongly() {
        myFixture.configureByText(
            "main.cr",
            """
            puts <warning descr="Cannot find 'MissingRoot'">MissingRoot</warning>::Thing
            """.trimIndent(),
        )
        myFixture.checkHighlighting()
    }

    // ==================== FP-4: Macro-generated enum/constant types ====================

    fun testLspEnumStringAndEnumNumberDoNotFlagDotCallReceiversOrMethods() {
        myFixture.addFileToProject(
            "lib/lsp/src/ext/enum.cr",
            """
            struct Enum
              macro string(name, *values)
              end

              macro number(name, &block)
              end
            end
            """.trimIndent(),
        )
        myFixture.addFileToProject(
            "lib/lsp/src/base/code_action_kind.cr",
            """
            require "../ext/enum"

            module LSP
              Enum.string CodeActionKind,
                Empty = "",
                QuickFix = "quickfix"
            end
            """.trimIndent(),
        )
        myFixture.addFileToProject(
            "lib/lsp/src/base/symbol_kind.cr",
            """
            require "../ext/enum"

            module LSP
              Enum.number SymbolKind do
                Method = 6
                Function = 12
              end
            end
            """.trimIndent(),
        )
        // Unrelated `Method` elsewhere in the project previously turned `LSP::SymbolKind::Method`
        // into a WEAK_WARNING instead of WARNING, but both must stay clean.
        myFixture.addFileToProject(
            "unrelated_method.cr",
            """
            class Method
            end
            """.trimIndent(),
        )
        val specFile = myFixture.addFileToProject(
            "spec/code_action_kind_spec.cr",
            """
            require "../lib/lsp/src/base/code_action_kind"
            require "../lib/lsp/src/base/symbol_kind"

            LSP::CodeActionKind.parse("quickfix")
            LSP::SymbolKind::Function.value
            LSP::SymbolKind::Method.value

            module LSP
              CodeActionKind.parse("quickfix")
              SymbolKind::Function.value
            end
            """.trimIndent(),
        )
        myFixture.configureFromExistingVirtualFile(specFile.virtualFile)
        myFixture.checkHighlighting()
    }

    fun testExplicitMacroReceiverSyntaxAlsoCountsAsMacroUncertainty() {
        myFixture.addFileToProject(
            "enum_macros.cr",
            """
            macro Enum.string(name, *values)
            end

            module LSP
              Enum.string CodeActionKind, QuickFix = "quickfix"
            end
            """.trimIndent(),
        )
        myFixture.configureByText(
            "spec.cr",
            """
            require "./enum_macros"

            LSP::CodeActionKind.parse("quickfix")
            """.trimIndent(),
        )
        myFixture.checkHighlighting()
    }

    fun testUnrequiredMacroNamespaceStillWarns() {
        myFixture.addFileToProject(
            "lsp_enums.cr",
            """
            struct Enum
              macro string(name, *values)
              end
            end

            module LSP
              Enum.string CodeActionKind, QuickFix = "quickfix"
            end
            """.trimIndent(),
        )
        myFixture.configureByText(
            "spec.cr",
            """
            <weak_warning descr="Cannot find 'LSP'">LSP</weak_warning>::<warning descr="Cannot find 'CodeActionKind'">CodeActionKind</warning>.parse("quickfix")
            """.trimIndent(),
        )
        myFixture.checkHighlighting()
    }

    fun testMacroFreeReopeningOfNamespaceDoesNotSuppressMissingNestedReceiver() {
        myFixture.addFileToProject(
            "lsp_plain.cr",
            """
            module LSP
              class InitializeParams
              end
            end
            """.trimIndent(),
        )
        myFixture.addFileToProject(
            "lsp_enums.cr",
            """
            struct Enum
              macro string(name, *values)
              end
            end

            module LSP
              Enum.string CodeActionKind, QuickFix = "quickfix"
            end
            """.trimIndent(),
        )
        myFixture.configureByText(
            "spec.cr",
            """
            require "./lsp_plain"

            LSP::<warning descr="Cannot find 'CodeActionKind'">CodeActionKind</warning>.parse("quickfix")
            """.trimIndent(),
        )
        myFixture.checkHighlighting()
    }

    fun testMacroUncertainNamespaceSilencesNestedConstantDotReceiverWhileCompleteModulesStillFlag() {
        myFixture.addFileToProject(
            "helpers.cr",
            """
            struct Enum
              macro string(name, *values)
              end
            end

            class Helper
              def self.setup
              end
            end

            module MacroModule
              Enum.string CodeActionKind, QuickFix = "quickfix"
            end

            module PlainModule
              def self.ping
              end
            end

            module ModuleWithProperty
              property name : String = ""
            end

            module ModuleWithRecord
              record Point, x : Int32
            end

            module ModuleWithBodyCall
              Helper.setup
              def run
                Enum.string IgnoredInDef, A = "a"
              end
            end

            enum Color
              Red
              Green
            end
            """.trimIndent(),
        )
        myFixture.configureByText(
            "main.cr",
            """
            require "./helpers"

            # Enclosing module has unexpanded body-level macro call -> absence of nested type cannot be proven.
            MacroModule::CodeActionKind.parse("quickfix")
            MacroModule::DefinitelyMissingType.foo

            # Complete enclosing namespaces without body-level macro generation must still flag missing nested constants.
            PlainModule::<warning descr="Cannot find 'Missing'">Missing</warning>.foo
            ModuleWithProperty::<warning descr="Cannot find 'Missing'">Missing</warning>.foo
            ModuleWithRecord::<warning descr="Cannot find 'Missing'">Missing</warning>.foo
            ModuleWithBodyCall::<warning descr="Cannot find 'Missing'">Missing</warning>.foo
            <warning descr="Cannot find 'MissingRoot'">MissingRoot</warning>::<warning descr="Cannot find 'Thing'">Thing</warning>.foo

            # Plain enum members stay valid while typos on complete enums warn.
            Color::Red.value
            Color::<warning descr="Cannot find 'Typo'">Typo</warning>.value
            """.trimIndent(),
        )
        myFixture.checkHighlighting()
    }

    fun testDeeplyNestedAndMultiSegmentImplicitNamespaces() {
        myFixture.addFileToProject(
            "deep_nested.cr",
            """
            module Outer1
              module Outer2
                class A::B::C
                end
              end
            end

            module X::Y
              class Z::W::V
              end
            end
            """.trimIndent(),
        )
        myFixture.configureByText(
            "main.cr",
            """
            require "./deep_nested"

            Outer1::Outer2::A::B.to_s
            puts Outer1::Outer2::A::B::C

            module Outer1
              module Outer2
                A::B.to_s
                puts A::B::C
              end
            end

            X::Y::Z::W.to_s
            puts X::Y::Z::W::V
            """.trimIndent(),
        )
        myFixture.checkHighlighting()
    }

    fun testUnrequiredRelativeQualifiedTypeEmitsWeakWarningInsideEnclosingNamespace() {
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
        myFixture.configureByText(
            "workspace.cr",
            """
            module Crystalline
              class Workspace
                def document_symbols
                  <weak_warning descr="Cannot find 'Analysis'">Analysis</weak_warning>::<weak_warning descr="Cannot find 'DocumentSymbolsVisitor'">DocumentSymbolsVisitor</weak_warning>.new
                end
              end
            end
            """.trimIndent(),
        )
        myFixture.checkHighlighting()
    }

    fun testRelativeQualifiedAliasTypePathReferenceResolvesInsideEnclosingNamespace() {
        myFixture.addFileToProject(
            "alias_target.cr",
            """
            module Crystalline::Analysis
              class RealVisitor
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
                def visit(v : Analysis::VisitorAlias)
                  v
                end
              end
            end
            """.trimIndent(),
        )
        myFixture.checkHighlighting()
        val typePath = PsiTreeUtil.findChildOfType(file, CrystalTypePath::class.java)!!
        val aliasRef = typePath.references.last()
        val resolved = aliasRef.resolve()
        assertNotNull("Expected Analysis::VisitorAlias type path to resolve", resolved)
        assertTrue(resolved is CrystalAliasDefinition)
        assertEquals("VisitorAlias", (resolved as CrystalAliasDefinition).name)
    }

    fun testMacroFreeEnumInsideMacroUncertainModuleStillFlagsInvalidMember() {
        myFixture.addFileToProject(
            "macro_with_enum.cr",
            """
            struct Enum
              macro string(name, *values)
              end
            end

            module MacroModule
              Enum.string CodeActionKind, QuickFix = "quickfix"

              enum Color
                Red
                Green
              end
            end
            """.trimIndent(),
        )
        myFixture.configureByText(
            "main.cr",
            """
            require "./macro_with_enum"

            MacroModule::Color::Red.value
            MacroModule::Color::<warning descr="Cannot find 'Typo'">Typo</warning>.value

            module MacroModule
              Color::Red.value
              Color::<warning descr="Cannot find 'Typo'">Typo</warning>.value
            end
            """.trimIndent(),
        )
        myFixture.checkHighlighting()
    }
}
