package de.magynhard.crystal.editor

import com.intellij.icons.AllIcons
import com.intellij.lang.Language
import com.intellij.psi.PsiElement
import com.intellij.ui.breadcrumbs.BreadcrumbsProvider
import de.magynhard.crystal.CrystalLanguage
import de.magynhard.crystal.psi.*
import javax.swing.Icon

/**
 * Provides editor breadcrumbs for Crystal declarations (`Module › Class › def foo`).
 */
class CrystalBreadcrumbsProvider : BreadcrumbsProvider {

    override fun getLanguages(): Array<Language> = arrayOf(CrystalLanguage)

    override fun acceptElement(element: PsiElement): Boolean = when (element) {
        is CrystalModuleDefinition,
        is CrystalClassDefinition,
        is CrystalStructDefinition,
        is CrystalEnumDefinition,
        is CrystalLibDefinition,
        is CrystalMethodDefinition,
        is CrystalMacroDefinition,
        is CrystalFunDefinition -> true
        else -> false
    }

    override fun getElementInfo(element: PsiElement): String = when (element) {
        is CrystalModuleDefinition -> element.name ?: "module"
        is CrystalClassDefinition -> element.name ?: "class"
        is CrystalStructDefinition -> element.name ?: "struct"
        is CrystalEnumDefinition -> element.name ?: "enum"
        is CrystalLibDefinition -> element.name ?: "lib"
        is CrystalMethodDefinition -> {
            val prefix = if (CrystalPsiUtils.isSelfMethod(element)) "self." else ""
            "def $prefix${element.name ?: "..."}"
        }
        is CrystalMacroDefinition -> "macro ${element.name ?: "..."}"
        is CrystalFunDefinition -> {
            val funName = element.stub?.name
                ?: element.node.findChildByType(CrystalTypes.IDENTIFIER)?.text
                ?: element.node.findChildByType(CrystalTypes.CONSTANT)?.text
                ?: "..."
            "fun $funName"
        }
        else -> ""
    }

    override fun getElementIcon(element: PsiElement): Icon? = when (element) {
        is CrystalModuleDefinition -> AllIcons.Nodes.Module
        is CrystalClassDefinition -> AllIcons.Nodes.Class
        is CrystalStructDefinition -> AllIcons.Nodes.Record
        is CrystalEnumDefinition -> AllIcons.Nodes.Enum
        is CrystalLibDefinition -> AllIcons.Nodes.PpLib
        is CrystalMethodDefinition -> AllIcons.Nodes.Method
        is CrystalMacroDefinition -> AllIcons.Nodes.Function
        is CrystalFunDefinition -> AllIcons.Nodes.Function
        else -> null
    }
}
