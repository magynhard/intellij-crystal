package de.magynhard.crystal.hierarchy

import com.intellij.codeInsight.daemon.RelatedItemLineMarkerInfo
import com.intellij.codeInsight.daemon.RelatedItemLineMarkerProvider
import com.intellij.codeInsight.navigation.NavigationGutterIconBuilder
import com.intellij.icons.AllIcons
import com.intellij.psi.PsiElement
import de.magynhard.crystal.psi.CrystalMethodDefinition
import de.magynhard.crystal.psi.CrystalPsiUtils

/**
 * Gutter line markers on Crystal method names indicating overridden /
 * implemented superclass or module methods and subtype implementations.
 */
class CrystalOverrideLineMarkerProvider : RelatedItemLineMarkerProvider() {

    public override fun collectNavigationMarkers(
        element: PsiElement,
        result: MutableCollection<in RelatedItemLineMarkerInfo<*>>,
    ) {
        val method = element.parent as? CrystalMethodDefinition ?: return
        // Attach strictly to the method name identifier leaf (platform contract).
        if (method.nameIdentifier !== element) return
        val methodName = method.name ?: return
        if (methodName == "initialize") return

        val superMethods = CrystalHierarchyQuery.findSuperMethods(method)
        if (superMethods.isNotEmpty()) {
            val implementsAbstract = superMethods.any(CrystalHierarchyQuery::isAbstractMethod)
            val icon = if (implementsAbstract) {
                AllIcons.Gutter.ImplementingMethod
            } else {
                AllIcons.Gutter.OverridingMethod
            }
            val verb = if (implementsAbstract) "Implements" else "Overrides"
            val targetsText = superMethods
                .mapNotNull { it.stub?.ownerQualifiedName ?: CrystalPsiUtils.methodOwnerQualifiedName(it) }
                .distinct()
                .joinToString(", ")
            val tooltip = if (targetsText.isNotEmpty()) {
                "$verb method '$methodName' in $targetsText"
            } else {
                "$verb method '$methodName'"
            }
            result.add(
                NavigationGutterIconBuilder.create(icon)
                    .setTargets(superMethods)
                    .setTooltipText(tooltip)
                    .setPopupTitle("$verb '$methodName'")
                    .createLineMarkerInfo(element)
            )
        }

        val overridingMethods = CrystalHierarchyQuery.findOverridingMethods(method)
        if (overridingMethods.isNotEmpty()) {
            val isAbstract = CrystalHierarchyQuery.isAbstractMethod(method)
            val icon = if (isAbstract) {
                AllIcons.Gutter.ImplementedMethod
            } else {
                AllIcons.Gutter.OverridenMethod
            }
            val verb = if (isAbstract) "Is implemented" else "Is overridden"
            val tooltip = "$verb in ${overridingMethods.size} " +
                if (overridingMethods.size == 1) "subtype" else "subtypes"
            result.add(
                NavigationGutterIconBuilder.create(icon)
                    .setTargets(overridingMethods)
                    .setTooltipText(tooltip)
                    .setPopupTitle("$verb: '$methodName'")
                    .createLineMarkerInfo(element)
            )
        }
    }
}
