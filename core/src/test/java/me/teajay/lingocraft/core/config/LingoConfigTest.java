package me.teajay.lingocraft.core.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class LingoConfigTest {
    @TempDir
    Path dir;

    @Test
    void missingFileIsNotConfigured() {
        assertThat(LingoConfig.load(dir.resolve("lingocraft.json")).isConfigured()).isFalse();
    }

    @Test
    void brokenFileIsNotConfigured() throws IOException {
        Path file = dir.resolve("lingocraft.json");
        Files.writeString(file, "{ not json");

        assertThat(LingoConfig.load(file).isConfigured()).isFalse();
    }

    @Test
    void savedConfigIsLoadedAgain() throws IOException {
        Path file = dir.resolve("config/lingocraft.json");
        new LingoConfig("de_de", "es_es").save(file);

        LingoConfig loaded = LingoConfig.load(file);

        assertThat(loaded.isConfigured()).isTrue();
        assertThat(loaded.nativeLanguage).isEqualTo("de_de");
        assertThat(loaded.targetLanguage).isEqualTo("es_es");
    }

    @Test
    void sameOrUnsupportedLanguageIsNotConfigured() {
        assertThat(new LingoConfig("de_de", "de_de").isConfigured()).isFalse();
        assertThat(new LingoConfig("de_de", "ja_jp").isConfigured()).isFalse();
        assertThat(new LingoConfig(null, "es_es").isConfigured()).isFalse();
    }

    @Test
    void speaksItemNamesByDefaultAlsoForOldConfigs() throws IOException {
        Path file = dir.resolve("lingocraft.json");
        Files.writeString(file, "{\"nativeLanguage\": \"de_de\", \"targetLanguage\": \"es_es\"}");

        assertThat(LingoConfig.load(file).speakItemNames()).isTrue();
        assertThat(new LingoConfig("de_de", "es_es").speakItemNames()).isTrue();
    }

    @Test
    void shortCode() {
        assertThat(LingoConfig.shortCode("de_de")).isEqualTo("de");
        assertThat(LingoConfig.shortCode("en")).isEqualTo("en");
    }
}
