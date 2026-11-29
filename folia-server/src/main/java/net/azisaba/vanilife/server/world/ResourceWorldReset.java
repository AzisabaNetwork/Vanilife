package net.azisaba.vanilife.server.world;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.azisaba.vanilife.Season;
import net.azisaba.vanilife.server.VanilifeLevelStems;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.jspecify.annotations.NullMarked;
import org.slf4j.Logger;

/**
 * Regenerates the resource world when the season changes (ported from PR #6 "auto-wipe").
 *
 * <p>Instead of hot-swapping the world while the server runs (Folia cannot unload worlds), this runs once at
 * startup, before any world is loaded: if the resource world was generated in an earlier season, its dimension
 * folder is moved to a backup directory and a fresh world is generated in its place. Combine it with regular
 * restarts so a new season gets a new world.
 *
 * <p>The season a world was generated in is recorded next to the dimension folder, not inside it, because an
 * existing dimension folder makes the server treat the dimension as already generated.
 *
 * <p>System properties:
 * <ul>
 *     <li>{@code vanilife.resourceWorld.reset} ({@code true}): set to {@code false} to disable the reset</li>
 *     <li>{@code vanilife.resourceWorld.backups} ({@code 1}): number of previous worlds to keep, {@code 0} deletes them</li>
 * </ul>
 */
@NullMarked
public final class ResourceWorldReset {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final DateTimeFormatter BACKUP_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS");
    private static final String BACKUP_DIRECTORY = "vanilife_resource_backups";

    private ResourceWorldReset() {
    }

    public static void resetIfSeasonChanged(final LevelStorageSource.LevelStorageAccess storage) {
        if (!Boolean.parseBoolean(System.getProperty("vanilife.resourceWorld.reset", "true"))) {
            return;
        }

        reset(
            storage.getDimensionPath(Registries.levelStemToLevel(VanilifeLevelStems.RESOURCE)),
            storage.getLevelDirectory().path().resolve(BACKUP_DIRECTORY),
            Season.currentResourceWorldPath(),
            Math.max(0, Integer.getInteger("vanilife.resourceWorld.backups", 1))
        );
    }

    static void reset(final Path dimension, final Path backups, final String current, final int keep) {
        final Path marker = dimension.resolveSibling(dimension.getFileName() + ".season");
        try {
            final String generatedIn = Files.isRegularFile(marker)
                ? Files.readString(marker, StandardCharsets.UTF_8).strip()
                : null;

            // Legacy folders first, so the most recent world is the one kept when backups are limited
            moveLegacySeasonFolders(dimension.getParent(), backups, keep);

            if (Files.isDirectory(dimension) && !current.equals(generatedIn)) {
                final String label = generatedIn != null ? generatedIn.replace('/', '-') : "unknown";
                LOGGER.info("Season changed ({} -> {}): regenerating the resource world", generatedIn, current);
                retire(dimension, backups, label, keep);
            }

            Files.createDirectories(marker.getParent());
            Files.writeString(marker, current, StandardCharsets.UTF_8);
        } catch (final IOException e) {
            // Never block startup: keep the current world and try again on the next start
            LOGGER.error("Failed to reset the resource world; keeping the existing one", e);
        }
    }

    /**
     * Before the reset existed the resource world used season dimension keys such as {@code vanilife:2026/spring}.
     * Their folders ({@code dimensions/vanilife/<year>/...}) are no longer loaded, so retire them as well.
     */
    private static void moveLegacySeasonFolders(final Path namespaceDirectory, final Path backups, final int keep) throws IOException {
        if (!Files.isDirectory(namespaceDirectory)) {
            return;
        }
        final List<Path> legacy = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(namespaceDirectory, entry -> Files.isDirectory(entry) && entry.getFileName().toString().matches("\\d{4}"))) {
            stream.forEach(legacy::add);
        }
        for (final Path year : legacy) {
            LOGGER.info("Retiring legacy seasonal resource world folder {}", year);
            retire(year, backups, "legacy-" + year.getFileName(), keep);
        }
    }

    private static void retire(final Path directory, final Path backups, final String label, final int keep) throws IOException {
        if (keep == 0) {
            deleteRecursively(directory);
            LOGGER.info("Deleted {}", directory);
            return;
        }

        Files.createDirectories(backups);
        final Path target = backups.resolve(label + "_" + LocalDateTime.now().format(BACKUP_TIME));
        try {
            Files.move(directory, target, StandardCopyOption.ATOMIC_MOVE);
        } catch (final IOException e) {
            Files.move(directory, target);
        }
        LOGGER.info("Moved {} to {}", directory, target);

        final List<Path> existing = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(backups, Files::isDirectory)) {
            stream.forEach(existing::add);
        }
        // Backup names end with a sortable timestamp; drop the oldest beyond the limit
        existing.sort(Comparator.comparing((Path path) -> {
            final String name = path.getFileName().toString();
            return name.substring(name.lastIndexOf('_') + 1);
        }).reversed());
        for (int i = keep; i < existing.size(); i++) {
            deleteRecursively(existing.get(i));
            LOGGER.info("Deleted old resource world backup {}", existing.get(i));
        }
    }

    private static void deleteRecursively(final Path directory) throws IOException {
        Files.walkFileTree(directory, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(final Path file, final BasicFileAttributes attrs) throws IOException {
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(final Path dir, final IOException exc) throws IOException {
                if (exc != null) {
                    throw exc;
                }
                Files.delete(dir);
                return FileVisitResult.CONTINUE;
            }
        });
    }
}
