package me.teajay.lingocraft.core.speech;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SpeechThrottleTest {
    private final SpeechThrottle throttle = new SpeechThrottle();
    private final List<String> spoken = new ArrayList<>();
    private long now = 100_000;

    /** Advances time in 50 ms ticks (one game tick), selecting the key on every tick. */
    private void hold(String key, long millis) {
        long end = now + millis;
        while (now < end) {
            throttle.select(key, now);
            throttle.poll(now).ifPresent(spoken::add);
            now += 50;
        }
    }

    @Test
    void speaksAStableSelection() {
        hold("oak_log", 400);

        assertThat(spoken).containsExactly("oak_log");
    }

    @Test
    void scrollingThroughTheHotbarOnlySpeaksTheLastItem() {
        for (String key : List.of("a", "b", "c", "d", "e")) {
            hold(key, 100);
        }
        hold("f", 1000);

        assertThat(spoken).containsExactly("f");
    }

    @Test
    void doesNotRepeatTheSameNameWithinFiveSeconds() {
        hold("oak_log", 1500);
        hold("stone", 1500);
        hold("oak_log", 1500);

        assertThat(spoken).containsExactly("oak_log", "stone");
    }

    @Test
    void repeatsTheNameAfterFiveSeconds() {
        hold("oak_log", 1500);
        hold("stone", 4000);
        hold("oak_log", 1000);

        assertThat(spoken).containsExactly("oak_log", "stone", "oak_log");
    }

    @Test
    void keepsAGapBetweenNamesAndSpeaksTheWaitingOneAfterwards() {
        hold("oak_log", 400);
        hold("stone", 1100);

        // stone is stable 350 ms later, but that is only 750 ms after oak_log; it follows once the 1 s gap is over
        assertThat(spoken).containsExactly("oak_log", "stone");
    }

    @Test
    void holdingTheItemSpeaksOnlyOnce() {
        hold("oak_log", 20_000);

        assertThat(spoken).containsExactly("oak_log");
    }

    @Test
    void emptyHandSpeaksNothing() {
        hold(null, 2000);

        assertThat(spoken).isEmpty();
    }
}
