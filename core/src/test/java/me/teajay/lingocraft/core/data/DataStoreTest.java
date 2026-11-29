package me.teajay.lingocraft.core.data;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DataStoreTest {
    @TempDir
    Path dir;

    private HttpServer server;
    private final Map<String, byte[]> files = new java.util.concurrent.ConcurrentHashMap<>();

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            byte[] body = files.get(exchange.getRequestURI().getPath());
            if (body == null) {
                exchange.sendResponseHeaders(404, -1);
            } else {
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
            }
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void installsAndUnpacksTheArchive() throws Exception {
        byte[] zip = zip(Map.of("model-x/", "", "model-x/conf/model.conf", "config", "model-x/README", "readme"));
        LanguageData data = serve("model-x", zip, sha256(zip));
        DataStore store = new DataStore(dir.resolve("data"));
        List<Long> progress = new ArrayList<>();

        store.install(data, progress::add, () -> false);

        assertThat(store.isInstalled(data)).isTrue();
        assertThat(store.directory(data).resolve("conf/model.conf")).hasContent("config");
        assertThat(progress).isNotEmpty().last().isEqualTo((long) zip.length);
        try (var left = Files.list(dir.resolve("data"))) {
            assertThat(left.map(p -> p.getFileName().toString())).containsExactly("model-x");
        }
    }

    @Test
    void rejectsAWrongChecksumAndLeavesNothing() throws Exception {
        byte[] zip = zip(Map.of("model-x/README", "readme"));
        LanguageData data = serve("model-x", zip, "0".repeat(64));
        DataStore store = new DataStore(dir.resolve("data"));

        assertThatThrownBy(() -> store.install(data, bytes -> { }, () -> false)).hasMessageContaining("Checksum mismatch");

        assertThat(store.isInstalled(data)).isFalse();
        try (var left = Files.list(dir.resolve("data"))) {
            assertThat(left).isEmpty();
        }
    }

    @Test
    void stopsWhenCancelled() throws Exception {
        byte[] zip = zip(Map.of("model-x/README", "readme"));
        LanguageData data = serve("model-x", zip, sha256(zip));
        DataStore store = new DataStore(dir.resolve("data"));

        assertThatThrownBy(() -> store.install(data, bytes -> { }, () -> true)).hasMessageContaining("cancelled");

        assertThat(store.isInstalled(data)).isFalse();
    }

    @Test
    void removesOutdatedDownloadsOnly() throws Exception {
        Path data = dir.resolve("data");
        for (String name : new String[]{"lingocraft-audio-it_it-1", "lingocraft-voice-it_it-1", "lingocraft-voice-it_it-2", "vosk-model-small-it-0.22", "espeak-ng-data-2"}) {
            Files.createDirectories(data.resolve(name).resolve("sub"));
            Files.writeString(data.resolve(name).resolve("sub/file"), "x");
        }

        var removed = new DataStore(data).removeOutdated(java.util.Set.of("lingocraft-audio-", "lingocraft-voice-"), java.util.Set.of("lingocraft-voice-it_it-2"));

        assertThat(removed).containsExactlyInAnyOrder("lingocraft-audio-it_it-1", "lingocraft-voice-it_it-1");
        try (var left = Files.list(data)) {
            assertThat(left.map(p -> p.getFileName().toString())).containsExactlyInAnyOrder("lingocraft-voice-it_it-2", "vosk-model-small-it-0.22", "espeak-ng-data-2");
        }
    }

    @Test
    void reportsHttpErrors() {
        LanguageData data = new LanguageData("de_de", LanguageData.Kind.SPEECH_MODEL, "missing", url("/missing.zip"), "0".repeat(64), 1);

        assertThatThrownBy(() -> new DataStore(dir).install(data, bytes -> { }, () -> false)).hasMessageContaining("HTTP 404");
    }

    @Test
    void rejectsEntriesOutsideTheTarget() throws Exception {
        Path archive = dir.resolve("evil.zip");
        Files.write(archive, zip(Map.of("../evil.txt", "evil")));

        assertThatThrownBy(() -> DataStore.unzip(archive, dir.resolve("target"), () -> false)).hasMessageContaining("outside");
        assertThat(dir.resolve("evil.txt")).doesNotExist();
    }

    @Test
    void catalogHasEveryKindForEverySupportedLanguage() {
        for (String language : me.teajay.lingocraft.core.config.LingoConfig.SUPPORTED_LANGUAGES) {
            for (LanguageData.Kind kind : LanguageData.Kind.values()) {
                assertThat(LanguageData.find(language, kind)).as(language + " " + kind).hasValueSatisfying(data -> {
                    assertThat(data.sha256()).matches("[0-9a-f]{64}");
                    assertThat(data.size()).isPositive();
                });
            }
        }
    }

    private LanguageData serve(String id, byte[] zip, String sha256) {
        files.put("/" + id + ".zip", zip);
        return new LanguageData("de_de", LanguageData.Kind.SPEECH_MODEL, id, url("/" + id + ".zip"), sha256, zip.length);
    }

    private URI url(String path) {
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + path);
    }

    private static byte[] zip(Map<String, String> entries) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            for (var entry : new java.util.TreeMap<>(entries).entrySet()) {
                zip.putNextEntry(new ZipEntry(entry.getKey()));
                zip.write(entry.getValue().getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
        return bytes.toByteArray();
    }

    private static String sha256(byte[] data) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
    }
}
