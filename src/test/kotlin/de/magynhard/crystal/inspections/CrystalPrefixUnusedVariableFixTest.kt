package de.magynhard.crystal.inspections

import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiDocumentManager
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import de.magynhard.crystal.ameba.AmebaIssue
import de.magynhard.crystal.ameba.AmebaSeverity
import de.magynhard.crystal.ameba.EmptyCollectionTypeFix
import de.magynhard.crystal.ameba.SingleQuoteToDoubleQuoteFix
import de.magynhard.crystal.ameba.localFixesForAmebaIssue
import de.magynhard.crystal.sdk.AmebaBinary
import de.magynhard.crystal.sdk.CrystalSettings

class CrystalPrefixUnusedVariableFixTest : BasePlatformTestCase() {

    private var savedAmebaEnabled = false

    override fun setUp() {
        super.setUp()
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

    fun testPrefixesOnlyTargetedUnusedVariable() {
        myFixture.configureByText(
            "test.cr",
            """
                def fetch
                  res<caret>ult = compute
                  other = 1
                  true
                end
            """.trimIndent()
        )

        val fix = myFixture.getAllQuickFixes().find { it.text == "Prefix 'result' with '_'" }
        assertNotNull("Expected prefix quick fix", fix)

        myFixture.launchAction(fix!!)
        myFixture.checkResult(
            """
                def fetch
                  _result = compute
                  other = 1
                  true
                end
            """.trimIndent()
        )
    }

    fun testLocalAmebaFixesReplaceFileWideFixForUnusedAndSyntaxIssues() {
        val file = myFixture.configureByText(
            "test.cr",
            """
                def demo(arg)
                  val = 'ab'
                  arr = []
                  true
                end
            """.trimIndent()
        )
        val document = requireNotNull(PsiDocumentManager.getInstance(project).getDocument(file))
        val text = document.text

        val argOffset = text.indexOf("arg")
        val argIssue = AmebaIssue("Lint/UnusedArgument", AmebaSeverity.WARNING, "Unused argument", 1, 10, 1, 12)
        val argFixes = localFixesForAmebaIssue(argIssue, file, document, TextRange(argOffset, argOffset + 3))
        assertEquals(1, argFixes.size)
        assertTrue(argFixes.single() is CrystalPrefixUnusedVariableFix)

        val valOffset = text.indexOf("val")
        val valIssue = AmebaIssue("Lint/UselessAssign", AmebaSeverity.WARNING, "Useless assign", 2, 3, 2, 5)
        val valFixes = localFixesForAmebaIssue(valIssue, file, document, TextRange(valOffset, valOffset + 3))
        assertEquals(1, valFixes.size)
        assertTrue(valFixes.single() is CrystalPrefixUnusedVariableFix)

        val quoteOffset = text.indexOf("'ab'")
        val quoteIssue = AmebaIssue("Lint/Syntax", AmebaSeverity.ERROR, "Syntax", 2, 9, 2, 12)
        val quoteFixes = localFixesForAmebaIssue(quoteIssue, file, document, TextRange(quoteOffset, quoteOffset + 4))
        assertEquals(1, quoteFixes.size)
        assertTrue(quoteFixes.single() is SingleQuoteToDoubleQuoteFix)

        val emptyArrOffset = text.indexOf("[]")
        val emptyArrIssue = AmebaIssue("Lint/Syntax", AmebaSeverity.ERROR, "Syntax", 3, 9, 3, 10)
        val emptyArrFixes = localFixesForAmebaIssue(emptyArrIssue, file, document, TextRange(emptyArrOffset, emptyArrOffset + 2))
        assertEquals(1, emptyArrFixes.size)
        assertTrue(emptyArrFixes.single() is EmptyCollectionTypeFix)

        // Rules without a dedicated local fix still return empty so AmebaFileFix stays offered.
        val styleIssue = AmebaIssue("Style/VerboseBlock", AmebaSeverity.CONVENTION, "Verbose block", 1, 1, 1, 3)
        assertEmpty(localFixesForAmebaIssue(styleIssue, file, document, TextRange(0, 3)))
    }
}
