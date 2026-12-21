package com.streamcasino.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance()
        .getConfigDir().resolve("streamcasino.json");
    private static ModConfig config = new ModConfig();

    public static ModConfig get() { return config; }

    public static void load() {
        if (!Files.exists(CONFIG_PATH)) {
            config = new ModConfig();
            save();
            return;
        }
        try {
            ModConfig loaded = GSON.fromJson(Files.readString(CONFIG_PATH, StandardCharsets.UTF_8), ModConfig.class);
            if (loaded != null) config = loaded;
        } catch (Exception e) {
            config = new ModConfig();
        }
    }

    public static void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(CONFIG_PATH, GSON.toJson(config), StandardCharsets.UTF_8);
        } catch (IOException ignored) {}
    }
}
