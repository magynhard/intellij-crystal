package de.magynhard.crystal.sdk

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AmebaLsDetectorTest {

    @Test
    fun testValidateAcceptsBareVersionWhenHelpMentionsAmeba() {
        val calls = mutableListOf<List<String>>()
        val result = AmebaLsDetector.validate("/usr/local/bin/ameba-ls") { cmd ->
            calls.add(cmd)
            when (cmd.last()) {
                "--version" -> "0.2.1"
                "--help" -> "Language server for Ameba, a linter for Crystal Programming Language"
                else -> null
            }
        }
        assertEquals("0.2.1", result)
        assertEquals(2, calls.size)
        assertEquals(listOf("/usr/local/bin/ameba-ls", "--version"), calls[0])
        assertEquals(listOf("/usr/local/bin/ameba-ls", "--help"), calls[1])
    }

    @Test
    fun testValidateAcceptsVersionOutputAlreadyMentioningAmeba() {
        val calls = mutableListOf<List<String>>()
        val result = AmebaLsDetector.validate("/usr/local/bin/ameba-ls") { cmd ->
            calls.add(cmd)
            "ameba-ls 0.2.1"
        }
        assertEquals("ameba-ls 0.2.1", result)
        assertEquals(1, calls.size)
    }

    @Test
    fun testValidateRejectsForeignBinaryWithBareVersion() {
        val result = AmebaLsDetector.validate("/usr/bin/other-tool") { cmd ->
            when (cmd.last()) {
                "--version" -> "1.2.3"
                "--help" -> "Some unrelated CLI tool"
                else -> null
            }
        }
        assertNull(result)
    }

    @Test
    fun testValidateRejectsBlankPathOrNonVersionOutput() {
        assertNull(AmebaLsDetector.validate("") { "0.2.1" })
        assertNull(AmebaLsDetector.validate("/bin/ameba-ls") { "not a version" })
        assertNull(AmebaLsDetector.validate("/bin/ameba-ls") { null })
    }

    @Test
    fun testKnownLocationsIncludeUnixAndWindowsPaths() {
        val unix = AmebaLsDetector.knownLocations(home = "/home/tester", isWindows = false, localAppData = null)
        assertTrue("/opt/homebrew/bin/ameba-ls" in unix)
        assertTrue("/home/tester/.local/bin/ameba-ls" in unix)
        assertTrue("/home/tester/.shards/bin/ameba-ls" in unix)

        val win = AmebaLsDetector.knownLocations(
            home = "C:\\Users\\tester",
            isWindows = true,
            localAppData = "C:\\Users\\tester\\AppData\\Local"
        )
        assertTrue("C:\\Program Files\\Ameba\\ameba-ls.exe" in win)
        assertTrue("C:\\Users\\tester\\AppData\\Local\\ameba-ls\\ameba-ls.exe" in win)
    }
}
