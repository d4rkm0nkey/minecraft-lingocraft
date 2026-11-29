package me.teajay.lingocraft.core.data;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Downloads and unpacks {@link LanguageData} into a directory, e.g. {@code .minecraft/lingocraft/data}.
 * <p>
 * A download counts as installed once its directory exists. The archive is checked against its SHA-256 and unpacked
 * into a temporary directory first, so a cancelled or broken download never leaves a half installed directory.
 */
public final class DataStore {
    private static final String TEMP_PREFIX = ".tmp-";

    private final Path root;
    private final HttpClient http;

    public DataStore(Path root) {
        this(root, HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(20)).build());
    }

    DataStore(Path root, HttpClient http) {
        this.root = root;
        this.http = http;
    }

    public Path directory(LanguageData data) {
        return root.resolve(data.id());
    }

    public boolean isInstalled(LanguageData data) {
        return Files.isDirectory(directory(data));
    }

    /**
     * Downloads, checks and unpacks the data. Blocking, run it on a background thread.
     *
     * @param progress  receives the number of bytes downloaded so far
     * @param cancelled checked regularly; when it returns true the download stops with an {@link IOException}
     */
    public void install(LanguageData data, Progress progress, BooleanSupplier cancelled) throws IOException {
        if (isInstalled(data)) {
            return;
        }
        Files.createDirectories(root);
        Path archive = root.resolve(TEMP_PREFIX + data.id() + ".zip");
        Path unpacked = root.resolve(TEMP_PREFIX + data.id());
        try {
            download(data, archive, progress, cancelled);
            deleteRecursively(unpacked);
            unzip(archive, unpacked, cancelled);
            Path content = singleTopDirectory(unpacked, data.id());
            try {
                Files.move(content, directory(data), StandardCopyOption.ATOMIC_MOVE);
            } catch (FileAlreadyExistsException e) {
                // installed in the meantime by another download of the same data
            }
        } finally {
            Files.deleteIfExists(archive);
            deleteRecursively(unpacked);
        }
    }

    private void download(LanguageData data, Path archive, Progress progress, BooleanSupplier cancelled) throws IOException {
        HttpRequest request = HttpRequest.newBuilder(data.url()).timeout(Duration.ofMinutes(10)).header("User-Agent", "LingoCraft").GET().build();
        HttpResponse<InputStream> response;
        try {
            response = http.send(request, HttpResponse.BodyHandlers.ofInputStream());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Download interrupted", e);
        }
        if (response.statusCode() != 200) {
            response.body().close();
            throw new IOException("HTTP " + response.statusCode() + " for " + data.url());
        }
        MessageDigest digest = sha256();
        try (InputStream in = new DigestInputStream(response.body(), digest);
             var out = Files.newOutputStream(archive)) {
            byte[] buffer = new byte[64 * 1024];
            long total = 0;
            int read;
            while ((read = in.read(buffer)) >= 0) {
                if (cancelled.getAsBoolean()) {
                    throw new IOException("Download cancelled");
                }
                out.write(buffer, 0, read);
                total += read;
                progress.downloaded(total);
            }
        }
        String actual = HexFormat.of().formatHex(digest.digest());
        if (!actual.equals(data.sha256())) {
            throw new IOException("Checksum mismatch for " + data.url() + ": expected " + data.sha256() + ", got " + actual);
        }
    }

    /** Unpacks the archive; entries that would end up outside {@code target} are rejected. */
    static void unzip(Path archive, Path target, BooleanSupplier cancelled) throws IOException {
        Path normalizedTarget = target.toAbsolutePath().normalize();
        Files.createDirectories(normalizedTarget);
        try (ZipInputStream zip = new ZipInputStream(Files.newInputStream(archive))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (cancelled.getAsBoolean()) {
                    throw new IOException("Download cancelled");
                }
                Path file = normalizedTarget.resolve(entry.getName()).normalize();
                if (!file.startsWith(normalizedTarget)) {
                    throw new IOException("Archive entry outside the target directory: " + entry.getName());
                }
                if (entry.isDirectory()) {
                    Files.createDirectories(file);
                } else {
                    Files.createDirectories(file.getParent());
                    Files.copy(zip, file, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }

    /** The archives contain one directory named like the data; accept archives without it, too. */
    private static Path singleTopDirectory(Path unpacked, String id) throws IOException {
        Path named = unpacked.resolve(id);
        if (Files.isDirectory(named)) {
            return named;
        }
        try (Stream<Path> children = Files.list(unpacked)) {
            if (children.findAny().isEmpty()) {
                throw new IOException("Archive for " + id + " is empty");
            }
        }
        return unpacked;
    }

    private static void deleteRecursively(Path dir) throws IOException {
        if (!Files.exists(dir)) {
            return;
        }
        try (Stream<Path> files = Files.walk(dir)) {
            for (Path file : files.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(file);
            }
        }
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Deletes downloads of earlier versions: directories starting with one of the prefixes that are not in
     * {@code keep}, e.g. the audio packs of 0.1 after the switch to voices.
     *
     * @return the names of the deleted directories
     */
    public java.util.List<String> removeOutdated(java.util.Set<String> prefixes, java.util.Set<String> keep) throws IOException {
        java.util.List<String> removed = new java.util.ArrayList<>();
        if (!Files.isDirectory(root)) {
            return removed;
        }
        try (Stream<Path> children = Files.list(root)) {
            for (Path child : children.toList()) {
                String name = child.getFileName().toString();
                if (Files.isDirectory(child) && !keep.contains(name) && prefixes.stream().anyMatch(name::startsWith)) {
                    deleteRecursively(child);
                    removed.add(name);
                }
            }
        }
        return removed;
    }

    @FunctionalInterface
    public interface Progress {
        void downloaded(long bytes);
    }
}
