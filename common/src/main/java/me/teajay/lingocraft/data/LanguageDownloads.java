package me.teajay.lingocraft.data;

import me.teajay.lingocraft.LingoCraft;
import me.teajay.lingocraft.core.data.DataStore;
import me.teajay.lingocraft.core.data.LanguageData;
import me.teajay.lingocraft.platform.Services;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Downloads language data in the background and keeps their state for the GUI.
 * Data lives in {@code .minecraft/lingocraft/data}.
 */
public final class LanguageDownloads {
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "LingoCraft Downloads");
        thread.setDaemon(true);
        return thread;
    });
    private static final Map<LanguageData, Download> DOWNLOADS = new ConcurrentHashMap<>();
    private static DataStore store;

    private LanguageDownloads() {
    }

    public static synchronized DataStore store() {
        if (store == null) {
            store = new DataStore(Services.PLATFORM.getGameDir().resolve(LingoCraft.MOD_ID).resolve("data"));
        }
        return store;
    }

    public static boolean isInstalled(LanguageData data) {
        return store().isInstalled(data);
    }

    /** The unpacked directory if the data is installed. */
    public static Optional<Path> installed(LanguageData data) {
        return isInstalled(data) ? Optional.of(store().directory(data)) : Optional.empty();
    }

    /** The running or last finished download of this session, if any. */
    public static Optional<Download> download(LanguageData data) {
        return Optional.ofNullable(DOWNLOADS.get(data));
    }

    /** Starts the download unless it is installed or already running. */
    public static void start(LanguageData data) {
        if (isInstalled(data)) {
            return;
        }
        Download existing = DOWNLOADS.get(data);
        if (existing != null && existing.state() == State.RUNNING) {
            return;
        }
        Download download = new Download(data);
        DOWNLOADS.put(data, download);
        EXECUTOR.execute(download::run);
    }

    public enum State {
        RUNNING, DONE, FAILED, CANCELLED
    }

    public static final class Download {
        private final LanguageData data;
        private volatile State state = State.RUNNING;
        private volatile long bytes;
        private volatile boolean cancelRequested;
        private volatile String error = "";

        private Download(LanguageData data) {
            this.data = data;
        }

        private void run() {
            try {
                LingoCraft.LOG.info("Downloading {} from {}", data.id(), data.url());
                store().install(data, downloaded -> bytes = downloaded, () -> cancelRequested);
                state = State.DONE;
                // names that had no audio before may have it now
                me.teajay.lingocraft.audio.ItemNameSpeaker.refresh();
                LingoCraft.LOG.info("Installed {}", data.id());
            } catch (IOException | RuntimeException e) {
                if (cancelRequested) {
                    state = State.CANCELLED;
                } else {
                    error = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                    state = State.FAILED;
                    LingoCraft.LOG.error("Download of {} failed", data.id(), e);
                }
            }
        }

        public void cancel() {
            cancelRequested = true;
        }

        public State state() {
            return state;
        }

        /** 0 to 1. */
        public double progress() {
            return data.size() <= 0 ? 0 : Math.min(1.0, (double) bytes / data.size());
        }

        public String error() {
            return error;
        }
    }
}
