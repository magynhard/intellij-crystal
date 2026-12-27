package de.magynhard.crystal.sdk

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.util.SystemInfo
import com.intellij.openapi.util.io.FileUtil
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.openapi.vfs.VfsUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import java.io.File

class AmebaLsBinaryTest : BasePlatformTestCase() {

    private lateinit var tempDir: File
    private var savedLsPath = ""
    private var savedEnabled = true
    private var savedConfig = ""

    override fun setUp() {
        super.setUp()
        val state = CrystalSettings.getInstance(project).state
        savedLsPath = state.amebaLsPath
        savedEnabled = state.amebaEnabled
        savedConfig = state.amebaConfigPath
        state.amebaLsPath = ""
        state.amebaConfigPath = ""
        tempDir = FileUtil.createTempDirectory("ameba-ls-binary", null)
        AmebaLsBinary.clearCache(project)
    }

    override fun tearDown() {
        try {
            val state = CrystalSettings.getInstance(project).state
            state.amebaLsPath = savedLsPath
            state.amebaEnabled = savedEnabled
            state.amebaConfigPath = savedConfig
            AmebaLsBinary.clearCache(project)
            FileUtil.delete(tempDir)
            deleteProjectBin()
        } finally {
            super.tearDown()
        }
    }

    fun testManualPathWinsOverProjectSystemAndManaged() {
        val manual = touchExecutable("manual-ameba-ls")
        val system = touchExecutable("system-ameba-ls")
        val managed = touchExecutable("managed-ameba-ls")
        writeProjectExecutable("bin/ameba-ls")
        CrystalSettings.getInstance(project).state.amebaLsPath = manual.absolutePath
        AmebaLsBinary.clearCache(project)

        val resolved = AmebaLsBinary.resolve(
            project,
            detectSystem = { system.absolutePath },
            findManaged = { managed.absolutePath },
            validator = { "0.2.1" }
        )
        assertNotNull(resolved)
        assertEquals(manual.absolutePath, resolved!!.path)
        assertEquals(AmebaLsBinary.Source.SETTINGS, resolved.source)
    }

    fun testBrokenManualPathFailsClosedWithoutFallback() {
        val system = touchExecutable("system-ameba-ls")
        CrystalSettings.getInstance(project).state.amebaLsPath = "/nonexistent/ameba-ls"
        AmebaLsBinary.clearCache(project)

        val resolved = AmebaLsBinary.resolve(
            project,
            detectSystem = { system.absolutePath },
            findManaged = { null },
            validator = { path -> if (path == system.absolutePath) "0.2.1" else null }
        )
        assertNull(resolved)
    }

    fun testResolutionOrderProjectThenSystemThenManaged() {
        if (SystemInfo.isWindows) return
        val local = writeProjectExecutable("bin/ameba-ls")
        val system = touchExecutable("system-ameba-ls")
        val managed = touchExecutable("managed-ameba-ls")
        AmebaLsBinary.clearCache(project)

        val fromProject = AmebaLsBinary.resolve(
            project,
            detectSystem = { system.absolutePath },
            findManaged = { managed.absolutePath },
            validator = { "0.2.1" }
        )
        assertEquals(local.absolutePath, fromProject?.path)
        assertEquals(AmebaLsBinary.Source.PROJECT, fromProject?.source)

        deleteProjectBin()
        AmebaLsBinary.clearCache(project)
        val fromSystem = AmebaLsBinary.resolve(
            project,
            detectSystem = { system.absolutePath },
            findManaged = { managed.absolutePath },
            validator = { "0.2.1" }
        )
        assertEquals(system.absolutePath, fromSystem?.path)
        assertEquals(AmebaLsBinary.Source.SYSTEM, fromSystem?.source)

        AmebaLsBinary.clearCache(project)
        val fromManaged = AmebaLsBinary.resolve(
            project,
            detectSystem = { null },
            findManaged = { managed.absolutePath },
            validator = { "0.2.1" }
        )
        assertEquals(managed.absolutePath, fromManaged?.path)
        assertEquals(AmebaLsBinary.Source.MANAGED, fromManaged?.source)
    }

    fun testOldSystemBinaryFallsThroughToValidManaged() {
        val system = touchExecutable("old-system-ameba-ls")
        val managed = touchExecutable("managed-ameba-ls")
        AmebaLsBinary.clearCache(project)

        val validator: (String) -> String? = { path ->
            when (path) {
                system.absolutePath -> "0.2.0"
                managed.absolutePath -> "0.2.1"
                else -> null
            }
        }
        val resolved = AmebaLsBinary.resolve(
            project,
            detectSystem = { system.absolutePath },
            findManaged = { managed.absolutePath },
            validator = validator
        )
        assertEquals(AmebaLsBinary.Source.MANAGED, resolved?.source)
        assertEquals(managed.absolutePath, resolved?.path)
        assertNull(
            AmebaLsBinary.versionProblem(
                project,
                detectSystem = { system.absolutePath },
                findManaged = { managed.absolutePath },
                validator = validator
            )
        )
    }

    fun testOldManualBinaryReportsTooOldProblem() {
        val manual = touchExecutable("old-manual-ameba-ls")
        CrystalSettings.getInstance(project).state.amebaLsPath = manual.absolutePath
        AmebaLsBinary.clearCache(project)

        val validator: (String) -> String? = { "0.2.0" }
        assertNull(
            AmebaLsBinary.resolve(project, detectSystem = { null }, findManaged = { null }, validator = validator)
        )
        val problem = AmebaLsBinary.versionProblem(
            project,
            detectSystem = { null },
            findManaged = { null },
            validator = validator
        )
        assertTrue(problem is AmebaLsBinary.VersionProblem.TooOld)
        assertEquals("0.2.0", (problem as AmebaLsBinary.VersionProblem.TooOld).version)
    }

    fun testDetectCandidateFallsBackToManagedDownload() {
        if (SystemInfo.isWindows) return
        val local = writeProjectExecutable("bin/ameba-ls")
        val system = touchExecutable("system-ameba-ls")
        val managed = touchExecutable("managed-ameba-ls")

        assertEquals(
            local.absolutePath to AmebaLsBinary.Source.PROJECT,
            AmebaLsBinary.detectCandidate(project, { system.absolutePath }, { managed.absolutePath })
        )

        deleteProjectBin()
        assertEquals(
            system.absolutePath to AmebaLsBinary.Source.SYSTEM,
            AmebaLsBinary.detectCandidate(project, { system.absolutePath }, { managed.absolutePath })
        )
        assertEquals(
            managed.absolutePath to AmebaLsBinary.Source.MANAGED,
            AmebaLsBinary.detectCandidate(project, { null }, { managed.absolutePath })
        )
        assertNull(AmebaLsBinary.detectCandidate(project, { null }, { null }))
    }

    private fun touchExecutable(name: String): File {
        return File(tempDir, name).apply {
            writeText("#!/bin/sh\necho 0.2.1\n")
            assertTrue(setExecutable(true))
        }
    }

    private fun writeProjectExecutable(relPath: String): File {
        val base = requireNotNull(project.basePath)
        ApplicationManager.getApplication().runWriteAction {
            val parent = VfsUtil.createDirectories("$base/${relPath.substringBeforeLast('/')}")
            val file = parent.findChild(relPath.substringAfterLast('/'))
                ?: parent.createChildData(this, relPath.substringAfterLast('/'))
            VfsUtil.saveText(file, "#!/bin/sh\necho 0.2.1\n")
        }
        return File(base, relPath).apply { assertTrue(setExecutable(true)) }
    }

    private fun deleteProjectBin() {
        val base = project.basePath ?: return
        ApplicationManager.getApplication().runWriteAction {
            LocalFileSystem.getInstance().findFileByPath("$base/bin")?.delete(this@AmebaLsBinaryTest)
        }
    }
}
