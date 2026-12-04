package de.magynhard.crystal.parser

import com.intellij.psi.PsiErrorElement
import com.intellij.psi.PsiFile
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import de.magynhard.crystal.psi.CrystalBlock
import de.magynhard.crystal.psi.CrystalClassBody
import de.magynhard.crystal.psi.CrystalClassDefinition
import de.magynhard.crystal.psi.CrystalEnumConstant
import de.magynhard.crystal.psi.CrystalEnumDefinition
import de.magynhard.crystal.psi.CrystalFunDefinition
import de.magynhard.crystal.psi.CrystalLibDefinition
import de.magynhard.crystal.psi.CrystalMethodDefinition

class CrystalParserErrorRecoveryTest : BasePlatformTestCase() {

    fun testIncompleteBinaryOperatorsPreserveFollowingStatementsAndMethods() {
        listOf(
            "def first\n  x = a +\n  y = 2\nend\n\ndef second\n  true\nend\n",
            "def first\n  x = a &&\n  y = 2\nend\n\ndef second\n  true\nend\n",
            "def first\n  x = a ||\n  y = 2\nend\n\ndef second\n  true\nend\n",
            "def first\n  && x\n  y = 2\nend\n\ndef second\n  true\nend\n",
        ).forEach { source ->
            val file = assertParsesWithError(source)
            assertMethodNames(file, listOf("first", "second"))
        }
    }

    fun testUnclosedCallAndStrayDelimitersStayContainedToLine() {
        listOf(
            "def first\n  foo(a,\n  y = 2\nend\n\ndef second\n  3\nend\n",
            "def first\n  x = 1)\n  y = 2\nend\n\ndef second\n  3\nend\n",
            "def first\n  x = 1]\n  y = 2\nend\n\ndef second\n  3\nend\n",
        ).forEach { source ->
            val file = assertParsesWithError(source)
            assertMethodNames(file, listOf("first", "second"))
        }
    }

    fun testIncompleteDefHeaderInsideClassPreservesClassAndFollowingMethods() {
        val file = assertParsesWithError(
            """
            class Service
              def
              def healthy
                42
              end
            end
            """.trimIndent(),
        )
        assertClassNames(file, listOf("Service"))
        assertMethodNames(file, listOf("healthy"))
    }

    fun testUnclosedMethodAndIfYieldBeforeNextMethodInClass() {
        val file = assertParsesWithError(
            """
            class Service
              def broken
                if flag
                  x = 1
              private def healthy
                42
              end
            end

            class Other
              def ping
                true
              end
            end
            """.trimIndent(),
        )
        assertClassNames(file, listOf("Service", "Other"))
        assertMethodNames(file, listOf("broken", "healthy", "ping"))
    }

    fun testBrokenClassEnumAndLibMembersPreserveSubsequentDeclarations() {
        val file = assertParsesWithError(
            """
            class Box
              )))
              def ok
                1
              end
            end

            enum Color
              Red
              )))
              Blue
            end

            lib LibDemo
              )))
              fun ping(x : Int32) : Int32
            end
            """.trimIndent(),
        )
        assertClassNames(file, listOf("Box"))
        assertMethodNames(file, listOf("ok"))
        assertEquals(listOf("Color"), PsiTreeUtil.findChildrenOfType(file, CrystalEnumDefinition::class.java).map { it.name })
        assertEquals(
            listOf("Red", "Blue"),
            PsiTreeUtil.findChildrenOfType(file, CrystalEnumConstant::class.java).map { it.text.trim() },
        )
        assertEquals(listOf("LibDemo"), PsiTreeUtil.findChildrenOfType(file, CrystalLibDefinition::class.java).map { it.name })
        assertEquals(1, PsiTreeUtil.findChildrenOfType(file, CrystalFunDefinition::class.java).size)
    }

    fun testStrayTopLevelEndPreservesFollowingClassesAndMethods() {
        val file = assertParsesWithError(
            """
            def before
              1
            end
            end

            class After
              def ok
                2
              end
            end
            """.trimIndent(),
        )
        assertClassNames(file, listOf("After"))
        assertMethodNames(file, listOf("before", "ok"))
    }

    fun testBrokenStatementInsideDoAndBraceBlocksPreservesFollowingMethods() {
        val file = assertParsesWithError(
            """
            def alpha
              items.each do |item|
                item +
                puts item
              end
              items.map { |item| item + }
            end

            def beta
              true
            end
            """.trimIndent(),
        )
        assertMethodNames(file, listOf("alpha", "beta"))
    }

    fun testRecordCallWithBlockParametersStillParsesCleanlyAsBlock() {
        val file = myFixture.configureByText(
            "test.cr",
            """
            record(x) do |y|
              puts y
            end
            """.trimIndent(),
        )
        assertEmpty(PsiTreeUtil.findChildrenOfType(file, PsiErrorElement::class.java))
        assertNull(PsiTreeUtil.findChildOfType(file, CrystalClassBody::class.java))
        assertNotNull(PsiTreeUtil.findChildOfType(file, CrystalBlock::class.java))
    }

    private fun assertParsesWithError(code: String): PsiFile {
        val file = myFixture.configureByText("test.cr", code)
        assertTrue(
            "Expected parse errors for:\n$code",
            PsiTreeUtil.findChildrenOfType(file, PsiErrorElement::class.java).isNotEmpty(),
        )
        return file
    }

    private fun assertMethodNames(file: PsiFile, expected: List<String>) {
        val methods = PsiTreeUtil.findChildrenOfType(file, CrystalMethodDefinition::class.java)
        assertEquals(expected, methods.map { it.name })
    }

    private fun assertClassNames(file: PsiFile, expected: List<String>) {
        val classes = PsiTreeUtil.findChildrenOfType(file, CrystalClassDefinition::class.java)
        assertEquals(expected, classes.map { it.name })
    }
}
