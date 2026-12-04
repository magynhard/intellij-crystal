package de.magynhard.crystal.sdk

import com.intellij.openapi.util.Disposer
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import com.intellij.util.concurrency.AppExecutorUtil
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CountDownLatch
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit

class CrystalStdlibResolverTest : BasePlatformTestCase() {


    override fun setUp() {
        super.setUp()
        de.magynhard.crystal.CrystalTestVfsRoots.ensureStdlibRootAllowed()
        val prelude = myFixture.addFileToProject("fixture-stdlib/prelude.cr", "").virtualFile
        myFixture.addFileToProject("fixture-stdlib/string.cr", "class String; end")
        val root = requireNotNull(prelude.parent)
        CrystalStdlibResolver.installDiscoveryForTests(project, testRootDisposable) { root }
        CrystalStdlibResolver.installVersionForTests(project, testRootDisposable) { "Crystal 1.20.0" }
        CrystalStdlibResolver.clearCachedStdlibPath(project)
    }

    fun testResolveStdlibPath() {
        val path = CrystalStdlibResolver.resolveStdlibPath(project)
        assertNotNull("Should resolve the injected stdlib path", path)
        assertTrue("Stdlib path should be a directory", path!!.isDirectory)
        assertTrue("Stdlib path should contain .cr files", path.children.any { it.extension == "cr" })
    }

    fun testResolveCrystalVersion() {
        val version = CrystalStdlibResolver.resolveCrystalVersion(project)
        assertNotNull("Should resolve Crystal version when Crystal is installed", version)
        assertTrue("Version should contain 'Crystal'", version!!.contains("Crystal"))
    }

    fun testIsCrystalProject() {
        // Test with shard.yml
        myFixture.addFileToProject("shard.yml", "name: test")
        val stdlibRoot = CrystalStdlibResolver.resolveStdlibPath(project)
        assertNotNull("Should resolve stdlib for Crystal project", stdlibRoot)
    }

    fun testDiscoveryOverridesSkipDisposedFramesDuringOutOfOrderDisposal() {
        val outer = Disposer.newDisposable()
        val middle = Disposer.newDisposable()
        val inner = Disposer.newDisposable()
        val roots = listOf("outer", "middle", "inner").associateWith {
            myFixture.addFileToProject("overrides/$it/prelude.cr", "").virtualFile.parent
        }
        CrystalStdlibResolver.clearCachedStdlibPath(project)
        CrystalStdlibResolver.installDiscoveryForTests(project, outer) { roots.getValue("outer") }
        CrystalStdlibResolver.installDiscoveryForTests(project, middle) { roots.getValue("middle") }
        CrystalStdlibResolver.installDiscoveryForTests(project, inner) { roots.getValue("inner") }

        CrystalStdlibResolver.clearCachedStdlibPath(project)
        assertSame(roots.getValue("inner"), CrystalStdlibResolver.resolveStdlibPath(project))
        Disposer.dispose(middle)
        CrystalStdlibResolver.clearCachedStdlibPath(project)
        assertSame(roots.getValue("inner"), CrystalStdlibResolver.resolveStdlibPath(project))
        Disposer.dispose(inner)
        CrystalStdlibResolver.clearCachedStdlibPath(project)
        assertSame(roots.getValue("outer"), CrystalStdlibResolver.resolveStdlibPath(project))

        Disposer.dispose(outer)
    }

    fun testVersionOverridesSkipDisposedFramesDuringOutOfOrderDisposal() {
        val outer = Disposer.newDisposable()
        val middle = Disposer.newDisposable()
        val inner = Disposer.newDisposable()
        CrystalStdlibResolver.installVersionForTests(project, outer) { "outer" }
        CrystalStdlibResolver.installVersionForTests(project, middle) { "middle" }
        CrystalStdlibResolver.installVersionForTests(project, inner) { "inner" }

        assertEquals("inner", CrystalStdlibResolver.resolveCrystalVersion(project))
        Disposer.dispose(middle)
        assertEquals("inner", CrystalStdlibResolver.resolveCrystalVersion(project))
        Disposer.dispose(inner)
        assertEquals("outer", CrystalStdlibResolver.resolveCrystalVersion(project))

        Disposer.dispose(outer)
    }

    fun testDisposedBlockedDiscoveryCannotPublishOverActiveOverride() {
        val rootA = fixtureRoot("race/disposed-a")
        val rootB = fixtureRoot("race/active-b")
        val blocked = Disposer.newDisposable()
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        CrystalStdlibResolver.installDiscoveryForTests(project, blocked) {
            entered.countDown()
            assertTrue(release.await(10, TimeUnit.SECONDS))
            rootA
        }
        CrystalStdlibResolver.clearCachedStdlibPath(project)
        val stale = CompletableFuture.supplyAsync(
            { CrystalStdlibResolver.resolveStdlibPath(project) },
            AppExecutorUtil.getAppExecutorService(),
        )
        assertTrue(entered.await(10, TimeUnit.SECONDS))

        Disposer.dispose(blocked)
        CrystalStdlibResolver.installDiscoveryForTests(project, testRootDisposable) { rootB }
        CrystalStdlibResolver.clearCachedStdlibPath(project)
        assertSame(rootB, CrystalStdlibResolver.resolveStdlibPath(project))
        release.countDown()

        assertNull(stale.get(10, TimeUnit.SECONDS))
        assertSame(rootB, CrystalStdlibResolver.cachedStdlibPath(project))
    }

    fun testStaleNullAndFailureTransitionsCannotReplaceActiveDiscovery() {
        assertStaleTransitionDoesNotReplaceActiveRoot("null") { null }
        assertStaleTransitionDoesNotReplaceActiveRoot("failure") { throw IllegalStateException("stale") }
    }

    private fun assertStaleTransitionDoesNotReplaceActiveRoot(
        name: String,
        result: () -> com.intellij.openapi.vfs.VirtualFile?,
    ) {
        val rootB = fixtureRoot("race/$name-b")
        val staleOverride = Disposer.newDisposable()
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        CrystalStdlibResolver.installDiscoveryForTests(project, staleOverride) {
            entered.countDown()
            assertTrue(release.await(10, TimeUnit.SECONDS))
            result()
        }
        CrystalStdlibResolver.clearCachedStdlibPath(project)
        val stale = CompletableFuture.supplyAsync(
            { CrystalStdlibResolver.resolveStdlibPath(project) },
            AppExecutorUtil.getAppExecutorService(),
        )
        assertTrue(entered.await(10, TimeUnit.SECONDS))
        Disposer.dispose(staleOverride)
        CrystalStdlibResolver.installDiscoveryForTests(project, testRootDisposable) { rootB }
        CrystalStdlibResolver.clearCachedStdlibPath(project)
        assertSame(rootB, CrystalStdlibResolver.resolveStdlibPath(project))

        release.countDown()
        try {
            assertNull(stale.get(10, TimeUnit.SECONDS))
        } catch (error: ExecutionException) {
            assertEquals("stale", error.cause?.message)
        }
        assertSame(rootB, CrystalStdlibResolver.cachedStdlibPath(project))
    }

    fun testBackgroundDiscoveryCoalescesConcurrentRequestsAndNotifiesOnce() {
        val root = fixtureRoot("bg/coalesce")
        val calls = java.util.concurrent.atomic.AtomicInteger()
        val published = java.util.concurrent.atomic.AtomicInteger()
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        CrystalStdlibResolver.installDiscoveryForTests(project, testRootDisposable) {
            calls.incrementAndGet()
            entered.countDown()
            assertTrue(release.await(10, TimeUnit.SECONDS))
            root
        }
        CrystalStdlibResolver.clearCachedStdlibPath(project)

        val first = CrystalStdlibResolver.scheduleBackgroundDiscovery(project) { published.incrementAndGet() }
        assertTrue(entered.await(10, TimeUnit.SECONDS))
        val second = CrystalStdlibResolver.scheduleBackgroundDiscovery(project) { published.incrementAndGet() }

        assertSame("Duplicate requests must coalesce onto the same future", first, second)
        release.countDown()

        assertSame(root, first.get(10, TimeUnit.SECONDS))
        assertSame(root, second.get(10, TimeUnit.SECONDS))
        assertEquals("Coalesced requests must run discovery once", 1, calls.get())
        assertEquals("Publication callback must fire once", 1, published.get())
        assertSame(root, CrystalStdlibResolver.cachedStdlibPath(project))

        // Already cached: returns immediately without re-running discovery.
        val cached = CrystalStdlibResolver.scheduleBackgroundDiscovery(project) { published.incrementAndGet() }
        assertTrue(cached.isDone)
        assertSame(root, cached.get(10, TimeUnit.SECONDS))
        assertEquals(1, calls.get())
    }

    fun testBackgroundDiscoveryClosesColdCacheForExactAndWildcardBareRequires() {
        val prelude = myFixture.addFileToProject("bg-graph/stdlib/prelude.cr", "").virtualFile
        val exact = myFixture.addFileToProject("bg-graph/stdlib/bg_cold_feature.cr", "module BgColdFeature; end").virtualFile
        val wild = myFixture.addFileToProject("bg-graph/stdlib/bg_cold_ext/helper.cr", "module BgColdHelper; end").virtualFile
        val stdlibRoot = requireNotNull(prelude.parent)
        val entry = myFixture.addFileToProject(
            "bg-graph/main.cr",
            "require \"bg_cold_feature\"\nrequire \"bg_cold_ext/*\"\n",
        )
        com.intellij.psi.PsiDocumentManager.getInstance(project).commitAllDocuments()
        val discoveries = java.util.concurrent.atomic.AtomicInteger()
        CrystalStdlibResolver.installDiscoveryForTests(project, testRootDisposable) {
            discoveries.incrementAndGet()
            stdlibRoot
        }
        CrystalStdlibResolver.clearCachedStdlibPath(project)

        val service = de.magynhard.crystal.analysis.CrystalRequireGraphService(
            project,
            de.magynhard.crystal.analysis.CrystalRequirePathResolver(project) {
                CrystalStdlibResolver.cachedStdlibPath(project)
            },
        )
        // Cold query remains strictly cache-only and never launches discovery.
        val cold = service.effectiveSources(entry).files
        assertEquals(setOf(entry.virtualFile), cold)
        assertEquals(0, discoveries.get())

        // Background discovery warms the cache without blocking read actions.
        val published = CrystalStdlibResolver.scheduleBackgroundDiscovery(project) {}.get(10, TimeUnit.SECONDS)
        assertSame(stdlibRoot, published)
        assertEquals(1, discoveries.get())

        val warmed = service.effectiveSources(entry).files
        assertTrue("Expected prelude.cr in $warmed", warmed.contains(prelude))
        assertTrue("Expected exact bare require bg_cold_feature.cr in $warmed", warmed.contains(exact))
        assertTrue("Expected wildcard bare require bg_cold_ext/helper.cr in $warmed", warmed.contains(wild))
    }

    fun testBackgroundDiscoveryFailureAllowsRetryWithoutCachingNull() {
        val root = fixtureRoot("bg/retry")
        val attempt = java.util.concurrent.atomic.AtomicInteger()
        CrystalStdlibResolver.installDiscoveryForTests(project, testRootDisposable) {
            when (attempt.incrementAndGet()) {
                1 -> null
                2 -> throw IllegalStateException("transient error")
                else -> root
            }
        }
        CrystalStdlibResolver.clearCachedStdlibPath(project)

        assertNull(CrystalStdlibResolver.scheduleBackgroundDiscovery(project) {}.get(10, TimeUnit.SECONDS))
        assertNull(CrystalStdlibResolver.cachedStdlibPath(project))

        assertNull(CrystalStdlibResolver.scheduleBackgroundDiscovery(project) {}.get(10, TimeUnit.SECONDS))
        assertNull(CrystalStdlibResolver.cachedStdlibPath(project))

        assertSame(root, CrystalStdlibResolver.scheduleBackgroundDiscovery(project) {}.get(10, TimeUnit.SECONDS))
        assertSame(root, CrystalStdlibResolver.cachedStdlibPath(project))
    }

    fun testSdkChangeCancelsInFlightBackgroundDiscoveryAndRestartsForNewSdk() {
        val rootA = fixtureRoot("bg/sdk-a")
        val rootB = fixtureRoot("bg/sdk-b")
        val enteredA = CountDownLatch(1)
        val releaseA = CountDownLatch(1)
        val sdkADisposable = Disposer.newDisposable()
        val settings = CrystalSettings.getInstance(project)
        val previousPath = settings.state.crystalPath
        try {
            settings.state.crystalPath = "crystal-a"
            CrystalStdlibResolver.installDiscoveryForTests(project, sdkADisposable) {
                enteredA.countDown()
                assertTrue(releaseA.await(10, TimeUnit.SECONDS))
                rootA
            }
            CrystalStdlibResolver.clearCachedStdlibPath(project)
            val futureA = CrystalStdlibResolver.scheduleBackgroundDiscovery(project) {}
            assertTrue(enteredA.await(10, TimeUnit.SECONDS))

            // Simulate SDK change while sdk-a discovery is in flight.
            Disposer.dispose(sdkADisposable)
            settings.state.crystalPath = "crystal-b"
            CrystalStdlibResolver.installDiscoveryForTests(project, testRootDisposable) { rootB }
            CrystalStdlibResolver.clearCachedStdlibPath(project)

            assertTrue("Stale in-flight discovery must be cancelled on SDK change", futureA.isCancelled)
            val futureB = CrystalStdlibResolver.scheduleBackgroundDiscovery(project) {}
            assertSame(rootB, futureB.get(10, TimeUnit.SECONDS))

            releaseA.countDown()
            assertSame(rootB, CrystalStdlibResolver.cachedStdlibPath(project))
        } finally {
            releaseA.countDown()
            settings.state.crystalPath = previousPath
            Disposer.dispose(sdkADisposable)
        }
    }

    private fun fixtureRoot(path: String): com.intellij.openapi.vfs.VirtualFile =
        requireNotNull(myFixture.addFileToProject("$path/prelude.cr", "").virtualFile.parent)
}
