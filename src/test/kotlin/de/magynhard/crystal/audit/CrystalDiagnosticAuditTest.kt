package de.magynhard.crystal.audit

import com.intellij.codeInsight.daemon.DaemonCodeAnalyzer
import com.intellij.codeInsight.daemon.impl.AnnotationHolderImpl
import com.intellij.codeInsight.daemon.impl.DaemonCodeAnalyzerImpl
import com.intellij.codeInsight.daemon.impl.DaemonProgressIndicator
import com.intellij.codeInsight.daemon.impl.HighlightInfo
import com.intellij.codeInsight.daemon.impl.HighlightInfoType
import com.intellij.codeInsight.daemon.impl.TestDaemonCodeAnalyzerImpl
import com.intellij.codeInspection.InspectionEngine
import com.intellij.codeInspection.InspectionManager
import com.intellij.codeInspection.ex.InspectionProfileImpl
import com.intellij.codeInspection.ex.InspectionToolRegistrar
import com.intellij.codeInspection.ex.LocalInspectionToolWrapper
import com.intellij.ide.impl.OpenProjectTask
import com.intellij.lang.LanguageAnnotators
import com.intellij.lang.annotation.AnnotationSession
import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.application.ReadAction
import com.intellij.openapi.application.WriteAction
import com.intellij.openapi.editor.Document
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.EditorFactory
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.fileEditor.OpenFileDescriptor
import com.intellij.openapi.module.EmptyModuleType
import com.intellij.openapi.module.ModuleManager
import com.intellij.openapi.progress.ProgressManager
import com.intellij.openapi.project.DumbService
import com.intellij.openapi.project.Project
import com.intellij.openapi.project.ex.ProjectManagerEx
import com.intellij.openapi.roots.ModuleRootModificationUtil
import com.intellij.openapi.util.SystemInfo
import com.intellij.openapi.util.text.StringUtil
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.openapi.vfs.VFileProperty
import com.intellij.openapi.vfs.VfsUtil
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.openapi.vfs.newvfs.impl.VfsRootAccess
import com.intellij.profile.codeInspection.ProjectInspectionProfileManager
import com.intellij.psi.PsiDocumentManager
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.PsiManager
import com.intellij.psi.SyntaxTraverser
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.EdtTestUtil
import com.intellij.testFramework.IndexingTestUtil
import com.intellij.testFramework.PlatformTestUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import com.intellij.testFramework.fixtures.impl.CodeInsightTestFixtureImpl
import com.intellij.testFramework.runInEdtAndWait
import de.magynhard.crystal.CrystalTestVfsRoots
import de.magynhard.crystal.analysis.CrystalTypeSetResolver
import de.magynhard.crystal.highlighting.CrystalUnionContinuationAnnotator
import de.magynhard.crystal.psi.CrystalMacroBody
import de.magynhard.crystal.sdk.AmebaBinary
import de.magynhard.crystal.sdk.CrystalSettings
import de.magynhard.crystal.sdk.CrystalStdlibIndexRefresher
import de.magynhard.crystal.sdk.CrystalStdlibLibraryRegistrationActivity
import de.magynhard.crystal.sdk.CrystalStdlibResolver
import org.jetbrains.jps.model.java.JavaSourceRootType
import java.io.File
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.util.concurrent.TimeUnit
import kotlin.system.measureNanoTime

class CrystalDiagnosticAuditTest : BasePlatformTestCase() {

    private var savedCrystalPath = ""
    private var savedAmebaEnabled = true
    private var savedAmebaPath = ""
    private var savedAmebaConfigPath = ""
    private var savedAmebaUseLanguageServer = true
    private var savedAmebaLsPath = ""
    private var savedToolStates: Map<String, Boolean>? = null
    private var savedProfile: InspectionProfileImpl? = null

    override fun setUp() {
        super.setUp()
        val settings = CrystalSettings.getInstance(project).state
        savedCrystalPath = settings.crystalPath
        savedAmebaEnabled = settings.amebaEnabled
        savedAmebaPath = settings.amebaPath
        savedAmebaConfigPath = settings.amebaConfigPath
        savedAmebaUseLanguageServer = settings.amebaUseLanguageServer
        savedAmebaLsPath = settings.amebaLsPath
        // Keep headless audits deterministic against the synchronous CLI pipeline
        // even if ameba-ls is installed on the host machine.
        settings.amebaUseLanguageServer = false
        savedProfile = ProjectInspectionProfileManager.getInstance(project).currentProfile
        savedToolStates = snapshotProfileStates(project)
    }

    override fun tearDown() {
        try {
            val settings = CrystalSettings.getInstance(project).state
            settings.crystalPath = savedCrystalPath
            settings.amebaEnabled = savedAmebaEnabled
            settings.amebaPath = savedAmebaPath
            settings.amebaConfigPath = savedAmebaConfigPath
            settings.amebaUseLanguageServer = savedAmebaUseLanguageServer
            settings.amebaLsPath = savedAmebaLsPath
            CrystalStdlibResolver.clearCachedStdlibPath(project)
            AmebaBinary.clearCache(project)
            savedProfile?.let { prev ->
                val pm = ProjectInspectionProfileManager.getInstance(project)
                if (pm.currentProfile !== prev) {
                    pm.setCurrentProfile(prev)
                }
            }
            savedToolStates?.let { restoreProfileStates(project, it) }
            cleanupBasePathFiles("shard.yml", "lib", "audit_ameba")
        } finally {
            super.tearDown()
        }
    }

    fun testRunExternalProjectAudit() {
        if (System.getProperty(ENABLED_PROPERTY) != "true") return

        val rootValue = System.getProperty(ROOT_PROPERTY)?.trim().orEmpty()
        require(rootValue.isNotBlank()) { "Required system property is missing: $ROOT_PROPERTY" }
        val rawRoot = Paths.get(rootValue)
        require(Files.isDirectory(rawRoot)) { "Target project directory does not exist: $rawRoot" }
        val canonicalRoot = rawRoot.toRealPath()

        val reportDirProp = System.getProperty(REPORT_DIR_PROPERTY)?.trim().orEmpty()
        val defaultBaseProp = System.getProperty(DEFAULT_REPORT_BASE_DIR_PROPERTY)?.trim().orEmpty()
        val sanitizedName = canonicalRoot.fileName?.toString()
            ?.replace(Regex("[^A-Za-z0-9._-]"), "_")
            ?.ifBlank { "project" }
            ?: "project"
        val reportDir = if (reportDirProp.isNotBlank()) {
            Paths.get(reportDirProp).toAbsolutePath().normalize()
        } else {
            val baseDir = if (defaultBaseProp.isNotBlank()) Paths.get(defaultBaseProp) else Paths.get("build/reports/diagnostic-audit")
            baseDir.resolve(sanitizedName).toAbsolutePath().normalize()
        }

        val options = AuditOptions(
            subdir = System.getProperty(SUBDIR_PROPERTY)?.trim().orEmpty(),
            crystalPath = System.getProperty(CRYSTAL_PATH_PROPERTY)?.trim().orEmpty(),
            amebaEnabled = System.getProperty(AMEBA_ENABLED_PROPERTY)?.trim()?.lowercase() != "false",
            includePlatform = System.getProperty(INCLUDE_PLATFORM_PROPERTY)?.trim()?.lowercase() == "true",
            includeParseInspection = System.getProperty(INCLUDE_PARSE_INSPECTION_PROPERTY)?.trim()?.lowercase() == "true",
            failOn = FailOn.parse(System.getProperty(FAIL_ON_PROPERTY)),
            pluginVersion = System.getProperty(PLUGIN_VERSION_PROPERTY)?.trim().orEmpty().ifBlank { "unknown" },
            profile = System.getProperty(PROFILE_PROPERTY)?.trim()?.lowercase()?.toBooleanStrictOrNull() == true
        )

        CrystalTestVfsRoots.ensureStdlibRootAllowed()
        VfsRootAccess.allowRootAccess(testRootDisposable, canonicalRoot.toString())

        val hadIdeaDir = Files.exists(canonicalRoot.resolve(".idea"))
        val isTargetWritable = Files.isWritable(canonicalRoot)
        var tempImlDir: Path? = null
        var externalProject: Project? = null

        try {
            val openTask = OpenProjectTask {
                forceOpenInNewFrame = true
                isNewProject = !hadIdeaDir
                runConfigurators = false
                runConversionBeforeOpen = false
                showWelcomeScreen = false
            }
            externalProject = ProjectManagerEx.getInstanceEx().openProject(canonicalRoot, openTask)
                ?: error("Failed to open external project at $canonicalRoot")
            val targetProject = externalProject

            val rootVf = LocalFileSystem.getInstance().refreshAndFindFileByNioFile(canonicalRoot)
                ?: error("Cannot find VFS root for $canonicalRoot")

            tempImlDir = ensureModuleAndContentRoot(targetProject, canonicalRoot, rootVf)

            // Apply CrystalSettings BEFORE clearing caches and resolving stdlib / Ameba.
            val settings = CrystalSettings.getInstance(targetProject).state
            if (options.crystalPath.isNotBlank()) {
                settings.crystalPath = options.crystalPath
            }
            settings.amebaEnabled = options.amebaEnabled
            settings.amebaUseLanguageServer = false
            CrystalStdlibResolver.clearCachedStdlibPath(targetProject)
            AmebaBinary.clearCache(targetProject)

            val crystalVersion = CrystalStdlibResolver.resolveCrystalVersion(targetProject)
            val stdlibRoot = CrystalStdlibResolver.resolveStdlibPath(targetProject)
            if (stdlibRoot == null) {
                println("crystal: not found (stdlib skipped)")
            } else {
                VfsRootAccess.allowRootAccess(testRootDisposable, stdlibRoot.path)
                val activity = CrystalStdlibLibraryRegistrationActivity()
                val missing = activity.missingLibraryRoots(targetProject)
                if (missing != null && missing.isNotEmpty()) {
                    CrystalStdlibIndexRefresher.refresh(targetProject, emptyList(), missing)
                    // rootsChanged listener clears cachedStdlibPath; re-warm immediately.
                    CrystalStdlibResolver.resolveStdlibPath(targetProject)
                }
            }

            waitForProjectReady(targetProject)

            configureInspectionProfile(
                project = targetProject,
                includePlatform = options.includePlatform,
                includeParseInspection = options.includeParseInspection
            )

            val report = runProjectAudit(
                project = targetProject,
                canonicalRoot = canonicalRoot,
                rootVf = rootVf,
                options = options,
                crystalVersion = crystalVersion,
                stdlibPath = stdlibRoot?.path
            )

            writeReports(reportDir, report)
            if (options.profile) {
                writeProfileReports(reportDir, report)
            }
            printReportToStdout(report, reportDir)

            val failReason = evaluateFailThreshold(options.failOn, report.diagnostics)
            if (failReason != null) {
                fail("$failReason\nFull report: ${reportDir.resolve("report.txt")}")
            }
        } finally {
            externalProject?.let { opened ->
                runCatching {
                    runInEdtAndWait {
                        val fileEditorManager = FileEditorManager.getInstance(opened)
                        for (openFile in fileEditorManager.openFiles) {
                            fileEditorManager.closeFile(openFile)
                        }
                        ProjectManagerEx.getInstanceEx().forceCloseProject(opened)
                    }
                }
            }
            tempImlDir?.let { dir -> runCatching { dir.toFile().deleteRecursively() } }
            if (!hadIdeaDir && isTargetWritable) {
                val createdIdea = canonicalRoot.resolve(".idea")
                if (Files.isDirectory(createdIdea)) {
                    runCatching { createdIdea.toFile().deleteRecursively() }
                }
            }
        }
    }

    fun testCapturesParserErrorsFilteredByHighlightErrorFilter() {
        CrystalSettings.getInstance(project).state.amebaEnabled = false
        AmebaBinary.clearCache(project)
        configureInspectionProfile(project, includePlatform = false, includeParseInspection = false)

        val brokenVf = myFixture.addFileToProject(
            "audit_syntax/broken.cr",
            "def broken\n  x =\nend\n"
        ).virtualFile
        val singleQuoteVf = myFixture.addFileToProject(
            "audit_syntax/single_quote.cr",
            "e = 'hello world'\n"
        ).virtualFile
        val missingHeredocVf = myFixture.addFileToProject(
            "audit_syntax/missing_heredoc.cr",
            "s = <<-EOF\nhello\n"
        ).virtualFile

        val brokenFindings = auditVirtualFile(project, "audit_syntax/broken.cr", brokenVf)
        assertTrue(
            "Expected SyntaxError on broken.cr, got: $brokenFindings",
            brokenFindings.any { it.category == "SyntaxError" && it.severity == "ERROR" }
        )

        val singleQuoteFindings = auditVirtualFile(project, "audit_syntax/single_quote.cr", singleQuoteVf)
        assertTrue(
            "Expected CrystalSingleQuoteString on single_quote.cr, got: $singleQuoteFindings",
            singleQuoteFindings.any { it.category == "CrystalSingleQuoteString" && it.severity == "ERROR" }
        )
        assertFalse(
            "CrystalHighlightErrorFilter must suppress duplicate raw SyntaxError for single-quote strings: $singleQuoteFindings",
            singleQuoteFindings.any { it.category == "SyntaxError" }
        )

        val missingHeredocFindings = auditVirtualFile(project, "audit_syntax/missing_heredoc.cr", missingHeredocVf)
        assertTrue(
            "Expected CrystalAnnotator missing heredoc error, got: $missingHeredocFindings",
            missingHeredocFindings.any {
                it.category == "CrystalAnnotator" &&
                    it.severity == "ERROR" &&
                    it.message.contains("Missing heredoc end delimiter")
            }
        )
        assertFalse(
            "CrystalHighlightErrorFilter must suppress duplicate raw SyntaxError for missing heredoc end: $missingHeredocFindings",
            missingHeredocFindings.any { it.category == "SyntaxError" }
        )
    }

    fun testCapturesCrystalAnnotatorAndUnionContinuationAnnotator() {
        CrystalSettings.getInstance(project).state.amebaEnabled = false
        AmebaBinary.clearCache(project)
        configureInspectionProfile(project, includePlatform = false, includeParseInspection = false)

        val regexVf = myFixture.addFileToProject(
            "audit_annotators/regex.cr",
            "r = /\\u1234/\n"
        ).virtualFile
        val macroVf = myFixture.addFileToProject(
            "audit_annotators/macro_err.cr",
            "module M\n  macro finished\n    class Gen\n      property p :\n    end\n  end\nend\n"
        ).virtualFile
        val unionVf = myFixture.addFileToProject(
            "audit_annotators/union.cr",
            "begin\n  1\nrescue ex : ArgumentError |\n  IndexError\n  nil\nend\n"
        ).virtualFile
        val cleanVf = myFixture.addFileToProject(
            "audit_annotators/clean.cr",
            "class CleanGreeter\n  def greet(name : String)\n    name\n  end\nend\n"
        ).virtualFile

        val regexFindings = auditVirtualFile(project, "audit_annotators/regex.cr", regexVf)
        assertTrue(
            "Expected CrystalAnnotator regex escape error, got: $regexFindings",
            regexFindings.any {
                it.category == "CrystalAnnotator" &&
                    it.severity == "ERROR" &&
                    it.message.contains("Invalid regex escape")
            }
        )

        val macroFindings = auditVirtualFile(project, "audit_annotators/macro_err.cr", macroVf)
        assertTrue(
            "Expected CrystalAnnotator static-finished macro error, got: $macroFindings",
            macroFindings.any { it.category == "CrystalAnnotator" && it.severity == "ERROR" }
        )

        val unionFindings = auditVirtualFile(project, "audit_annotators/union.cr", unionVf)
        assertTrue(
            "Expected CrystalUnionContinuationAnnotator error, got: $unionFindings",
            unionFindings.any {
                it.category == "CrystalUnionContinuationAnnotator" &&
                    it.severity == "ERROR" &&
                    it.message == CrystalUnionContinuationAnnotator.MESSAGE
            }
        )

        val cleanFindings = auditVirtualFile(project, "audit_annotators/clean.cr", cleanVf)
        assertTrue(
            "INFORMATION-level CrystalAnnotator syntax highlighting must be excluded, got: $cleanFindings",
            cleanFindings.isEmpty()
        )
    }

    fun testRegExpHeredocInjectionDoesNotCollideWithRegExpHighlighter() {
        CrystalSettings.getInstance(project).state.amebaEnabled = false
        AmebaBinary.clearCache(project)
        configureInspectionProfile(project, includePlatform = false, includeParseInspection = false)

        val vf = myFixture.addFileToProject(
            "audit_regexp_heredoc/match_data_spec.cr",
            """
                expected = <<-REGEX
                  Regex::MatchData("foooo"
                   first:"f")
                  REGEX
                puts expected
            """.trimIndent() + "\n"
        ).virtualFile

        // Must complete without throwing IllegalStateException from RegExpHighlighter.<clinit>.
        val findings = auditVirtualFile(project, "audit_regexp_heredoc/match_data_spec.cr", vf)
        assertNotNull(findings)
    }

    fun testImplicitObjectCallWhenPatternDoesNotCrashTypeResolver() {
        CrystalSettings.getInstance(project).state.amebaEnabled = false
        AmebaBinary.clearCache(project)
        configureInspectionProfile(project, includePlatform = false, includeParseInspection = false)

        val vf = myFixture.addFileToProject(
            "audit_case_implicit/dragonbox_like.cr",
            """
                def inspect_num(x : Int32)
                  case x
                  when .zero?
                    y = x + 1
                    puts y
                  else
                    puts x
                  end
                end
            """.trimIndent() + "\n"
        ).virtualFile

        // Must complete without throwing IllegalArgumentException in CrystalTypeResolution.Known.<init>.
        val findings = auditVirtualFile(project, "audit_case_implicit/dragonbox_like.cr", vf)
        assertNotNull(findings)
    }

    fun testSubdirFilterRestrictsAuditedFiles() {
        val tempDir = Files.createTempDirectory("crystal-audit-subdir-")
        try {
            Files.createDirectories(tempDir.resolve("src/nested"))
            Files.createDirectories(tempDir.resolve("spec"))
            Files.writeString(tempDir.resolve("src/a.cr"), "puts 1\n")
            Files.writeString(tempDir.resolve("src/nested/b.cr"), "puts 2\n")
            Files.writeString(tempDir.resolve("spec/c_spec.cr"), "puts 3\n")
            val canonical = tempDir.toRealPath()
            VfsRootAccess.allowRootAccess(testRootDisposable, canonical.toString())
            val rootVf = requireNotNull(LocalFileSystem.getInstance().refreshAndFindFileByNioFile(canonical))

            val all = collectEligibleFiles(canonical, rootVf, "")
            assertEquals(listOf("spec/c_spec.cr", "src/a.cr", "src/nested/b.cr"), all.map { it.relativePath })

            val srcOnly = collectEligibleFiles(canonical, rootVf, "src")
            assertEquals(listOf("src/a.cr", "src/nested/b.cr"), srcOnly.map { it.relativePath })

            val singleFile = collectEligibleFiles(canonical, rootVf, "src/nested/b.cr")
            assertEquals(listOf("src/nested/b.cr"), singleFile.map { it.relativePath })
        } finally {
            tempDir.toFile().deleteRecursively()
        }
    }

    fun testCapturesCrystalInspections() {
        CrystalSettings.getInstance(project).state.amebaEnabled = false
        AmebaBinary.clearCache(project)
        configureInspectionProfile(project, includePlatform = false, includeParseInspection = false)

        val unresolvedVf = myFixture.addFileToProject(
            "audit_inspections/unresolved.cr",
            "val = MissingConstant\n"
        ).virtualFile
        val argCountVf = myFixture.addFileToProject(
            "audit_inspections/arg_count.cr",
            "def take_one(a : Int32)\n  a\nend\ntake_one(1, 2)\n"
        ).virtualFile
        val typeMismatchVf = myFixture.addFileToProject(
            "audit_inspections/type_mismatch.cr",
            "def take_int(a : Int32)\n  a\nend\ntake_int(\"wrong\")\n"
        ).virtualFile
        val unusedVarVf = myFixture.addFileToProject(
            "audit_inspections/unused.cr",
            "def f\n  unused_var = 1\nend\n"
        ).virtualFile

        val unresolvedFindings = auditVirtualFile(project, "audit_inspections/unresolved.cr", unresolvedVf)
        assertTrue(
            "Expected CrystalUnresolvedName, got: $unresolvedFindings",
            unresolvedFindings.any { it.category == "CrystalUnresolvedName" && it.message.contains("MissingConstant") }
        )

        val argCountFindings = auditVirtualFile(project, "audit_inspections/arg_count.cr", argCountVf)
        assertTrue(
            "Expected CrystalArgumentCount, got: $argCountFindings",
            argCountFindings.any {
                it.category == "CrystalArgumentCount" &&
                    it.message.contains("Too many arguments")
            }
        )

        val typeMismatchFindings = auditVirtualFile(project, "audit_inspections/type_mismatch.cr", typeMismatchVf)
        assertTrue(
            "Expected CrystalTypeMismatch, got: $typeMismatchFindings",
            typeMismatchFindings.any { it.category == "CrystalTypeMismatch" && it.severity == "ERROR" }
        )

        val unusedVarFindings = auditVirtualFile(project, "audit_inspections/unused.cr", unusedVarVf)
        assertTrue(
            "Expected CrystalUnusedVariable WEAK_WARNING, got: $unusedVarFindings",
            unusedVarFindings.any { it.category == "CrystalUnusedVariable" && it.severity == "WEAK_WARNING" }
        )

        val shardYmlVf = writeBasePathFile(
            "shard.yml",
            "name: audit_app\ndependencies:\n  nonexistent_shard:\n    github: example/nonexistent\n"
        )
        val basePath = requireNotNull(project.basePath)
        val baseContentUrl = "file://$basePath"
        ModuleRootModificationUtil.updateModel(myFixture.module) { model ->
            if (model.contentEntries.none { it.url == baseContentUrl }) {
                model.addContentEntry(baseContentUrl)
            }
        }
        try {
            val shardFindings = auditVirtualFile(project, "shard.yml", shardYmlVf)
            assertTrue(
                "Expected CrystalShardDependency error on shard.yml, got: $shardFindings",
                shardFindings.any {
                    it.category == "CrystalShardDependency" &&
                        it.severity == "ERROR" &&
                        it.message.contains("nonexistent_shard")
                }
            )
        } finally {
            ModuleRootModificationUtil.updateModel(myFixture.module) { model ->
                model.contentEntries.filter { it.url == baseContentUrl }.forEach { model.removeContentEntry(it) }
            }
        }
    }

    fun testCapturesFakeAmebaExternalToolPassOnCrAndEcr() {
        if (SystemInfo.isWindows) return

        val tempDir = Files.createTempDirectory("crystal-audit-fake-ameba-")
        try {
            val fakeAmeba = tempDir.resolve("ameba").toFile()
            fakeAmeba.writeText(
                """
                #!/bin/sh
                if [ "${'$'}1" = "--version" ]; then
                  echo "ameba 1.7.0"
                  exit 0
                fi
                cat > /dev/null
                for arg in "${'$'}@"; do
                  last="${'$'}arg"
                done
                case "${'$'}last" in
                  *.ecr)
                    echo '{"sources":[{"path":"page.ecr","issues":[{"rule_name":"Lint/UselessAssign","severity":"Warning","message":"Useless assignment to variable `greeting`.","location":{"line":2,"column":4},"end_location":{"line":2,"column":11}}]}]}'
                    ;;
                  *)
                    echo '{"sources":[{"path":"main.cr","issues":[{"rule_name":"Style/VerboseBlock","severity":"Convention","message":"Use short block notation.","location":{"line":1,"column":3},"end_location":{"line":1,"column":20}}]}]}'
                    ;;
                esac
                exit 1
                """.trimIndent() + "\n"
            )
            assertTrue(fakeAmeba.setExecutable(true))

            val settings = CrystalSettings.getInstance(project).state
            settings.amebaEnabled = true
            settings.amebaPath = fakeAmeba.absolutePath
            settings.amebaConfigPath = ""
            AmebaBinary.clearCache(project)
            configureInspectionProfile(project, includePlatform = false, includeParseInspection = false)

            val crVf = writeBasePathFile(
                "audit_ameba/main.cr",
                "a.try { |i| i.odd? }\n"
            )
            val ecrVf = writeBasePathFile(
                "audit_ameba/page.ecr",
                "<h1>Hi</h1>\n<% greeting = \"hi\" %>\n"
            )

            val crFindings = auditVirtualFile(project, "audit_ameba/main.cr", crVf)
            assertTrue(
                "Expected Ameba ExternalToolPass finding on .cr file, got: $crFindings",
                crFindings.any {
                    it.category == "Ameba" &&
                        it.severity == "WEAK_WARNING" &&
                        it.message.contains("[Ameba: Style/VerboseBlock]") &&
                        it.line == 1
                }
            )

            val ecrFindings = auditVirtualFile(project, "audit_ameba/page.ecr", ecrVf)
            assertTrue(
                "Expected Ameba ExternalToolPass finding on .ecr file, got: $ecrFindings",
                ecrFindings.any {
                    it.category == "Ameba" &&
                        it.severity == "WARNING" &&
                        it.message.contains("[Ameba: Lint/UselessAssign]") &&
                        it.line == 2
                }
            )
        } finally {
            tempDir.toFile().deleteRecursively()
        }
    }

    fun testCapturesHeredocCrystalInjections() {
        CrystalSettings.getInstance(project).state.amebaEnabled = false
        AmebaBinary.clearCache(project)
        configureInspectionProfile(project, includePlatform = false, includeParseInspection = false)

        val heredocVf = myFixture.addFileToProject(
            "audit_injection/sample.cr",
            """
            source = <<-CRYSTAL
              if unknown_cond
                unused_heredoc_var = 1
              end
              CRYSTAL
            puts source
            """.trimIndent() + "\n"
        ).virtualFile

        val heredocFindings = auditVirtualFile(project, "audit_injection/sample.cr", heredocVf)
        assertFalse(
            "Non-ECR <<-CRYSTAL heredoc injection must not emit CrystalUnresolvedName/CrystalUnusedVariable findings, got: $heredocFindings",
            heredocFindings.any {
                it.category == "CrystalUnresolvedName" || it.category == "CrystalUnusedVariable"
            }
        )

        val ecrVf = myFixture.addFileToProject(
            "audit_injection/template.ecr",
            "<% unused_ecr_var = 1 %>\n"
        ).virtualFile

        val ecrFindings = auditVirtualFile(project, "audit_injection/template.ecr", ecrVf)
        assertTrue(
            "Expected injected ECR CrystalUnusedVariable finding with injected=true, got: $ecrFindings",
            ecrFindings.any {
                it.injected &&
                    it.category == "CrystalUnusedVariable" &&
                    it.message.contains("unused_ecr_var")
            }
        )
    }

    fun testFileDiscoverySkipsLibDotDirsAndSymlinks() {
        val tempRoot = Files.createTempDirectory("crystal-audit-scope-")
        try {
            val withShard = tempRoot.resolve("with_shard")
            Files.createDirectories(withShard.resolve("src/.hidden"))
            Files.createDirectories(withShard.resolve(".git"))
            Files.createDirectories(withShard.resolve("lib/dep/src"))
            Files.createDirectories(withShard.resolve("views"))
            Files.writeString(withShard.resolve("shard.yml"), "name: demo\n")
            Files.writeString(withShard.resolve("src/app.cr"), "puts 1\n")
            Files.writeString(withShard.resolve("src/.dotfile.cr"), "puts 2\n")
            Files.writeString(withShard.resolve("src/.hidden/ignored.cr"), "puts 3\n")
            Files.writeString(withShard.resolve(".git/ignored.cr"), "puts 4\n")
            Files.writeString(withShard.resolve("lib/dep/src/dep.cr"), "puts 5\n")
            Files.writeString(withShard.resolve("views/page.ecr"), "<%= 1 %>\n")
            if (!SystemInfo.isWindows) {
                Files.createSymbolicLink(withShard.resolve("lib/dep/lib"), Paths.get(".."))
                Files.createSymbolicLink(withShard.resolve("src/link.cr"), withShard.resolve("src/app.cr"))
            }

            val withShardVf = LocalFileSystem.getInstance().refreshAndFindFileByNioFile(withShard)!!
            VfsUtil.markDirtyAndRefresh(false, true, true, withShardVf)
            val collectedWithShard = collectEligibleFiles(withShard.toRealPath(), withShardVf)
                .map { it.relativePath }
            assertEquals(
                listOf("shard.yml", "src/.dotfile.cr", "src/app.cr", "views/page.ecr"),
                collectedWithShard
            )

            // Without root shard.yml, lib/ is NOT skipped as a shards dependency folder.
            val withoutShard = tempRoot.resolve("without_shard")
            Files.createDirectories(withoutShard.resolve("lib"))
            Files.writeString(withoutShard.resolve("lib/helper.cr"), "puts 1\n")
            val withoutShardVf = LocalFileSystem.getInstance().refreshAndFindFileByNioFile(withoutShard)!!
            VfsUtil.markDirtyAndRefresh(false, true, true, withoutShardVf)
            val collectedWithoutShard = collectEligibleFiles(withoutShard.toRealPath(), withoutShardVf)
                .map { it.relativePath }
            assertEquals(listOf("lib/helper.cr"), collectedWithoutShard)
        } finally {
            tempRoot.toFile().deleteRecursively()
        }
    }

    fun testDeterministicReportsAndFailThresholds() {
        val tempDir = Files.createTempDirectory("crystal-audit-report-")
        try {
            val rawFindings = listOf(
                DiagnosticFinding("src/b.cr", 10, 3, "WARNING", "CrystalUnresolvedName", false, "Cannot find 'foo'"),
                DiagnosticFinding("src/a.cr", 2, 1, "ERROR", "SyntaxError", false, "Unexpected token"),
                DiagnosticFinding("src/a.cr", 2, 1, "ERROR", "SyntaxError", false, "Unexpected token"),
                DiagnosticFinding("src/a.cr", 5, 4, "WEAK_WARNING", "CrystalUnusedVariable", true, "Unused 'x'\tline\nbreak")
            )
            val normalized = normalizeFindings(rawFindings)
            assertEquals(3, normalized.size)
            assertEquals(listOf("src/a.cr", "src/a.cr", "src/b.cr"), normalized.map { it.path })

            val report = AuditReport(
                metadata = AuditMetadata(
                    target = "/tmp/example",
                    gitRevision = "not-a-git-worktree",
                    pluginVersion = "0.3.4",
                    crystalVersion = "Crystal 1.21.1",
                    stdlibPath = "/usr/lib/crystal",
                    filesAudited = 2,
                    elapsedMs = 42L
                ),
                diagnostics = normalized
            )

            writeReports(tempDir, report)

            val txt = Files.readString(tempDir.resolve("report.txt"))
            val tsv = Files.readString(tempDir.resolve("diagnostics.tsv"))
            val json = Files.readString(tempDir.resolve("diagnostics.json"))

            assertTrue(txt.contains("Target: /tmp/example"))
            assertTrue(txt.contains("Git revision: not-a-git-worktree"))
            assertTrue(txt.contains("src/a.cr:2:1: [ERROR] [SyntaxError] Unexpected token"))
            assertTrue(txt.contains("src/b.cr:10:3: [WARNING] [CrystalUnresolvedName] Cannot find 'foo'"))

            val tsvLines = tsv.trimEnd().lines()
            assertEquals("path\tline\tcolumn\tseverity\tcategory\tinjected\tmessage", tsvLines.first())
            assertEquals(4, tsvLines.size)
            assertTrue(tsvLines[2].contains("\ttrue\tUnused 'x' line break"))

            assertTrue(json.contains("\"metadata\": {"))
            assertTrue(json.contains("\"summary\": {"))
            assertTrue(json.contains("\"diagnostics\": ["))
            assertTrue(json.contains("\"total\": 3"))
            assertTrue(json.contains("\"injected\": true"))

            assertNull(evaluateFailThreshold(FailOn.NONE, normalized))
            assertNotNull(evaluateFailThreshold(FailOn.ERROR, normalized))
            assertNotNull(evaluateFailThreshold(FailOn.WARNING, normalized))
            assertNotNull(evaluateFailThreshold(FailOn.ANY, normalized))

            val onlyWeak = listOf(normalized[1])
            assertNull(evaluateFailThreshold(FailOn.ERROR, onlyWeak))
            assertNull(evaluateFailThreshold(FailOn.WARNING, onlyWeak))
            assertNotNull(evaluateFailThreshold(FailOn.ANY, onlyWeak))
            assertFalse(Files.exists(tempDir.resolve("profile.txt")))
            assertFalse(Files.exists(tempDir.resolve("profile.tsv")))
        } finally {
            tempDir.toFile().deleteRecursively()
        }
    }

    fun testProfilingCollectsPhaseTimingsAndWritesProfileReports() {
        CrystalSettings.getInstance(project).state.amebaEnabled = false
        AmebaBinary.clearCache(project)
        configureInspectionProfile(project, includePlatform = false, includeParseInspection = false)

        val slowLikeVf = myFixture.addFileToProject(
            "audit_profile/slow_like.cr",
            """
            class ProfileGreeter
              def greet(name : String) : String
                name
              end
            end

            ProfileGreeter.new.greet("world")
            """.trimIndent() + "\n"
        ).virtualFile
        val fastVf = myFixture.addFileToProject(
            "audit_profile/fast.cr",
            "x = 1\n"
        ).virtualFile

        waitForProjectReady(project)

        val slowLikeResult = auditFileWithProfile(
            project = project,
            relativePath = "audit_profile/slow_like.cr",
            vf = slowLikeVf,
            profile = true,
            slowFileThresholdMs = -1L
        )
        val fastResult = auditFileWithProfile(
            project = project,
            relativePath = "audit_profile/fast.cr",
            vf = fastVf,
            profile = true,
            slowFileThresholdMs = SLOW_FILE_BREAKDOWN_THRESHOLD_MS
        )

        val slowEntry = requireNotNull(slowLikeResult.profileEntry)
        val fastEntry = requireNotNull(fastResult.profileEntry)
        assertTrue("Expected positive line count", slowEntry.lineCount >= 7)
        assertTrue("Expected positive byte size", slowEntry.byteSize > 0L)
        assertTrue("Expected non-negative parseMs", slowEntry.parseMs >= 0L)
        assertTrue("Expected non-negative daemonMs", slowEntry.daemonMs >= 0L)
        assertTrue("Expected non-negative totalMs", slowEntry.totalMs >= 0L)
        assertTrue("Expected CrystalTypeResolutionSession constructions > 0", slowEntry.sessions > 0L)
        assertTrue(
            "Expected isolated post-daemon breakdown to include CrystalUnresolvedName and CrystalAnnotator, got: ${slowEntry.breakdown}",
            slowEntry.breakdown.any { it.name == "CrystalUnresolvedName" } &&
                slowEntry.breakdown.any { it.name == "Annotator:CrystalAnnotator" }
        )
        assertTrue(
            "Fast file below threshold must not run slow-file breakdown",
            fastEntry.breakdown.isEmpty()
        )

        val tempDir = Files.createTempDirectory("crystal-audit-profile-")
        try {
            val entries = listOf(
                fastEntry.copy(totalMs = 10L),
                slowEntry.copy(totalMs = 900L)
            )
            val report = AuditReport(
                metadata = AuditMetadata(
                    target = "/tmp/profile-example",
                    gitRevision = "not-a-git-worktree",
                    pluginVersion = "0.3.4",
                    crystalVersion = "Crystal 1.21.1",
                    stdlibPath = "/usr/lib/crystal",
                    filesAudited = entries.size,
                    elapsedMs = 910L
                ),
                diagnostics = emptyList(),
                profileEntries = entries
            )
            writeProfileReports(tempDir, report)

            val profileTxt = Files.readString(tempDir.resolve("profile.txt"))
            val profileTsv = Files.readString(tempDir.resolve("profile.tsv"))

            assertTrue(profileTxt.contains("Crystal diagnostic audit profile"))
            assertTrue(profileTxt.contains("Slow-file phase & inspection breakdowns (> 500 ms)"))
            assertTrue(profileTxt.contains("audit_profile/slow_like.cr"))
            assertTrue(profileTxt.contains("CrystalUnresolvedName:"))
            assertTrue(profileTxt.contains("Annotator:CrystalAnnotator:"))

            val tsvLines = profileTsv.trimEnd().lines()
            assertEquals("path\ttotalMs\tparseMs\tdaemonMs\tsessions\tlines\tbytes\tbreakdown", tsvLines.first())
            assertEquals(3, tsvLines.size)
            assertTrue("Expected slowest file first in TSV: ${tsvLines[1]}", tsvLines[1].startsWith("audit_profile/slow_like.cr\t900\t"))
            assertTrue("Expected fast file second in TSV: ${tsvLines[2]}", tsvLines[2].startsWith("audit_profile/fast.cr\t10\t"))
            assertTrue(tsvLines[1].contains("CrystalUnresolvedName="))
        } finally {
            tempDir.toFile().deleteRecursively()
        }
    }

    private fun auditVirtualFile(
        targetProject: Project,
        relativePath: String,
        vf: VirtualFile
    ): List<DiagnosticFinding> {
        waitForProjectReady(targetProject)
        return normalizeFindings(auditFile(targetProject, relativePath, vf))
    }

    private fun runProjectAudit(
        project: Project,
        canonicalRoot: Path,
        rootVf: VirtualFile,
        options: AuditOptions,
        crystalVersion: String?,
        stdlibPath: String?
    ): AuditReport {
        val eligibleFiles = collectEligibleFiles(canonicalRoot, rootVf, options.subdir)
        val findings = mutableListOf<DiagnosticFinding>()
        val profileEntries = mutableListOf<FileProfileEntry>()
        val elapsedNanos = measureNanoTime {
            for (targetFile in eligibleFiles) {
                val result = auditFileWithProfile(
                    project = project,
                    relativePath = targetFile.relativePath,
                    vf = targetFile.virtualFile,
                    profile = options.profile
                )
                findings.addAll(result.findings)
                result.profileEntry?.let { profileEntries.add(it) }
            }
        }
        val normalized = normalizeFindings(findings)
        return AuditReport(
            metadata = AuditMetadata(
                target = canonicalRoot.toString(),
                gitRevision = resolveGitRevision(canonicalRoot),
                pluginVersion = options.pluginVersion,
                crystalVersion = crystalVersion ?: "not found",
                stdlibPath = stdlibPath ?: "skipped",
                filesAudited = eligibleFiles.size,
                elapsedMs = elapsedNanos / 1_000_000L
            ),
            diagnostics = normalized,
            profileEntries = profileEntries
        )
    }

    private fun auditFile(
        project: Project,
        relativePath: String,
        vf: VirtualFile
    ): List<DiagnosticFinding> = auditFileWithProfile(
        project = project,
        relativePath = relativePath,
        vf = vf,
        profile = false
    ).findings

    private fun auditFileWithProfile(
        project: Project,
        relativePath: String,
        vf: VirtualFile,
        profile: Boolean,
        slowFileThresholdMs: Long = SLOW_FILE_BREAKDOWN_THRESHOLD_MS
    ): FileAuditResult {
        if (profile) {
            CrystalTypeSetResolver.resetSessionConstructionCount()
        }
        var psiFile: PsiFile? = null
        var document: Document? = null
        var parseNanos = 0L
        var daemonNanos = 0L
        var lineCount = 0
        val byteSize = vf.length
        val findings = mutableListOf<DiagnosticFinding>()

        val totalNanos = measureNanoTime {
            parseNanos = measureNanoTime {
                ApplicationManager.getApplication().runReadAction {
                    val found = PsiManager.getInstance(project).findFile(vf) ?: return@runReadAction
                    if (profile) {
                        // Force full PSI parse so initial parse time is isolated from highlighting.
                        found.node
                        found.firstChild
                        PsiTreeUtil.hasErrorElements(found)
                    }
                    val doc = PsiDocumentManager.getInstance(project).getDocument(found)
                    psiFile = found
                    document = doc
                    if (doc != null) {
                        lineCount = doc.lineCount
                    }
                }
            }
            val activePsi = psiFile ?: return FileAuditResult(emptyList(), null)
            val activeDoc = document ?: return FileAuditResult(emptyList(), null)

            var editor: Editor? = null
            var createdEditor = false
            try {
                runInEdtAndWait {
                    val opened = FileEditorManager.getInstance(project)
                        .openTextEditor(OpenFileDescriptor(project, vf), true)
                    if (opened != null) {
                        editor = opened
                    } else {
                        editor = EditorFactory.getInstance().createEditor(activeDoc, project, vf, false)
                        createdEditor = true
                    }
                }

                val activeEditor = requireNotNull(editor)
                daemonNanos = measureNanoTime {
                    CodeInsightTestFixtureImpl.instantiateAndRun(activePsi, activeEditor, intArrayOf(), false)
                    (DaemonCodeAnalyzer.getInstance(project) as? DaemonCodeAnalyzerImpl)?.let { daemon ->
                        val future = ApplicationManager.getApplication().executeOnPooledThread {
                            daemon.waitForExternalAnnotators(30, TimeUnit.SECONDS)
                        }
                        TestDaemonCodeAnalyzerImpl.waitWhilePumping(future)
                    }
                    runInEdtAndWait {
                        PlatformTestUtil.dispatchAllInvocationEventsInIdeEventQueue()
                    }
                }

                val highlights = ApplicationManager.getApplication().runReadAction<List<HighlightInfo>> {
                    DaemonCodeAnalyzerImpl.getHighlights(activeDoc, HighlightSeverity.WEAK_WARNING, project)
                }
                findings.addAll(
                    ApplicationManager.getApplication().runReadAction<List<DiagnosticFinding>> {
                        extractFindings(relativePath, activePsi, activeDoc, highlights)
                    }
                )
            } finally {
                val toClose = editor
                if (toClose != null) {
                    runInEdtAndWait {
                        if (createdEditor) {
                            EditorFactory.getInstance().releaseEditor(toClose)
                        } else {
                            FileEditorManager.getInstance(project).closeFile(vf)
                        }
                        PlatformTestUtil.dispatchAllInvocationEventsInIdeEventQueue()
                    }
                }
            }
        }

        if (!profile) {
            return FileAuditResult(findings, null)
        }

        val sessions = CrystalTypeSetResolver.sessionConstructionCount()
        val totalMs = totalNanos / 1_000_000L
        val parseMs = parseNanos / 1_000_000L
        val daemonMs = daemonNanos / 1_000_000L
        val activePsi = psiFile
        val breakdown = if (totalMs > slowFileThresholdMs && activePsi != null && activePsi.isValid) {
            collectSlowFileBreakdown(project, activePsi)
        } else {
            emptyList()
        }
        return FileAuditResult(
            findings = findings,
            profileEntry = FileProfileEntry(
                path = relativePath,
                totalMs = totalMs,
                parseMs = parseMs,
                daemonMs = daemonMs,
                sessions = sessions,
                lineCount = lineCount,
                byteSize = byteSize,
                breakdown = breakdown
            )
        )
    }

    private fun collectSlowFileBreakdown(
        project: Project,
        psiFile: PsiFile
    ): List<FilePhaseTiming> {
        val phases = mutableListOf<FilePhaseTiming>()
        val annotators = ApplicationManager.getApplication().runReadAction<List<com.intellij.lang.annotation.Annotator>> {
            LanguageAnnotators.INSTANCE.allForLanguage(psiFile.language)
        }
        for (annotator in annotators) {
            val name = annotator::class.java.simpleName.ifBlank { annotator::class.java.name }
            CrystalTypeSetResolver.resetSessionConstructionCount()
            var annotationCount = 0
            val nanos = measureNanoTime {
                val indicator = DaemonProgressIndicator()
                ProgressManager.getInstance().runProcess({
                    ApplicationManager.getApplication().runReadAction {
                        val holder = AnnotationHolderImpl(AnnotationSession(psiFile), false)
                        SyntaxTraverser.psiTraverser(psiFile).forEach { element: PsiElement ->
                            holder.runAnnotatorWithContext(element, annotator)
                        }
                        annotationCount = holder.size
                    }
                }, indicator)
            }
            phases.add(
                FilePhaseTiming(
                    name = "Annotator:$name",
                    elapsedMs = nanos / 1_000_000L,
                    sessions = CrystalTypeSetResolver.sessionConstructionCount(),
                    findingsCount = annotationCount
                )
            )
        }

        val inspectionManager = InspectionManager.getInstance(project)
        val profile = ProjectInspectionProfileManager.getInstance(project).currentProfile
        val enabledTools = ApplicationManager.getApplication().runReadAction<List<LocalInspectionToolWrapper>> {
            profile.getAllTools()
                .filter { it.isEnabled }
                .mapNotNull { it.tool as? LocalInspectionToolWrapper }
                .filter { it.isApplicable(psiFile.language) }
        }
        for (wrapper in enabledTools) {
            CrystalTypeSetResolver.resetSessionConstructionCount()
            var problemCount = 0
            val nanos = measureNanoTime {
                val indicator = DaemonProgressIndicator()
                ProgressManager.getInstance().runProcess({
                    ApplicationManager.getApplication().runReadAction {
                        if (wrapper.tool.isAvailableForFile(psiFile)) {
                            val results = InspectionEngine.inspectEx(
                                listOf(wrapper),
                                psiFile,
                                inspectionManager,
                                true,
                                indicator
                            )
                            problemCount = results.values.sumOf { it.size }
                        }
                    }
                }, indicator)
            }
            phases.add(
                FilePhaseTiming(
                    name = wrapper.shortName,
                    elapsedMs = nanos / 1_000_000L,
                    sessions = CrystalTypeSetResolver.sessionConstructionCount(),
                    findingsCount = problemCount
                )
            )
        }

        return phases.sortedWith(
            compareByDescending<FilePhaseTiming> { it.elapsedMs }
                .thenByDescending { it.sessions }
                .thenBy { it.name }
        )
    }

    private fun extractFindings(
        relativePath: String,
        psiFile: PsiFile,
        document: Document,
        highlights: List<HighlightInfo>
    ): List<DiagnosticFinding> {
        val result = mutableListOf<DiagnosticFinding>()
        for (info in highlights) {
            if (info.severity < HighlightSeverity.WEAK_WARNING) continue
            val rawMessage = info.description?.takeIf { it.isNotBlank() }
                ?: info.toolTip?.let { StringUtil.removeHtmlTags(it) }?.takeIf { it.isNotBlank() }
                ?: continue
            val offset = info.startOffset.coerceIn(0, document.textLength)
            val lineZero = document.getLineNumber(offset)
            val lineStart = document.getLineStartOffset(lineZero)
            val line = lineZero + 1
            val column = (offset - lineStart) + 1
            val severity = when {
                info.severity >= HighlightSeverity.ERROR -> "ERROR"
                info.severity >= HighlightSeverity.WARNING -> "WARNING"
                else -> "WEAK_WARNING"
            }
            val category = classifyCategory(psiFile, offset, info, rawMessage)
            result.add(
                DiagnosticFinding(
                    path = relativePath,
                    line = line,
                    column = column,
                    severity = severity,
                    category = category,
                    injected = info.isFromInjection,
                    message = rawMessage
                )
            )
        }
        return result
    }

    private fun classifyCategory(
        psiFile: PsiFile,
        offset: Int,
        info: HighlightInfo,
        message: String
    ): String {
        val toolId = info.inspectionToolId?.takeIf { it.isNotBlank() }
        if (toolId != null) return toolId
        if (AMEBA_SUFFIX_REGEX.containsMatchIn(message)) return "Ameba"
        if (message == CrystalUnionContinuationAnnotator.MESSAGE) return "CrystalUnionContinuationAnnotator"
        if (isCrystalAnnotatorMessage(message)) return "CrystalAnnotator"
        val elementAtOffset = psiFile.findElementAt(offset)
        if (elementAtOffset != null && PsiTreeUtil.getParentOfType(elementAtOffset, CrystalMacroBody::class.java, false) != null) {
            return "CrystalAnnotator"
        }
        if (info.type == HighlightInfoType.ERROR) return "SyntaxError"
        return info.externalSourceId?.takeIf { it.isNotBlank() } ?: "CrystalAnnotator"
    }

    private fun isCrystalAnnotatorMessage(message: String): Boolean {
        return message.startsWith("Invalid regex escape:") ||
            message.startsWith("Missing heredoc end delimiter ") ||
            message.startsWith("Heredoc end delimiter ") ||
            message.startsWith("Unterminated char literal")
    }

    private fun collectEligibleFiles(
        canonicalRoot: Path,
        rootVf: VirtualFile,
        subdir: String = "",
    ): List<AuditTargetFile> {
        val normalizedSubdir = normalizeSubdirFilter(canonicalRoot, subdir)
        val hasShardYml = rootVf.findChild("shard.yml")?.let { !it.isDirectory } == true
        val collected = linkedMapOf<String, AuditTargetFile>()

        fun visit(file: VirtualFile) {
            if (file.`is`(VFileProperty.SYMLINK)) return
            if (file.isDirectory) {
                if (file.name.startsWith('.')) return
                if (hasShardYml && file.parent == rootVf && file.name == "lib") return
                file.children.forEach(::visit)
            } else {
                val isRootShardYml = file.parent == rootVf && file.name == "shard.yml"
                val ext = file.extension
                if (ext == "cr" || ext == "ecr" || isRootShardYml) {
                    val rel = canonicalRoot.relativize(Paths.get(file.path)).toString().replace('\\', '/')
                    if (normalizedSubdir.isEmpty() || rel == normalizedSubdir || rel.startsWith("$normalizedSubdir/")) {
                        collected[rel] = AuditTargetFile(rel, file)
                    }
                }
            }
        }

        visit(rootVf)
        return collected.values.sortedBy { it.relativePath }
    }

    private fun normalizeSubdirFilter(canonicalRoot: Path, rawSubdir: String): String {
        val trimmed = rawSubdir.trim().replace('\\', '/').trim('/')
        if (trimmed.isEmpty() || trimmed == ".") return ""
        val candidate = canonicalRoot.resolve(trimmed).normalize()
        require(candidate.startsWith(canonicalRoot)) {
            "Audit subdir '$rawSubdir' escapes target root '$canonicalRoot'"
        }
        require(Files.exists(candidate)) {
            "Audit subdir does not exist under target root: $candidate"
        }
        return canonicalRoot.relativize(candidate).toString().replace('\\', '/')
    }

    private fun configureInspectionProfile(
        project: Project,
        includePlatform: Boolean,
        includeParseInspection: Boolean
    ) {
        val prevInit = InspectionProfileImpl.INIT_INSPECTIONS
        InspectionProfileImpl.INIT_INSPECTIONS = true
        try {
            val profileManager = ProjectInspectionProfileManager.getInstance(project)
            var profile = profileManager.currentProfile
            profile.initInspectionTools(project)
            if (profile.getAllTools().isEmpty()) {
                profile = InspectionProfileImpl("CrystalAudit", InspectionToolRegistrar.getInstance(), null)
                profile.initInspectionTools(project)
                profileManager.addProfile(profile)
                profileManager.setCurrentProfile(profile)
            }
            for (toolState in profile.getAllTools()) {
                val tool = toolState.tool
                val isCrystalTool = tool.groupDisplayName == "Crystal" ||
                    tool.shortName.startsWith("Crystal") ||
                    tool.shortName == "Ameba"
                val desiredEnabled = if (isCrystalTool) {
                    if (tool.shortName == "CrystalParseError") includeParseInspection else tool.isEnabledByDefault
                } else {
                    if (includePlatform) toolState.isEnabled else false
                }
                if (toolState.isEnabled != desiredEnabled) {
                    profile.setToolEnabled(tool.shortName, desiredEnabled, project)
                }
            }
            profile.profileChanged()
        } finally {
            InspectionProfileImpl.INIT_INSPECTIONS = prevInit
        }
    }

    private fun snapshotProfileStates(project: Project): Map<String, Boolean> {
        val profile = ProjectInspectionProfileManager.getInstance(project).currentProfile
        return profile.getAllTools().associate { it.tool.shortName to it.isEnabled }
    }

    private fun restoreProfileStates(project: Project, saved: Map<String, Boolean>) {
        val profile = ProjectInspectionProfileManager.getInstance(project).currentProfile
        for ((shortName, enabled) in saved) {
            val current = profile.getToolsOrNull(shortName, project)?.isEnabled
            if (current != null && current != enabled) {
                profile.setToolEnabled(shortName, enabled, project)
            }
        }
        profile.profileChanged()
    }

    private fun ensureModuleAndContentRoot(
        project: Project,
        canonicalRoot: Path,
        rootVf: VirtualFile
    ): Path? {
        val modules = ModuleManager.getInstance(project).modules
        if (modules.isNotEmpty()) {
            val hasContentRoot = modules.any { module ->
                com.intellij.openapi.roots.ModuleRootManager.getInstance(module).contentRoots.isNotEmpty()
            }
            if (hasContentRoot) return null
        }
        val tempDir = Files.createTempDirectory("crystal-audit-iml-")
        val module = if (modules.isNotEmpty()) {
            modules[0]
        } else {
            val imlPath = tempDir.resolve("audit-target.iml")
            WriteAction.computeAndWait<com.intellij.openapi.module.Module, RuntimeException> {
                ModuleManager.getInstance(project).newModule(imlPath, EmptyModuleType.EMPTY_MODULE)
            }
        }
        ModuleRootModificationUtil.updateModel(module) { model ->
            val entry = model.addContentEntry(rootVf)
            if (rootVf.findChild("shard.yml") != null) {
                rootVf.findChild("spec")?.takeIf { it.isDirectory }?.let { specDir ->
                    entry.addSourceFolder(specDir, JavaSourceRootType.TEST_SOURCE)
                }
            }
        }
        return tempDir
    }

    private fun waitForProjectReady(project: Project) {
        if (ApplicationManager.getApplication().isDispatchThread) {
            IndexingTestUtil.waitUntilIndexesAreReady(project)
            PlatformTestUtil.dispatchAllInvocationEventsInIdeEventQueue()
        } else {
            DumbService.getInstance(project).waitForSmartMode()
            IndexingTestUtil.waitUntilIndexesAreReady(project)
        }
    }

    private fun normalizeFindings(findings: List<DiagnosticFinding>): List<DiagnosticFinding> {
        return findings
            .distinct()
            .sortedWith(
                compareBy<DiagnosticFinding>(
                    { it.path },
                    { it.line },
                    { it.column },
                    { it.severity },
                    { it.category },
                    { it.injected },
                    { it.message }
                )
            )
    }

    private fun writeReports(reportDir: Path, report: AuditReport) {
        Files.createDirectories(reportDir)
        val bySeverity = linkedMapOf(
            "ERROR" to report.diagnostics.count { it.severity == "ERROR" },
            "WARNING" to report.diagnostics.count { it.severity == "WARNING" },
            "WEAK_WARNING" to report.diagnostics.count { it.severity == "WEAK_WARNING" }
        )
        val byCategory = report.diagnostics.groupingBy { it.category }.eachCount().toSortedMap()

        val txtContent = buildString {
            appendLine("Crystal programmatic diagnostic audit")
            appendLine("====================================")
            appendLine("Target: ${report.metadata.target}")
            appendLine("Git revision: ${report.metadata.gitRevision}")
            appendLine("Plugin version: ${report.metadata.pluginVersion}")
            appendLine("Crystal version: ${report.metadata.crystalVersion}")
            appendLine("Stdlib path: ${report.metadata.stdlibPath}")
            appendLine("Files audited: ${report.metadata.filesAudited}")
            appendLine("Elapsed ms: ${report.metadata.elapsedMs}")
            appendLine("Total diagnostics: ${report.diagnostics.size}")
            appendLine("By severity: ERROR=${bySeverity["ERROR"]}, WARNING=${bySeverity["WARNING"]}, WEAK_WARNING=${bySeverity["WEAK_WARNING"]}")
            if (byCategory.isNotEmpty()) {
                appendLine("By category:")
                byCategory.forEach { (category, count) ->
                    appendLine("  $category: $count")
                }
            }
            appendLine()
            appendLine("Findings")
            appendLine("--------")
            if (report.diagnostics.isEmpty()) {
                appendLine("(none)")
            } else {
                report.diagnostics.forEach { d ->
                    val injSuffix = if (d.injected) " [injected]" else ""
                    appendLine("${d.path}:${d.line}:${d.column}: [${d.severity}] [${d.category}]$injSuffix ${d.message}")
                }
            }
        }
        Files.writeString(reportDir.resolve("report.txt"), txtContent, StandardCharsets.UTF_8)

        val tsvContent = buildString {
            appendLine("path\tline\tcolumn\tseverity\tcategory\tinjected\tmessage")
            report.diagnostics.forEach { d ->
                appendLine(
                    listOf(
                        d.path,
                        d.line.toString(),
                        d.column.toString(),
                        d.severity,
                        d.category,
                        d.injected.toString(),
                        d.message
                    ).joinToString("\t") { sanitizeTsv(it) }
                )
            }
        }
        Files.writeString(reportDir.resolve("diagnostics.tsv"), tsvContent, StandardCharsets.UTF_8)

        val jsonContent = buildJsonReport(report, bySeverity, byCategory)
        Files.writeString(reportDir.resolve("diagnostics.json"), jsonContent, StandardCharsets.UTF_8)
    }

    private fun writeProfileReports(reportDir: Path, report: AuditReport) {
        Files.createDirectories(reportDir)
        val sorted = report.profileEntries.sortedWith(
            compareByDescending<FileProfileEntry> { it.totalMs }
                .thenBy { it.path }
        )
        val totalFileMs = sorted.sumOf { it.totalMs }
        val totalParseMs = sorted.sumOf { it.parseMs }
        val totalDaemonMs = sorted.sumOf { it.daemonMs }
        val totalSessions = sorted.sumOf { it.sessions }
        val slowFiles = sorted.filter { it.breakdown.isNotEmpty() }

        val txtContent = buildString {
            appendLine("Crystal diagnostic audit profile")
            appendLine("================================")
            appendLine("Target: ${report.metadata.target}")
            appendLine("Files profiled: ${sorted.size}")
            appendLine("Slow-file breakdown threshold: > $SLOW_FILE_BREAKDOWN_THRESHOLD_MS ms")
            appendLine("Total file audit ms: $totalFileMs")
            appendLine("Total parse ms: $totalParseMs")
            appendLine("Total daemon ms: $totalDaemonMs")
            appendLine("Total CrystalTypeResolutionSession count: $totalSessions")
            appendLine()
            appendLine("Per-file timings (sorted by totalMs desc)")
            appendLine("-----------------------------------------")
            if (sorted.isEmpty()) {
                appendLine("(none)")
            } else {
                for (entry in sorted) {
                    appendLine(
                        "${entry.totalMs} ms | parse=${entry.parseMs} ms | daemon=${entry.daemonMs} ms | " +
                            "sessions=${entry.sessions} | lines=${entry.lineCount} | bytes=${entry.byteSize} | ${entry.path}"
                    )
                }
            }
            appendLine()
            appendLine("Slow-file phase & inspection breakdowns (> $SLOW_FILE_BREAKDOWN_THRESHOLD_MS ms)")
            appendLine("---------------------------------------------------")
            if (slowFiles.isEmpty()) {
                appendLine("(none)")
            } else {
                for (entry in slowFiles) {
                    appendLine(
                        "${entry.path} (total=${entry.totalMs} ms, parse=${entry.parseMs} ms, " +
                            "daemon=${entry.daemonMs} ms, sessions=${entry.sessions}, " +
                            "lines=${entry.lineCount}, bytes=${entry.byteSize}):"
                    )
                    for (phase in entry.breakdown) {
                        appendLine(
                            "  ${phase.name}: ${phase.elapsedMs} ms (sessions=${phase.sessions}, findings=${phase.findingsCount})"
                        )
                    }
                }
            }
        }
        Files.writeString(reportDir.resolve("profile.txt"), txtContent, StandardCharsets.UTF_8)

        val tsvContent = buildString {
            appendLine("path\ttotalMs\tparseMs\tdaemonMs\tsessions\tlines\tbytes\tbreakdown")
            for (entry in sorted) {
                val breakdownSummary = entry.breakdown.joinToString(";") { phase ->
                    "${phase.name}=${phase.elapsedMs}ms(sessions=${phase.sessions},findings=${phase.findingsCount})"
                }
                appendLine(
                    listOf(
                        entry.path,
                        entry.totalMs.toString(),
                        entry.parseMs.toString(),
                        entry.daemonMs.toString(),
                        entry.sessions.toString(),
                        entry.lineCount.toString(),
                        entry.byteSize.toString(),
                        breakdownSummary
                    ).joinToString("\t") { sanitizeTsv(it) }
                )
            }
        }
        Files.writeString(reportDir.resolve("profile.tsv"), tsvContent, StandardCharsets.UTF_8)
    }

    private fun buildJsonReport(
        report: AuditReport,
        bySeverity: Map<String, Int>,
        byCategory: Map<String, Int>
    ): String = buildString {
        appendLine("{")
        appendLine("  \"metadata\": {")
        appendLine("    \"target\": ${jsonString(report.metadata.target)},")
        appendLine("    \"gitRevision\": ${jsonString(report.metadata.gitRevision)},")
        appendLine("    \"pluginVersion\": ${jsonString(report.metadata.pluginVersion)},")
        appendLine("    \"crystalVersion\": ${jsonString(report.metadata.crystalVersion)},")
        appendLine("    \"stdlibPath\": ${jsonString(report.metadata.stdlibPath)},")
        appendLine("    \"filesAudited\": ${report.metadata.filesAudited},")
        appendLine("    \"elapsedMs\": ${report.metadata.elapsedMs}")
        appendLine("  },")
        appendLine("  \"summary\": {")
        appendLine("    \"total\": ${report.diagnostics.size},")
        appendLine("    \"bySeverity\": {")
        bySeverity.entries.forEachIndexed { idx, (k, v) ->
            val comma = if (idx < bySeverity.size - 1) "," else ""
            appendLine("      ${jsonString(k)}: $v$comma")
        }
        appendLine("    },")
        appendLine("    \"byCategory\": {")
        byCategory.entries.forEachIndexed { idx, (k, v) ->
            val comma = if (idx < byCategory.size - 1) "," else ""
            appendLine("      ${jsonString(k)}: $v$comma")
        }
        appendLine("    }")
        appendLine("  },")
        appendLine("  \"diagnostics\": [")
        report.diagnostics.forEachIndexed { idx, d ->
            val comma = if (idx < report.diagnostics.size - 1) "," else ""
            appendLine("    {")
            appendLine("      \"path\": ${jsonString(d.path)},")
            appendLine("      \"line\": ${d.line},")
            appendLine("      \"column\": ${d.column},")
            appendLine("      \"severity\": ${jsonString(d.severity)},")
            appendLine("      \"category\": ${jsonString(d.category)},")
            appendLine("      \"injected\": ${d.injected},")
            appendLine("      \"message\": ${jsonString(d.message)}")
            appendLine("    }$comma")
        }
        appendLine("  ]")
        appendLine("}")
    }

    private fun jsonString(value: String): String = buildString {
        append('"')
        for (ch in value) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code < 0x20) {
                    append("\\u%04x".format(ch.code))
                } else {
                    append(ch)
                }
            }
        }
        append('"')
    }

    private fun sanitizeTsv(value: String): String =
        value.replace('\t', ' ').replace('\r', ' ').replace('\n', ' ')

    private fun printReportToStdout(report: AuditReport, reportDir: Path) {
        val text = Files.readString(reportDir.resolve("report.txt"))
        print(text)
        println("Reports written to: $reportDir")
    }

    private fun evaluateFailThreshold(failOn: FailOn, findings: List<DiagnosticFinding>): String? {
        val errors = findings.count { it.severity == "ERROR" }
        val warnings = findings.count { it.severity == "WARNING" }
        val weak = findings.count { it.severity == "WEAK_WARNING" }
        return when (failOn) {
            FailOn.NONE -> null
            FailOn.ERROR -> if (errors > 0) "Audit failed (--fail-on error): $errors error(s) found" else null
            FailOn.WARNING -> if (errors + warnings > 0) {
                "Audit failed (--fail-on warning): $errors error(s), $warnings warning(s) found"
            } else null
            FailOn.ANY -> if (findings.isNotEmpty()) {
                "Audit failed (--fail-on any): $errors error(s), $warnings warning(s), $weak weak warning(s) found"
            } else null
        }
    }

    private fun resolveGitRevision(root: Path): String {
        return try {
            val check = ProcessBuilder("git", "-C", root.toString(), "rev-parse", "--is-inside-work-tree")
                .redirectErrorStream(true)
                .start()
            val inside = check.inputStream.bufferedReader().readText().trim()
            if (check.waitFor() != 0 || inside != "true") return "not-a-git-worktree"
            val rev = ProcessBuilder("git", "-C", root.toString(), "rev-parse", "HEAD")
                .redirectErrorStream(true)
                .start()
            val head = rev.inputStream.bufferedReader().readText().trim()
            if (rev.waitFor() == 0 && head.isNotBlank()) head else "not-a-git-worktree"
        } catch (_: Exception) {
            "not-a-git-worktree"
        }
    }

    private fun writeBasePathFile(relativePath: String, content: String): VirtualFile {
        var vf: VirtualFile? = null
        ApplicationManager.getApplication().runWriteAction {
            val base = requireNotNull(project.basePath)
            val parentRel = relativePath.substringBeforeLast('/', "")
            val parent = VfsUtil.createDirectories(if (parentRel.isEmpty()) base else "$base/$parentRel")
            val name = relativePath.substringAfterLast('/')
            val file = parent.findChild(name) ?: parent.createChildData(this, name)
            VfsUtil.saveText(file, content)
            vf = file
        }
        return requireNotNull(vf)
    }

    private fun cleanupBasePathFiles(vararg paths: String) {
        val base = project.basePath ?: return
        ApplicationManager.getApplication().runWriteAction {
            for (path in paths) {
                LocalFileSystem.getInstance().findFileByPath("$base/$path")?.delete(this@CrystalDiagnosticAuditTest)
            }
        }
    }

    private data class AuditTargetFile(val relativePath: String, val virtualFile: VirtualFile)

    private data class AuditOptions(
        val subdir: String = "",
        val crystalPath: String,
        val amebaEnabled: Boolean,
        val includePlatform: Boolean,
        val includeParseInspection: Boolean,
        val failOn: FailOn,
        val pluginVersion: String,
        val profile: Boolean = false
    )

    private data class FilePhaseTiming(
        val name: String,
        val elapsedMs: Long,
        val sessions: Long,
        val findingsCount: Int
    )

    private data class FileProfileEntry(
        val path: String,
        val totalMs: Long,
        val parseMs: Long,
        val daemonMs: Long,
        val sessions: Long,
        val lineCount: Int,
        val byteSize: Long,
        val breakdown: List<FilePhaseTiming>
    )

    private data class FileAuditResult(
        val findings: List<DiagnosticFinding>,
        val profileEntry: FileProfileEntry? = null
    )

    private data class AuditMetadata(
        val target: String,
        val gitRevision: String,
        val pluginVersion: String,
        val crystalVersion: String,
        val stdlibPath: String,
        val filesAudited: Int,
        val elapsedMs: Long
    )

    private data class DiagnosticFinding(
        val path: String,
        val line: Int,
        val column: Int,
        val severity: String,
        val category: String,
        val injected: Boolean,
        val message: String
    )

    private data class AuditReport(
        val metadata: AuditMetadata,
        val diagnostics: List<DiagnosticFinding>,
        val profileEntries: List<FileProfileEntry> = emptyList()
    )

    private enum class FailOn {
        NONE, ERROR, WARNING, ANY;

        companion object {
            fun parse(raw: String?): FailOn {
                return when (raw?.trim()?.lowercase()) {
                    null, "", "none" -> NONE
                    "error" -> ERROR
                    "warning" -> WARNING
                    "any" -> ANY
                    else -> error("Unsupported failOn value '$raw'; expected none|error|warning|any")
                }
            }
        }
    }

    companion object {
        private const val ENABLED_PROPERTY = "crystal.diagnostic.audit.enabled"
        private const val ROOT_PROPERTY = "crystal.diagnostic.audit.root"
        private const val SUBDIR_PROPERTY = "crystal.diagnostic.audit.subdir"
        private const val REPORT_DIR_PROPERTY = "crystal.diagnostic.audit.reportDir"
        private const val DEFAULT_REPORT_BASE_DIR_PROPERTY = "crystal.diagnostic.audit.defaultReportBaseDir"
        private const val CRYSTAL_PATH_PROPERTY = "crystal.diagnostic.audit.crystalPath"
        private const val AMEBA_ENABLED_PROPERTY = "crystal.diagnostic.audit.amebaEnabled"
        private const val INCLUDE_PLATFORM_PROPERTY = "crystal.diagnostic.audit.includePlatform"
        private const val INCLUDE_PARSE_INSPECTION_PROPERTY = "crystal.diagnostic.audit.includeParseInspection"
        private const val FAIL_ON_PROPERTY = "crystal.diagnostic.audit.failOn"
        private const val PLUGIN_VERSION_PROPERTY = "crystal.diagnostic.audit.pluginVersion"
        private const val PROFILE_PROPERTY = "crystal.diagnostic.audit.profile"
        private const val SLOW_FILE_BREAKDOWN_THRESHOLD_MS = 500L

        private val AMEBA_SUFFIX_REGEX = Regex("""\[Ameba: [^\]]+]$""")
    }
}
