package de.magynhard.crystal.inspections

import com.intellij.testFramework.fixtures.BasePlatformTestCase

class CrystalAddRequireQuickFixTest : BasePlatformTestCase() {

    override fun setUp() {
        super.setUp()
        myFixture.enableInspections(CrystalUnresolvedNameInspection::class.java)
    }

    fun testAddsRelativeRequireForSiblingFile() {
        myFixture.addFileToProject(
            "src/payment_service.cr",
            """
                class PaymentService
                  def self.charge
                  end
                end
            """.trimIndent()
        )
        val file = myFixture.addFileToProject(
            "src/order_handler.cr",
            """
                Payment<caret>Service.charge
            """.trimIndent()
        )
        myFixture.configureFromExistingVirtualFile(file.virtualFile)

        val fixes = myFixture.getAllQuickFixes()
        val addFix = fixes.find { it.text == "Add require \"./payment_service\"" }
        assertNotNull("Expected Add require fix, got: ${fixes.map { it.text }}", addFix)

        myFixture.launchAction(addFix!!)
        myFixture.checkResult(
            """
                require "./payment_service"

                PaymentService.charge
            """.trimIndent()
        )
    }

    fun testInsertsAfterExistingTopLevelRequires() {
        myFixture.addFileToProject("src/alpha.cr", "class Alpha; end")
        myFixture.addFileToProject("src/services/beta.cr", "class Beta; end")
        val file = myFixture.addFileToProject(
            "src/handlers/main.cr",
            """
                require "../alpha"

                Be<caret>ta.new
            """.trimIndent()
        )
        myFixture.configureFromExistingVirtualFile(file.virtualFile)

        val addFix = myFixture.getAllQuickFixes().find { it.text == "Add require \"../services/beta\"" }
        assertNotNull(addFix)

        myFixture.launchAction(addFix!!)
        myFixture.checkResult(
            """
                require "../alpha"
                require "../services/beta"

                Beta.new
            """.trimIndent()
        )
    }

    fun testInsertsAfterShebangAndHeaderComments() {
        val (offset, insertion) = computeRequireInsertion(
            text = "#!/usr/bin/env crystal\n# Header comment\n\nFoo.new\n",
            requirePath = "./foo",
            lastTopLevelRequireEndOffset = null,
        )
        val result = StringBuilder("#!/usr/bin/env crystal\n# Header comment\n\nFoo.new\n")
            .insert(offset, insertion)
            .toString()
        assertEquals(
            "#!/usr/bin/env crystal\n# Header comment\n\nrequire \"./foo\"\n\nFoo.new\n",
            result
        )
    }

    fun testComputesShardRequirePath() {
        assertEquals(
            "halite",
            CrystalAutoRequireResolver.extractShardRequirePath(
                "/proj/lib/halite/src/halite.cr",
                "/proj"
            )
        )
        assertEquals(
            "halite/client",
            CrystalAutoRequireResolver.extractShardRequirePath(
                "/proj/lib/halite/src/halite/client.cr",
                "/proj"
            )
        )
    }

    fun testTrulyUnknownNameOffersNoAutoRequireFix() {
        val file = myFixture.addFileToProject(
            "src/main_unknown.cr",
            """
                CompletelyUnknown<caret>Type.new
            """.trimIndent()
        )
        myFixture.configureFromExistingVirtualFile(file.virtualFile)

        val fixes = myFixture.getAllQuickFixes().filter { it.text.startsWith("Add require ") }
        assertEmpty(fixes)
    }
}
