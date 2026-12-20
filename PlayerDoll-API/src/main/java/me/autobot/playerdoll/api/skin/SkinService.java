package me.autobot.playerdoll.api.skin;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import me.autobot.playerdoll.api.PlayerDollAPI;
import me.autobot.playerdoll.api.ReflectionUtil;
import me.autobot.playerdoll.api.SkinFactory;
import me.autobot.playerdoll.api.config.impl.BasicConfig;
import me.autobot.playerdoll.api.config.impl.SkinsConfig;
import me.autobot.playerdoll.api.constant.AbsServerBranch;
import me.autobot.playerdoll.api.doll.Doll;
import me.autobot.playerdoll.api.doll.DollConfig;
import me.autobot.playerdoll.api.doll.DollNameUtil;
import me.autobot.playerdoll.api.doll.DollStorage;
import me.autobot.playerdoll.api.inv.DollMenuHolder;
import me.autobot.playerdoll.api.inv.gui.AbstractMenu;
import me.autobot.playerdoll.api.inv.gui.DollInfoMenu;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public final class SkinService {

    private static final long CACHE_TTL_MS = 5 * 60 * 1000L;

    private record CachedEntry(SkinData data, long expiresAt) {
        boolean isExpired() {
            return System.currentTimeMillis() > expiresAt;
        }
    }

    private volatile SkinsRestorerBridge srBridge;
    private final Map<String, CachedEntry> resolveCache = new ConcurrentHashMap<>();

    public SkinService() {
        reload();
    }

    public void reload() {
        resolveCache.clear();
        srBridge = null;

        BasicConfig basic = PlayerDollAPI.getConfigLoader().getBasicConfig();
        if (!basic.skinsRestorerIntegration.getValue()) {
            return;
        }
        if (!Bukkit.getPluginManager().isPluginEnabled("SkinsRestorer")) {
            return;
        }
        try {
            SkinsRestorerBridge bridge = new SkinsRestorerBridge();
            if (bridge.isAvailable()) {
                srBridge = bridge;
                PlayerDollAPI.getFileUtil().logOnce(
                        "skinsrestorer-hook-v" + bridge.getVersion(),
                        Level.INFO,
                        "Hooked into SkinsRestorer v" + bridge.getVersion() + " for Doll skins."
                );
            }
        } catch (Throwable t) {
            PlayerDollAPI.getLogger().log(Level.WARNING, "Failed to initialize SkinsRestorer hook; using native skin provider.", t);
            srBridge = null;
        }
    }

    public boolean isSkinsRestorerHooked() {
        return srBridge != null && srBridge.isAvailable();
    }

    public String getSkinsRestorerVersion() {
        return isSkinsRestorerHooked() ? srBridge.getVersion() : "";
    }

    public CompletableFuture<List<SkinData>> loadSkinsRestorerRecommendationsAsync() {
        SkinsRestorerBridge bridge = srBridge;
        if (bridge == null || !bridge.isAvailable()) {
            return CompletableFuture.completedFuture(List.of());
        }
        return CompletableFuture.supplyAsync(bridge::listRecommendedSkins);
    }

    public CompletableFuture<List<SkinData>> loadSkinsRestorerSkinsAsync() {
        return loadSkinsRestorerSkinsAsync(null);
    }

    public CompletableFuture<List<SkinData>> loadSkinsRestorerSkinsAsync(UUID viewerUUID) {
        SkinsRestorerBridge bridge = srBridge;
        if (bridge == null || !bridge.isAvailable()) {
            return CompletableFuture.completedFuture(List.of());
        }
        boolean includePlayerCache = PlayerDollAPI.getConfigLoader().getBasicConfig().skinsRestorerIncludePlayerCache.getValue();
        return CompletableFuture.supplyAsync(() -> bridge.listCustomAndPlayerSkins(viewerUUID, includePlayerCache));
    }

    public CompletableFuture<List<SkinData>> loadCatalogSkinsAsync() {
        List<SkinsConfig.CatalogEntry> entries = PlayerDollAPI.getConfigLoader().getSkinsConfig().getEntries();
        if (entries.isEmpty()) {
            return CompletableFuture.completedFuture(List.of());
        }
        return CompletableFuture.supplyAsync(() -> {
            List<SkinData> resolved = new ArrayList<>();
            for (SkinsConfig.CatalogEntry entry : entries) {
                Optional<SkinData> data = resolveSkinBlocking(entry.input(), entry.slim());
                if (data.isPresent()) {
                    SkinData base = data.get();
                    resolved.add(new SkinData(
                            entry.id(),
                            entry.displayName(),
                            base.value(),
                            base.signature(),
                            SkinData.Source.CATALOG,
                            entry.slim() || base.slim()
                    ));
                }
            }
            return resolved;
        });
    }

    public CompletableFuture<List<SkinData>> loadOnlinePlayerSkinsAsync() {
        record PlayerSnapshot(UUID uuid, String name, String value, String signature) {}

        List<PlayerSnapshot> snapshots = new ArrayList<>();
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (DollStorage.ONLINE_DOLLS.containsKey(p.getUniqueId())) {
                continue;
            }
            String[] tex = extractPlayerProfileTextures(p);
            snapshots.add(new PlayerSnapshot(p.getUniqueId(), p.getName(), tex[0], tex[1]));
        }

        SkinsRestorerBridge bridge = srBridge;
        return CompletableFuture.supplyAsync(() -> {
            List<SkinData> list = new ArrayList<>();
            for (PlayerSnapshot snap : snapshots) {
                Optional<SkinData> srData = (bridge != null && bridge.isAvailable())
                        ? bridge.getPlayerSkin(snap.uuid(), snap.name(), false)
                        : Optional.empty();
                if (srData.isPresent()) {
                    SkinData s = srData.get();
                    list.add(new SkinData(snap.name(), snap.name(), s.value(), s.signature(), SkinData.Source.ONLINE_PLAYER, s.slim()));
                } else if (snap.value() != null && !snap.value().isBlank()) {
                    list.add(new SkinData(
                            snap.name(),
                            snap.name(),
                            snap.value(),
                            snap.signature() != null ? snap.signature() : "",
                            SkinData.Source.ONLINE_PLAYER,
                            SkinData.detectSlim(snap.value(), false)
                    ));
                } else {
                    Optional<SkinData> remote = resolveSkinBlocking(snap.name(), false);
                    remote.ifPresent(s -> list.add(new SkinData(snap.name(), snap.name(), s.value(), s.signature(), SkinData.Source.ONLINE_PLAYER, s.slim())));
                }
            }
            list.sort(Comparator.comparing(SkinData::displayName, String.CASE_INSENSITIVE_ORDER));
            return list;
        });
    }

    public CompletableFuture<Optional<SkinData>> resolveSkinAsync(String input, boolean forceSlim) {
        return CompletableFuture.supplyAsync(() -> resolveSkinBlocking(input, forceSlim));
    }

    public CompletableFuture<Optional<SkinData>> resolvePlayerSelfSkinAsync(Player player) {
        if (player == null) {
            return CompletableFuture.completedFuture(Optional.empty());
        }
        UUID uuid = player.getUniqueId();
        String name = player.getName();
        String[] liveTex = extractPlayerProfileTextures(player);
        SkinsRestorerBridge bridge = srBridge;

        return CompletableFuture.supplyAsync(() -> {
            if (bridge != null && bridge.isAvailable()) {
                Optional<SkinData> sr = bridge.getPlayerSkin(uuid, name, true);
                if (sr.isPresent() && sr.get().hasTexture()) {
                    return sr;
                }
            }
            if (liveTex[0] != null && !liveTex[0].isBlank()) {
                return Optional.of(new SkinData(
                        name,
                        name,
                        liveTex[0],
                        liveTex[1] != null ? liveTex[1] : "",
                        SkinData.Source.ONLINE_PLAYER,
                        SkinData.detectSlim(liveTex[0], false)
                ));
            }
            return resolveSkinBlocking(name, false);
        });
    }

    public Optional<SkinData> resolveSkinBlocking(String input, boolean forceSlim) {
        if (input == null || input.isBlank()) {
            return Optional.empty();
        }
        String trimmed = input.trim();
        String cacheKey = trimmed.toLowerCase(Locale.ROOT) + "|" + forceSlim;
        CachedEntry cached = resolveCache.get(cacheKey);
        if (cached != null && !cached.isExpired()) {
            return Optional.of(cached.data());
        }

        SkinsRestorerBridge bridge = srBridge;
        if (bridge != null && bridge.isAvailable()) {
            Optional<SkinData> sr = bridge.findCachedOrCustom(trimmed);
            if (sr.isEmpty()) {
                sr = bridge.resolveSkin(trimmed, forceSlim);
            }
            if (sr.isPresent() && sr.get().hasTexture()) {
                resolveCache.put(cacheKey, new CachedEntry(sr.get(), System.currentTimeMillis() + CACHE_TTL_MS));
                return sr;
            }
        }

        if (!isUrl(trimmed) && trimmed.length() >= 3 && trimmed.length() <= 16) {
            try {
                GameProfile profile = SkinFactory.getProfileFromName(trimmed);
                var textures = ReflectionUtil.getGameProfileProperties(profile).get("textures");
                if (textures != null && !textures.isEmpty()) {
                    Property prop = textures.iterator().next();
                    if (prop.value() != null && !prop.value().isBlank()) {
                        SkinData data = new SkinData(
                                trimmed,
                                trimmed,
                                prop.value(),
                                prop.signature() != null ? prop.signature() : "",
                                SkinData.Source.MOJANG,
                                SkinData.detectSlim(prop.value(), forceSlim)
                        );
                        resolveCache.put(cacheKey, new CachedEntry(data, System.currentTimeMillis() + CACHE_TTL_MS));
                        return Optional.of(data);
                    }
                }
            } catch (Exception ignored) {
            }
        }

        return Optional.empty();
    }

    public List<String> getSuggestedSkinNames() {
        Set<String> names = new LinkedHashSet<>();
        names.add("self");
        names.add("reset");
        for (SkinsConfig.CatalogEntry entry : PlayerDollAPI.getConfigLoader().getSkinsConfig().getEntries()) {
            names.add(entry.input());
        }
        for (String key : resolveCache.keySet()) {
            int sep = key.indexOf('|');
            if (sep > 0) {
                String name = key.substring(0, sep);
                if (!isUrl(name)) {
                    names.add(name);
                }
            }
        }
        return new ArrayList<>(names);
    }

    public void applySkinToDoll(String dollShortName, DollConfig config, SkinData skin) {
        if (config == null) {
            return;
        }
        if (skin == null || !skin.hasTexture()) {
            config.skinName.setNewValue("");
            config.skinProperty.setNewValue("");
            config.skinSignature.setNewValue("");
        } else {
            config.skinName.setNewValue(skin.displayName());
            config.skinProperty.setNewValue(skin.value());
            config.skinSignature.setNewValue(skin.signature() != null ? skin.signature() : "");
        }
        config.saveConfig();

        UUID dollUUID;
        try {
            dollUUID = UUID.fromString(config.dollUUID.getValue());
        } catch (IllegalArgumentException ignored) {
            return;
        }

        Doll onlineDoll = DollStorage.ONLINE_DOLLS.get(dollUUID);
        if (onlineDoll == null) {
            return;
        }

        Player dollPlayer = onlineDoll.getBukkitPlayer();
        if (dollPlayer == null || !dollPlayer.isOnline()) {
            return;
        }

        String mode = PlayerDollAPI.getConfigLoader().getBasicConfig().skinLiveApplyMode.getValue();
        boolean useSrLive = skin != null
                && skin.hasTexture()
                && !"RESPAWN".equalsIgnoreCase(mode)
                && isSkinsRestorerHooked()
                && PlayerDollAPI.getServerBranch() != AbsServerBranch.FOLIA;

        if (useSrLive) {
            PlayerDollAPI.getScheduler().entityTask(() -> {
                if (!dollPlayer.isOnline()) {
                    return;
                }
                boolean applied = srBridge != null && srBridge.applyLiveSkin(dollPlayer, skin.value(), skin.signature());
                if (applied) {
                    refreshInfoMenu(dollUUID);
                } else {
                    softRespawnDoll(onlineDoll, dollShortName, config);
                }
            }, dollPlayer);
            return;
        }

        softRespawnDoll(onlineDoll, dollShortName, config);
    }

    private void softRespawnDoll(Doll doll, String dollShortName, DollConfig config) {
        Player dollPlayer = doll.getBukkitPlayer();
        if (dollPlayer == null) {
            return;
        }
        UUID dollUUID = dollPlayer.getUniqueId();
        String shortName = (dollShortName != null && !dollShortName.isBlank())
                ? dollShortName
                : DollNameUtil.dollShortName(dollPlayer.getName());
        String fullName = PlayerDollAPI.getConfigLoader().getBasicConfig().dollIdentifier.getValue() + shortName;
        String value = config.skinProperty.getValue();
        String signature = config.skinSignature.getValue();

        Runnable disconnectAndSchedule = () -> {
            if (!dollPlayer.isOnline()) {
                return;
            }
            Location loc = dollPlayer.getLocation().clone();
            config.setLastLocation(loc);
            config.saveConfig();

            doll.dollDisconnect();

            GameProfile nextProfile = ReflectionUtil.createGameProfileWithTextures(
                    dollUUID,
                    fullName,
                    value,
                    signature
            );

            PlayerDollAPI.getScheduler().globalTaskDelayed(() -> {
                if (!DollStorage.ONLINE_DOLLS.containsKey(dollUUID) && PlayerDollAPI.getConnection() != null) {
                    PlayerDollAPI.getConnection().connect(nextProfile, null);
                }
            }, 6L);
        };

        PlayerDollAPI.getScheduler().entityTask(disconnectAndSchedule, dollPlayer);
    }

    private void refreshInfoMenu(UUID dollUUID) {
        DollMenuHolder holder = DollMenuHolder.HOLDERS.get(dollUUID);
        if (holder == null) {
            return;
        }
        List<AbstractMenu> infoMenus = holder.inventoryStorage.get(DollInfoMenu.class);
        if (infoMenus != null && !infoMenus.isEmpty()) {
            infoMenus.get(0).updateGUIContent();
        }
    }

    public static boolean isUrl(String input) {
        if (input == null) {
            return false;
        }
        String lower = input.trim().toLowerCase(Locale.ROOT);
        return lower.startsWith("http://") || lower.startsWith("https://");
    }

    /**
     * Mapping-independent profile texture extraction (works on both Mojang/Paper and obfuscated Spigot 1.21.x).
     */
    public static String[] extractPlayerProfileTextures(Player player) {
        if (player == null) {
            return new String[]{"", ""};
        }
        GameProfile profile = null;
        // 1. CraftPlayer.getProfile() is CraftBukkit (never obfuscated on Spigot or Paper)
        try {
            Method getProfile = player.getClass().getMethod("getProfile");
            Object res = getProfile.invoke(player);
            if (res instanceof GameProfile gp) {
                profile = gp;
            }
        } catch (Exception ignored) {
        }
        // 2. Fallback: find no-arg method returning GameProfile on NMS handle
        if (profile == null) {
            try {
                Object nmsPlayer = ReflectionUtil.bukkitToNMSPlayer(player);
                if (nmsPlayer != null) {
                    for (Method m : nmsPlayer.getClass().getMethods()) {
                        if (m.getParameterCount() == 0 && m.getReturnType() == GameProfile.class) {
                            Object res = m.invoke(nmsPlayer);
                            if (res instanceof GameProfile gp) {
                                profile = gp;
                                break;
                            }
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        }
        if (profile != null) {
            try {
                var textures = ReflectionUtil.getGameProfileProperties(profile).get("textures");
                if (textures != null && !textures.isEmpty()) {
                    Property prop = textures.iterator().next();
                    return new String[]{
                            prop.value() != null ? prop.value() : "",
                            prop.signature() != null ? prop.signature() : ""
                    };
                }
            } catch (Exception ignored) {
            }
        }
        return new String[]{"", ""};
    }
}
