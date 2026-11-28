package me.teajay.lingocraft.platform.services;

import java.nio.file.Path;

public interface PlatformHelper {
    String getPlatformName();

    boolean isModLoaded(String modId);

    boolean isDevelopmentEnvironment();

    /** The game directory, i.e. {@code .minecraft}. */
    Path getGameDir();

    /** The config directory, i.e. {@code .minecraft/config}. */
    Path getConfigDir();

    default String getEnvironmentName() {
        return isDevelopmentEnvironment() ? "development" : "production";
    }
}
