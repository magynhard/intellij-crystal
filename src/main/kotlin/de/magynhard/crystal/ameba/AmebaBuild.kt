package de.magynhard.crystal.ameba

import com.intellij.codeInsight.daemon.DaemonCodeAnalyzer
import com.intellij.execution.configurations.GeneralCommandLine
import com.intellij.execution.process.CapturingProcessHandler
import com.intellij.notification.NotificationAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.progress.ProgressIndicator
import com.intellij.openapi.progress.Task
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Key
import com.intellij.openapi.vfs.VfsUtil
import de.magynhard.crystal.sdk.AmebaBinary
import de.magynhard.crystal.sdk.AmebaNotifications
import de.magynhard.crystal.sdk.CrystalSettings
import de.magynhard.crystal.sdk.CrystalShardManifest
import de.magynhard.crystal.sdk.CrystalShardsInstall
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Explicit opt-in `bin/ameba` build for projects declaring the Ameba
 * dev-dependency without a usable binary. Mirrors [CrystalShardsInstall]:
 * runs execute once per project as cancellable background tasks, only on
 * explicit user action (editor banner, project-open balloon) — never
 * silently. Success refreshes the project tree (banners re-evaluate).
 *
 * Command selection (`selectBuild`, pure and tested): `shards build ameba`
 * when the manifest declares an `ameba` target, otherwise the documented
 * `crystal build -o bin/ameba lib/ameba/bin/ameba.cr` equivalent.
 */
object AmebaBuild {

    data class BuildPlan(val executable: String, val args: List<String>)

    fun runBuild(project: Project, onComplete: ((Boolean) -> Unit)? = null) {
        if (project.isDisposed) {
            onComplete?.invoke(false)
            return
        }
        val running = synchronized(RUNNING_KEY) {
            project.getUserData(RUNNING_KEY) ?: AtomicBoolean(false).also { project.putUserData(RUNNING_KEY, it) }
        }
        if (!running.compareAndSet(false, true)) return
        object : Task.Backgroundable(project, "Building Ameba", true) {
            override fun run(indicator: ProgressIndicator) {
                var succeeded = false
                try {
                    succeeded = runBuildCommand(project, indicator)
                } finally {
                    running.set(false)
                    val finalSuccess = succeeded
                    ApplicationManager.getApplication().invokeLater {
                        if (!project.isDisposed) {
                            if (finalSuccess) {
                                DaemonCodeAnalyzer.getInstance(project).restart("Ameba built")
                            }
                            onComplete?.invoke(finalSuccess)
                        }
                    }
                }
            }
        }.queue()
    }

    /**
     * Selects the build command for [shardYmlText] (null when unreadable).
     * Null when no build is possible (no shards binary and no crystal path,
     * or `lib/ameba` sources absent for the direct crystal build).
     */
    fun selectBuild(
        shardYmlText: String?,
        shardsExecutable: String?,
        crystalPath: String,
        libAmebaMain: String
    ): BuildPlan? {
        val targets = shardYmlText?.let {
            try {
                CrystalShardManifest.parseTargetNames(it)
            } catch (_: Exception) {
                emptySet()
            }
        } ?: emptySet()
        if ("ameba" in targets && shardsExecutable != null) {
            return BuildPlan(shardsExecutable, listOf("build", "ameba"))
        }
        if (crystalPath.isNotBlank() && libAmebaMain.isNotBlank()) {
            return BuildPlan(crystalPath, listOf("build", "-o", "bin/ameba", libAmebaMain))
        }
        return null
    }

    /**
     * Whether a failed build may be fixed by updating the locked revision
     * (`shards update ameba`): offered for every shards-driven build failure
     * while the manifest declares an `ameba` dependency — a stale lock is the
     * prime suspect for any ameba-source compile failure, and matching the
     * output against known upstream breakages would go stale with the next
     * one. Never offered without a shards binary or without a declared
     * dependency (direct crystal builds have no lock to update).
     */
    fun updateOfferApplies(shardYmlText: String?, shardsAvailable: Boolean): Boolean {
        if (!shardsAvailable) return false
        val names = shardYmlText?.let {
            try {
                CrystalShardManifest.parse(it)?.dependencies?.map { dependency -> dependency.name }
            } catch (_: Exception) {
                null
            }
        } ?: return false
        return "ameba" in names
    }

    /**
     * Ensures the `bin/` output directory exists under [basePath] (pure
     * filesystem operation, tested). True when the directory exists
     * afterwards, false when it is missing and cannot be created.
     */
    internal fun ensureBinDir(basePath: String): Boolean {
        val bin = File(basePath, "bin")
        return try {
            if (bin.isDirectory) true else bin.mkdirs()
        } catch (_: Exception) {
            false
        }
    }

    private fun updateAndRebuildAction(): NotificationAction {
        return object : NotificationAction("Update Ameba and rebuild") {
            override fun actionPerformed(event: AnActionEvent, notification: com.intellij.notification.Notification) {
                val project = event.project ?: return
                notification.expire()
                CrystalShardsInstall.runUpdate(project, "ameba") {
                    runBuild(project)
                }
            }
        }
    }

    private fun runBuildCommand(project: Project, indicator: ProgressIndicator): Boolean {
        val basePath = project.basePath
        if (basePath == null) {
            AmebaNotifications.error(project, "Cannot build Ameba", "Project has no base path.")
            return false
        }
        val shardYml = try {
            File(basePath, "shard.yml").takeIf { it.isFile }?.readText()
        } catch (_: Exception) {
            null
        }
        val shards = CrystalShardsInstall.shardsExecutable(project)?.absolutePath
        val crystal = CrystalSettings.getInstance(project).getEffectiveCrystalPath()
        val libMain = File(basePath, "lib/ameba/bin/ameba.cr")
            .takeIf { it.isFile }?.absolutePath ?: ""
        val plan = selectBuild(shardYml, shards, crystal, libMain)
        if (plan == null) {
            AmebaNotifications.error(
                project,
                "Cannot build Ameba",
                "Neither 'shards' nor the Crystal compiler is available, or 'lib/ameba' is not installed."
            )
            return false
        }
        val commandLine = GeneralCommandLine(listOf(plan.executable) + plan.args)
            .withCharset(StandardCharsets.UTF_8)
            .withWorkDirectory(basePath)
        // Neither `shards build` nor the linker creates the output directory:
        // without `bin/` the build dies in ld (`cannot open output file`).
        // Creating it here covers both build plans on every shards version.
        if (!ensureBinDir(basePath)) {
            AmebaNotifications.error(project, "Cannot build Ameba", "Could not create the 'bin' directory.")
            return false
        }
        val result = try {
            CapturingProcessHandler(commandLine).runProcessWithProgressIndicator(indicator)
        } catch (_: Exception) {
            AmebaNotifications.error(project, "Cannot build Ameba", "Failed to start '${plan.executable}'.")
            return false
        }
        val succeeded = result.exitCode == 0
        ApplicationManager.getApplication().invokeLater {
            if (project.isDisposed) return@invokeLater
            VfsUtil.markDirtyAndRefresh(false, true, true, File(basePath))
            AmebaBinary.clearCache(project)
            if (succeeded) {
                AmebaNotifications.info(project, "Ameba built", "bin/ameba is ready for linting.")
            } else {
                val output = (result.stderr + result.stdout).trim().take(2000)
                val content = output.ifBlank { "Exit code ${result.exitCode}." }
                if (updateOfferApplies(shardYml, shards != null)) {
                    AmebaNotifications.error(
                        project,
                        "Building Ameba failed",
                        content,
                        "The locked revision may predate an upstream fix — updating pulls the " +
                            "newest matching revision, then rebuilds automatically.",
                        updateAndRebuildAction()
                    )
                } else {
                    AmebaNotifications.error(
                        project,
                        "Building Ameba failed",
                        content
                    )
                }
            }
        }
        return succeeded
    }

    private val RUNNING_KEY = Key.create<AtomicBoolean>("crystal.ameba.build.running")
}
