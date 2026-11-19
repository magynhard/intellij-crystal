package de.magynhard.crystal.analysis

import com.intellij.openapi.roots.ProjectFileIndex
import com.intellij.openapi.roots.ModuleRootModificationUtil
import com.intellij.openapi.roots.ModuleRootManager
import com.intellij.openapi.application.WriteAction
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import de.magynhard.crystal.stubs.CrystalIndexService
import com.intellij.psi.search.GlobalSearchScope

class CrystalHiddenDirectoryIndexTest : BasePlatformTestCase() {
    fun testHiddenDirectoriesAreExcludedAtEveryDepth() {
        val paths = listOf(".cache/direct.cr", "src/.cache/nested/deep.cr", "lib/shard/.generated/item.cr")
        val index = ProjectFileIndex.getInstance(project)
        for (path in paths) {
            val file = myFixture.addFileToProject(path, "class HiddenCacheEntry\nend").virtualFile
            assertTrue(path, index.isExcluded(file.parent))
            assertTrue(path, index.isExcluded(file))
            assertFalse(path, index.isInContent(file))
        }
        assertEmpty(CrystalIndexService.findTypes("HiddenCacheEntry", project, GlobalSearchScope.allScope(project)))
    }

    fun testVisibleDirectoriesAndIndividualDotfilesStayInContent() {
        val index = ProjectFileIndex.getInstance(project)
        for (path in listOf("src/cache/visible.cr", "src/version.1/item.cr", ".ameba.yml", "src/.hidden.cr")) {
            val file = myFixture.addFileToProject(path, "").virtualFile
            assertTrue(path, index.isInContent(file))
            assertFalse(path, index.isExcluded(file))
        }
    }

    fun testDirectoryCreatedAfterIndexInitializationIsExcluded() {
        val index = ProjectFileIndex.getInstance(project)
        val visible = myFixture.addFileToProject("src/main.cr", "").virtualFile
        assertTrue(index.isInContent(visible))
        val cached = myFixture.addFileToProject("src/generated/.new-cache/sub/file.cr", "").virtualFile
        assertTrue(index.isExcluded(cached))
    }

    fun testExplicitSourceRootDoesNotExposeHiddenSubtree() {
        val cached = myFixture.addFileToProject("src/.cache/generated/item.cr", "").virtualFile
        val source = myFixture.findFileInTempDir("src")
        WriteAction.run<RuntimeException> {
            ModuleRootModificationUtil.updateModel(module) { model ->
                model.contentEntries.single().addSourceFolder(source, false)
            }
        }
        assertTrue(ProjectFileIndex.getInstance(project).isExcluded(cached))
        assertTrue(ModuleRootManager.getInstance(module).sourceRoots.contains(source))
    }
}
