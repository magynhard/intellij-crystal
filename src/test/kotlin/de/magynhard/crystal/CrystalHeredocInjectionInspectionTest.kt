package de.magynhard.crystal

import com.intellij.codeInspection.ProblemsHolder
import com.intellij.codeInspection.InspectionManager
import com.intellij.lang.injection.InjectedLanguageManager
import com.intellij.psi.PsiElementVisitor
import com.intellij.psi.PsiFileFactory
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import de.magynhard.crystal.ecr.psi.CrystalEcrEcrBody
import de.magynhard.crystal.inspections.CrystalInspectionScope
import de.magynhard.crystal.inspections.CrystalUnresolvedNameInspection
import de.magynhard.crystal.inspections.CrystalUnusedVariableInspection
import de.magynhard.crystal.psi.CrystalHeredocLiteral
import de.magynhard.crystal.sdk.AmebaBinary
import de.magynhard.crystal.sdk.CrystalSettings

class CrystalHeredocInjectionInspectionTest : BasePlatformTestCase() {

    private var savedAmebaEnabled = false

    override fun setUp() {
        super.setUp()
        val state = CrystalSettings.getInstance(project).state
        savedAmebaEnabled = state.amebaEnabled
        state.amebaEnabled = false
        AmebaBinary.clearCache(project)
        myFixture.enableInspections(
            CrystalUnresolvedNameInspection::class.java,
            CrystalUnusedVariableInspection::class.java,
        )
    }

    override fun tearDown() {
        try {
            CrystalSettings.getInstance(project).state.amebaEnabled = savedAmebaEnabled
            AmebaBinary.clearCache(project)
        } finally {
            super.tearDown()
        }
    }

    fun testCrystalHeredocSnippetIsSilentWhileHostCodeStillReportsInspections() {
        myFixture.configureByText(
            "folding_range_spec.cr",
            """
            def check_folding
              <weak_warning descr="Variable 'unused_outer' is never used">unused_outer</weak_warning> = 1
              source = <<-CRYSTAL
                if condition
                  run
                else
                  skip
                end
                unused_inner = 42
                CRYSTAL
              puts source
              <warning descr="Cannot find 'unknown_outer'">unknown_outer</warning>
            end
            """.trimIndent() + "\n",
        )
        myFixture.checkHighlighting()

        val heredoc = PsiTreeUtil.findChildrenOfType(myFixture.file, CrystalHeredocLiteral::class.java).single()
        val injectedFiles = InjectedLanguageManager.getInstance(project)
            .getInjectedPsiFiles(heredoc)
            .orEmpty()
            .map { it.first }
            .filterIsInstance<CrystalFile>()
        assertEquals("<<-CRYSTAL should still be injected for syntax highlighting", 1, injectedFiles.size)
        val injected = injectedFiles.single()
        assertTrue(CrystalInspectionScope.isNonEcrInjectedFragment(injected))
        assertFalse(CrystalInspectionScope.isProjectSource(injected))
        assertTrue(CrystalInspectionScope.isProjectSource(myFixture.file))
        assertFalse(CrystalInspectionScope.isNonEcrInjectedFragment(myFixture.file))

        val manager = InspectionManager.getInstance(project)
        assertSame(
            PsiElementVisitor.EMPTY_VISITOR,
            CrystalUnresolvedNameInspection().buildVisitor(ProblemsHolder(manager, injected, false), false),
        )
        assertSame(
            PsiElementVisitor.EMPTY_VISITOR,
            CrystalUnusedVariableInspection().buildVisitor(ProblemsHolder(manager, injected, false), false),
        )
    }

    fun testRawAndShortAliasCrystalHeredocsAreSilentWhileHostReports() {
        myFixture.configureByText(
            "raw_and_cr_spec.cr",
            """
            def check_variants
              <weak_warning descr="Variable 'outer_unused' is never used">outer_unused</weak_warning> = 1
              a = <<-'CRYSTAL'
                unused_in_raw = 1
                missing_in_raw
                CRYSTAL
              b = <<-CR
                unused_in_cr = 2
                missing_in_cr
                CR
              puts a, b
              <warning descr="Cannot find 'outer_missing'">outer_missing</warning>
            end
            """.trimIndent() + "\n",
        )
        myFixture.checkHighlighting()
    }

    fun testLanguageCommentDrivenCrystalStringsAreSilentWhileHostReports() {
        myFixture.configureByText(
            "comment_injection_spec.cr",
            """
            def check_comment_injections
              <weak_warning descr="Variable 'outer_unused' is never used">outer_unused</weak_warning> = 1
              # language=crystal
              s1 = "unused_s = 1; missing_s"
              # language=crystal
              s2 = %Q(unused_p = 2; missing_p)
              # language=crystal
              s3 = :"unused_sym = 3; missing_sym"
              puts s1, s2, s3
              <warning descr="Cannot find 'outer_missing'">outer_missing</warning>
            end
            """.trimIndent() + "\n",
        )
        myFixture.checkHighlighting()
    }

    fun testEcrTemplateStillRunsUnresolvedNameAndUnusedVariableInspections() {
        val file = myFixture.configureByText(
            "view.ecr",
            """
            <% <weak_warning descr="Variable 'unused_ecr' is never used">unused_ecr</weak_warning> = 1 %>
            <%= "ok" %>
            """.trimIndent() + "\n",
        )
        myFixture.checkHighlighting()

        val body = PsiTreeUtil.findChildrenOfType(file, CrystalEcrEcrBody::class.java).first()
        val injected = InjectedLanguageManager.getInstance(project)
            .getInjectedPsiFiles(body)
            .orEmpty()
            .map { it.first }
            .filterIsInstance<CrystalFile>()
            .single()
        assertFalse(CrystalInspectionScope.isNonEcrInjectedFragment(injected))
        assertTrue(CrystalInspectionScope.isProjectSource(injected))

        val manager = InspectionManager.getInstance(project)
        assertNotSame(
            PsiElementVisitor.EMPTY_VISITOR,
            CrystalUnresolvedNameInspection().buildVisitor(ProblemsHolder(manager, injected, false), false),
        )
        assertNotSame(
            PsiElementVisitor.EMPTY_VISITOR,
            CrystalUnusedVariableInspection().buildVisitor(ProblemsHolder(manager, injected, false), false),
        )
    }

    fun testHtmlEcrTemplateStillRunsUnresolvedNameAndUnusedVariableInspections() {
        val file = myFixture.configureByText(
            "page.html.ecr",
            """
            <div>
              <% <weak_warning descr="Variable 'unused_html_ecr' is never used">unused_html_ecr</weak_warning> = 1 %>
              <span><%= "ok" %></span>
            </div>
            """.trimIndent() + "\n",
        )
        myFixture.checkHighlighting()

        val body = PsiTreeUtil.findChildrenOfType(file, CrystalEcrEcrBody::class.java).first()
        val injected = InjectedLanguageManager.getInstance(project)
            .getInjectedPsiFiles(body)
            .orEmpty()
            .map { it.first }
            .filterIsInstance<CrystalFile>()
            .single()
        assertFalse(CrystalInspectionScope.isNonEcrInjectedFragment(injected))
        assertTrue(CrystalInspectionScope.isProjectSource(injected))
    }

    fun testInMemoryLightVirtualFileStillRunsInspections() {
        val lightFile = PsiFileFactory.getInstance(project).createFileFromText(
            "in_memory.cr",
            CrystalLanguage,
            "def f\n  unused = 1\n  missing\nend\n",
            false,
            false,
        )
        assertFalse(lightFile.isPhysical)
        assertTrue(CrystalInspectionScope.isProjectSource(lightFile))
        assertFalse(CrystalInspectionScope.isNonEcrInjectedFragment(lightFile))
    }
}
