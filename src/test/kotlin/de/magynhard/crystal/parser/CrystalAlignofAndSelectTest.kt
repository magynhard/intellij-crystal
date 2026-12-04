package de.magynhard.crystal.parser

import com.intellij.psi.PsiErrorElement
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import de.magynhard.crystal.completion.CrystalTypeInference
import de.magynhard.crystal.psi.CrystalAlignofExpression
import de.magynhard.crystal.psi.CrystalAssignment
import de.magynhard.crystal.psi.CrystalInstanceAlignofExpression
import de.magynhard.crystal.psi.CrystalOffsetofExpression
import de.magynhard.crystal.psi.CrystalSelectStatement

class CrystalAlignofAndSelectTest : BasePlatformTestCase() {

    fun testAlignofAndInstanceAlignofParseComplexTypeReferences() {
        val file = myFixture.configureByText(
            "test.cr",
            """
            a = alignof(Int32 | String)
            b = alignof(Pointer(UInt8)*)
            c = instance_alignof(String)
            d = offsetof({Int32, String}, 1)
            e = offsetof(MyStruct, @field)
            """.trimIndent(),
        )
        assertEmpty(PsiTreeUtil.findChildrenOfType(file, PsiErrorElement::class.java))
        assertEquals(2, PsiTreeUtil.findChildrenOfType(file, CrystalAlignofExpression::class.java).size)
        assertEquals(1, PsiTreeUtil.findChildrenOfType(file, CrystalInstanceAlignofExpression::class.java).size)
        assertEquals(2, PsiTreeUtil.findChildrenOfType(file, CrystalOffsetofExpression::class.java).size)

        val anchor = PsiTreeUtil.findChildrenOfType(file, CrystalAssignment::class.java).last()
        assertEquals("Int32", CrystalTypeInference.inferType("a", anchor, project))
        assertEquals("Int32", CrystalTypeInference.inferType("c", anchor, project))
        assertEquals("Int32", CrystalTypeInference.inferType("d", anchor, project))
    }

    fun testSelectStatementSupportsSemicolonsWhileSelectCallRemainsExpression() {
        val file = myFixture.configureByText(
            "test.cr",
            """
            select; when ch.receive; puts "ok"; else; puts "none"; end
            res = items.select { |x| x > 0 }
            selected = select { |x| x > 0 }
            """.trimIndent(),
        )
        assertEmpty(PsiTreeUtil.findChildrenOfType(file, PsiErrorElement::class.java))
        assertEquals(1, PsiTreeUtil.findChildrenOfType(file, CrystalSelectStatement::class.java).size)
    }

    fun testBareSplatCallAndMemberAssignmentArgumentParseCleanly() {
        val file = myFixture.configureByText(
            "test.cr",
            """
            add *args
            compute(a.y = 5, b.z += 1)
            """.trimIndent(),
        )
        assertEmpty(PsiTreeUtil.findChildrenOfType(file, PsiErrorElement::class.java))
    }
}
