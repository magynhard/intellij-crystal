package de.magynhard.crystal.run

import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.rules.TemporaryFolder

class CrystalHiddenSpecDirectoryTest {
    @get:Rule val temporary = TemporaryFolder()

    @Test fun skipsHiddenSubtreesDuringDiscoveryAndCacheValidation() {
        val root = temporary.root
        for (path in listOf("visible_spec.cr", "nested/visible_spec.cr", ".cache/hidden_spec.cr", "nested/.cache/deep/hidden_spec.cr")) {
            val file = root.resolve(path)
            file.parentFile.mkdirs()
            file.writeText("it \"$path\" do\nend\n")
        }
        CrystalSpecFileIndexer.clearCache()
        try {
            val initial = CrystalSpecFileIndexer.getTestLocationsForDirectory(root.path)
            assertEquals(setOf("visible_spec.cr", "nested/visible_spec.cr"), initial.keys)
            root.resolve("nested/.cache/deep/hidden_spec.cr").setLastModified(System.currentTimeMillis() + 60_000)
            assertSame(initial, CrystalSpecFileIndexer.getTestLocationsForDirectory(root.path))
            assertEquals(emptyMap<String, List<CrystalSpecFileIndexer.TestLocation>>(),
                CrystalSpecFileIndexer.getTestLocationsForDirectory(root.resolve(".cache").path))
        } finally {
            CrystalSpecFileIndexer.clearCache()
        }
    }
}
