package de.magynhard.crystal.analysis

import com.intellij.openapi.vfs.VirtualFile
import com.intellij.platform.workspace.jps.entities.ContentRootEntity
import com.intellij.platform.workspace.jps.entities.SourceRootEntity
import com.intellij.platform.workspace.storage.EntityStorage
import com.intellij.workspaceModel.core.fileIndex.WorkspaceFileIndexContributor
import com.intellij.workspaceModel.core.fileIndex.WorkspaceFileSetExclusionCondition
import com.intellij.workspaceModel.core.fileIndex.WorkspaceFileSetRegistrar
import com.intellij.workspaceModel.core.fileIndex.DependencyDescription

/** Exclude before indexing/inspection traversal, without enumerating any directory contents. */
class CrystalHiddenDirectoryIndexContributor : WorkspaceFileIndexContributor<ContentRootEntity> {
    override val entityClass: Class<ContentRootEntity> = ContentRootEntity::class.java

    override fun registerFileSets(entity: ContentRootEntity, registrar: WorkspaceFileSetRegistrar, storage: EntityStorage) {
        registrar.registerExclusionCondition(entity.url, HiddenDirectory(entity.url.url), entity)
    }
}

/** A nested source file set otherwise shadows exclusions registered on its content root. */
class CrystalHiddenSourceDirectoryIndexContributor : WorkspaceFileIndexContributor<SourceRootEntity> {
    override val entityClass: Class<SourceRootEntity> = SourceRootEntity::class.java
    override val dependenciesOnOtherEntities = listOf(
        DependencyDescription.OnParent<SourceRootEntity, ContentRootEntity>(ContentRootEntity::class.java) {
            it.sourceRoots.asSequence()
        }
    )

    override fun registerFileSets(entity: SourceRootEntity, registrar: WorkspaceFileSetRegistrar, storage: EntityStorage) {
        registrar.registerExclusionCondition(entity.url, HiddenDirectory(entity.contentRoot.url.url), entity)
    }
}

private data class HiddenDirectory(val contentRootUrl: String) : WorkspaceFileSetExclusionCondition {
    override fun shouldExclude(file: VirtualFile): Boolean {
        var current: VirtualFile? = file
        while (current != null) {
            if (current.isDirectory && current.name.startsWith('.')) return true
            if (current.url == contentRootUrl) break
            current = current.parent
        }
        return false
    }
}
