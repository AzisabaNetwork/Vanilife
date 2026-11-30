package net.azisaba.vanilife

import java.nio.file.Path
import java.security.MessageDigest
import java.util.HexFormat
import kotlin.io.path.createDirectories
import kotlin.io.path.deleteIfExists
import kotlin.io.path.exists
import kotlin.io.path.isRegularFile
import kotlin.io.path.readBytes
import kotlin.io.path.readLines
import kotlin.io.path.writeBytes
import kotlin.io.path.writeText

/**
 * Keeps the default files that a plugin writes into its data folder in step with the defaults in the code, so that
 * new or changed defaults reach a running server without anyone editing, copying or deleting files by hand.
 *
 * A manifest ([MANIFEST_FILE_NAME]) in [directory] records the hash of every default file as it was written:
 * - a default that was never written is written, even when the directory already holds other files
 * - a file that still matches its recorded hash (nobody edited it) follows the default when the default changes,
 *   and is deleted when the default is removed from the code
 * - a file that was edited on the server is never overwritten, and a default file that was deleted on the server is
 *   not written again (unless `restoreDeleted` is set)
 *
 * Files that existed before the manifest did and differ from the current default are treated as edited, unless they
 * match one of the [legacyHashes].
 */
class DefaultFiles(
    private val directory: Path,
    /**
     * SHA-256 hashes of files that older releases shipped for a path before the manifest existed. A file matching one
     * of them is treated as unedited and replaced by the current default.
     */
    private val legacyHashes: Map<String, Set<String>> = emptyMap(),
) {
    private val manifestPath: Path = directory.resolve(MANIFEST_FILE_NAME)

    /**
     * Applies [defaults], a map of paths relative to [directory] (separated by `/`) to their default content.
     *
     * With [restoreDeleted], a default file that was deleted on the server is written again; use it for files that
     * must exist, such as config.yml, where deleting the file means "reset to the default".
     */
    fun sync(defaults: Map<String, String>, restoreDeleted: Boolean = false) {
        directory.createDirectories()
        val manifest = readManifest()
        val updated = LinkedHashMap<String, String>()

        for ((relativePath, content) in defaults) {
            val target = resolve(relativePath)
            val bytes = content.toByteArray(Charsets.UTF_8)
            val defaultHash = sha256(bytes)
            val recorded = manifest[relativePath]

            if (!target.exists()) {
                if (recorded == null || restoreDeleted) {
                    target.parent?.createDirectories()
                    target.writeBytes(bytes)
                    updated[relativePath] = defaultHash
                } else {
                    // Deleted on the server: keep it deleted
                    updated[relativePath] = recorded
                }
                continue
            }

            val currentHash = sha256(target.readBytes())
            updated[relativePath] = when {
                currentHash == defaultHash -> defaultHash
                recorded == currentHash || currentHash in legacyHashes[relativePath].orEmpty() -> {
                    // Unedited copy of an older default
                    target.writeBytes(bytes)
                    defaultHash
                }
                else -> EDITED
            }
        }

        for ((relativePath, recorded) in manifest) {
            if (relativePath in defaults) continue
            val target = resolve(relativePath)
            if (target.isRegularFile() && recorded != EDITED && sha256(target.readBytes()) == recorded) {
                // The default was removed from the code and nobody edited the file
                target.deleteIfExists()
            } else if (target.exists()) {
                updated[relativePath] = EDITED
            }
        }

        if (updated != manifest) {
            writeManifest(updated)
        }
    }

    private fun resolve(relativePath: String): Path {
        val target = directory.resolve(relativePath).normalize()
        require(target.startsWith(directory.normalize()) && target != directory.normalize()) {
            "Default file path escapes $directory: $relativePath"
        }
        return target
    }

    private fun readManifest(): Map<String, String> {
        if (!manifestPath.isRegularFile()) return emptyMap()
        val map = LinkedHashMap<String, String>()
        for (line in manifestPath.readLines(Charsets.UTF_8)) {
            if (line.isBlank() || line.startsWith("#")) continue
            val separator = line.indexOf(' ')
            if (separator <= 0) continue
            map[line.substring(separator + 1)] = line.substring(0, separator)
        }
        return map
    }

    private fun writeManifest(entries: Map<String, String>) {
        val text = buildString {
            append("# Managed by Vanilife: hashes of the default files written into this directory.\n")
            append("# Edited files are never overwritten. Delete this file to have every missing default restored.\n")
            for ((relativePath, hash) in entries.toSortedMap()) {
                append(hash).append(' ').append(relativePath).append('\n')
            }
        }
        manifestPath.writeText(text, Charsets.UTF_8)
    }

    companion object {
        const val MANIFEST_FILE_NAME: String = ".vanilife-defaults"

        private const val EDITED: String = "edited"

        private fun sha256(bytes: ByteArray): String =
            HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes))
    }
}
