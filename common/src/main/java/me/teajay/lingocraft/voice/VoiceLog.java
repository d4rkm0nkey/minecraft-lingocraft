package me.teajay.lingocraft.voice;

import me.teajay.lingocraft.LingoCraft;
import me.teajay.lingocraft.core.command.CommandMatcher;
import me.teajay.lingocraft.platform.Services;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Optional log of voice commands in {@code .minecraft/lingocraft/voice-log.tsv}: time, language, creative or survival,
 * what was heard, what the mod made of it. Only written when {@code logVoiceCommands} is on in the config.
 */
final class VoiceLog {
    private VoiceLog() {
    }

    static void write(String language, boolean creative, String heard, CommandMatcher.Result<VoiceCommands.Candidate> result) {
        if (!LingoCraft.config().logVoiceCommands) {
            return;
        }
        String outcome = switch (result) {
            case CommandMatcher.Result.Match<VoiceCommands.Candidate> match ->
                    "match\t" + match.item().key() + "\t" + match.name() + "\t" + String.format(java.util.Locale.ROOT, "%.2f", match.score());
            case CommandMatcher.Result.Unclear<VoiceCommands.Candidate> unclear -> "unclear\t\t" + unclear.first() + " | " + unclear.second() + "\t";
            case CommandMatcher.Result.NotUnderstood<VoiceCommands.Candidate> notUnderstood -> "not_understood\t\t\t";
        };
        String line = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS) + "\t" + language + "\t" + (creative ? "creative" : "survival")
                + "\t" + heard + "\t" + outcome + "\n";
        Path file = Services.PLATFORM.getGameDir().resolve(LingoCraft.MOD_ID).resolve("voice-log.tsv");
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, line, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            LingoCraft.LOG.warn("Could not write {}", file, e);
        }
    }
}
