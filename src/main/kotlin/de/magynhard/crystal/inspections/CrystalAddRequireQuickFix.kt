package de.magynhard.crystal.inspections

import com.intellij.codeInspection.LocalQuickFix
import com.intellij.codeInspection.ProblemDescriptor
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.PsiDocumentManager
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.search.GlobalSearchScope
import com.intellij.psi.util.PsiTreeUtil
import de.magynhard.crystal.analysis.CrystalRequireCollector
import de.magynhard.crystal.analysis.CrystalRequireGraphService
import de.magynhard.crystal.psi.CrystalNamespaceAccess
import de.magynhard.crystal.psi.CrystalPsiUtils
import de.magynhard.crystal.psi.CrystalRequireStatement
import de.magynhard.crystal.psi.CrystalTypePath
import de.magynhard.crystal.sdk.CrystalStdlibResolver
import de.magynhard.crystal.stubs.CrystalIndexService
import java.nio.file.Paths

/**
 * Resolves Crystal `require "..."` paths for indexed declarations that are
 * currently outside the file's require closure. Uses StubIndex exclusively
 * (never scans project files via `FileTypeIndex`).
 */
internal object CrystalAutoRequireResolver {

    private const val MAX_SUGGESTIONS = 5

    fun findRequirePaths(
        name: String,
        isConstant: Boolean,
        context: PsiElement,
    ): List<String> {
        val containingFile = context.containingFile ?: return emptyList()
        val currentVFile = containingFile.virtualFile ?: return emptyList()
        val project = context.project
        val scope = GlobalSearchScope.allScope(project)

        val effectiveFiles = try {
            CrystalRequireGraphService.getInstance(project).effectiveSources(context).files
        } catch (_: Throwable) {
            emptySet()
        }

        val qualifiedHint = extractQualifiedHint(context, name)
        val declarations = collectIndexedDeclarations(name, isConstant, project, scope)
        if (declarations.isEmpty()) return emptyList()

        val matchingQualified = if (qualifiedHint != null && qualifiedHint.contains("::")) {
            declarations.filter { decl ->
                val qn = CrystalPsiUtils.stubAwareQualifiedName(decl)
                    ?: CrystalPsiUtils.buildQualifiedName(decl)
                qn == qualifiedHint || qn?.endsWith("::$qualifiedHint") == true
            }
        } else {
            emptyList()
        }
        val selected = matchingQualified.ifEmpty { declarations }

        val stdlibRoot = CrystalStdlibResolver.cachedStdlibPath(project)
        val projectBasePath = project.basePath?.trimEnd('/')

        val candidates = linkedSetOf<String>()
        for (decl in selected) {
            val targetVFile = decl.containingFile?.virtualFile ?: continue
            if (targetVFile == currentVFile) continue
            if (targetVFile in effectiveFiles) continue
            val requirePath = computeRequirePath(
                targetFile = targetVFile,
                currentFile = currentVFile,
                stdlibRoot = stdlibRoot,
                projectBasePath = projectBasePath,
            ) ?: continue
            candidates.add(requirePath)
        }

        return candidates
            .sortedWith(
                compareBy<String>(
                    { it.startsWith("./") || it.startsWith("../") },
                    { it.count { ch -> ch == '/' } },
                    { it.length },
                    { it },
                )
            )
            .take(MAX_SUGGESTIONS)
    }

    private fun extractQualifiedHint(context: PsiElement, fallbackName: String): String? {
        val typePath = context as? CrystalTypePath
            ?: PsiTreeUtil.getParentOfType(context, CrystalTypePath::class.java, false)
        if (typePath != null) {
            return typePath.text.filterNot(Char::isWhitespace).removePrefix("::")
        }
        val ns = context as? CrystalNamespaceAccess
            ?: PsiTreeUtil.getParentOfType(context, CrystalNamespaceAccess::class.java, false)
        if (ns != null) {
            return ns.text.filterNot(Char::isWhitespace).removePrefix("::")
        }
        return fallbackName
    }

    private fun collectIndexedDeclarations(
        name: String,
        isConstant: Boolean,
        project: Project,
        scope: GlobalSearchScope,
    ): List<PsiElement> {
        val results = mutableListOf<PsiElement>()
        if (isConstant) {
            results.addAll(CrystalIndexService.findTypes(name, project, scope))
            results.addAll(CrystalIndexService.findRecords(name, project, scope))
            results.addAll(CrystalIndexService.findAliases(name, project, scope))
            results.addAll(CrystalIndexService.findConstants(name, project, scope))
            results.addAll(CrystalIndexService.findLibs(name, project, scope))
            results.addAll(CrystalIndexService.findAnnotations(name, project, scope))
        } else {
            results.addAll(CrystalIndexService.findTopLevelMethods(name, project, scope))
            results.addAll(CrystalIndexService.findMacros(name, project, scope))
        }
        return results
    }

    internal fun computeRequirePath(
        targetFile: VirtualFile,
        currentFile: VirtualFile,
        stdlibRoot: VirtualFile?,
        projectBasePath: String?,
    ): String? {
        if (targetFile.extension != "cr") return null
        val targetPath = targetFile.path

        // 1. Crystal stdlib file
        if (stdlibRoot != null) {
            val stdlibPrefix = stdlibRoot.path.trimEnd('/') + "/"
            if (targetPath.startsWith(stdlibPrefix)) {
                val rel = targetPath.removePrefix(stdlibPrefix).removeSuffix(".cr")
                if (rel.isEmpty() || rel == "prelude") return null
                // Prefer top-level stdlib entry point (e.g. `json` for `json/any.cr`)
                // when the top-level file exists and pulls in the subdirectory.
                val firstSegment = rel.substringBefore('/')
                if (rel.contains('/') && stdlibEntryRequiresSubdir(stdlibRoot, firstSegment)) {
                    return firstSegment
                }
                return rel
            }
        }

        // 2. Installed shard under `<project>/lib/<shard>/src/...`
        val shardPath = extractShardRequirePath(targetPath, projectBasePath)
        if (shardPath != null) return shardPath

        // 3. Relative path within the project / same filesystem hierarchy
        val currentDir = currentFile.parent ?: return null
        return computeRelativeRequirePath(currentDir.path, targetPath)
    }

    private fun stdlibEntryRequiresSubdir(stdlibRoot: VirtualFile, entryName: String): Boolean {
        val entryFile = stdlibRoot.findChild("$entryName.cr") ?: return false
        return try {
            val content = String(entryFile.contentsToByteArray(), Charsets.UTF_8)
            content.contains("require \"./$entryName/") || content.contains("require \"./$entryName\"")
        } catch (_: Throwable) {
            false
        }
    }

    internal fun extractShardRequirePath(targetPath: String, projectBasePath: String?): String? {
        val normalizedBase = projectBasePath?.trimEnd('/')
        val relToLib = when {
            normalizedBase != null && targetPath.startsWith("$normalizedBase/lib/") ->
                targetPath.removePrefix("$normalizedBase/lib/")
            else -> {
                val marker = "/lib/"
                val idx = targetPath.indexOf(marker)
                if (idx >= 0) targetPath.substring(idx + marker.length) else return null
            }
        }
        val parts = relToLib.split('/')
        if (parts.size < 3 || parts[1] != "src") return null
        val shardName = parts[0]
        val insideSrc = parts.drop(2).joinToString("/").removeSuffix(".cr")
        if (insideSrc.isEmpty()) return null
        return if (insideSrc == shardName) shardName else insideSrc
    }

    internal fun computeRelativeRequirePath(fromDirPath: String, targetFilePath: String): String? {
        return try {
            val from = Paths.get(fromDirPath).normalize()
            val target = Paths.get(targetFilePath).normalize()
            if (from.root != target.root) return null
            val rel = from.relativize(target).toString().replace('\\', '/').removeSuffix(".cr")
            if (rel.isEmpty()) return null
            if (rel.startsWith("../") || rel.startsWith("./")) rel else "./$rel"
        } catch (_: Throwable) {
            null
        }
    }
}

/**
 * Pure insertion offset and text calculation for adding `require "<path>"` to a
 * Crystal file. Inserts directly after the last top-level `require` when one
 * exists, or after leading shebang/header comments otherwise.
 */
internal fun computeRequireInsertion(
    text: String,
    requirePath: String,
    lastTopLevelRequireEndOffset: Int?,
): Pair<Int, String> {
    val line = "require \"$requirePath\""
    if (lastTopLevelRequireEndOffset != null && lastTopLevelRequireEndOffset in 0..text.length) {
        return lastTopLevelRequireEndOffset to "\n$line"
    }
    var offset = 0
    val len = text.length
    while (offset < len) {
        val lineEnd = text.indexOf('\n', offset).let { if (it < 0) len else it }
        val currentLine = text.substring(offset, lineEnd).trim()
        if (currentLine.isEmpty() || currentLine.startsWith("#")) {
            offset = if (lineEnd < len) lineEnd + 1 else len
        } else {
            break
        }
    }
    val prefix = if (offset > 0 && text[offset - 1] != '\n') "\n" else ""
    val suffix = when {
        offset >= len -> "\n"
        text[offset] == '\n' -> "\n"
        else -> "\n\n"
    }
    return offset to "$prefix$line$suffix"
}

/**
 * Local quick fix inserting a missing `require "<path>"` into the current file.
 */
class CrystalAddRequireQuickFix(
    val requirePath: String,
) : LocalQuickFix {

    override fun getName(): String = "Add require \"$requirePath\""

    override fun getFamilyName(): String = "Add missing require"

    override fun applyFix(project: Project, descriptor: ProblemDescriptor) {
        val file = descriptor.psiElement?.containingFile ?: return
        applyToFile(project, file)
    }

    internal fun applyToFile(project: Project, file: PsiFile) {
        val document = PsiDocumentManager.getInstance(project).getDocument(file) ?: return
        val topLevelRequires = findTopLevelRequires(file)
        if (topLevelRequires.any { CrystalRequireCollector.extractStaticPath(it) == requirePath }) {
            return
        }
        val lastRequireEnd = topLevelRequires.maxOfOrNull { it.textRange.endOffset }
        val (offset, insertion) = computeRequireInsertion(document.text, requirePath, lastRequireEnd)
        document.insertString(offset, insertion)
        PsiDocumentManager.getInstance(project).commitDocument(document)
    }

    private fun findTopLevelRequires(file: PsiFile): List<CrystalRequireStatement> {
        return PsiTreeUtil.findChildrenOfType(file, CrystalRequireStatement::class.java)
            .filter { req ->
                CrystalPsiUtils.getEnclosingType(req) == null &&
                    PsiTreeUtil.getParentOfType(req, de.magynhard.crystal.psi.CrystalMethodDefinition::class.java) == null &&
                    PsiTreeUtil.getParentOfType(req, de.magynhard.crystal.psi.CrystalBlock::class.java) == null
            }
            .sortedBy { it.textRange.startOffset }
    }
}
