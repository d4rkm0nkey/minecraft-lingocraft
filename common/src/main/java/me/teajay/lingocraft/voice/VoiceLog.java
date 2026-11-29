package me.teajay.lingocraft.voice;

import me.teajay.lingocraft.LingoCraft;
import me.teajay.lingocraft.core.command.CommandMatcher;
import me.teajay.lingocraft.platform.Services;
import me.teajay.lingocraft.speech.SpeechRecognizer;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.Locale;

/**
 * Optional log of voice commands and practice recordings, to tune the speech recognition with real voices. Only
 * written when {@code logVoiceCommands} is on in the config, and only on the player's computer:
 * <ul>
 *     <li>{@code .minecraft/lingocraft/voice-log/<time>.wav}: the recording, 16 kHz mono</li>
 *     <li>{@code .minecraft/lingocraft/voice-log.tsv}: one line per recording, columns in {@link #HEADER}</li>
 * </ul>
 * For practice recordings the intended item is known ({@code expected}); for commands the inventory is kept, so the
 * matching can be repeated with the same candidates.
 */
public final class VoiceLog {
    static final String HEADER = "time\tkind\tlanguage\tmode\twav\theard\texpected\tresult\titem\tname\tscore\tinventory\n";
    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS", Locale.ROOT);

    private VoiceLog() {
    }

    /** A voice command: what was heard, what the matcher made of it, and the inventory it chose from. */
    static void command(String language, boolean creative, byte[] pcm, String heard, CommandMatcher.Result<VoiceCommands.Candidate> result,
                        Collection<VoiceCommands.Candidate> inventory) {
        if (!enabled()) {
            return;
        }
        String outcome = switch (result) {
            case CommandMatcher.Result.Match<VoiceCommands.Candidate> match ->
                    "match\t" + match.item().key() + "\t" + match.name() + "\t" + String.format(Locale.ROOT, "%.2f", match.score());
            case CommandMatcher.Result.Unclear<VoiceCommands.Candidate> unclear -> "unclear\t\t" + unclear.first() + " | " + unclear.second() + "\t";
            case CommandMatcher.Result.NotUnderstood<VoiceCommands.Candidate> notUnderstood -> "not_understood\t\t\t";
        };
        StringBuilder keys = new StringBuilder();
        for (VoiceCommands.Candidate candidate : inventory) {
            keys.append(keys.isEmpty() ? "" : ",").append(candidate.key());
        }
        write("command", language, creative ? "creative" : "survival", pcm, heard, "", outcome, keys.toString());
    }

    /** A practice recording from the command book; {@code expectedKey} is the item of the example sentence. */
    public static void practice(String language, byte[] pcm, String heard, String expectedKey, boolean correct) {
        if (!enabled()) {
            return;
        }
        write("practice", language, "", pcm, heard, expectedKey, (correct ? "correct" : "wrong") + "\t\t\t", "");
    }

    private static boolean enabled() {
        return LingoCraft.config().logVoiceCommands;
    }

    private static void write(String kind, String language, String mode, byte[] pcm, String heard, String expected, String outcome, String inventory) {
        Path dir = Services.PLATFORM.getGameDir().resolve(LingoCraft.MOD_ID);
        LocalDateTime now = LocalDateTime.now();
        String wav = "voice-log/" + FILE_TIME.format(now) + ".wav";
        try {
            Files.createDirectories(dir.resolve("voice-log"));
            writeWav(pcm, dir.resolve(wav));
            Path log = dir.resolve("voice-log.tsv");
            if (!Files.exists(log)) {
                Files.writeString(log, HEADER);
            }
            String line = now.truncatedTo(ChronoUnit.SECONDS) + "\t" + kind + "\t" + language + "\t" + mode + "\t" + wav + "\t"
                    + clean(heard) + "\t" + expected + "\t" + outcome + "\t" + inventory + "\n";
            Files.writeString(log, line, StandardOpenOption.APPEND);
        } catch (IOException e) {
            LingoCraft.LOG.warn("Could not write the voice log", e);
        }
    }

    private static void writeWav(byte[] pcm, Path file) throws IOException {
        AudioFormat format = new AudioFormat(SpeechRecognizer.SAMPLE_RATE, 16, 1, true, false);
        try (AudioInputStream stream = new AudioInputStream(new ByteArrayInputStream(pcm), format, pcm.length / 2)) {
            AudioSystem.write(stream, AudioFileFormat.Type.WAVE, file.toFile());
        }
    }

    private static String clean(String text) {
        return text.replace('\t', ' ').replace('\n', ' ');
    }
}
