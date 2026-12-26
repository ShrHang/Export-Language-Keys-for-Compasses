package io.github.shrhang.export_language_keys_for_compasses.config;

import com.mojang.logging.LogUtils;
import io.github.shrhang.export_language_keys_for_compasses.ELKFCompasses;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class ConfigHandler {

    public static String defaultLanguage() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve(ELKFCompasses.MODID + "-client.properties");
        Properties properties = new Properties();
        try {
            if (Files.notExists(path)) {
                Files.writeString(path, "defaultLanguage=current\n");
            } else {
                try (var reader = Files.newBufferedReader(path)) {
                    properties.load(reader);
                }
            }
        } catch (IOException | IllegalArgumentException exception) {
            LogUtils.getLogger().warn("Could not load client language from {}", path, exception);
            return "current";
        }
        String language = properties.getProperty("defaultLanguage", "current");
        return language.matches("[A-Za-z0-9_-]+") ? language : "current";
    }
}
