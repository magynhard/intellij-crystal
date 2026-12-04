package de.magynhard.crystal.hierarchy

import com.intellij.icons.AllIcons
import com.intellij.ide.hierarchy.HierarchyBrowser
import com.intellij.ide.hierarchy.HierarchyNodeDescriptor
import com.intellij.ide.hierarchy.HierarchyProvider
import com.intellij.ide.hierarchy.HierarchyTreeStructure
import com.intellij.ide.hierarchy.TypeHierarchyBrowserBase
import com.intellij.ide.util.treeView.NodeDescriptor
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.actionSystem.DataContext
import com.intellij.openapi.project.Project
import com.intellij.openapi.roots.ui.util.CompositeAppearance
import com.intellij.psi.PsiElement
import com.intellij.psi.util.PsiTreeUtil
import de.magynhard.crystal.psi.*
import javax.swing.JPanel
import javax.swing.JTree

/**
 * Type Hierarchy (`Ctrl+H`) provider for Crystal classes, structs, modules,
 * and enums.
 */
class CrystalTypeHierarchyProvider : HierarchyProvider {

    override fun getTarget(dataContext: DataContext): PsiElement? {
        val project = CommonDataKeys.PROJECT.getData(dataContext) ?: return null
        val editor = CommonDataKeys.EDITOR.getData(dataContext)
        val file = CommonDataKeys.PSI_FILE.getData(dataContext)
        if (editor != null && file != null) {
            val offset = editor.caretModel.offset
            val ref = file.findReferenceAt(offset)
            val resolved = ref?.resolve()
            if (CrystalHierarchyQuery.isHierarchyType(resolved)) {
                return resolved
            }
            val leaf = file.findElementAt(offset)
                ?: file.findElementAt((offset - 1).coerceAtLeast(0))
            val enclosing = findEnclosingHierarchyType(leaf)
            if (enclosing != null) return enclosing
        }
        val psiElement = CommonDataKeys.PSI_ELEMENT.getData(dataContext)
        if (CrystalHierarchyQuery.isHierarchyType(psiElement)) return psiElement
        return findEnclosingHierarchyType(psiElement)
    }

    override fun createHierarchyBrowser(target: PsiElement): HierarchyBrowser {
        return CrystalTypeHierarchyBrowser(target.project, target)
    }

    override fun browserActivated(hierarchyBrowser: HierarchyBrowser) {
        (hierarchyBrowser as? CrystalTypeHierarchyBrowser)
            ?.changeView(TypeHierarchyBrowserBase.getTypeHierarchyType())
    }

    private fun findEnclosingHierarchyType(element: PsiElement?): CrystalNamedElement? {
        if (element == null) return null
        return PsiTreeUtil.getParentOfType(
            element,
            CrystalClassDefinition::class.java,
            CrystalStructDefinition::class.java,
            CrystalModuleDefinition::class.java,
            CrystalEnumDefinition::class.java,
        )
    }
}

class CrystalTypeHierarchyBrowser(
    project: Project,
    element: PsiElement,
) : TypeHierarchyBrowserBase(project, element) {

    override fun isInterface(psiElement: PsiElement): Boolean = psiElement is CrystalModuleDefinition

    override fun createTrees(trees: MutableMap<in String, in JTree>) {
        createTreeAndSetupCommonActions(trees, "CrystalTypeHierarchyPopupMenu")
    }

    override fun createLegendPanel(): JPanel? = null

    override fun isApplicableElement(element: PsiElement): Boolean =
        CrystalHierarchyQuery.isHierarchyType(element)

    override fun getComparator(): Comparator<NodeDescriptor<*>>? =
        compareBy { it.toString() }

    override fun createHierarchyTreeStructure(type: String, psiElement: PsiElement): HierarchyTreeStructure? {
        val target = psiElement as? CrystalNamedElement ?: return null
        return when (type) {
            getSupertypesHierarchyType() -> CrystalSupertypesTreeStructure(myProject, target)
            getSubtypesHierarchyType() -> CrystalSubtypesTreeStructure(myProject, target)
            getTypeHierarchyType() -> CrystalTypeHierarchyTreeStructure(myProject, target)
            else -> null
        }
    }

    override fun getElementFromDescriptor(descriptor: HierarchyNodeDescriptor): PsiElement? =
        descriptor.psiElement

    override fun canBeDeleted(psiElement: PsiElement?): Boolean = false

    override fun getQualifiedName(psiElement: PsiElement?): String =
        psiElement?.let { CrystalHierarchyQuery.qualifiedName(it) }.orEmpty()
}

internal class CrystalHierarchyNodeDescriptor(
    project: Project,
    parentDescriptor: NodeDescriptor<*>?,
    element: PsiElement,
    isBase: Boolean,
) : HierarchyNodeDescriptor(project, parentDescriptor, element, isBase) {

    override fun update(): Boolean {
        val changed = super.update()
        val element = psiElement as? CrystalNamedElement ?: return true
        val oldText = myHighlightedText
        myHighlightedText = CompositeAppearance()
        val name = element.name ?: "<anonymous>"
        val qualified = CrystalHierarchyQuery.qualifiedName(element)
        val namespace = qualified?.substringBeforeLast("::", "")
        val nameAttrs = if (myIsBase) {
            com.intellij.ui.SimpleTextAttributes.REGULAR_BOLD_ATTRIBUTES
        } else {
            com.intellij.ui.SimpleTextAttributes.REGULAR_ATTRIBUTES
        }
        myHighlightedText.ending.addText(name, nameAttrs)
        if (!namespace.isNullOrEmpty()) {
            myHighlightedText.ending.addText(" ($namespace)", getPackageNameAttributes())
        }
        myName = myHighlightedText.text
        icon = when (element) {
            is CrystalModuleDefinition -> AllIcons.Nodes.Module
            is CrystalStructDefinition -> AllIcons.Nodes.Record
            is CrystalEnumDefinition -> AllIcons.Nodes.Enum
            else -> AllIcons.Nodes.Class
        }
        return changed || oldText != myHighlightedText
    }
}

internal class CrystalSupertypesTreeStructure(
    project: Project,
    target: CrystalNamedElement,
) : HierarchyTreeStructure(project, CrystalHierarchyNodeDescriptor(project, null, target, true)) {

    override fun buildChildren(descriptor: HierarchyNodeDescriptor): Array<Any> {
        val element = descriptor.psiElement as? CrystalNamedElement ?: return emptyArray()
        return CrystalHierarchyQuery.directSupertypes(element)
            .map { CrystalHierarchyNodeDescriptor(myProject, descriptor, it, false) }
            .toTypedArray()
    }
}

internal class CrystalSubtypesTreeStructure(
    project: Project,
    target: CrystalNamedElement,
) : HierarchyTreeStructure(project, CrystalHierarchyNodeDescriptor(project, null, target, true)) {

    override fun buildChildren(descriptor: HierarchyNodeDescriptor): Array<Any> {
        val element = descriptor.psiElement as? CrystalNamedElement ?: return emptyArray()
        return CrystalHierarchyQuery.directSubtypes(element)
            .map { CrystalHierarchyNodeDescriptor(myProject, descriptor, it, false) }
            .toTypedArray()
    }
}

internal class CrystalTypeHierarchyTreeStructure(
    project: Project,
    target: CrystalNamedElement,
) : HierarchyTreeStructure(project, buildBaseDescriptor(project, target)) {

    init {
        setBaseElement(myBaseDescriptor)
    }

    override fun buildChildren(descriptor: HierarchyNodeDescriptor): Array<Any> {
        val element = descriptor.psiElement as? CrystalNamedElement ?: return emptyArray()
        return CrystalHierarchyQuery.directSubtypes(element)
            .map { CrystalHierarchyNodeDescriptor(myProject, descriptor, it, false) }
            .toTypedArray()
    }

    companion object {
        private fun buildBaseDescriptor(project: Project, target: CrystalNamedElement): HierarchyNodeDescriptor {
            val chain = mutableListOf<CrystalNamedElement>()
            val visited = mutableSetOf<String>()
            var current: CrystalNamedElement? = target
            while (current != null) {
                val qn = CrystalHierarchyQuery.qualifiedName(current) ?: break
                if (!visited.add(qn)) break
                chain.add(current)
                current = CrystalHierarchyQuery.directSupertypes(current).firstOrNull()
            }
            var descriptor: HierarchyNodeDescriptor? = null
            for (item in chain.asReversed()) {
                descriptor = CrystalHierarchyNodeDescriptor(project, descriptor, item, item === target)
            }
            return descriptor ?: CrystalHierarchyNodeDescriptor(project, null, target, true)
        }
    }
}
