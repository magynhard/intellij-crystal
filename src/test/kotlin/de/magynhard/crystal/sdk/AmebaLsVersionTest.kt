package de.magynhard.crystal.sdk

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AmebaLsVersionTest {

    @Test
    fun testParseExtractsVersionShapes() {
        assertEquals("0.2.1", AmebaLsVersion.parse("0.2.1"))
        assertEquals("0.2.1", AmebaLsVersion.parse("0.2.1\n"))
        assertEquals("0.2.1", AmebaLsVersion.parse("ameba-ls 0.2.1 (abc123)"))
        assertEquals("0.2.1-dev", AmebaLsVersion.parse("0.2.1-dev"))
        assertNull(AmebaLsVersion.parse(""))
        assertNull(AmebaLsVersion.parse("not a version"))
    }

    @Test
    fun testMeetsMinimum() {
        assertTrue(AmebaLsVersion.meetsMinimum("0.2.1"))
        assertTrue(AmebaLsVersion.meetsMinimum("0.2.1\n"))
        assertTrue(AmebaLsVersion.meetsMinimum("0.2.2"))
        assertTrue(AmebaLsVersion.meetsMinimum("0.3.0"))
        assertTrue(AmebaLsVersion.meetsMinimum("1.0.0"))
        assertFalse(AmebaLsVersion.meetsMinimum("0.2.0"))
        assertFalse(AmebaLsVersion.meetsMinimum("0.1.0"))
        assertFalse(AmebaLsVersion.meetsMinimum("0.2.1-dev"))
        assertFalse(AmebaLsVersion.meetsMinimum("unknown"))
        assertFalse(AmebaLsVersion.meetsMinimum(null))
    }

    @Test
    fun testCompareOrdersSemver() {
        assertTrue((AmebaLsVersion.compare("0.2.1", "0.2.2") ?: 0) < 0)
        assertTrue((AmebaLsVersion.compare("0.2.10", "0.2.2") ?: 0) > 0)
        assertEquals(0, AmebaLsVersion.compare("0.2.1", "0.2.1"))
        assertTrue((AmebaLsVersion.compare("0.2.1-dev", "0.2.1") ?: 0) < 0)
        assertNull(AmebaLsVersion.compare("abc", "0.2.1"))
    }

    @Test
    fun testWarningForRawVersion() {
        assertNull(AmebaLsVersion.warningForRawVersion("/bin/ameba-ls", "0.2.1"))
        assertNull(AmebaLsVersion.warningForRawVersion("/bin/ameba-ls", ""))
        val oldWarning = AmebaLsVersion.warningForRawVersion("/bin/ameba-ls", "0.2.0")
        assertTrue(oldWarning != null && oldWarning.contains("0.2.0") && oldWarning.contains("0.2.1"))
        val unknownWarning = AmebaLsVersion.warningForRawVersion("/bin/ameba-ls", "garbage")
        assertTrue(unknownWarning != null && unknownWarning.contains("/bin/ameba-ls"))
    }
}
