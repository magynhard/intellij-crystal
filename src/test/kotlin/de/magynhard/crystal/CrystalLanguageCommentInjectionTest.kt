package de.magynhard.crystal

import com.intellij.lang.injection.MultiHostInjector
import com.intellij.psi.PsiElement
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import de.magynhard.crystal.injection.CrystalHeredocInjector
import de.magynhard.crystal.psi.CrystalHeredocLiteral
import de.magynhard.crystal.psi.CrystalPercentLiteral
import de.magynhard.crystal.psi.CrystalStringExpression
import de.magynhard.crystal.psi.CrystalSymbolStringExpression

/**
 * Tests for `# language=<id>` comment-driven injection into heredocs and
 * string literals: comment precedence over markers, marker fallback for
 * unresolvable comment languages, adjacency rules, and prefix/suffix wiring.
 */
class CrystalLanguageCommentInjectionTest : BasePlatformTestCase() {

    private fun injectHost(code: String, hostClass: Class<out PsiElement>): FakeInjectionRegistrar? {
        myFixture.configureByText("main.cr", code)
        val host = PsiTreeUtil.findChildrenOfType(myFixture.file, hostClass).firstOrNull() ?: return null
        val registrar = FakeInjectionRegistrar()
        CrystalHeredocInjector().getLanguagesToInject(registrar, host)
        return if (registrar.started && registrar.done) registrar else null
    }

    private fun injectHeredoc(code: String): FakeInjectionRegistrar? =
        injectHost(code, CrystalHeredocLiteral::class.java)

    private fun injectString(code: String): FakeInjectionRegistrar? =
        injectHost(code, CrystalStringExpression::class.java)

    private fun injectPercent(code: String): FakeInjectionRegistrar? =
        injectHost(code, CrystalPercentLiteral::class.java)

    private fun injectSymbol(code: String): FakeInjectionRegistrar? =
        injectHost(code, CrystalSymbolStringExpression::class.java)

    // ==================== Heredoc: comment drives the injection ====================

    fun testCommentInjectsHeredocWithUnresolvableMarker() {
        val registrar = injectHeredoc("# language=SQL\nq = <<-QUERY\nuser_id\nQUERY\n")
        assertNotNull(registrar)
        assertEquals("SQL", registrar!!.language.id)
        assertEquals("user_id\n", registrar.places.single().content)
    }

    fun testCommentWinsOverResolvableMarker() {
        val registrar = injectHeredoc("# language=HTML\nq = <<-SQL\n<b>hi</b>\nSQL\n")
        assertNotNull(registrar)
        assertEquals("HTML", registrar!!.language.id)
    }

    fun testUnresolvableCommentLanguageFallsBackToMarker() {
        val registrar = injectHeredoc("# language=NOSUCHLANGUAGE\nq = <<-SQL\nSELECT 1\nSQL\n")
        assertNotNull(registrar)
        assertEquals("SQL", registrar!!.language.id)
    }

    fun testCommentLanguageAliasResolution() {
        val registrar = injectHeredoc("# language=JS\nq = <<-RUNNER\nlet a = 1\nRUNNER\n")
        assertNotNull(registrar)
        assertEquals("JavaScript", registrar!!.language.id)
    }

    // ==================== Prefix / suffix wiring ====================

    fun testCommentPrefixReachesFirstPlaceAndSuffixLastPlace() {
        val registrar = injectHeredoc("""# language=SQL prefix="select " suffix=" limit 1"""" + "\nq = <<-Q\nuser_id\nQ\n")
        assertNotNull(registrar)
        assertEquals("select ", registrar!!.places.first().prefix)
        assertEquals(" limit 1", registrar.places.last().suffix)
    }

    fun testCommentPrefixCombinedWithPlaceholderAfterInterpolationGap() {
        val registrar = injectHeredoc("""# language=SQL prefix="select """" + "\nq = <<-SQL\n* FROM #{table}\nSQL\n")
        assertNotNull(registrar)
        assertEquals(2, registrar!!.places.size)
        // Place 1 sits before the gap: comment prefix only (the document-level
        // prefix appears exactly once, at the very start).
        assertEquals("select ", registrar.places[0].prefix)
        // Place 2 follows the gap: SQL placeholder keeps the fragment valid.
        assertEquals("NULL", registrar.places[1].prefix)
        assertEquals("", registrar.places[0].suffix)
        assertEquals("", registrar.places[1].suffix)
    }

    // ==================== Adjacency rules ====================

    fun testCommentTwoLinesAboveDoesNotApply() {
        val registrar = injectHeredoc("# language=SQL\n\nq = <<-NOSUCHLANGUAGE\nx\nNOSUCHLANGUAGE\n")
        assertNull("The comment must sit on the adjacent line", registrar)
    }

    fun testStatementBetweenCommentAndHeredocBlocksComment() {
        val registrar = injectHeredoc("# language=SQL\ndo_something\nq = <<-NOSUCHLANGUAGE\nx\nNOSUCHLANGUAGE\n")
        assertNull("A statement between comment and target must break adjacency", registrar)
    }

    fun testTrailingCommentOnOtherStatementDoesNotApply() {
        // The comment is not a whole-line comment above the target line.
        val registrar = injectHeredoc("x = 1 # language=SQL\nq = <<-NOSUCHLANGUAGE\nx\nNOSUCHLANGUAGE\n")
        assertNull(registrar)
    }

    // ==================== String literals ====================

    fun testCommentInjectsStringLiteral() {
        val registrar = injectString("# language=SQL\nsql = \"SELECT 1\"\n")
        assertNotNull(registrar)
        assertEquals("SQL", registrar!!.language.id)
        assertEquals("SELECT 1", registrar.places.single().content)
    }

    fun testStringContentExcludesQuotesAndEscapesAreDecodedByEscaperNotPlaces() {
        val registrar = injectString("# language=SQL\nsql = \"SELECT 1\"\n")
        assertNotNull(registrar)
        val range = registrar!!.places.single().range
        val host = PsiTreeUtil.findChildrenOfType(myFixture.file, CrystalStringExpression::class.java).first()
        assertEquals("\"", host.text.substring(0, range.startOffset))
        assertEquals("\"", host.text.substring(range.endOffset))
    }

    fun testStringWithoutCommentIsNotInjected() {
        assertNull(injectString("sql = \"SELECT 1\"\n"))
    }

    fun testUnknownCommentLanguageOverStringIsNotInjected() {
        assertNull(injectString("# language=NOSUCHLANGUAGE\nsql = \"SELECT 1\"\n"))
    }

    fun testStringInterpolationSplitsPlaces() {
        val registrar = injectString("# language=HTML\ns = \"<p>#{name}</p>\"\n")
        assertNotNull(registrar)
        assertEquals(2, registrar!!.places.size)
        assertEquals("<p>", registrar.places[0].content)
        assertEquals("</p>", registrar.places[1].content)
        assertEquals("<!-- -->", registrar.places[1].prefix)
    }

    fun testRequireStringsAreNotInjected() {
        myFixture.addFileToProject("apfel.cr", "class Apfel\nend\n")
        assertNull(injectString("# language=SQL\nrequire \"./apfel\"\n"))
    }

    // ==================== Percent literals ====================

    fun testCommentInjectsPercentLiteral() {
        val registrar = injectPercent("# language=SQL\nquery = %Q(SELECT 1)\n")
        assertNotNull(registrar)
        assertEquals("SQL", registrar!!.language.id)
        assertEquals("SELECT 1", registrar.places.single().content)
    }

    fun testRawPercentLiteralInjectsVerbatim() {
        val registrar = injectPercent("# language=SQL\nquery = %q(SELECT 1)\n")
        assertNotNull(registrar)
        assertEquals("SELECT 1", registrar!!.places.single().content)
    }

    fun testBarePercentLiteralInjects() {
        val registrar = injectPercent("# language=SQL\nquery = %(SELECT 1)\n")
        assertNotNull(registrar)
        assertEquals("SELECT 1", registrar!!.places.single().content)
    }

    fun testPercentInterpolationSplitsPlaces() {
        val registrar = injectPercent("# language=HTML\ns = %Q(<p>#{name}</p>)\n")
        assertNotNull(registrar)
        assertEquals(2, registrar!!.places.size)
        assertEquals("<p>", registrar.places[0].content)
        assertEquals("</p>", registrar.places[1].content)
        assertEquals("<!-- -->", registrar.places[1].prefix)
    }

    fun testRegexPercentIsNotInjected() {
        assertNull(injectPercent("# language=SQL\nre = %r(foo)\n"))
    }

    fun testCommandPercentIsNotInjected() {
        assertNull(injectPercent("# language=SQL\nout = %x(echo hi)\n"))
    }

    fun testWordArrayPercentIsNotInjected() {
        assertNull(injectPercent("# language=SQL\nwords = %w(foo bar)\n"))
    }

    fun testPercentWithoutCommentIsNotInjected() {
        assertNull(injectPercent("query = %Q(SELECT 1)\n"))
    }

    fun testUnknownCommentLanguageOverPercentIsNotInjected() {
        assertNull(injectPercent("# language=NOSUCHLANGUAGE\nquery = %Q(SELECT 1)\n"))
    }

    // NOTE: no direct require-path exclusion test for percent literals: the
    // grammar's require_statement accepts only string_expression, so
    // `require %q(…)` never forms a require statement in this PSI. The
    // injector still carries the require-parent guard for nested shapes
    // (e.g. a percent literal inside an interpolation of a require string).

    // ==================== Symbol strings ====================

    fun testCommentInjectsSymbolString() {
        val registrar = injectSymbol("# language=SQL\norder = :\"name\"\n")
        assertNotNull(registrar)
        assertEquals("SQL", registrar!!.language.id)
        assertEquals("name", registrar.places.single().content)
    }

    fun testSymbolInterpolationSplitsPlaces() {
        val registrar = injectSymbol("# language=HTML\ns = :\"<p>#{name}</p>\"\n")
        assertNotNull(registrar)
        assertEquals(2, registrar!!.places.size)
        assertEquals("<p>", registrar.places[0].content)
        assertEquals("</p>", registrar.places[1].content)
        assertEquals("<!-- -->", registrar.places[1].prefix)
    }

    fun testSymbolWithoutCommentIsNotInjected() {
        assertNull(injectSymbol("order = :\"name\"\n"))
    }

    fun testMacroSymbolIsNotInjected() {
        assertNull(injectSymbol("# language=SQL\ns = :{{name}}\n"))
    }

    // ==================== Injector registration ====================

    fun testInjectorListsAllHostTypes() {
        val injector = MultiHostInjector.MULTIHOST_INJECTOR_EP_NAME.getExtensions(project)
            .filterIsInstance<CrystalHeredocInjector>()
            .firstOrNull()
        assertNotNull(injector)
        val elementClasses = injector!!.elementsToInjectIn()
        assertTrue(elementClasses.contains(CrystalHeredocLiteral::class.java))
        assertTrue(elementClasses.contains(CrystalStringExpression::class.java))
        assertTrue(elementClasses.contains(CrystalPercentLiteral::class.java))
        assertTrue(elementClasses.contains(CrystalSymbolStringExpression::class.java))
    }

    // ==================== Generic IntelliLang contributor silencer ====================

    fun testGenericCommentContributorStaysSilentForCrystalHosts() {
        myFixture.configureByText("main.cr", "# language=SQL\ns = \"SELECT 1\"\n")
        val host = PsiTreeUtil.findChildrenOfType(myFixture.file, CrystalStringExpression::class.java).first()

        // CrystalLanguageInjectionSupport marks Crystal hosts as applicable so
        // CommentLanguageInjector attaches supportId="crystal"; Crystal's primary
        // LanguageInjectionPerformer then intercepts comment-driven injections
        // without overriding the scheduled-for-removal useDefaultCommentInjector().
        val crystalSupport = org.intellij.plugins.intelliLang.inject.InjectorUtils
            .getActiveInjectionSupports()
            .find { it.id == "crystal" }
        assertNotNull("CrystalLanguageInjectionSupport must be registered", crystalSupport)
        assertTrue(crystalSupport!!.isApplicableTo(host))

        val performers = com.intellij.lang.injection.general.LanguageInjectionPerformer.INJECTOR_EXTENSION
            .allForLanguage(CrystalLanguage)
        val crystalPerformer = performers.filterIsInstance<de.magynhard.crystal.injection.CrystalLanguageInjectionPerformer>()
            .firstOrNull()
        assertNotNull("CrystalLanguageInjectionPerformer must be registered for Crystal", crystalPerformer)
        assertTrue("CrystalLanguageInjectionPerformer must be primary", crystalPerformer!!.isPrimary())

        val commentInjection = com.intellij.lang.injection.general.SimpleInjection(
            com.intellij.lang.Language.ANY, "", "", "crystal"
        )
        val commentRegistrar = FakeInjectionRegistrar()
        assertTrue(
            "Comment-contributed injection must be claimed so fallback performer stays silent",
            crystalPerformer.performInjection(commentRegistrar, commentInjection, host)
        )
        assertFalse(
            "Suppressed comment injection must not start a duplicate injection",
            commentRegistrar.started
        )
        assertTrue(
            "Suppressed comment injection must not register duplicate places",
            commentRegistrar.places.isEmpty()
        )

        val temporaryInjection = com.intellij.lang.injection.general.SimpleInjection(
            com.intellij.lang.Language.ANY, "", "", "Temporary"
        )
        assertFalse(
            "Temporary injections must fall through to IntelliLang's default performer",
            crystalPerformer.performInjection(FakeInjectionRegistrar(), temporaryInjection, host)
        )
    }
}
