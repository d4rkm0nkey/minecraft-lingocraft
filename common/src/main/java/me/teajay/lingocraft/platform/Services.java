package me.teajay.lingocraft.platform;

import me.teajay.lingocraft.platform.services.PlatformHelper;

import java.util.ServiceLoader;

/**
 * Looks up the loader specific implementations of the platform services.
 * Each loader registers its implementation in {@code META-INF/services}.
 */
public final class Services {
    public static final PlatformHelper PLATFORM = load(PlatformHelper.class);

    private Services() {
    }

    public static <T> T load(Class<T> clazz) {
        return ServiceLoader.load(clazz, Services.class.getClassLoader())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No implementation found for service " + clazz.getName()));
    }
}
