package me.autobot.playerdoll.api.config;

import me.autobot.playerdoll.api.FileUtil;
import me.autobot.playerdoll.api.PlayerDollAPI;
import me.autobot.playerdoll.api.PlayerDollPlugin;
import me.autobot.playerdoll.api.config.impl.BasicConfig;
import me.autobot.playerdoll.api.config.impl.FlagConfig;
import me.autobot.playerdoll.api.config.impl.PermConfig;
import me.autobot.playerdoll.api.config.impl.SkinsConfig;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public final class ConfigLoader {

    public static final Map<String, AbstractConfig> CONFIGS = new ConcurrentHashMap<>();

    private volatile YamlConfiguration languageYAML;

    public ConfigLoader() {
        reloadAll();
    }

    public void reloadAll() {
        BasicConfig basicConfig = new BasicConfig(AbsConfigType.BASIC.getLocation());
        FlagConfig flagConfig = new FlagConfig(AbsConfigType.FLAG.getLocation());
        PermConfig permConfig = new PermConfig(AbsConfigType.PERMISSION.getLocation());
        SkinsConfig skinsConfig = new SkinsConfig(AbsConfigType.SKINS.getLocation());

        CONFIGS.put(AbsConfigType.BASIC.registerName(), basicConfig);
        CONFIGS.put(AbsConfigType.FLAG.registerName(), flagConfig);
        CONFIGS.put(AbsConfigType.PERMISSION.registerName(), permConfig);
        CONFIGS.put(AbsConfigType.SKINS.registerName(), skinsConfig);

        // Check version for Default Language;
        PlayerDollPlugin plugin = PlayerDollAPI.getInstance();
        FileUtil fileUtil = plugin.getFileUtil();
        File defaultLangFile = fileUtil.getFile(fileUtil.getLanguageDir(), "default.yml");
        boolean defaultLangExisted = defaultLangFile.exists();
        YamlConfiguration langConfig = YamlConfiguration.loadConfiguration(defaultLangFile);
        if (langConfig.getInt("version") != AbstractConfig.VERSION) {
            if (defaultLangExisted) {
                PlayerDollAPI.getLogger().warning("Language Config [default] Not Up to Date, Generate From Resource.");
            }
            try (InputStream resStream = plugin.getResource(AbsConfigType.LANGUAGE.getResourceLocation())) {
                if (resStream != null) {
                    try (InputStreamReader reader = new InputStreamReader(resStream, StandardCharsets.UTF_8)) {
                        langConfig = YamlConfiguration.loadConfiguration(reader);
                    }
                    langConfig.save(defaultLangFile);
                    PlayerDollAPI.getLogger().log(Level.INFO, "Config [{0}] Saved Successfully", AbsConfigType.LANGUAGE.registerName());
                }
            } catch (IOException ignored) {
                PlayerDollAPI.getLogger().log(Level.WARNING, "Config [{0}] Failed to Save.", AbsConfigType.LANGUAGE.registerName());
            }
        }

        setLanguage(basicConfig.pluginLanguage.getValue());
        languageYAML = YamlConfiguration.loadConfiguration(AbsConfigType.LANGUAGE.getLocation());
    }

    public <C extends AbstractConfig> C loadConfig(AbsConfigType configType, C config) {
        if (CONFIGS.containsKey(configType.registerName())) {
            PlayerDollAPI.getLogger().log(Level.WARNING, "Duplicated Config [{0}] is Loaded", configType.registerName());
            return null;
        }
        CONFIGS.put(configType.registerName(), config);
        return config;
    }

    private void setLanguage(String fileName) {
        FileUtil fileUtil = PlayerDollAPI.getFileUtil();
        String resolvedFileName = fileName.endsWith(".yml") ? fileName : fileName.concat(".yml");
        File languageFile = fileUtil.getFile(fileUtil.getLanguageDir(), resolvedFileName);
        if (!languageFile.exists()) {
            String resourcePath = "language/" + resolvedFileName;
            try (InputStream inputStream = PlayerDollAPI.getInstance().getResource(resourcePath)) {
                if (inputStream != null) {
                    File parent = languageFile.getParentFile();
                    if (parent != null && !parent.exists()) {
                        parent.mkdirs();
                    }
                    Files.copy(inputStream, languageFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                    PlayerDollAPI.getLogger().log(Level.INFO, "Language Config [{0}] generated from resource", resolvedFileName);
                } else {
                    PlayerDollAPI.getLogger().log(Level.WARNING, "Language Config [{0}] not found, fallback to default.yml", resolvedFileName);
                    languageFile = fileUtil.getFile(fileUtil.getLanguageDir(), "default.yml");
                }
            } catch (IOException ignored) {
                PlayerDollAPI.getLogger().log(Level.WARNING, "Failed to generate Language Config [{0}], fallback to default.yml", resolvedFileName);
                languageFile = fileUtil.getFile(fileUtil.getLanguageDir(), "default.yml");
            }
        }
        AbsConfigType.LANGUAGE.setLocation(languageFile);
    }

    public AbstractConfig getConfig(AbsConfigType configType) {
        return CONFIGS.getOrDefault(configType.registerName(), null);
    }

    public <C extends AbstractConfig> C getConfig(AbsConfigType configType, Class<C> configClass) {
        return configClass.cast(getConfig(configType));
    }

    public YamlConfiguration getLanguageYAML() {
        return languageYAML;
    }

    public BasicConfig getBasicConfig() {
        return getConfig(AbsConfigType.BASIC, BasicConfig.class);
    }

    public PermConfig getPermConfig() {
        return getConfig(AbsConfigType.PERMISSION, PermConfig.class);
    }

    public FlagConfig getFlagConfig() {
        return getConfig(AbsConfigType.FLAG, FlagConfig.class);
    }

    public SkinsConfig getSkinsConfig() {
        return getConfig(AbsConfigType.SKINS, SkinsConfig.class);
    }
}
