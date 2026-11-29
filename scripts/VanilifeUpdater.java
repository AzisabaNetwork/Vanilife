import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Installs or updates Vanilife on a server from the GitHub Releases published by .github/workflows/release.yml.
 *
 * <p>Single-file program with no dependencies, so it runs the same way on Windows and Linux (Java 21+):
 * <pre>
 *   java VanilifeUpdater.java [options]
 *
 *   --server-dir DIR    server root directory (default: current directory)
 *   --jar-name NAME     file name of the server jar to write (default: server.jar)
 *   --release TAG       release tag such as 26.3-b42 (default: latest)
 *   --repo OWNER/NAME   GitHub repository (default: AzisabaNetwork/Vanilife)
 *   --base-url URL      download release files from URL/<file> instead of GitHub (mirrors, testing)
 *   --with-configs      also extract plugin-configs (BetterHud, BetterModel, ...) into plugins/, overwriting files
 *   --dry-run           only show what would be done
 * </pre>
 * Set GITHUB_TOKEN to download from a private repository.
 *
 * <p>Every file is verified against SHA256SUMS before it replaces anything; files that are already up to date
 * are not downloaded again. Old Vanilife-*.jar plugins that are not part of the release are removed.
 * Run it while the server is stopped, e.g. right before {@code java -jar server.jar} in the start script.
 */
public final class VanilifeUpdater {
    private static final String PLUGIN_PREFIX = "Vanilife-";
    private static final String PAPERCLIP_PREFIX = "vanilife-paperclip-";
    private static final String CONFIGS_PREFIX = "vanilife-configs-";

    private final HttpClient http = HttpClient.newBuilder()
        .followRedirects(HttpClient.Redirect.NORMAL)
        .connectTimeout(Duration.ofSeconds(20))
        .build();

    private Path serverDir = Path.of(".");
    private String jarName = "server.jar";
    private String release = "latest";
    private String repo = "AzisabaNetwork/Vanilife";
    private String baseUrl;
    private boolean withConfigs;
    private boolean dryRun;

    public static void main(String[] args) {
        try {
            VanilifeUpdater updater = new VanilifeUpdater();
            updater.parse(args);
            updater.run();
        } catch (IllegalArgumentException e) {
            System.err.println("error: " + e.getMessage());
            System.exit(2);
        } catch (Exception e) {
            System.err.println("error: " + e);
            System.exit(1);
        }
    }

    private void parse(String[] args) {
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--server-dir" -> serverDir = Path.of(value(args, ++i));
                case "--jar-name" -> jarName = value(args, ++i);
                case "--release" -> release = value(args, ++i);
                case "--repo" -> repo = value(args, ++i);
                case "--base-url" -> baseUrl = value(args, ++i).replaceAll("/+$", "") + "/";
                case "--with-configs" -> withConfigs = true;
                case "--dry-run" -> dryRun = true;
                case "-h", "--help" -> {
                    System.out.println("usage: java VanilifeUpdater.java [--server-dir DIR] [--jar-name NAME] "
                        + "[--release TAG] [--repo OWNER/NAME] [--base-url URL] [--with-configs] [--dry-run]");
                    System.exit(0);
                }
                default -> throw new IllegalArgumentException("unknown option: " + args[i]);
            }
        }
        if (jarName.contains("/") || jarName.contains("\\")) {
            throw new IllegalArgumentException("--jar-name must be a file name");
        }
    }

    private static String value(String[] args, int index) {
        if (index >= args.length) throw new IllegalArgumentException("missing value for " + args[index - 1]);
        return args[index];
    }

    private void run() throws IOException, InterruptedException {
        Path pluginsDir = serverDir.resolve("plugins");
        Map<String, String> sums = parseSums(fetchText("SHA256SUMS"));
        System.out.println("Vanilife release: " + release + " (" + sums.size() + " files)");

        String paperclip = null;
        String configs = null;
        List<String> plugins = new ArrayList<>();
        for (String name : sums.keySet()) {
            if (name.startsWith(PAPERCLIP_PREFIX) && name.endsWith(".jar")) paperclip = name;
            else if (name.startsWith(CONFIGS_PREFIX) && name.endsWith(".zip")) configs = name;
            else if (name.startsWith(PLUGIN_PREFIX) && name.endsWith(".jar")) plugins.add(name);
        }
        if (paperclip == null || plugins.isEmpty()) {
            throw new IOException("release does not contain a server jar and plugins");
        }

        if (!dryRun) Files.createDirectories(pluginsDir);

        Map<Path, String> targets = new LinkedHashMap<>();
        targets.put(serverDir.resolve(jarName), paperclip);
        for (String plugin : plugins) targets.put(pluginsDir.resolve(plugin), plugin);

        // Download and verify everything first, so a failure never leaves the server half updated
        Map<Path, Path> staged = new LinkedHashMap<>();
        try {
            for (Map.Entry<Path, String> target : targets.entrySet()) {
                Path temp = stage(target.getValue(), sums.get(target.getValue()), target.getKey());
                if (temp != null) staged.put(temp, target.getKey());
            }
            for (Map.Entry<Path, Path> entry : staged.entrySet()) {
                move(entry.getKey(), entry.getValue());
            }
        } finally {
            for (Path temp : staged.keySet()) Files.deleteIfExists(temp);
        }
        removeOldPlugins(pluginsDir, plugins);

        if (withConfigs && configs != null) {
            Path zip = Files.createTempFile("vanilife-configs-", ".zip");
            try {
                download(configs, sums.get(configs), zip);
                extract(zip, serverDir);
            } finally {
                Files.deleteIfExists(zip);
            }
        }

        System.out.println(dryRun ? "Dry run finished; nothing was changed." : "Vanilife is up to date.");
    }

    /** Downloads and verifies a file next to its target. Returns null if the target is already up to date. */
    private Path stage(String name, String sha256, Path target) throws IOException, InterruptedException {
        if (Files.isRegularFile(target) && sha256.equals(sha256(target))) {
            System.out.println("  up to date  " + serverDir.relativize(target));
            return null;
        }
        System.out.println("  install     " + name + " -> " + serverDir.relativize(target));
        if (dryRun) return null;

        Path temp = Files.createTempFile(target.getParent(), ".vanilife-", ".part");
        try {
            download(name, sha256, temp);
            return temp;
        } catch (IOException | InterruptedException | RuntimeException e) {
            Files.deleteIfExists(temp);
            throw e;
        }
    }

    private static void move(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private void removeOldPlugins(Path pluginsDir, List<String> keep) throws IOException {
        if (!Files.isDirectory(pluginsDir)) return;
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(pluginsDir, PLUGIN_PREFIX + "*.jar")) {
            for (Path old : stream) {
                if (keep.contains(old.getFileName().toString())) continue;
                System.out.println("  remove      " + serverDir.relativize(old));
                if (!dryRun) Files.delete(old);
            }
        }
    }

    private void extract(Path zip, Path destination) throws IOException {
        Path root = destination.toAbsolutePath().normalize();
        try (ZipInputStream input = new ZipInputStream(Files.newInputStream(zip))) {
            ZipEntry entry;
            while ((entry = input.getNextEntry()) != null) {
                Path output = root.resolve(entry.getName()).normalize();
                if (!output.startsWith(root)) throw new IOException("unsafe entry in zip: " + entry.getName());
                if (entry.isDirectory()) {
                    Files.createDirectories(output);
                } else {
                    System.out.println("  config      " + root.relativize(output));
                    Files.createDirectories(output.getParent());
                    Files.copy(input, output, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }

    private void download(String name, String sha256, Path target) throws IOException, InterruptedException {
        HttpResponse<Path> response = http.send(request(name), HttpResponse.BodyHandlers.ofFile(target));
        if (response.statusCode() != 200) {
            throw new IOException("failed to download " + name + ": HTTP " + response.statusCode());
        }
        String actual = sha256(target);
        if (!actual.equals(sha256)) {
            throw new IOException("checksum mismatch for " + name + ": expected " + sha256 + ", got " + actual);
        }
    }

    private String fetchText(String name) throws IOException, InterruptedException {
        HttpResponse<String> response = http.send(request(name), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("failed to download " + name + " of release " + release + ": HTTP " + response.statusCode());
        }
        return response.body();
    }

    private HttpRequest request(String name) {
        String base = baseUrl != null ? baseUrl : "latest".equals(release)
            ? "https://github.com/" + repo + "/releases/latest/download/"
            : "https://github.com/" + repo + "/releases/download/" + release + "/";
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(base + name))
            .timeout(Duration.ofMinutes(10))
            .header("User-Agent", "VanilifeUpdater");
        String token = System.getenv("GITHUB_TOKEN");
        if (token != null && !token.isBlank()) builder.header("Authorization", "Bearer " + token);
        return builder.GET().build();
    }

    /** Parses `sha256sum` output: "<hex>  <name>" (or "<hex> *<name>" in binary mode). */
    private static Map<String, String> parseSums(String text) {
        Map<String, String> sums = new LinkedHashMap<>();
        for (String line : text.split("\\R")) {
            line = line.strip();
            if (line.isEmpty()) continue;
            String[] parts = line.split("\\s+\\*?", 2);
            if (parts.length != 2 || parts[1].contains("/") || parts[1].contains("\\")) continue;
            sums.put(parts[1], parts[0].toLowerCase());
        }
        return sums;
    }

    private static String sha256(Path file) throws IOException {
        try (InputStream input = Files.newInputStream(file)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = input.read(buffer)) != -1) digest.update(buffer, 0, read);
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
