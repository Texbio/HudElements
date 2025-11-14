package com.t.hudelements;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public class HudElementsConfig {
    // Action bar - Absolute pixel offsets from center of default position
    public int actionBarOffsetX = 0;
    public int actionBarOffsetY = 0;

    // Item name - Absolute pixel offsets from center of default position
    public int itemNameOffsetX = 0;
    public int itemNameOffsetY = 0;

    // The gamemode these offsets were configured in
    public String configuredInGamemode = "SURVIVAL";

    // Settings
    public boolean customRender = true;  // When ON, uses custom rendering at absolute positions
    public boolean disableGamemodeCompensation = false;  // When ON, applies manual gamemode compensation

    private static final Path CONFIG_PATH = FMLPaths.CONFIGDIR.get().resolve("hud-elements.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static HudElementsConfig INSTANCE = new HudElementsConfig();

    public void save() {
        try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
            GSON.toJson(this, writer);
            HudElements.LOGGER.info("Config saved: ActionBar offset({}, {}); ItemName offset({}, {}); Gamemode={}; CustomRender={}, Compensation={}",
                    actionBarOffsetX, actionBarOffsetY, itemNameOffsetX, itemNameOffsetY,
                    configuredInGamemode, customRender, disableGamemodeCompensation);
        } catch (IOException e) {
            HudElements.LOGGER.error("Failed to save config", e);
        }
    }

    public static HudElementsConfig load() {
        if (Files.notExists(CONFIG_PATH)) {
            HudElements.LOGGER.info("No config found, creating default");
            HudElementsConfig config = new HudElementsConfig();
            config.save();
            INSTANCE = config;
            return config;
        }

        try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
            HudElementsConfig config = GSON.fromJson(reader, HudElementsConfig.class);
            if (config == null) {
                config = new HudElementsConfig();
            }
            INSTANCE = config;
            HudElements.LOGGER.info("Config loaded: ActionBar offset({}, {}); ItemName offset({}, {}); Gamemode={}; CustomRender={}, Compensation={}",
                    config.actionBarOffsetX, config.actionBarOffsetY, config.itemNameOffsetX, config.itemNameOffsetY,
                    config.configuredInGamemode, config.customRender, config.disableGamemodeCompensation);
            return config;
        } catch (IOException e) {
            HudElements.LOGGER.error("Failed to load config", e);
            HudElementsConfig config = new HudElementsConfig();
            INSTANCE = config;
            return config;
        }
    }
}