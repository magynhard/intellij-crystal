package de.magynhard.crystal.editor

import com.intellij.codeInsight.generation.surroundWith.SurroundWithHandler
import com.intellij.openapi.actionSystem.IdeActions
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import de.magynhard.crystal.psi.CrystalClassDefinition
import de.magynhard.crystal.psi.CrystalMethodDefinition
import de.magynhard.crystal.psi.CrystalModuleDefinition

class CrystalEditorFeaturesTest : BasePlatformTestCase() {

    fun testBreadcrumbsShowModuleClassAndMethod() {
        val file = myFixture.configureByText(
            "test.cr",
            """
                module Billing
                  class Invoice
                    def self.create
                      puts "ok"
                    end
                  end
                end
            """.trimIndent()
        )
        val provider = CrystalBreadcrumbsProvider()
        val module = requireNotNull(PsiTreeUtil.findChildOfType(file, CrystalModuleDefinition::class.java))
        val clazz = requireNotNull(PsiTreeUtil.findChildOfType(file, CrystalClassDefinition::class.java))
        val method = requireNotNull(PsiTreeUtil.findChildOfType(file, CrystalMethodDefinition::class.java))

        assertTrue(provider.acceptElement(module))
        assertTrue(provider.acceptElement(clazz))
        assertTrue(provider.acceptElement(method))
        assertEquals("Billing", provider.getElementInfo(module))
        assertEquals("Invoice", provider.getElementInfo(clazz))
        assertEquals("def self.create", provider.getElementInfo(method))
    }

    fun testExtendSelectionExpandsFromStringContentToFullLiteral() {
        myFixture.configureByText(
            "test.cr",
            """
                msg = "hello <caret>world"
            """.trimIndent()
        )
        myFixture.performEditorAction(IdeActions.ACTION_EDITOR_SELECT_WORD_AT_CARET)
        assertEquals("world", myFixture.editor.selectionModel.selectedText)

        myFixture.performEditorAction(IdeActions.ACTION_EDITOR_SELECT_WORD_AT_CARET)
        assertEquals("hello world", myFixture.editor.selectionModel.selectedText)

        myFixture.performEditorAction(IdeActions.ACTION_EDITOR_SELECT_WORD_AT_CARET)
        assertEquals("\"hello world\"", myFixture.editor.selectionModel.selectedText)
    }

    fun testSurroundWithIfWrapsSelectedStatements() {
        val file = myFixture.configureByText(
            "test.cr",
            """
                def run
                  <selection>puts "a"
                  puts "b"</selection>
                end
            """.trimIndent()
        )
        val descriptor = CrystalSurroundDescriptor()
        val surrounder = descriptor.surrounders.first { it.templateDescription == "if ... end" }
        WriteCommandAction.runWriteCommandAction(project) {
            SurroundWithHandler.invoke(project, myFixture.editor, file, surrounder)
        }
        myFixture.checkResult(
            """
                def run
                  if condition
                    puts "a"
                    puts "b"
                  end
                end
            """.trimIndent()
        )
    }

    fun testSurroundWithBeginRescueWrapsSingleLineStatement() {
        val file = myFixture.configureByText(
            "test.cr",
            """
                def run
                  do_work<caret>
                end
            """.trimIndent()
        )
        val descriptor = CrystalSurroundDescriptor()
        val surrounder = descriptor.surrounders.first { it.templateDescription == "begin ... rescue ... end" }
        WriteCommandAction.runWriteCommandAction(project) {
            SurroundWithHandler.invoke(project, myFixture.editor, file, surrounder)
        }
        myFixture.checkResult(
            """
                def run
                  begin
                    do_work
                  rescue ex
                    
                  end
                end
            """.trimIndent()
        )
    }

    fun testMoveStatementDownMovesWholeMethodWithDocComment() {
        myFixture.configureByText(
            "test.cr",
            """
                class Service
                  # First doc
                  def fir<caret>st
                    1
                  end

                  def second
                    2
                  end
                end
            """.trimIndent()
        )
        myFixture.performEditorAction(IdeActions.ACTION_MOVE_STATEMENT_DOWN_ACTION)
        myFixture.checkResult(
            """
                class Service
                  def second
                    2
                  end

                  # First doc
                  def first
                    1
                  end
                end
            """.trimIndent()
        )
    }

    fun testMoveStatementUpSwapsStatementsInsideMethod() {
        myFixture.configureByText(
            "test.cr",
            """
                def run
                  first = 1
                  sec<caret>ond = 2
                end
            """.trimIndent()
        )
        myFixture.performEditorAction(IdeActions.ACTION_MOVE_STATEMENT_UP_ACTION)
        myFixture.checkResult(
            """
                def run
                  second = 2
                  first = 1
                end
            """.trimIndent()
        )
    }
}
