package net.azisaba.vanilife

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.security.MessageDigest
import kotlin.io.path.deleteExisting
import kotlin.io.path.exists
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class DefaultFilesTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun writesNewDefaultsIntoDirectoryThatAlreadyHasFiles() {
        directory.resolve("custom.yml").writeText("custom")
        DefaultFiles(directory).sync(mapOf("a.yml" to "a1", "ns/b.yml" to "b1"))

        assertEquals("a1", directory.resolve("a.yml").readText())
        assertEquals("b1", directory.resolve("ns/b.yml").readText())
        assertEquals("custom", directory.resolve("custom.yml").readText())
    }

    @Test
    fun uneditedFilesFollowChangedDefaults() {
        DefaultFiles(directory).sync(mapOf("a.yml" to "a1"))
        DefaultFiles(directory).sync(mapOf("a.yml" to "a2"))

        assertEquals("a2", directory.resolve("a.yml").readText())
    }

    @Test
    fun editedFilesAreKept() {
        DefaultFiles(directory).sync(mapOf("a.yml" to "a1"))
        directory.resolve("a.yml").writeText("edited")
        DefaultFiles(directory).sync(mapOf("a.yml" to "a2"))
        DefaultFiles(directory).sync(mapOf("a.yml" to "a3"))

        assertEquals("edited", directory.resolve("a.yml").readText())
    }

    @Test
    fun deletedFilesStayDeletedUnlessRestoreIsRequested() {
        DefaultFiles(directory).sync(mapOf("a.yml" to "a1"))
        directory.resolve("a.yml").deleteExisting()
        DefaultFiles(directory).sync(mapOf("a.yml" to "a1"))
        assertFalse(directory.resolve("a.yml").exists())

        DefaultFiles(directory).sync(mapOf("a.yml" to "a1"), restoreDeleted = true)
        assertEquals("a1", directory.resolve("a.yml").readText())
    }

    @Test
    fun removedDefaultsAreDeletedOnlyWhenUnedited() {
        DefaultFiles(directory).sync(mapOf("a.yml" to "a1", "b.yml" to "b1"))
        directory.resolve("b.yml").writeText("edited")
        DefaultFiles(directory).sync(emptyMap())

        assertFalse(directory.resolve("a.yml").exists())
        assertEquals("edited", directory.resolve("b.yml").readText())
    }

    @Test
    fun filesFromBeforeTheManifestAreKeptUnlessTheyMatchALegacyHash() {
        directory.resolve("a.yml").writeText("old default")
        directory.resolve("b.yml").writeText("edited before manifest")
        val oldDefaultHash = MessageDigest.getInstance("SHA-256")
            .digest("old default".toByteArray())
            .joinToString("") { "%02x".format(it) }

        DefaultFiles(directory, mapOf("a.yml" to setOf(oldDefaultHash))).sync(
            mapOf("a.yml" to "a2", "b.yml" to "b2")
        )

        assertEquals("a2", directory.resolve("a.yml").readText())
        assertEquals("edited before manifest", directory.resolve("b.yml").readText())
    }
}
