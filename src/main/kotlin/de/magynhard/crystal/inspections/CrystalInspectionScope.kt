package de.magynhard.crystal.inspections

import com.intellij.injected.editor.VirtualFileWindow
import com.intellij.lang.injection.InjectedLanguageManager
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.roots.ProjectFileIndex
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.openapi.vfs.VfsUtil
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.PsiFile
import de.magynhard.crystal.ecr.EmbeddedCrystalFile
import de.magynhard.crystal.ecr.EmbeddedCrystalFileType
import de.magynhard.crystal.ecr.psi.CrystalEcrEcrBody

/**
 * Project-source gate for inspections.
 *
 * Dependency sources under the project's shards-managed `lib/` directory
 * provide completion and navigation knowledge but carry no inspection
 * diagnostics — the RubyMine node_modules convention. The check is purely
 * path-based so it behaves identically whether or not `lib/` is indexed
 * as project content or library roots; index-based files (stdlib) are
 * excluded through the project file index. Non-ECR injected Crystal
 * fragments (such as `<<-CRYSTAL` heredocs and `# language=crystal` string
 * literals) are excluded because they are embedded documentation or test
 * snippets rather than compilation units, whereas ECR template injections
 * follow their host `.ecr` file's project-source status. Non-physical and
 * location-less non-injected files keep their existing behavior so in-memory
 * editors and test fixtures are unaffected.
 */
internal object CrystalInspectionScope {

    fun isProjectSource(file: PsiFile): Boolean {
        val project = file.project
        val injectionManager = InjectedLanguageManager.getInstance(project)
        if (isInjectedCrystalFile(file, injectionManager)) {
            if (!isEcrInjection(file, injectionManager)) return false
            val topLevelFile = injectionManager.getTopLevelFile(file)
            if (topLevelFile != null &&
                topLevelFile !== file &&
                !isInjectedCrystalFile(topLevelFile, injectionManager)
            ) {
                return isProjectSource(topLevelFile)
            }
            return true
        }
        if (!file.isPhysical) return true
        val virtualFile = file.virtualFile ?: return true
        return isProjectSource(project, virtualFile)
    }

    fun isProjectSource(project: Project, virtualFile: VirtualFile): Boolean {
        if (isUnderShardLibDir(project, virtualFile)) return false
        val index = ProjectFileIndex.getInstance(project)
        return !index.isExcluded(virtualFile) && !index.isInLibrary(virtualFile)
    }

    fun isNonEcrInjectedFragment(file: PsiFile): Boolean {
        val injectionManager = InjectedLanguageManager.getInstance(file.project)
        return isInjectedCrystalFile(file, injectionManager) && !isEcrInjection(file, injectionManager)
    }

    private fun isInjectedCrystalFile(
        file: PsiFile,
        injectionManager: InjectedLanguageManager,
    ): Boolean = injectionManager.isInjectedFragment(file) || file.virtualFile is VirtualFileWindow

    private fun isEcrInjection(
        file: PsiFile,
        injectionManager: InjectedLanguageManager,
    ): Boolean {
        val host = injectionManager.getInjectionHost(file) ?: file.context
        if (host != null) {
            return host is CrystalEcrEcrBody && host.isValid
        }
        val topLevelFile = injectionManager.getTopLevelFile(file)
        if (topLevelFile != null && topLevelFile !== file) {
            if (topLevelFile is EmbeddedCrystalFile || topLevelFile.fileType == EmbeddedCrystalFileType) {
                return true
            }
        }
        val window = file.virtualFile as? VirtualFileWindow ?: return false
        val hostFile = FileDocumentManager.getInstance().getFile(window.documentWindow.delegate) ?: return false
        return hostFile.fileType == EmbeddedCrystalFileType
    }

    private fun isUnderShardLibDir(project: Project, file: VirtualFile): Boolean {
        val basePath = project.basePath ?: return false
        val baseDir = LocalFileSystem.getInstance().findFileByPath(basePath) ?: return false
        if (baseDir.findChild("shard.yml") == null) return false
        val libDir = baseDir.findChild("lib") ?: return false
        return VfsUtil.isAncestor(libDir, file, false)
    }
}
