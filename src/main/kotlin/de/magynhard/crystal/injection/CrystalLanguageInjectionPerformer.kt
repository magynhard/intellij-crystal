package de.magynhard.crystal.injection

import com.intellij.lang.injection.MultiHostRegistrar
import com.intellij.lang.injection.general.Injection
import com.intellij.lang.injection.general.LanguageInjectionPerformer
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiLanguageInjectionHost

/**
 * Primary [LanguageInjectionPerformer] for Crystal hosts.
 *
 * Comment-driven injections (`# language=<id>`) on Crystal hosts are performed
 * directly by [CrystalHeredocInjector] with alias resolution, interpolation
 * splitting, and placeholder prefixes. Returning `true` for comment-contributed
 * injections prevents IntelliLang's fallback performer from injecting a second
 * time, replacing the scheduled-for-removal
 * `AbstractLanguageInjectionSupport.useDefaultCommentInjector()` override.
 *
 * Non-comment injections (such as temporary "Inject language or reference"
 * actions) return `false` so IntelliLang's default performer continues to
 * handle them normally.
 */
class CrystalLanguageInjectionPerformer : LanguageInjectionPerformer {

    override fun isPrimary(): Boolean = true

    override fun performInjection(
        registrar: MultiHostRegistrar,
        injection: Injection,
        context: PsiElement,
    ): Boolean {
        if (context !is PsiLanguageInjectionHost) return false
        val supportId = injection.supportId
        return supportId == CrystalLanguageInjectionSupport.ID || supportId == "comment"
    }
}
