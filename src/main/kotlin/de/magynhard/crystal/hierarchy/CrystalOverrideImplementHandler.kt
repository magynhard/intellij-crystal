package de.magynhard.crystal.hierarchy

import com.intellij.codeInsight.generation.ClassMember
import com.intellij.codeInsight.generation.MemberChooserObject
import com.intellij.codeInsight.generation.MemberChooserObjectBase
import com.intellij.codeInsight.generation.PsiElementMemberChooserObject
import com.intellij.icons.AllIcons
import com.intellij.ide.util.MemberChooser
import com.intellij.lang.LanguageCodeInsightActionHandler
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiDocumentManager
import com.intellij.psi.PsiFile
import com.intellij.psi.util.PsiTreeUtil
import de.magynhard.crystal.CrystalFile
import de.magynhard.crystal.intentions.lineIndent
import de.magynhard.crystal.psi.*

/**
 * Override Methods (`Ctrl+O`) handler for Crystal classes, structs, and modules.
 */
class CrystalOverrideMethodsHandler : CrystalOverrideImplementHandlerBase(onlyAbstract = false)

/**
 * Implement Methods (`Ctrl+I`) handler for Crystal `abstract def` declarations.
 */
class CrystalImplementMethodsHandler : CrystalOverrideImplementHandlerBase(onlyAbstract = true)

abstract class CrystalOverrideImplementHandlerBase(
    private val onlyAbstract: Boolean,
) : LanguageCodeInsightActionHandler {

    override fun isValidFor(editor: Editor, file: PsiFile): Boolean {
        if (file !is CrystalFile) return false
        return findEnclosingTargetType(editor, file) != null
    }

    override fun invoke(project: Project, editor: Editor, file: PsiFile) {
        val enclosingType = findEnclosingTargetType(editor, file) ?: return
        val candidates = CrystalHierarchyQuery.collectOverridableOrImplementableMethods(enclosingType, onlyAbstract)
        if (candidates.isEmpty()) return

        val selected = if (ApplicationManager.getApplication().isUnitTestMode) {
            candidates
        } else {
            val members = candidates.map(::CrystalMethodMember).toTypedArray()
            val title = if (onlyAbstract) "Select Methods to Implement" else "Select Methods to Override"
            val chooser = MemberChooser(members, false, true, project)
            chooser.title = title
            chooser.setCopyJavadocVisible(false)
            if (!chooser.showAndGet()) return
            chooser.selectedElements.orEmpty().map { it.method }
        }

        if (selected.isEmpty()) return
        insertMethodStubs(project, enclosingType, selected, onlyAbstract)
    }

    override fun startInWriteAction(): Boolean = false

    private fun findEnclosingTargetType(editor: Editor, file: PsiFile): CrystalNamedElement? {
        val offset = editor.caretModel.offset
        val leaf = file.findElementAt(offset) ?: file.findElementAt((offset - 1).coerceAtLeast(0)) ?: return null
        return PsiTreeUtil.getParentOfType(
            leaf,
            CrystalClassDefinition::class.java,
            CrystalStructDefinition::class.java,
            CrystalModuleDefinition::class.java,
        )
    }

    companion object {
        internal fun generateMethodStub(
            method: CrystalMethodDefinition,
            memberIndent: String,
            isAbstractImpl: Boolean,
        ): String {
            val isSelf = CrystalPsiUtils.isSelfMethod(method)
            val name = method.name ?: "method"
            val paramsText = method.parameterList?.text?.trim()
            val returnType = method.typeReference?.text?.trim()
            val header = buildString {
                append("${memberIndent}def ")
                if (isSelf) append("self.")
                append(name)
                if (!paramsText.isNullOrEmpty()) append("($paramsText)")
                if (!returnType.isNullOrEmpty()) append(" : $returnType")
            }
            val body = if (isAbstractImpl) {
                "$memberIndent  # TODO: implement"
            } else {
                "$memberIndent  super"
            }
            return "$header\n$body\n${memberIndent}end"
        }

        internal fun insertMethodStubs(
            project: Project,
            enclosingType: CrystalNamedElement,
            methods: List<CrystalMethodDefinition>,
            isAbstractImpl: Boolean,
        ) {
            val file = enclosingType.containingFile ?: return
            val document = PsiDocumentManager.getInstance(project).getDocument(file) ?: return
            val endToken = enclosingType.node.lastChildNode ?: return
            val insertOffset = endToken.startOffset
            val typeIndent = lineIndent(document.charsSequence, enclosingType.textRange.startOffset)
            val memberIndent = "$typeIndent  "
            val stubs = methods.joinToString("\n\n") { generateMethodStub(it, memberIndent, isAbstractImpl) }

            val textBefore = document.charsSequence.subSequence(0, insertOffset).toString()
            val headerLineEnd = textBefore.indexOf('\n', enclosingType.textRange.startOffset).let {
                if (it < 0) insertOffset else it
            }
            val bodyBeforeEnd = textBefore.substring(headerLineEnd, insertOffset)
            val hasBodyContent = bodyBeforeEnd.isNotBlank()

            WriteCommandAction.runWriteCommandAction(
                project,
                if (isAbstractImpl) "Implement Methods" else "Override Methods",
                null,
                {
                    if (!hasBodyContent) {
                        document.replaceString(headerLineEnd, insertOffset, "\n$stubs\n$typeIndent")
                    } else {
                        val lastNonWs = textBefore.indexOfLast { !it.isWhitespace() }
                        val replaceFrom = (lastNonWs + 1).coerceAtLeast(headerLineEnd)
                        document.replaceString(replaceFrom, insertOffset, "\n\n$stubs\n$typeIndent")
                    }
                    PsiDocumentManager.getInstance(project).commitDocument(document)
                }
            )
        }
    }
}

private class CrystalMethodMember(
    val method: CrystalMethodDefinition,
) : PsiElementMemberChooserObject(
    method,
    formatDisplayText(method),
    AllIcons.Nodes.Method,
), ClassMember {

    override fun getParentNodeDelegate(): MemberChooserObject {
        val ownerName = method.stub?.ownerQualifiedName
            ?: CrystalPsiUtils.methodOwnerQualifiedName(method)
            ?: "Unknown"
        return MemberChooserObjectBase(ownerName, AllIcons.Nodes.Class)
    }

    companion object {
        private fun formatDisplayText(method: CrystalMethodDefinition): String {
            val prefix = if (CrystalPsiUtils.isSelfMethod(method)) "self." else ""
            val params = method.parameterList?.text?.trim().orEmpty()
            val ret = method.typeReference?.text?.trim()?.let { " : $it" }.orEmpty()
            return if (params.isNotEmpty()) "$prefix${method.name}($params)$ret" else "$prefix${method.name}$ret"
        }
    }
}
