package de.magynhard.crystal.sdk

import com.intellij.codeInsight.daemon.DaemonCodeAnalyzer
import com.intellij.openapi.Disposable
import com.intellij.openapi.progress.ProcessCanceledException
import com.intellij.openapi.project.Project
import com.intellij.openapi.roots.ModuleRootEvent
import com.intellij.openapi.roots.ModuleRootListener
import com.intellij.openapi.util.Disposer
import com.intellij.openapi.util.Key
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.util.concurrency.AppExecutorUtil
import java.io.File
import java.util.concurrent.CancellationException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executor

/**
 * Resolves the Crystal standard library path by running `crystal env CRYSTAL_PATH`.
 * Returns the VirtualFile pointing to the stdlib src/ directory, or null if unavailable.
 *
 * The resolved path is cached project-scoped (via a `UserData` key on the
 * `Project` instance) so repeated calls — e.g. once per completion invocation
 * inside `require "..."` — do not spawn a `crystal env` subprocess each time.
 * The cache is invalidated lazily: a `null` result is never cached (so a
 * transient failure to run `crystal` is retried on the next call); a cached
 * `VirtualFile` that no longer exists is dropped. The cache is reset whenever
 * the user changes the Crystal SDK path in settings (via
 * [clearCachedStdlibPath]).
 */
object CrystalStdlibResolver {

    private val STDLIB_PATH_KEY = Key.create<VirtualFile>("crystal.stdlib.path.cache")
    private val DISCOVERY_STATE_KEY = Key.create<DiscoveryState>("crystal.stdlib.discovery.state")
    private val TEST_DISCOVERY_KEY = Key.create<DiscoveryOverride>("crystal.stdlib.test.discovery")
    private val TEST_VERSION_KEY = Key.create<VersionOverride>("crystal.stdlib.test.version")
    private val TEST_OVERRIDE_LOCK = Any()

    private class DiscoveryState(
        var generation: Long = 0,
        var inFlight: InFlightDiscovery? = null,
    )

    private class InFlightDiscovery(
        val generation: Long,
        val crystalPath: String,
        val override: DiscoveryOverride?,
        val future: CompletableFuture<VirtualFile?>,
    )

    private data class DiscoveryAttempt(
        val generation: Long,
        val crystalPath: String,
        val override: DiscoveryOverride?,
    )

    private class DiscoveryOverride(
        val callback: () -> VirtualFile?,
        val previous: DiscoveryOverride?,
        var active: Boolean = true,
    )

    private class VersionOverride(
        val callback: () -> String?,
        val previous: VersionOverride?,
        var active: Boolean = true,
    )

    internal fun cachedStdlibPath(project: Project): VirtualFile? = synchronized(TEST_OVERRIDE_LOCK) {
        val cached = project.getUserData(STDLIB_PATH_KEY) ?: return@synchronized null
        if (cached.isValid) return@synchronized cached
        project.putUserData(STDLIB_PATH_KEY, null)
        discoveryState(project).generation++
        null
    }

    fun resolveStdlibPath(project: Project): VirtualFile? {
        // Fast path: cached value, validated for existence.
        cachedStdlibPath(project)?.let { return it }

        val attempt = synchronized(TEST_OVERRIDE_LOCK) {
            DiscoveryAttempt(
                discoveryState(project).generation,
                CrystalSettings.getInstance(project).getEffectiveCrystalPath(),
                project.getUserData(TEST_DISCOVERY_KEY),
            )
        }
        attempt.override?.let { override ->
            val discovered = override.callback() ?: return null
            return publishDiscoveredStdlibPath(project, attempt, discovered)
        }

        val crystalEnv = runCrystalEnv(attempt.crystalPath) ?: return null

        val stdlibEntry = selectCrystalPathPreludeRoot(crystalEnv, File.pathSeparatorChar) { path ->
            File(path).isFile
        }
            ?: return null

        val stdlibDir = File(stdlibEntry)
        if (!stdlibDir.isDirectory) return null

        val resolved = LocalFileSystem.getInstance().findFileByPath(stdlibDir.absolutePath)
        return resolved?.let { publishDiscoveredStdlibPath(project, attempt, it) }
    }

    /**
     * Triggers a coalesced, cancellable background discovery of the Crystal stdlib
     * path without blocking the caller or running inside a read action.
     *
     * - Returns an already-completed future when the stdlib path is already cached.
     * - Coalesces concurrent requests sharing the same `(generation, crystalPath,
     *   override)` identity into a single discovery execution.
     * - Cancels and restarts cleanly when [clearCachedStdlibPath] invalidates an
     *   in-flight attempt (e.g. after an SDK change).
     * - Invokes [onPublished] only when a newly discovered root is published for a
     *   still-current attempt; stale, cancelled, disposed, null, and failed
     *   discoveries never overwrite a newer root.
     */
    internal fun scheduleBackgroundDiscovery(
        project: Project,
        executor: Executor = AppExecutorUtil.getAppExecutorService(),
        onPublished: (VirtualFile) -> Unit = { notifyStdlibPublished(project) },
    ): CompletableFuture<VirtualFile?> {
        val inFlight: InFlightDiscovery = synchronized(TEST_OVERRIDE_LOCK) {
            if (project.isDisposed) return CompletableFuture.completedFuture(null)
            cachedStdlibPath(project)?.let { return CompletableFuture.completedFuture(it) }
            val state = discoveryState(project)
            val crystalPath = CrystalSettings.getInstance(project).getEffectiveCrystalPath()
            val override = project.getUserData(TEST_DISCOVERY_KEY)
            val existing = state.inFlight
            if (
                existing != null &&
                !existing.future.isDone &&
                existing.generation == state.generation &&
                existing.crystalPath == crystalPath &&
                existing.override === override
            ) {
                return existing.future
            }
            existing?.future?.cancel(true)
            val future = CompletableFuture<VirtualFile?>()
            InFlightDiscovery(state.generation, crystalPath, override, future).also {
                state.inFlight = it
            }
        }

        try {
            executor.execute {
                var publishedRoot: VirtualFile? = null
                try {
                    if (inFlight.future.isCancelled || project.isDisposed || !isAttemptStillCurrent(project, inFlight)) {
                        inFlight.future.complete(null)
                        return@execute
                    }
                    val wasCached = cachedStdlibPath(project) != null
                    val resolved = resolveStdlibPath(project)
                    val stillCurrent =
                        !inFlight.future.isCancelled &&
                        !project.isDisposed &&
                        isAttemptStillCurrent(project, inFlight)
                    val result = if (stillCurrent) resolved else null
                    if (result != null && !wasCached) {
                        publishedRoot = result
                    }
                    synchronized(TEST_OVERRIDE_LOCK) {
                        val state = project.getUserData(DISCOVERY_STATE_KEY)
                        if (state?.inFlight === inFlight) {
                            state.inFlight = null
                        }
                    }
                    publishedRoot?.let { root ->
                        if (!project.isDisposed) {
                            try {
                                onPublished(root)
                            } catch (_: Throwable) {
                                // Never fail discovery publication because of a listener side effect.
                            }
                        }
                    }
                    inFlight.future.complete(result)
                } catch (cancelled: ProcessCanceledException) {
                    inFlight.future.cancel(false)
                    throw cancelled
                } catch (_: CancellationException) {
                    inFlight.future.cancel(false)
                } catch (_: Throwable) {
                    inFlight.future.complete(null)
                } finally {
                    synchronized(TEST_OVERRIDE_LOCK) {
                        val state = project.getUserData(DISCOVERY_STATE_KEY)
                        if (state?.inFlight === inFlight) {
                            state.inFlight = null
                        }
                    }
                }
            }
        } catch (_: Throwable) {
            synchronized(TEST_OVERRIDE_LOCK) {
                val state = project.getUserData(DISCOVERY_STATE_KEY)
                if (state?.inFlight === inFlight) {
                    state.inFlight = null
                }
            }
            inFlight.future.complete(null)
        }
        return inFlight.future
    }

    private fun isAttemptStillCurrent(project: Project, attempt: InFlightDiscovery): Boolean =
        synchronized(TEST_OVERRIDE_LOCK) {
            if (project.isDisposed) return@synchronized false
            val state = discoveryState(project)
            state.generation == attempt.generation &&
                project.getUserData(TEST_DISCOVERY_KEY) === attempt.override &&
                attempt.override?.active != false &&
                CrystalSettings.getInstance(project).getEffectiveCrystalPath() == attempt.crystalPath
        }

    private fun notifyStdlibPublished(project: Project) {
        if (project.isDisposed) return
        DaemonCodeAnalyzer.getInstance(project).restart("Crystal stdlib discovered")
    }

    /**
     * Clears the cached stdlib path. Call when the configured Crystal SDK
     * path changes (e.g. from `CrystalSettingsConfigurable.apply`), so the
     * next call to [resolveStdlibPath] re-runs `crystal env CRYSTAL_PATH`.
     */
    fun clearCachedStdlibPath(project: Project) {
        val cancelled: CompletableFuture<VirtualFile?>? = synchronized(TEST_OVERRIDE_LOCK) {
            project.putUserData(STDLIB_PATH_KEY, null)
            val state = discoveryState(project)
            state.generation++
            val previous = state.inFlight
            state.inFlight = null
            previous?.future
        }
        cancelled?.cancel(true)
    }

    internal fun publishStdlibPath(project: Project, root: VirtualFile): VirtualFile {
        synchronized(TEST_OVERRIDE_LOCK) {
            discoveryState(project).generation++
            project.putUserData(STDLIB_PATH_KEY, root)
        }
        return root
    }

    private fun publishDiscoveredStdlibPath(
        project: Project,
        attempt: DiscoveryAttempt,
        root: VirtualFile,
    ): VirtualFile? = synchronized(TEST_OVERRIDE_LOCK) {
        val state = discoveryState(project)
        if (
            project.isDisposed ||
            state.generation != attempt.generation ||
            project.getUserData(TEST_DISCOVERY_KEY) !== attempt.override ||
            attempt.override?.active == false ||
            CrystalSettings.getInstance(project).getEffectiveCrystalPath() != attempt.crystalPath
        ) {
            return@synchronized null
        }
        project.putUserData(STDLIB_PATH_KEY, root)
        root
    }

    internal fun installDiscoveryForTests(
        project: Project,
        parentDisposable: Disposable,
        discovery: () -> VirtualFile?,
    ) {
        val frame = synchronized(TEST_OVERRIDE_LOCK) {
            DiscoveryOverride(discovery, project.getUserData(TEST_DISCOVERY_KEY)).also {
                project.putUserData(TEST_DISCOVERY_KEY, it)
                val state = discoveryState(project)
                state.generation++
                state.inFlight?.future?.cancel(true)
                state.inFlight = null
            }
        }
        Disposer.register(parentDisposable) {
            synchronized(TEST_OVERRIDE_LOCK) {
                frame.active = false
                if (project.getUserData(TEST_DISCOVERY_KEY) === frame) {
                    project.putUserData(TEST_DISCOVERY_KEY, generateSequence(frame.previous) { it.previous }.firstOrNull { it.active })
                }
                val state = discoveryState(project)
                state.generation++
                state.inFlight?.future?.cancel(true)
                state.inFlight = null
            }
        }
    }

    internal fun installVersionForTests(
        project: Project,
        parentDisposable: Disposable,
        version: () -> String?,
    ) {
        val frame = synchronized(TEST_OVERRIDE_LOCK) {
            VersionOverride(version, project.getUserData(TEST_VERSION_KEY)).also {
                project.putUserData(TEST_VERSION_KEY, it)
            }
        }
        Disposer.register(parentDisposable) {
            synchronized(TEST_OVERRIDE_LOCK) {
                frame.active = false
                if (project.getUserData(TEST_VERSION_KEY) === frame) {
                    project.putUserData(TEST_VERSION_KEY, generateSequence(frame.previous) { it.previous }.firstOrNull { it.active })
                }
            }
        }
    }

    fun resolveCrystalVersion(project: Project): String? {
        synchronized(TEST_OVERRIDE_LOCK) { project.getUserData(TEST_VERSION_KEY)?.callback }?.let { return it() }
        val crystalPath = CrystalSettings.getInstance(project).getEffectiveCrystalPath()
        return runCrystalVersion(crystalPath)
    }

    private fun runCrystalVersion(crystalPath: String): String? {
        return try {
            val process = ProcessBuilder(crystalPath, "--version")
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().readText().trim()
            val exitCode = process.waitFor()
            if (exitCode == 0 && output.isNotBlank()) output else null
        } catch (_: Exception) {
            null
        }
    }

    private fun runCrystalEnv(crystalPath: String): String? {
        return try {
            val process = ProcessBuilder(crystalPath, "env", "CRYSTAL_PATH")
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().readText().trim()
            val exitCode = process.waitFor()
            if (exitCode == 0 && output.isNotBlank()) output else null
        } catch (_: Exception) {
            null
        }
    }

    internal fun parseAbsoluteCrystalPathCandidates(output: String, separator: Char): List<String> =
        output.split(separator)
            .asSequence()
            .map(String::trim)
            .filter(String::isNotEmpty)
            .filter(::isAbsoluteCrystalPathEntry)
            .toList()

    internal fun selectCrystalPathPreludeRoot(
        output: String,
        separator: Char,
        preludeExists: (String) -> Boolean,
    ): String? {
        for (candidate in parseAbsoluteCrystalPathCandidates(output, separator)) {
            for (root in listOf(candidate, appendPath(candidate, "src"))) {
                if (preludeExists(appendPath(root, "prelude.cr"))) return root
            }
        }
        return null
    }

    private fun discoveryState(project: Project): DiscoveryState {
        project.getUserData(DISCOVERY_STATE_KEY)?.let { return it }
        return DiscoveryState().also { state ->
            project.putUserData(DISCOVERY_STATE_KEY, state)
            project.messageBus.connect(project).subscribe(ModuleRootListener.TOPIC, object : ModuleRootListener {
                override fun rootsChanged(event: ModuleRootEvent) {
                    clearCachedStdlibPath(project)
                }
            })
        }
    }

    private fun isAbsoluteCrystalPathEntry(path: String): Boolean {
        if (path.startsWith('/')) return true
        if (WINDOWS_DRIVE_PATH.matches(path)) return true
        val normalized = path.replace('/', '\\')
        if (!normalized.startsWith("\\\\")) return false
        val parts = normalized.removePrefix("\\\\").split('\\').filter(String::isNotEmpty)
        if (parts.firstOrNull() == "?") {
            val extended = parts.drop(1)
            return WINDOWS_DRIVE_PATH.matches(extended.firstOrNull().orEmpty() + "\\") ||
                (extended.firstOrNull()?.equals("UNC", ignoreCase = true) == true && extended.size >= 3)
        }
        return parts.size >= 2
    }

    private fun appendPath(parent: String, child: String): String {
        val separator = if ('\\' in parent && '/' !in parent) '\\' else '/'
        return "${parent.trimEnd('/', '\\')}$separator$child"
    }

    private val WINDOWS_DRIVE_PATH = Regex("^[A-Za-z]:[\\\\/].*")
}
