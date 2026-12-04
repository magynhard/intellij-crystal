package de.magynhard.crystal.ecr

import com.intellij.lang.injection.MultiHostInjector
import com.intellij.lang.injection.MultiHostRegistrar
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiLanguageInjectionHost
import com.intellij.psi.util.PsiTreeUtil
import de.magynhard.crystal.CrystalLanguage
import de.magynhard.crystal.ecr.psi.CrystalEcrEcrBody
import de.magynhard.crystal.ecr.psi.CrystalEcrEcrDocument

/**
 * Injects [CrystalLanguage] across all executable `<% %>` / `<%= %>` / `<%- %>`
 * tags of an [EmbeddedCrystalFile] as a single coherent virtual Crystal file.
 *
 * Anchoring the injector on the file-root composite [CrystalEcrEcrDocument]
 * (a non-PsiFile ancestor of every [CrystalEcrEcrBody]) lets IntelliJ invoke
 * the multi-host injection once per template regardless of which tag is
 * queried, keeping control-flow blocks (`if ... else ... end`,
 * `each do |x| ... end`, `content_for "meta" do ... end`) and local variable
 * bindings coherent across interleaved HTML markup. Comment tags (`<%# ... %>`)
 * are lexed as `ECR_COMMENT` and produce no `CrystalEcrEcrBody` host.
 *
 * Registered in `plugin.xml` via `<multiHostInjector>`.
 */
class CrystalEcrInjector : MultiHostInjector {

    override fun getLanguagesToInject(
        registrar: MultiHostRegistrar,
        context: PsiElement,
    ) {
        val document = context as? CrystalEcrEcrDocument ?: return

        val hosts = PsiTreeUtil.findChildrenOfType(document, CrystalEcrEcrBody::class.java)
            .mapNotNull { body ->
                val host = body as? PsiLanguageInjectionHost ?: return@mapNotNull null
                val text = body.text
                if (text.isBlank()) return@mapNotNull null
                host to TextRange(0, text.length)
            }

        if (hosts.isEmpty()) return

        registrar.startInjecting(CrystalLanguage)
        for ((host, range) in hosts) {
            registrar.addPlace("\n", "\n", host, range)
        }
        registrar.doneInjecting()
    }

    override fun elementsToInjectIn(): List<Class<out PsiElement>> =
        listOf(CrystalEcrEcrDocument::class.java)
}
