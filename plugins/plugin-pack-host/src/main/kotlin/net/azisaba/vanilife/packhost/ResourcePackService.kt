package net.azisaba.vanilife.packhost

import net.azisaba.packed.Packed
import net.kyori.adventure.resource.ResourcePackInfo
import net.kyori.adventure.resource.ResourcePackRequest
import org.bukkit.Server
import java.io.IOException
import java.net.URI
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import java.util.logging.Level
import java.util.logging.Logger

/**
 * Owns the zip served by the embedded HTTP server and the [ResourcePackInfo] sent to players.
 *
 * The pack can be rebuilt at runtime (e.g. after BetterHud reloads); the new zip replaces the served file
 * and players who are already online receive the updated pack under the same pack id.
 */
internal class ResourcePackService(
    private val server: Server,
    private val logger: Logger,
    private val packed: Packed,
    private val zipPath: Path,
    private val publicUrl: String,
) {
    // A stable id makes clients replace the previous version of our pack instead of stacking it
    private val packId: UUID = UUID.nameUUIDFromBytes("vanilife:resource_pack".toByteArray())

    private val lock = Any()

    private val ready: CompletableFuture<Unit> = CompletableFuture()

    @Volatile
    private var info: ResourcePackInfo = createInfo(sha1(zipPath))

    val isReady: Boolean
        get() = ready.isDone

    /** Marks the pack as final, releasing players waiting in [awaitReady]. */
    fun markReady() {
        ready.complete(Unit)
    }

    /**
     * Blocks the calling (asynchronous configuration) thread until the pack is final or [timeoutSeconds] pass,
     * so players joining right after startup do not receive a pack without the HUD resources.
     */
    fun awaitReady(timeoutSeconds: Long) {
        try {
            ready.get(timeoutSeconds, TimeUnit.SECONDS)
        } catch (_: TimeoutException) {
            logger.warning("Resource pack was not finalized within ${timeoutSeconds}s; sending the current one")
        }
    }

    fun request(): ResourcePackRequest = ResourcePackRequest.resourcePackRequest()
        .packs(info)
        .replace(false)
        .required(true)
        .build()

    /** Re-exports the pack. Returns true if its content changed. */
    fun rebuild(): Boolean = synchronized(lock) {
        val temp = Files.createTempFile(zipPath.parent, "pack-", ".zip")
        try {
            packed.exportZip(temp)
            replace(temp, zipPath)
        } finally {
            Files.deleteIfExists(temp)
        }

        val newInfo = createInfo(sha1(zipPath))
        val changed = newInfo.hash() != info.hash()
        info = newInfo
        changed
    }

    fun resendToOnlinePlayers() {
        val request = request()
        server.onlinePlayers.forEach { it.sendResourcePacks(request) }
    }

    private fun replace(source: Path, target: Path) {
        // The HTTP server may be reading the old file (which blocks replacing it on Windows), so retry briefly
        var lastError: IOException? = null
        repeat(10) {
            try {
                try {
                    Files.move(source, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
                } catch (_: AtomicMoveNotSupportedException) {
                    Files.move(source, target, StandardCopyOption.REPLACE_EXISTING)
                }
                return
            } catch (e: IOException) {
                lastError = e
                Thread.sleep(200L)
            }
        }
        logger.log(Level.SEVERE, "Failed to replace the served resource pack", lastError)
    }

    private fun createInfo(sha1: String): ResourcePackInfo {
        // The pack is rebuilt on every start, so key the URL by its hash to keep CDN caches from serving a stale zip
        val separator = if (URI.create(publicUrl).rawQuery == null) "?" else "&"
        return ResourcePackInfo.resourcePackInfo(packId, URI.create("$publicUrl${separator}sha1=$sha1"), sha1)
    }

    private fun sha1(path: Path): String {
        val digest = MessageDigest.getInstance("SHA-1")
        Files.newInputStream(path).use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
