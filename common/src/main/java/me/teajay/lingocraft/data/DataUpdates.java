package me.teajay.lingocraft.data;

import me.teajay.lingocraft.LingoCraft;
import me.teajay.lingocraft.core.config.LingoConfig;
import me.teajay.lingocraft.core.data.LanguageData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.resources.language.LanguageInfo;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Once per game start: removes downloads of earlier versions and fetches what the learned language is missing, e.g.
 * the voice after updating from 0.1, which had audio packs instead. A toast tells the player.
 */
public final class DataUpdates {
    private static final SystemToast.SystemToastId TOAST = new SystemToast.SystemToastId(8000L);
    /** Downloads of earlier versions that the catalog no longer lists. */
    private static final Set<String> OUTDATED_PREFIXES = Set.of("lingocraft-audio-", "lingocraft-voice-");

    private static boolean checked;

    private DataUpdates() {
    }

    /** Checks again on the next tick; for tests. */
    public static void reset() {
        checked = false;
    }

    public static void tick(Minecraft client) {
        LingoConfig config = LingoCraft.config();
        if (checked || !config.isConfigured() || !(client.gui.screen() instanceof TitleScreen || client.level != null)) {
            return;
        }
        checked = true;
        removeOutdated();
        List<LanguageData> missing = LanguageData.forLanguage(config.targetLanguage).stream()
                .filter(data -> !LanguageDownloads.isInstalled(data))
                .filter(data -> LanguageDownloads.download(data).isEmpty())
                .toList();
        if (missing.isEmpty()) {
            return;
        }
        missing.forEach(LanguageDownloads::start);
        long megabytes = Math.round(missing.stream().mapToLong(LanguageData::size).sum() / 1_000_000.0);
        LanguageInfo language = client.getLanguageManager().getLanguage(config.targetLanguage);
        SystemToast.add(client.gui.toastManager(), TOAST, Component.literal(LingoCraft.MOD_NAME),
                Component.translatable("lingocraft.data.downloading", language == null ? config.targetLanguage : language.toComponent(),
                        String.format(Locale.ROOT, "%d MB", megabytes)));
    }

    private static void removeOutdated() {
        Set<String> keep = LingoConfig.SUPPORTED_LANGUAGES.stream()
                .flatMap(language -> LanguageData.forLanguage(language).stream())
                .map(LanguageData::id)
                .collect(Collectors.toSet());
        try {
            List<String> removed = LanguageDownloads.store().removeOutdated(OUTDATED_PREFIXES, keep);
            if (!removed.isEmpty()) {
                LingoCraft.LOG.info("Removed downloads of earlier versions: {}", removed);
            }
        } catch (IOException e) {
            LingoCraft.LOG.warn("Could not remove old downloads", e);
        }
    }
}
