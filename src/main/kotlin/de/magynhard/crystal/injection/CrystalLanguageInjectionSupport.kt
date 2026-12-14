package de.magynhard.crystal.injection

import com.intellij.psi.PsiLanguageInjectionHost
import org.intellij.plugins.intelliLang.inject.AbstractLanguageInjectionSupport
import de.magynhard.crystal.psi.CrystalHeredocLiteral
import de.magynhard.crystal.psi.CrystalPercentLiteral
import de.magynhard.crystal.psi.CrystalStringExpression
import de.magynhard.crystal.psi.CrystalSymbolStringExpression
import de.magynhard.crystal.psi.impl.CrystalPercentLiteralMixin
import de.magynhard.crystal.psi.impl.CrystalSymbolStringExpressionMixin

/**
 * Registers Crystal with the IntelliLang injection machinery.
 *
 * Crystal string and heredoc comment injections (`# language=<id>`) are fully
 * owned by [CrystalHeredocInjector] (alias-aware language resolution,
 * interpolation splitting, placeholder prefixes). [CrystalLanguageInjectionPerformer]
 * suppresses IntelliLang's fallback comment injection performer for Crystal
 * hosts so double injections cannot occur, without overriding the
 * scheduled-for-removal `useDefaultCommentInjector()` hook.
 *
 * Percent literals and quoted symbol strings participate only in their
 * string-like forms (`%q`/`%Q`/bare `%()`, `:"…"`); regex/command content,
 * word/symbol arrays, and macro-generated symbols are not applicable hosts.
 */
class CrystalLanguageInjectionSupport : AbstractLanguageInjectionSupport() {

    override fun getId(): String = ID

    override fun getPatternClasses(): Array<Class<*>> = arrayOf(
        CrystalHeredocLiteral::class.java,
        CrystalStringExpression::class.java,
        CrystalPercentLiteral::class.java,
        CrystalSymbolStringExpression::class.java,
    )

    override fun isApplicableTo(host: PsiLanguageInjectionHost): Boolean =
        host is CrystalHeredocLiteral ||
            host is CrystalStringExpression ||
            (host is CrystalPercentLiteral && CrystalPercentLiteralMixin.isStringLike(host)) ||
            (host is CrystalSymbolStringExpression && CrystalSymbolStringExpressionMixin.isStringForm(host))

    companion object {
        const val ID: String = "crystal"
    }
}
