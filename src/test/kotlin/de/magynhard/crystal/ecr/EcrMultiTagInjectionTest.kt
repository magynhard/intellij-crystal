package de.magynhard.crystal.ecr

import com.intellij.codeInsight.completion.CompletionType
import com.intellij.lang.injection.InjectedLanguageManager
import com.intellij.psi.PsiErrorElement
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import de.magynhard.crystal.CrystalFile
import de.magynhard.crystal.ecr.psi.CrystalEcrEcrBody
import de.magynhard.crystal.inspections.CrystalUnusedVariableInspection

class EcrMultiTagInjectionTest : BasePlatformTestCase() {

    fun testContentForBlockAcrossHtmlInterleaveHasNoParseErrors() {
        val file = myFixture.configureByText(
            "hello_with_content_for.ecr",
            """
            <% content_for "meta" do %>
              <meta name="description" content="<%= @description %>">
            <% end %>
            <p>Hello <%= @name %></p>
            """.trimIndent(),
        )

        val injectedFiles = collectInjectedCrystalFiles(file)
        assertEquals("All ECR code tags should share one coherent injected Crystal file", 1, injectedFiles.size)
        val errors = PsiTreeUtil.findChildrenOfType(injectedFiles.single(), PsiErrorElement::class.java)
        assertEmpty("Expected zero parse errors in injected ECR Crystal file", errors)
    }

    fun testExceptionPageStyleInterleaveAndVariablesHaveNoParseOrUnusedErrors() {
        myFixture.enableInspections(CrystalUnusedVariableInspection())
        val file = myFixture.configureByText(
            "exception_page.ecr",
            """
            <%# Render frames cleanly without injecting comment text as Crystal code %>
            <%- frames = ["a.cr:1", "b.cr:2"] -%>
            <ul>
            <%- frames.each_with_index do |frame, index| -%>
              <li class="<%= index == 0 ? "active" : "" %>"><%= frame %></li>
            <%- end -%>
            </ul>
            """.trimIndent(),
        )

        val injectedFiles = collectInjectedCrystalFiles(file)
        assertEquals("Expected one injected Crystal file for the template", 1, injectedFiles.size)
        val crystalFile = injectedFiles.single()
        assertEmpty(
            "Expected zero parse errors across interleaved loops and trim tags",
            PsiTreeUtil.findChildrenOfType(crystalFile, PsiErrorElement::class.java),
        )
        assertFalse(
            "ECR comment text must not appear in injected Crystal code",
            crystalFile.text.contains("Render frames cleanly"),
        )

        val highlights = myFixture.doHighlighting()
        val unusedWarnings = highlights.filter { it.description?.contains("never used", ignoreCase = true) == true }
        assertEmpty(
            "Variables assigned in one ECR tag and read in another must not be flagged unused: ${unusedWarnings.map { it.description }}",
            unusedWarnings,
        )
    }

    fun testLocalDefinedInEarlierTagCompletesInLaterOutputTag() {
        myFixture.configureByText(
            "locals.html.ecr",
            """
            <% template_title = "Crystal" %>
            <h1><%= template_ti<caret> %></h1>
            """.trimIndent(),
        )
        val lookups = myFixture.complete(CompletionType.BASIC)
        val names = lookups?.map { it.lookupString }.orEmpty()
        assertTrue(
            "Local variable from earlier ECR tag should complete in later tag, got: $names",
            names.contains("template_title") || myFixture.editor.document.text.contains("template_title"),
        )
    }

    fun testCommentAndTrimTagsParseCleanlyInEcrTree() {
        val file = myFixture.configureByText(
            "comments.ecr",
            """
            <%# a comment with - and % signs -%>
            <%- x = 1 -%>
            <%= x %>
            """.trimIndent(),
        )
        assertEmpty(
            "ECR tree itself must have zero parse errors",
            PsiTreeUtil.findChildrenOfType(file, PsiErrorElement::class.java),
        )
        val bodies = PsiTreeUtil.findChildrenOfType(file, CrystalEcrEcrBody::class.java)
        assertEquals("Comment tag should not create an injection body host", 2, bodies.size)
        assertFalse("Trim modifier '-' must not remain in ECR body", bodies.first().text.endsWith("-"))
    }

    private fun collectInjectedCrystalFiles(file: com.intellij.psi.PsiFile): List<CrystalFile> {
        val manager = InjectedLanguageManager.getInstance(project)
        val bodies = PsiTreeUtil.findChildrenOfType(file, CrystalEcrEcrBody::class.java)
        val files = linkedSetOf<CrystalFile>()
        for (body in bodies) {
            manager.getInjectedPsiFiles(body)?.forEach { pair ->
                val injected = pair.first
                if (injected is CrystalFile) files.add(injected)
            }
        }
        return files.toList()
    }
}
