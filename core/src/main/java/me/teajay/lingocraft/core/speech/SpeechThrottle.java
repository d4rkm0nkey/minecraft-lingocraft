package me.teajay.lingocraft.core.speech;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Decides when the name of the selected item is read aloud, so scrolling through the hotbar does not produce a
 * stream of names.
 * <ul>
 *     <li>A name is spoken once the selection has been stable for {@link #STABLE_MS}.</li>
 *     <li>The same name is not repeated within {@link #REPEAT_MS}.</li>
 *     <li>At least {@link #GAP_MS} lie between two names; a stable selection waits for the gap.</li>
 *     <li>Each change of the selection gives at most one name.</li>
 * </ul>
 * Times are passed in, so the class works without a clock and is easy to test.
 */
public final class SpeechThrottle {
    public static final long STABLE_MS = 350;
    public static final long REPEAT_MS = 5000;
    public static final long GAP_MS = 1000;

    private final Map<String, Long> lastSpokenAt = new HashMap<>();
    private String selected;
    private long selectedSince;
    private boolean handled = true;
    private long lastSpeech = Long.MIN_VALUE / 2;

    /**
     * Reports the current selection; call it every tick.
     *
     * @param key translation key of the selected item, or null for an empty hand
     */
    public void select(String key, long now) {
        if (Objects.equals(key, selected)) {
            return;
        }
        selected = key;
        selectedSince = now;
        handled = key == null;
    }

    /** The name to speak now, if any. */
    public Optional<String> poll(long now) {
        if (handled || now - selectedSince < STABLE_MS) {
            return Optional.empty();
        }
        Long last = lastSpokenAt.get(selected);
        if (last != null && now - last < REPEAT_MS) {
            // heard it a moment ago; wait for the next change instead of repeating later
            handled = true;
            return Optional.empty();
        }
        if (now - lastSpeech < GAP_MS) {
            return Optional.empty();
        }
        handled = true;
        lastSpeech = now;
        lastSpokenAt.put(selected, now);
        lastSpokenAt.values().removeIf(time -> now - time >= REPEAT_MS);
        return Optional.of(selected);
    }
}
