package me.autobot.playerdoll.api.config.impl;

import me.autobot.playerdoll.api.PlayerDollAPI;
import me.autobot.playerdoll.api.config.AbsConfigType;
import me.autobot.playerdoll.api.config.AbstractConfig;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.logging.Level;

public final class SkinsConfig extends AbstractConfig {

    public record CatalogEntry(String id, String displayName, String input, boolean slim) {}

    private final List<CatalogEntry> entries = new ArrayList<>();

    public SkinsConfig(File configFile) {
        super(ensureDefaultResource(configFile), false);
        parseEntries();
        unloadYAML();
    }

    private static File ensureDefaultResource(File configFile) {
        if (configFile != null && !configFile.exists()) {
            try (InputStream res = PlayerDollAPI.getInstance().getResource(AbsConfigType.SKINS.getResourceLocation())) {
                if (res != null) {
                    File parent = configFile.getParentFile();
                    if (parent != null && !parent.exists()) {
                        parent.mkdirs();
                    }
                    Files.copy(res, configFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException e) {
                PlayerDollAPI.getLogger().log(Level.WARNING, "Failed to generate skins.yml", e);
            }
        }
        return configFile;
    }

    private void parseEntries() {
        entries.clear();
        YamlConfiguration yaml = getYamlConfiguration();
        ConfigurationSection section = yaml.getConfigurationSection("skins");
        if (section == null) {
            return;
        }
        for (String key : section.getKeys(false)) {
            if (section.isString(key)) {
                String val = section.getString(key, "").trim();
                if (!val.isEmpty()) {
                    entries.add(new CatalogEntry(key, key, val, false));
                }
                continue;
            }
            ConfigurationSection entrySec = section.getConfigurationSection(key);
            if (entrySec == null) {
                continue;
            }
            String input = entrySec.getString("skin", entrySec.getString("value", "")).trim();
            if (input.isEmpty()) {
                continue;
            }
            String displayName = entrySec.getString("name", key);
            String variant = entrySec.getString("variant", "classic").trim();
            boolean slim = variant.equalsIgnoreCase("slim") || variant.equalsIgnoreCase("alex");
            entries.add(new CatalogEntry(key, displayName, input, slim));
        }
    }

    public List<CatalogEntry> getEntries() {
        return Collections.unmodifiableList(entries);
    }

    @Override
    public String name() {
        return "Skins Config";
    }
}
