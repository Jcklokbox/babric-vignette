package dev.babric.vignette;

import net.fabricmc.loader.api.FabricLoader;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class VignetteSettings {
    private static final String FILE_NAME = "vignette.properties";
    private static final String KEY = "vignettePercent";
    private static final int DEFAULT_PERCENT = 100;

    private static int percent = DEFAULT_PERCENT;

    private VignetteSettings() {
    }

    public static void load() {
        Path path = configPath();
        if (!Files.isRegularFile(path)) {
            percent = DEFAULT_PERCENT;
            return;
        }

        Properties properties = new Properties();
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            properties.load(reader);
            percent = clamp(Integer.parseInt(properties.getProperty(KEY, Integer.toString(DEFAULT_PERCENT)).trim()));
        } catch (IOException | NumberFormatException exception) {
            percent = DEFAULT_PERCENT;
            System.err.println("[Vignette] Could not read " + path + "; using 100%.");
        }
    }

    public static void save() {
        Path path = configPath();
        Properties properties = new Properties();
        properties.setProperty(KEY, Integer.toString(percent));

        try {
            Files.createDirectories(path.getParent());
            try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                properties.store(writer, "Vignette settings");
            }
        } catch (IOException exception) {
            System.err.println("[Vignette] Could not save " + path + ".");
        }
    }

    public static int getPercent() {
        return percent;
    }

    public static float getScale() {
        return percent / 100.0F;
    }

    public static void setPercent(int value) {
        percent = clamp(value);
    }

    private static Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(100, value));
    }
}
