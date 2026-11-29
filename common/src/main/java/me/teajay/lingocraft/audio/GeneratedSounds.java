package me.teajay.lingocraft.audio;

import com.mojang.blaze3d.audio.SoundBuffer;
import me.teajay.lingocraft.LingoCraft;
import net.minecraft.resources.Identifier;

import javax.sound.sampled.AudioFormat;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Audio produced at runtime (speech synthesis) that the sound engine can play like any sound: {@link #register}
 * returns a sound id, {@code SoundBufferLibraryMixin} hands the samples to the engine when it asks for
 * {@code lingocraft:sounds/generated/<n>.ogg}.
 */
public final class GeneratedSounds {
    private static final String PREFIX = "generated/";
    private static final String FILE_PREFIX = "sounds/" + PREFIX;
    private static final Map<Identifier, Samples> SOUNDS = new ConcurrentHashMap<>();
    private static final AtomicInteger NEXT = new AtomicInteger();

    private GeneratedSounds() {
    }

    /**
     * @param samples mono samples from -1 to 1
     * @return the sound id to play, e.g. with {@link ItemNameSpeaker#playSound}
     */
    public static Identifier register(float[] samples, int sampleRate) {
        Identifier id = LingoCraft.id(PREFIX + NEXT.getAndIncrement());
        SOUNDS.put(LingoCraft.id(FILE_PREFIX + id.getPath().substring(PREFIX.length()) + ".ogg"), new Samples(samples, sampleRate));
        return id;
    }

    /** Forgets a generated sound, e.g. when it drops out of the speech cache. */
    public static void remove(Identifier id) {
        SOUNDS.remove(LingoCraft.id(FILE_PREFIX + id.getPath().substring(PREFIX.length()) + ".ogg"));
    }

    /** The buffer for a sound file location, if it is a generated sound. */
    public static Optional<SoundBuffer> buffer(Identifier location) {
        Samples samples = SOUNDS.get(location);
        if (samples == null) {
            return Optional.empty();
        }
        // a direct buffer, like the ones JOrbisAudioStream hands to OpenAL
        ByteBuffer data = ByteBuffer.allocateDirect(samples.samples.length * 2).order(ByteOrder.LITTLE_ENDIAN);
        for (float sample : samples.samples) {
            data.putShort((short) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, Math.round(sample * Short.MAX_VALUE))));
        }
        data.flip();
        return Optional.of(new SoundBuffer(data, new AudioFormat(samples.sampleRate, 16, 1, true, false)));
    }

    public static boolean isGenerated(Identifier location) {
        return location.getNamespace().equals(LingoCraft.MOD_ID) && location.getPath().startsWith(FILE_PREFIX);
    }

    private record Samples(float[] samples, int sampleRate) {
    }
}
