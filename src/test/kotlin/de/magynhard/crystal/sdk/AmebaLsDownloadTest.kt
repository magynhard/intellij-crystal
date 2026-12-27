package de.magynhard.crystal.sdk

import com.intellij.openapi.util.SystemInfo
import com.intellij.openapi.util.io.FileUtil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.zip.GZIPOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class AmebaLsDownloadTest {

    private val sampleDigest = "a".repeat(64)

    private val sampleReleaseJson = """
        {
          "tag_name": "v0.2.1",
          "assets": [
            {
              "name": "ameba-ls-0.2.1-linux-musl-x86_64.tar.gz",
              "browser_download_url": "https://github.com/crystal-ameba/ameba-ls/releases/download/v0.2.1/ameba-ls-0.2.1-linux-musl-x86_64.tar.gz",
              "digest": "sha256:$sampleDigest"
            },
            {
              "name": "ameba-ls-0.2.1-linux-musl-aarch64.tar.gz",
              "browser_download_url": "https://github.com/crystal-ameba/ameba-ls/releases/download/v0.2.1/ameba-ls-0.2.1-linux-musl-aarch64.tar.gz"
            },
            {
              "name": "ameba-ls-0.2.1-darwin-aarch64.tar.gz",
              "browser_download_url": "https://github.com/crystal-ameba/ameba-ls/releases/download/v0.2.1/ameba-ls-0.2.1-darwin-aarch64.tar.gz"
            },
            {
              "name": "ameba-ls-0.2.1-darwin-x86_64.tar.gz",
              "browser_download_url": "https://github.com/crystal-ameba/ameba-ls/releases/download/v0.2.1/ameba-ls-0.2.1-darwin-x86_64.tar.gz"
            },
            {
              "name": "ameba-ls-0.2.1-windows-msvc-x86_64.zip",
              "browser_download_url": "https://github.com/crystal-ameba/ameba-ls/releases/download/v0.2.1/ameba-ls-0.2.1-windows-msvc-x86_64.zip"
            },
            {
              "name": "evil.tar.gz",
              "browser_download_url": "https://example.com/evil.tar.gz"
            }
          ]
        }
    """.trimIndent()

    @Test
    fun testParseReleaseJsonAndFiltersUntrustedUrls() {
        val release = AmebaLsDownload.parseReleaseJson(sampleReleaseJson)
        assertNotNull(release)
        assertEquals("v0.2.1", release!!.tagName)
        assertEquals("0.2.1", release.version)
        assertEquals(5, release.assets.size)
        assertEquals(sampleDigest, release.assets.first().sha256)
        assertNull(release.assets[1].sha256)
    }

    @Test
    fun testParseReleaseJsonRejectsOldVersionsAndInvalidInput() {
        val old = """{"tag_name":"v0.2.0","assets":[{"name":"a","browser_download_url":"https://github.com/crystal-ameba/ameba-ls/releases/download/v0.2.0/a"}]}"""
        assertNull(AmebaLsDownload.parseReleaseJson(old))
        assertNull(AmebaLsDownload.parseReleaseJson("not json"))
        assertNull(AmebaLsDownload.parseReleaseJson(""))
    }

    @Test
    fun testSelectAssetCoversAllSupportedPlatforms() {
        val release = requireNotNull(AmebaLsDownload.parseReleaseJson(sampleReleaseJson))
        assertEquals(
            "ameba-ls-0.2.1-linux-musl-x86_64.tar.gz",
            AmebaLsDownload.selectAsset(release, AmebaLsDownload.OsFamily.LINUX, AmebaLsDownload.CpuArch.X86_64)?.name
        )
        assertEquals(
            "ameba-ls-0.2.1-linux-musl-aarch64.tar.gz",
            AmebaLsDownload.selectAsset(release, AmebaLsDownload.OsFamily.LINUX, AmebaLsDownload.CpuArch.AARCH64)?.name
        )
        assertEquals(
            "ameba-ls-0.2.1-darwin-aarch64.tar.gz",
            AmebaLsDownload.selectAsset(release, AmebaLsDownload.OsFamily.MACOS, AmebaLsDownload.CpuArch.AARCH64)?.name
        )
        assertEquals(
            "ameba-ls-0.2.1-darwin-x86_64.tar.gz",
            AmebaLsDownload.selectAsset(release, AmebaLsDownload.OsFamily.MACOS, AmebaLsDownload.CpuArch.X86_64)?.name
        )
        assertEquals(
            "ameba-ls-0.2.1-windows-msvc-x86_64.zip",
            AmebaLsDownload.selectAsset(release, AmebaLsDownload.OsFamily.WINDOWS, AmebaLsDownload.CpuArch.X86_64)?.name
        )
        assertEquals(
            "ameba-ls-0.2.1-windows-msvc-x86_64.zip",
            AmebaLsDownload.selectAsset(release, AmebaLsDownload.OsFamily.WINDOWS, AmebaLsDownload.CpuArch.AARCH64)?.name
        )
        assertNull(AmebaLsDownload.selectAsset(release, AmebaLsDownload.OsFamily.OTHER, AmebaLsDownload.CpuArch.X86_64))
    }

    @Test
    fun testVerifySha256() {
        val temp = FileUtil.createTempFile("ameba-ls-sha-", ".bin", true)
        try {
            val content = "hello ameba-ls".toByteArray(StandardCharsets.UTF_8)
            temp.writeBytes(content)
            val expected = MessageDigest.getInstance("SHA-256").digest(content).joinToString("") { "%02x".format(it) }
            assertTrue(AmebaLsDownload.verifySha256(temp, expected))
            assertTrue(AmebaLsDownload.verifySha256(temp, expected.uppercase()))
            assertFalse(AmebaLsDownload.verifySha256(temp, "0".repeat(64)))
            assertFalse(AmebaLsDownload.verifySha256(temp, "short"))
        } finally {
            FileUtil.delete(temp)
        }
    }

    @Test
    fun testExtractAndInstallTarGz() {
        val tempDir = FileUtil.createTempDirectory("ameba-ls-tar-test", null)
        try {
            val archive = File(tempDir, "ameba-ls-0.2.1-linux-musl-x86_64.tar.gz")
            writeTarGz(
                archive,
                mapOf(
                    "ameba-ls.dwarf" to "debug".toByteArray(),
                    "ameba-ls" to "#!/bin/sh\necho 0.2.1\n".toByteArray()
                )
            )
            val targetDir = File(tempDir, "installed/0.2.1")
            val result = AmebaLsDownload.extractAndInstall(
                archive = archive,
                isZip = false,
                targetDir = targetDir,
                executableNames = listOf("ameba-ls"),
                validator = { "0.2.1" }
            )
            assertTrue(result is AmebaLsDownload.InstallResult.Installed)
            val installed = result as AmebaLsDownload.InstallResult.Installed
            assertEquals("0.2.1", installed.version)
            val bin = File(installed.binaryPath)
            assertTrue(bin.isFile)
            if (!SystemInfo.isWindows) assertTrue(bin.canExecute())
            assertFalse(File(targetDir, "ameba-ls.dwarf").exists())
        } finally {
            FileUtil.delete(tempDir)
        }
    }

    @Test
    fun testExtractAndInstallZipRejectsOldVersion() {
        val tempDir = FileUtil.createTempDirectory("ameba-ls-zip-test", null)
        try {
            val archive = File(tempDir, "ameba-ls-0.2.1-windows-msvc-x86_64.zip")
            ZipOutputStream(FileOutputStream(archive)).use { zip ->
                zip.putNextEntry(ZipEntry("ameba-ls.pdb"))
                zip.write("pdb".toByteArray())
                zip.closeEntry()
                zip.putNextEntry(ZipEntry("ameba-ls.exe"))
                zip.write("fake-exe".toByteArray())
                zip.closeEntry()
            }
            val targetDir = File(tempDir, "installed/0.2.1")
            val ok = AmebaLsDownload.extractAndInstall(
                archive = archive,
                isZip = true,
                targetDir = targetDir,
                executableNames = listOf("ameba-ls.exe"),
                validator = { "0.2.1" }
            )
            assertTrue(ok is AmebaLsDownload.InstallResult.Installed)
            assertTrue(File(targetDir, "ameba-ls.exe").isFile)
            assertFalse(File(targetDir, "ameba-ls.pdb").exists())

            val badDir = File(tempDir, "installed/bad")
            val failed = AmebaLsDownload.extractAndInstall(
                archive = archive,
                isZip = true,
                targetDir = badDir,
                executableNames = listOf("ameba-ls.exe"),
                validator = { "0.2.0" }
            )
            assertTrue(failed is AmebaLsDownload.InstallResult.Failed)
            assertFalse(badDir.exists())
        } finally {
            FileUtil.delete(tempDir)
        }
    }

    @Test
    fun testFindManagedBinaryPicksHighestValidVersion() {
        val root = FileUtil.createTempDirectory("ameba-ls-managed", null)
        try {
            listOf("0.2.0", "0.2.1", "0.2.10", "0.2.2", "invalid").forEach { dirName ->
                val dir = File(root, dirName).apply { mkdirs() }
                File(dir, "ameba-ls").apply {
                    writeText("#!/bin/sh\necho $dirName\n")
                    setExecutable(true)
                }
            }
            val best = AmebaLsDownload.findManagedBinary(root, listOf("ameba-ls"))
            assertNotNull(best)
            assertTrue("Expected 0.2.10, got $best", best!!.endsWith("${File.separator}0.2.10${File.separator}ameba-ls"))
        } finally {
            FileUtil.delete(root)
        }
    }

    @Test
    fun testIsInsideManagedRoot() {
        val root = FileUtil.createTempDirectory("ameba-ls-root", null)
        try {
            val inside = File(root, "0.2.1/ameba-ls")
            val sibling = File(root.parentFile, "${root.name}-other/ameba-ls")
            assertTrue(AmebaLsDownload.isInsideManagedRoot(inside.absolutePath, root))
            assertFalse(AmebaLsDownload.isInsideManagedRoot(sibling.absolutePath, root))
            assertFalse(AmebaLsDownload.isInsideManagedRoot("", root))
        } finally {
            FileUtil.delete(root)
        }
    }

    private fun writeTarGz(file: File, entries: Map<String, ByteArray>) {
        val tarBytes = ByteArrayOutputStream().use { out ->
            for ((name, data) in entries) {
                val header = ByteArray(512)
                writeAscii(header, 0, name)
                writeOctal(header, 100, 8, 0b111_101_101L) // 0755
                writeOctal(header, 108, 8, 0)
                writeOctal(header, 116, 8, 0)
                writeOctal(header, 124, 12, data.size.toLong())
                writeOctal(header, 136, 12, 0)
                for (i in 148 until 156) header[i] = ' '.code.toByte()
                header[156] = '0'.code.toByte()
                writeAscii(header, 257, "ustar")
                val checksum = header.sumOf { (it.toInt() and 0xFF).toLong() }
                writeOctal(header, 148, 8, checksum)
                out.write(header)
                out.write(data)
                val pad = (512 - (data.size % 512)) % 512
                if (pad > 0) out.write(ByteArray(pad))
            }
            out.write(ByteArray(1024))
            out.toByteArray()
        }
        GZIPOutputStream(FileOutputStream(file)).use { it.write(tarBytes) }
    }

    private fun writeAscii(header: ByteArray, offset: Int, text: String) {
        val bytes = text.toByteArray(StandardCharsets.US_ASCII)
        System.arraycopy(bytes, 0, header, offset, bytes.size)
    }

    private fun writeOctal(header: ByteArray, offset: Int, length: Int, value: Long) {
        val formatted = java.lang.Long.toOctalString(value).padStart(length - 1, '0')
        val bytes = formatted.toByteArray(StandardCharsets.US_ASCII)
        System.arraycopy(bytes, 0, header, offset, bytes.size)
        header[offset + length - 1] = 0
    }
}
