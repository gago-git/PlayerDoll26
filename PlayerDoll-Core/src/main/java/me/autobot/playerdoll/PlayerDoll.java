package me.autobot.playerdoll;

import com.mojang.authlib.GameProfile;
import me.autobot.playerdoll.api.*;
import me.autobot.playerdoll.api.command.CommandArgUtil;
import me.autobot.playerdoll.api.command.CommandBuilder;
import me.autobot.playerdoll.api.config.ConfigLoader;
import me.autobot.playerdoll.api.config.impl.BasicConfig;
import me.autobot.playerdoll.api.connection.Connection;
import me.autobot.playerdoll.api.connection.ConnectionFetcher;
import me.autobot.playerdoll.api.constant.AbsServerBranch;
import me.autobot.playerdoll.api.constant.AbsServerVersion;
import me.autobot.playerdoll.api.doll.Doll;
import me.autobot.playerdoll.api.doll.DollConfig;
import me.autobot.playerdoll.api.doll.DollStorage;
import me.autobot.playerdoll.api.event.CommandRegisterEvent;
import me.autobot.playerdoll.api.event.SetConvertPlayerCheckProtocolEvent;
import me.autobot.playerdoll.api.event.SetDollLoginListenerEvent;
import me.autobot.playerdoll.api.inv.EventWatcher;
import me.autobot.playerdoll.api.inv.button.GlobalFlagButton;
import me.autobot.playerdoll.api.registry.AddonRegistry;
import me.autobot.playerdoll.api.scheduler.SchedulerAPI;
import me.autobot.playerdoll.api.skin.SkinService;
import me.autobot.playerdoll.api.wrapper.WrapperRegistry;
import me.autobot.playerdoll.connection.DollConnection;
import me.autobot.playerdoll.listener.APIEventCall;
import me.autobot.playerdoll.listener.bukkit.*;
import me.autobot.playerdoll.listener.doll.DollJoin;
import me.autobot.playerdoll.listener.doll.DollSetting;
import me.autobot.playerdoll.loader.AddonClassLoader;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.logging.Level;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public final class PlayerDoll extends JavaPlugin implements PlayerDollPlugin {

    private FileUtil fileUtil;
    private ConfigLoader configLoader;
    private int originalMaxPlayer;
    private AbsServerVersion serverVersion;
    private AbsServerBranch serverBranch;
    private AddonRegistry addonRegistry;
    private Connection connection;
    private CommandBuilder commandBuilder;
    private SkinService skinService;

    private final Map<String, AddonClassLoader> addonMap = new HashMap<>();
    private final List<String> loadedAddonNames = new ArrayList<>();
    private String detectedMinecraftVersion;
    private boolean foliaServer = false;
    private boolean cachedStartup = false;
    private String cachedServerBranch = null;

    @Override
    public void onEnable() {
        PlayerDollAPI.setInstance(this);
        originalMaxPlayer = Bukkit.getMaxPlayers();
        fileUtil = new FileUtil();
        configLoader = new ConfigLoader();
        addonRegistry = new AddonRegistry();
        loadedAddonNames.clear();
        cachedStartup = false;
        cachedServerBranch = null;
        // Update checker intentionally disabled in this branch.
        checkUpdate();

        BuiltinImpl.init();
        initServerVersion();
        detectRuntimeEnvironment();

        Bukkit.getPluginManager().registerEvents(new APIEventCall(), this);

        skinService = new SkinService();
        commandBuilder = new CommandBuilder();

        extractBundledAddons();
        loadAddon();
        addonRegistry.addons.values().forEach(Addon::onEnable);

        initServerBranch();

        if (cachedStartup) {
            PlayerDollAPI.getLogger().log(Level.INFO, "Ready [{0} ({1}) | {2}] - Addons: {3}",
                    new Object[]{detectedMinecraftVersion, serverVersion.registerVersion(),
                            serverBranch != null ? serverBranch.registerName() : "UNKNOWN",
                            String.join(", ", loadedAddonNames)});
        }

        Bukkit.getPluginManager().callEvent(new CommandRegisterEvent(commandBuilder.getRoot()));

        registerEventHandlers();

        // RunTask for plugin that is not inside addon
        PlayerDollAPI.getScheduler().globalTaskDelayed(this::postEnable, 1L);
        PlayerDollAPI.getScheduler().globalTaskDelayed(this::prepareDollSpawn, 5L);
    }

    private void postEnable() {
        if (skinService != null && !skinService.isSkinsRestorerHooked()) {
            skinService.reload();
        }
        PlayerDollAPI.setConnection(this.connection = new DollConnection());

        SetDollLoginListenerEvent dollLoginListenerEvent = new SetDollLoginListenerEvent();
        Bukkit.getPluginManager().callEvent(dollLoginListenerEvent);
        ConnectionFetcher.setDollCustomLoginListener(dollLoginListenerEvent.getConstructor());

        SetConvertPlayerCheckProtocolEvent checkProtocolEvent = new SetConvertPlayerCheckProtocolEvent();
        Bukkit.getPluginManager().callEvent(checkProtocolEvent);
        AsyncPlayerPreLogin.checkProtocol = checkProtocolEvent.getCheckProtocol();
    }

    @Override
    public void onDisable() {
        // Discard addon
        if (addonRegistry != null) {
            addonRegistry.addons.values().forEach(Addon::onDisable);
        }
        addonMap.values().forEach(AddonClassLoader::unloadJarFiles);
        addonMap.clear();

        BasicConfig config = configLoader != null ? configLoader.getBasicConfig() : null;
        if (config != null && serverBranch != AbsServerBranch.FOLIA) {
            String kickReason = config.broadcastConvertShutdown.getValue() ? "(ConvertPlayer) Server Closed" : null;
            DollStorage.ONLINE_TRANSFORMS.values().forEach(extendPlayer -> extendPlayer.getBukkitPlayer().kickPlayer(kickReason));
        }

        if (config != null && config.adjustableMaxPlayer.getValue() && serverBranch != AbsServerBranch.FOLIA) {
            Bukkit.setMaxPlayers(getOriginalMaxPlayer());
        }

        DollConfig.DOLL_CONFIGS.forEach((uuid, dollConfig) -> {
            Doll doll = DollStorage.ONLINE_DOLLS.get(uuid);
            if (doll != null) {
                dollConfig.setLastLocation(doll.getBukkitPlayer().getLocation());
            }
            dollConfig.saveConfig();
        });

        DollStorage.ONLINE_DOLLS.values().forEach(Doll::dollDisconnect);

        if (connection != null) {
            connection.shutDown();
        }

        WrapperRegistry.clear();
        CommandArgUtil.clear();
        CommandBuilder.clearCommands();
        DollStorage.ONLINE_DOLLS.clear();
        DollStorage.ONLINE_TRANSFORMS.clear();
        DollStorage.DOLL_PERMISSIONS.clear();
        DollConfig.DOLL_CONFIGS.clear();

        PlayerDollAPI.removeInstance();
    }

    private void initServerBranch() {
        BasicConfig basicConfig = PlayerDollAPI.getConfigLoader().getBasicConfig();
        String configMod = basicConfig.serverMod.getValue();
        if (configMod.isEmpty() || configMod.isBlank()) {
            if (cachedStartup && cachedServerBranch != null && !cachedServerBranch.isBlank()) {
                try {
                    serverBranch = AbsServerBranch.parse(cachedServerBranch);
                } catch (NoSuchElementException ignored) {
                    serverBranch = AbsServerBranch.parse();
                }
            } else {
                serverBranch = AbsServerBranch.parse();
                if (serverBranch != null) {
                    PlayerDollAPI.getLogger().info("Server is running on ".concat(serverBranch.registerName()));
                    persistCachedBranch(serverBranch.registerName());
                }
            }
        } else {
            serverBranch = AbsServerBranch.parse(configMod);
            if (!cachedStartup) {
                PlayerDollAPI.getLogger().info("(Config Assigned) Server is running on ".concat(serverBranch.registerName()));
            }
        }
        if (serverBranch == null) {
            PlayerDollAPI.getLogger().severe("Server Mod cannot be detected or not assigned from Config, Disabling Plugin");
            PlayerDollAPI.getLogger().severe("Please check config.yml -> server-mod");
            getPluginLoader().disablePlugin(this);
            return;
        }
        if (ReflectionUtil.hasClass(serverBranch.getPath())) {
            Class<?> schedulerClass = ReflectionUtil.getClass(serverBranch.getPath());
            PlayerDollAPI.setScheduler(ReflectionUtil.newInstance(SchedulerAPI.class, schedulerClass.getDeclaredConstructors()[0]));
        } else if (ReflectionUtil.hasAddonClass(serverBranch.getPath(), serverBranch.getAddon())) {
            Class<?> schedulerClass = ReflectionUtil.getAddonClass(serverBranch.getPath(), serverBranch.getAddon());
            PlayerDollAPI.setScheduler(ReflectionUtil.newInstance(SchedulerAPI.class, schedulerClass.getDeclaredConstructors()[0]));
        } else {
            PlayerDollAPI.getLogger().severe("Cannot get/create Scheduler Class from ServerBranch!");
            PlayerDollAPI.getLogger().warning("Please check your ServerBranch implementation");
            getPluginLoader().disablePlugin(this);
        }
    }

    private static String resolveMinecraftVersion() {
        String raw = Bukkit.getBukkitVersion().split("-")[0];
        int buildIndex = raw.indexOf(".build.");
        if (buildIndex > 0) {
            raw = raw.substring(0, buildIndex);
        }
        return raw;
    }

    private void initServerVersion() {
        detectedMinecraftVersion = resolveMinecraftVersion();
        serverVersion = AbsServerVersion.parse(detectedMinecraftVersion)
                .orElseThrow(() -> new IllegalStateException("Unsupported Minecraft server version: " + detectedMinecraftVersion + " (raw: " + Bukkit.getBukkitVersion() + ")"));
    }

    private void registerEventHandlers() {
        PluginManager pluginManager = Bukkit.getPluginManager();
        // Bukkit Event
        pluginManager.registerEvents(new PlayerCommandSend(), this);
        pluginManager.registerEvents(new PlayerInteractAtEntity(), this);
        pluginManager.registerEvents(new PlayerJoin(), this);
        pluginManager.registerEvents(new PlayerRecipeDiscover(), this);
        pluginManager.registerEvents(new PlayerDisconnect(), this);
        pluginManager.registerEvents(new PlayerDeath(), this);
        pluginManager.registerEvents(new AsyncPlayerPreLogin(), this);
        pluginManager.registerEvents(new ServerListPing(), this);

        pluginManager.registerEvents(commandBuilder, this);

        EventWatcher.init();
        pluginManager.registerEvents(EventWatcher.getInstance(), this);

        // Custom Event
        pluginManager.registerEvents(new DollJoin(), this);
        pluginManager.registerEvents(new DollSetting(), this);
    }

    @Override
    public FileUtil getFileUtil() {
        return fileUtil;
    }

    @Override
    public ConfigLoader getConfigLoader() {
        return configLoader;
    }

    @Override
    public int getOriginalMaxPlayer() {
        return originalMaxPlayer;
    }

    @Override
    public AbsServerVersion getServerVersion() {
        return serverVersion;
    }

    @Override
    public AbsServerBranch getServerBranch() {
        return serverBranch;
    }

    @Override
    public AddonRegistry getAddonRegistry() {
        return addonRegistry;
    }

    @Override
    public Connection getConnection() {
        return connection;
    }

    @Override
    public CommandBuilder getCommandBuilder() {
        return commandBuilder;
    }

    @Override
    public SkinService getSkinService() {
        return skinService;
    }

    private void checkUpdate() {
        // No-op: remote version comparator disabled.
    }

    private void detectRuntimeEnvironment() {
        String configMod = configLoader.getBasicConfig().serverMod.getValue();
        if (configMod != null && !configMod.isBlank()) {
            foliaServer = "FOLIA".equalsIgnoreCase(configMod.trim());
        } else {
            foliaServer = ReflectionUtil.getFoliaRegoinizedServerClass() != null;
        }
    }

    private boolean bundledAddonMatchesEnvironment(String fileName) {
        if ("Addon-Folia.jar".equalsIgnoreCase(fileName)) {
            return foliaServer;
        }
        return true;
    }

    private void extractBundledAddons() {
        final String bundleIndex = "bundled-addons/index.txt";
        Path addonDir = fileUtil.getAddonDir();
        Path stateFile = addonDir.resolve(".bundled-state.properties");
        Path legacyMarkerFile = addonDir.resolve(".bundled-addons.txt");
        String pluginVersion = getDescription().getVersion();
        String mcVersion = detectedMinecraftVersion;
        String foliaTag = Boolean.toString(foliaServer);

        // Fast path: already unpacked for this exact plugin version + MC version + platform and all files exist
        Properties prevProps = new Properties();
        if (Files.exists(stateFile)) {
            try (InputStream in = Files.newInputStream(stateFile)) {
                prevProps.load(in);
            } catch (IOException ignored) {
            }
        }
        String prevPluginVer = prevProps.getProperty("pluginVersion", "");
        String prevMcVer = prevProps.getProperty("mcVersion", "");
        String prevFolia = prevProps.getProperty("folia", "");
        String prevManagedRaw = prevProps.getProperty("managedFiles", "");
        List<String> prevManagedList = Arrays.stream(prevManagedRaw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();

        if (pluginVersion.equals(prevPluginVer)
                && mcVersion.equals(prevMcVer)
                && foliaTag.equals(prevFolia)
                && !prevManagedList.isEmpty()
                && prevManagedList.stream().allMatch(f -> Files.exists(addonDir.resolve(f)))) {
            cachedStartup = true;
            cachedServerBranch = prevProps.getProperty("serverBranch", "");
            return;
        }

        PlayerDollAPI.getLogger().log(Level.INFO, "Detected Server Version [{0} ({1})] (folia={2})",
                new Object[]{mcVersion, serverVersion.registerVersion(), foliaTag});

        try (InputStream indexStream = getResource(bundleIndex)) {
            if (indexStream == null) {
                return;
            }

            List<String> bundledFiles = new ArrayList<>();
            try (Scanner scanner = new Scanner(indexStream, StandardCharsets.UTF_8)) {
                while (scanner.hasNextLine()) {
                    String line = scanner.nextLine().trim();
                    if (!line.isEmpty()) {
                        bundledFiles.add(line);
                    }
                }
            }

            if (bundledFiles.isEmpty()) {
                return;
            }

            Set<String> previousManagedFiles = new HashSet<>(prevManagedList);
            if (Files.exists(legacyMarkerFile)) {
                previousManagedFiles.addAll(Files.readAllLines(legacyMarkerFile, StandardCharsets.UTF_8));
            }

            // Extract ONLY bundled addons matching this server version & platform
            Set<String> currentManagedFiles = new LinkedHashSet<>();
            for (String bundledFile : bundledFiles) {
                String fileName = bundledFile.substring(bundledFile.lastIndexOf('/') + 1);
                if (!bundledAddonMatchesEnvironment(fileName)) {
                    continue;
                }
                try (InputStream addonStream = getResource("bundled-addons/" + bundledFile)) {
                    if (addonStream == null) {
                        PlayerDollAPI.getLogger().log(Level.WARNING, "Bundled addon resource [{0}] missing. Skipping", bundledFile);
                        continue;
                    }
                    byte[] jarBytes = addonStream.readAllBytes();
                    if (!bundledAddonMatchesVersion(jarBytes, mcVersion)) {
                        continue;
                    }
                    Files.write(addonDir.resolve(fileName), jarBytes);
                    currentManagedFiles.add(fileName);
                }
            }

            for (String previousManagedFile : previousManagedFiles) {
                if (!currentManagedFiles.contains(previousManagedFile)) {
                    Files.deleteIfExists(addonDir.resolve(previousManagedFile));
                }
            }
            Files.deleteIfExists(legacyMarkerFile);

            Properties nextProps = new Properties();
            nextProps.setProperty("pluginVersion", pluginVersion);
            nextProps.setProperty("mcVersion", mcVersion);
            nextProps.setProperty("folia", foliaTag);
            nextProps.setProperty("managedFiles", String.join(",", currentManagedFiles));
            try (OutputStream out = Files.newOutputStream(stateFile)) {
                nextProps.store(out, "PlayerDoll bundled addon state cache");
            }
            PlayerDollAPI.getLogger().log(Level.INFO, "Extracted {0} matching addon(s) for {1}.", new Object[]{currentManagedFiles.size(), mcVersion});
        } catch (IOException e) {
            PlayerDollAPI.getLogger().log(Level.WARNING, "Failed to extract bundled addons.", e);
        }
    }

    private void persistCachedBranch(String branchName) {
        Path stateFile = fileUtil.getAddonDir().resolve(".bundled-state.properties");
        if (!Files.exists(stateFile)) {
            return;
        }
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(stateFile)) {
            props.load(in);
        } catch (IOException ignored) {
            return;
        }
        props.setProperty("serverBranch", branchName);
        try (OutputStream out = Files.newOutputStream(stateFile)) {
            props.store(out, "PlayerDoll bundled addon state cache");
        } catch (IOException ignored) {
        }
    }

    private static boolean bundledAddonMatchesVersion(byte[] jarBytes, String mcVersion) {
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(jarBytes))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if ("addon.yml".equals(entry.getName())) {
                    YamlConfiguration yml = YamlConfiguration.loadConfiguration(new InputStreamReader(zis, StandardCharsets.UTF_8));
                    List<String> versions = yml.getStringList("versions");
                    return versions.contains("all") || versions.contains(mcVersion);
                }
            }
        } catch (IOException ignored) {
        }
        return false;
    }

    public void prepareDollSpawn() {
        Connection dollConnection = getConnection();
        if (dollConnection == null) {
            getLogger().warning("Missing Doll Connection Instance. Cannot Spawn Doll.");
            return;
        }

        FileUtil fileUtil = getFileUtil();
        File[] dollConfigs = fileUtil.getDollDir().toFile().listFiles((file, name) -> name.endsWith(".yml"));
        if (dollConfigs == null) {
            return;
        }
        BasicConfig basicConfig = configLoader.getBasicConfig();
        String dollIdentifier = basicConfig.dollIdentifier.getValue();
        long delayOfEach = basicConfig.autoJoinDelay.getValue();
        int index = 1;
        for (File dollFile : dollConfigs) {
            String fileName = dollFile.getName();
            DollConfig config = DollConfig.getTemporaryConfig(fileName.substring(0, fileName.length() - ".yml".length()));
            UUID ownerUUID = UUID.fromString(config.ownerUUID.getValue());
            DollStorage.PLAYER_CREATION_COUNTS.merge(ownerUUID, 1, Integer::sum);
            if (config.dollSetting.get(GlobalFlagButton.JOIN_AT_START).getValue()) {
                GameProfile profile = ReflectionUtil.createGameProfileWithTextures(
                        UUID.fromString(config.dollUUID.getValue()),
                        dollIdentifier.concat(config.dollName.getValue()),
                        config.skinProperty.getValue(),
                        config.skinSignature.getValue()
                );
                Runnable r = () -> connection.connect(profile, null);
                PlayerDollAPI.getScheduler().globalTaskDelayed(r, delayOfEach * 20 * index);
                index++;
            }
        }
    }

    public void loadAddon() {
        File[] addonFiles = getJarFiles(fileUtil.getAddonDir().toFile());
        if (addonFiles == null) {
            return;
        }
        String bukkitVersion = detectedMinecraftVersion != null ? detectedMinecraftVersion : resolveMinecraftVersion();

        for (File file : addonFiles) {
            String fileName = file.getName();
            if (!bundledAddonMatchesEnvironment(fileName)) {
                continue;
            }
            String addonName = fileName.endsWith(".jar") ? fileName.substring(0, fileName.length() - 4) : fileName;

            String mainClass;
            try (JarFile jar = new JarFile(file)) {
                JarEntry addon = jar.getJarEntry("addon.yml");
                if (addon == null) {
                    getLogger().log(Level.WARNING, "Addon [{0}]: addon.yml does not exist. Skipping", addonName);
                    continue;
                }
                YamlConfiguration yamlConfiguration;
                try (InputStream is = jar.getInputStream(addon);
                     InputStreamReader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
                    yamlConfiguration = YamlConfiguration.loadConfiguration(reader);
                }
                mainClass = yamlConfiguration.getString("main");
                if (mainClass == null) {
                    getLogger().log(Level.WARNING, "Addon [{0}]: addon.yml does not contain 'main'. Skipping", addonName);
                    continue;
                }
                List<String> supportVersions = yamlConfiguration.getStringList("versions");
                if (!supportVersions.contains("all") && !supportVersions.contains(bukkitVersion)) {
                    // Silently skip addons targeting other Minecraft versions to keep server logs clean
                    continue;
                }
            } catch (IOException e) {
                getLogger().log(Level.WARNING, "Cannot process Addon Jar [{0}]. Skipping", addonName);
                continue;
            }

            URL url;
            try {
                url = file.toURI().toURL();
            } catch (MalformedURLException e) {
                throw new RuntimeException(e);
            }

            AddonClassLoader loader = new AddonClassLoader();
            loader.addURLFile(url);
            addLoader(addonName, loader);

            Class<?> main;
            try {
                main = Class.forName(mainClass, true, loader);
            } catch (ClassNotFoundException e) {
                getLogger().log(Level.WARNING, "Addon [{0}]: Main class not found. Skipping", addonName);
                unloadAddon(addonName);
                continue;
            }
            addonRegistry.register(addonName.concat(":").concat(main.getPackageName()), ReflectionUtil.newInstance(Addon.class, main.getDeclaredConstructors()[0]));
            loadedAddonNames.add(addonName);
            if (!cachedStartup) {
                PlayerDollAPI.getLogger().log(Level.INFO, "Addon [{0}] Loaded.", addonName);
            }
        }
    }

    public void unloadAddon(String pluginName) {
        AddonClassLoader loader = this.addonMap.remove(pluginName);
        if (loader != null) {
            loader.unloadJarFiles();
        }
    }

    private void addLoader(String pluginName, AddonClassLoader loader) {
        this.addonMap.put(pluginName, loader);
    }

    private File[] getJarFiles(File dir) {
        if (dir.exists() && dir.isDirectory()) {
            return dir.listFiles((d, name) -> name.endsWith(".jar"));
        } else {
            getLogger().warning("No Addon Found. Some functionalities might be affected.");
        }
        return null;
    }
}
