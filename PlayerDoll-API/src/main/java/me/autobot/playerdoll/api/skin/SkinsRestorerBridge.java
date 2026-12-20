package me.autobot.playerdoll.api.skin;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import me.autobot.playerdoll.api.PlayerDollAPI;
import me.autobot.playerdoll.api.ReflectionUtil;
import net.skinsrestorer.api.SkinsRestorer;
import net.skinsrestorer.api.SkinsRestorerProvider;
import net.skinsrestorer.api.exception.DataRequestException;
import net.skinsrestorer.api.exception.MineSkinException;
import net.skinsrestorer.api.property.InputDataResult;
import net.skinsrestorer.api.property.SkinIdentifier;
import net.skinsrestorer.api.property.SkinProperty;
import net.skinsrestorer.api.property.SkinType;
import net.skinsrestorer.api.property.SkinVariant;
import net.skinsrestorer.api.storage.PlayerStorage;
import net.skinsrestorer.api.storage.SkinStorage;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;
import java.util.logging.Level;

/**
 * Isolated bridge for optional SkinsRestorer v15 API integration.
 * Only loaded when the SkinsRestorer plugin is present and enabled.
 */
final class SkinsRestorerBridge {

    private SkinsRestorer getApi() {
        try {
            return SkinsRestorerProvider.get();
        } catch (IllegalStateException | LinkageError ignored) {
            return null;
        }
    }

    boolean isAvailable() {
        return getApi() != null;
    }

    String getVersion() {
        SkinsRestorer api = getApi();
        return api != null ? api.getVersion() : "";
    }

    Optional<SkinData> findCachedOrCustom(String name) {
        SkinsRestorer api = getApi();
        if (api == null || name == null || name.isBlank()) {
            return Optional.empty();
        }
        SkinStorage storage = api.getSkinStorage();

        // 1. Exact custom skin
        Optional<SkinProperty> customProp = storage.getSkinDataByIdentifier(SkinIdentifier.ofCustom(name));
        if (customProp.isPresent()) {
            return Optional.of(fromProperty(name, name, customProp.get(), SkinData.Source.SKINSRESTORER_CUSTOM));
        }

        // 2. SkinsRestorer findSkinData (supports recommendation:<id>, custom, cached player, URL)
        Optional<InputDataResult> found = storage.findSkinData(name);
        if (found.isPresent()) {
            InputDataResult res = found.get();
            SkinData.Source source = mapSource(res.getIdentifier().getSkinType());
            return Optional.of(fromProperty(name, name, res.getProperty(), source));
        }

        // 3. SkinsRestorer built-in recommendations by skinId or skinName
        Optional<SkinData> rec = findRecommendationByName(storage, name);
        if (rec.isPresent()) {
            return rec;
        }

        return Optional.empty();
    }

    Optional<SkinData> resolveSkin(String input, boolean forceSlim) {
        SkinsRestorer api = getApi();
        if (api == null || input == null || input.isBlank()) {
            return Optional.empty();
        }
        SkinStorage storage = api.getSkinStorage();
        try {
            Optional<InputDataResult> result = forceSlim
                    ? storage.findOrCreateSkinData(input, SkinVariant.SLIM)
                    : storage.findOrCreateSkinData(input);
            if (result.isPresent()) {
                InputDataResult data = result.get();
                SkinData.Source source = mapSource(data.getIdentifier().getSkinType());
                String display = input.startsWith("http://") || input.startsWith("https://")
                        ? summarizeUrl(input)
                        : input;
                return Optional.of(fromProperty(input, display, data.getProperty(), source));
            }
        } catch (DataRequestException | MineSkinException e) {
            PlayerDollAPI.getLogger().log(Level.WARNING, "SkinsRestorer failed to resolve skin [" + input + "]: " + e.getMessage());
        } catch (Exception e) {
            PlayerDollAPI.getLogger().log(Level.WARNING, "Unexpected error querying SkinsRestorer for [" + input + "]", e);
        }
        return Optional.empty();
    }

    Optional<SkinData> getPlayerSkin(UUID uuid, String playerName, boolean allowRemoteLookup) {
        SkinsRestorer api = getApi();
        if (api == null || uuid == null) {
            return Optional.empty();
        }
        PlayerStorage playerStorage = api.getPlayerStorage();
        try {
            Optional<SkinProperty> local = playerStorage.getSkinOfPlayer(uuid);
            if (local.isPresent()) {
                String label = playerName != null && !playerName.isBlank() ? playerName : uuid.toString();
                Optional<SkinIdentifier> id = playerStorage.getSkinIdOfPlayer(uuid);
                SkinData.Source src = id.map(i -> mapSource(i.getSkinType())).orElse(SkinData.Source.ONLINE_PLAYER);
                return Optional.of(fromProperty(label, label, local.get(), src));
            }
            if (allowRemoteLookup && playerName != null && !playerName.isBlank()) {
                Optional<SkinProperty> resolved = playerStorage.getSkinForPlayer(uuid, playerName, Bukkit.getOnlineMode());
                if (resolved.isPresent()) {
                    return Optional.of(fromProperty(playerName, playerName, resolved.get(), SkinData.Source.ONLINE_PLAYER));
                }
            }
        } catch (DataRequestException e) {
            PlayerDollAPI.getLogger().log(Level.FINE, "SkinsRestorer player skin lookup failed for " + playerName + ": " + e.getMessage());
        } catch (Exception e) {
            PlayerDollAPI.getLogger().log(Level.FINE, "Unexpected error reading SkinsRestorer player skin for " + playerName, e);
        }
        return Optional.empty();
    }

    /**
     * Loads SkinsRestorer's built-in Recommendations catalog (the same skins shown in /skins -> Recommendations).
     */
    List<SkinData> listRecommendedSkins() {
        SkinsRestorer api = getApi();
        if (api == null) {
            return List.of();
        }
        SkinStorage storage = api.getSkinStorage();
        Object recState = getDeclaredFieldValue(storage, "recommendationsState");
        if (recState == null) {
            return List.of();
        }
        try {
            Method countMethod = recState.getClass().getMethod("getRecommendationsCount");
            int count = (int) countMethod.invoke(recState);
            if (count <= 0) {
                return List.of();
            }
            Method offsetMethod = recState.getClass().getMethod("getRecommendationsOffset", int.class, int.class);
            Object[] entries = (Object[]) offsetMethod.invoke(recState, 0, count);
            if (entries == null || entries.length == 0) {
                return List.of();
            }

            List<SkinData> result = new ArrayList<>(entries.length);
            for (Object skinInfo : entries) {
                if (skinInfo == null) {
                    continue;
                }
                SkinData parsed = parseRecommendationInfo(skinInfo);
                if (parsed != null && parsed.hasTexture()) {
                    result.add(parsed);
                }
            }
            return result;
        } catch (Exception e) {
            PlayerDollAPI.getLogger().log(Level.FINE, "Could not read SkinsRestorer recommendationsState: " + e.getMessage());
            return List.of();
        }
    }

    /**
     * Loads SkinsRestorer Custom Skins (works for both File and MySQL storage via StorageAdapter)
     * plus optional viewer Favourites/History and cached player skins.
     */
    List<SkinData> listCustomAndPlayerSkins(UUID viewerUUID, boolean includePlayerCache) {
        SkinsRestorer api = getApi();
        if (api == null) {
            return List.of();
        }

        SkinStorage storage = api.getSkinStorage();
        Map<String, SkinData> discovered = new LinkedHashMap<>();

        // 1. Read Custom Skins + Viewer Favourites/History directly from StorageAdapter (supports File & MySQL)
        Object adapterRef = getDeclaredFieldValue(storage, "adapterReference");
        Object adapter = null;
        if (adapterRef != null) {
            try {
                adapter = adapterRef.getClass().getMethod("get").invoke(adapterRef);
            } catch (Exception ignored) {
            }
        }

        if (adapter != null) {
            // 1a. Custom skins from StorageAdapter
            try {
                int totalCustom = (int) adapter.getClass().getMethod("getTotalCustomSkins").invoke(adapter);
                if (totalCustom > 0) {
                    List<?> guiEntries = (List<?>) adapter.getClass()
                            .getMethod("getCustomGUISkins", int.class, int.class)
                            .invoke(adapter, 0, Math.min(totalCustom, 500));
                    if (guiEntries != null) {
                        for (Object entry : guiEntries) {
                            SkinIdentifier id = (SkinIdentifier) entry.getClass().getMethod("skinIdentifier").invoke(entry);
                            if (id == null) {
                                continue;
                            }
                            Optional<SkinProperty> prop = storage.getSkinDataByIdentifier(id);
                            if (prop.isPresent()) {
                                String name = id.getIdentifier();
                                discovered.putIfAbsent(
                                        "custom:" + name.toLowerCase(Locale.ROOT),
                                        fromProperty(name, name, prop.get(), SkinData.Source.SKINSRESTORER_CUSTOM)
                                );
                            }
                        }
                    }
                }
            } catch (Exception e) {
                PlayerDollAPI.getLogger().log(Level.FINE, "StorageAdapter custom skins query failed: " + e.getMessage());
            }

            // 1b. Viewer's SkinsRestorer Favourites
            if (viewerUUID != null) {
                try {
                    int favCount = (int) adapter.getClass().getMethod("getPlayerFavouriteCount", UUID.class).invoke(adapter, viewerUUID);
                    if (favCount > 0) {
                        List<?> favs = (List<?>) adapter.getClass()
                                .getMethod("getPlayerFavourites", UUID.class, int.class, int.class)
                                .invoke(adapter, viewerUUID, 0, Math.min(favCount, 108));
                        if (favs != null) {
                            for (Object fav : favs) {
                                SkinIdentifier id = (SkinIdentifier) fav.getClass().getMethod("getSkinIdentifier").invoke(fav);
                                addIdentifierToMap(storage, id, SkinData.Source.SKINSRESTORER_FAVOURITE, discovered);
                            }
                        }
                    }
                } catch (Exception ignored) {
                }

                // 1c. Viewer's recent SkinsRestorer History (up to 36 entries)
                try {
                    int histCount = (int) adapter.getClass().getMethod("getPlayerHistoryCount", UUID.class).invoke(adapter, viewerUUID);
                    if (histCount > 0) {
                        List<?> history = (List<?>) adapter.getClass()
                                .getMethod("getPlayerHistory", UUID.class, int.class, int.class)
                                .invoke(adapter, viewerUUID, 0, Math.min(histCount, 36));
                        if (history != null) {
                            for (Object hist : history) {
                                SkinIdentifier id = (SkinIdentifier) hist.getClass().getMethod("getSkinIdentifier").invoke(hist);
                                addIdentifierToMap(storage, id, SkinData.Source.SKINSRESTORER_CACHE, discovered);
                            }
                        }
                    }
                } catch (Exception ignored) {
                }
            }
        }

        // 2. Fallback / supplement: scan local plugins/SkinsRestorer/skins/*.customskin & config.yml
        Plugin srPlugin = Bukkit.getPluginManager().getPlugin("SkinsRestorer");
        if (srPlugin != null) {
            File srDataDir = srPlugin.getDataFolder();
            File skinsDir = new File(srDataDir, "skins");
            if (skinsDir.isDirectory()) {
                File[] customFiles = skinsDir.listFiles((dir, name) -> name.endsWith(".customskin"));
                if (customFiles != null) {
                    Arrays.sort(customFiles, Comparator.comparing(File::getName, String.CASE_INSENSITIVE_ORDER));
                    for (File file : customFiles) {
                        String rawName = file.getName().substring(0, file.getName().length() - ".customskin".length());
                        String skinName = safeUrlDecode(rawName);
                        if (skinName.isBlank() || discovered.containsKey("custom:" + skinName.toLowerCase(Locale.ROOT))) {
                            continue;
                        }
                        Optional<SkinProperty> prop = storage.getSkinDataByIdentifier(SkinIdentifier.ofCustom(skinName));
                        prop.ifPresent(skinProperty -> discovered.putIfAbsent(
                                "custom:" + skinName.toLowerCase(Locale.ROOT),
                                fromProperty(skinName, skinName, skinProperty, SkinData.Source.SKINSRESTORER_CUSTOM)
                        ));
                    }
                }
            }

            File srConfigFile = new File(srDataDir, "config.yml");
            if (srConfigFile.isFile()) {
                try {
                    YamlConfiguration srConfig = YamlConfiguration.loadConfiguration(srConfigFile);
                    List<String> configNames = new ArrayList<>();
                    configNames.addAll(srConfig.getStringList("gui.custom.list"));
                    configNames.addAll(srConfig.getStringList("customGUI.list"));
                    for (String raw : configNames) {
                        if (raw == null || raw.isBlank()) {
                            continue;
                        }
                        String skinName = raw.trim();
                        if (discovered.containsKey("custom:" + skinName.toLowerCase(Locale.ROOT))) {
                            continue;
                        }
                        Optional<SkinProperty> prop = storage.getSkinDataByIdentifier(SkinIdentifier.ofCustom(skinName));
                        prop.ifPresent(skinProperty -> discovered.putIfAbsent(
                                "custom:" + skinName.toLowerCase(Locale.ROOT),
                                fromProperty(skinName, skinName, skinProperty, SkinData.Source.SKINSRESTORER_CUSTOM)
                        ));
                    }
                } catch (Exception ignored) {
                }
            }

            if (includePlayerCache && skinsDir.isDirectory()) {
                File[] playerFiles = skinsDir.listFiles((dir, name) -> name.endsWith(".playerskin"));
                if (playerFiles != null) {
                    Arrays.sort(playerFiles, Comparator.comparing(File::getName, String.CASE_INSENSITIVE_ORDER));
                    for (File file : playerFiles) {
                        String base = file.getName().substring(0, file.getName().length() - ".playerskin".length());
                        String label = extractPlayerSkinLabel(file, base);
                        Optional<SkinProperty> prop = Optional.empty();
                        try {
                            UUID uuid = UUID.fromString(base);
                            prop = storage.getSkinDataByIdentifier(SkinIdentifier.ofPlayer(uuid));
                        } catch (IllegalArgumentException ignored) {
                            prop = storage.findSkinData(label).map(InputDataResult::getProperty);
                        }
                        if (prop.isPresent()) {
                            String key = "player:" + label.toLowerCase(Locale.ROOT);
                            discovered.putIfAbsent(key, fromProperty(label, label, prop.get(), SkinData.Source.SKINSRESTORER_CACHE));
                        }
                    }
                }
            }
        }

        return new ArrayList<>(discovered.values());
    }

    boolean applyLiveSkin(Player dollPlayer, String value, String signature) {
        SkinsRestorer api = getApi();
        if (api == null || dollPlayer == null || value == null || value.isBlank()) {
            return false;
        }
        try {
            api.getSkinApplier(Player.class).applySkin(dollPlayer, SkinProperty.of(value, signature != null ? signature : ""));
            ensureAllSkinLayersVisible(dollPlayer);
            return true;
        } catch (Exception e) {
            PlayerDollAPI.getLogger().log(Level.FINE, "SkinsRestorer live apply failed for doll " + dollPlayer.getName() + ": " + e.getMessage());
            return false;
        }
    }

    static void ensureAllSkinLayersVisible(Player dollPlayer) {
        if (dollPlayer == null) {
            return;
        }
        try {
            Object nmsPlayer = ReflectionUtil.bukkitToNMSPlayer(dollPlayer);
            if (nmsPlayer == null) {
                return;
            }
            Object entityData = nmsPlayer.getClass().getMethod("getEntityData").invoke(nmsPlayer);
            Object dataAccessor = findStaticFieldInHierarchy(nmsPlayer.getClass(), "DATA_PLAYER_MODE_CUSTOMISATION");
            if (entityData != null && dataAccessor != null) {
                for (Method m : entityData.getClass().getMethods()) {
                    if (m.getName().equals("set") && m.getParameterCount() == 2) {
                        m.invoke(entityData, dataAccessor, (byte) 0x7F);
                        break;
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static Object findStaticFieldInHierarchy(Class<?> clazz, String fieldName) {
        Class<?> current = clazz;
        while (current != null && current != Object.class) {
            try {
                Field f = current.getDeclaredField(fieldName);
                f.setAccessible(true);
                return f.get(null);
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            } catch (Exception ignored) {
                return null;
            }
        }
        return null;
    }

    private Optional<SkinData> findRecommendationByName(SkinStorage storage, String query) {
        Object recState = getDeclaredFieldValue(storage, "recommendationsState");
        if (recState == null) {
            return Optional.empty();
        }
        try {
            // Direct lookup by recommendation ID first
            Method getRec = recState.getClass().getMethod("getRecommendation", String.class);
            Object direct = getRec.invoke(recState, query.toLowerCase(Locale.ROOT));
            if (direct != null) {
                SkinData parsed = parseRecommendationInfo(direct);
                if (parsed != null && parsed.hasTexture()) {
                    return Optional.of(parsed);
                }
            }
            // Fallback: case-insensitive match by display skinName
            int count = (int) recState.getClass().getMethod("getRecommendationsCount").invoke(recState);
            if (count > 0) {
                Object[] entries = (Object[]) recState.getClass()
                        .getMethod("getRecommendationsOffset", int.class, int.class)
                        .invoke(recState, 0, count);
                if (entries != null) {
                    for (Object info : entries) {
                        if (info == null) continue;
                        SkinData parsed = parseRecommendationInfo(info);
                        if (parsed != null && parsed.hasTexture()
                                && (parsed.id().equalsIgnoreCase(query) || parsed.displayName().equalsIgnoreCase(query))) {
                            return Optional.of(parsed);
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return Optional.empty();
    }

    private SkinData parseRecommendationInfo(Object skinInfo) {
        try {
            String skinId = (String) skinInfo.getClass().getMethod("getSkinId").invoke(skinInfo);
            String skinName = (String) skinInfo.getClass().getMethod("getSkinName").invoke(skinInfo);
            String value = (String) skinInfo.getClass().getMethod("getValue").invoke(skinInfo);
            String signature = (String) skinInfo.getClass().getMethod("getSignature").invoke(skinInfo);
            if (value == null || value.isBlank()) {
                return null;
            }
            String id = (skinId != null && !skinId.isBlank()) ? skinId : skinName;
            String display = (skinName != null && !skinName.isBlank()) ? skinName : id;
            boolean slim = SkinData.detectSlim(value, false);
            return new SkinData(id, display, value, signature != null ? signature : "", SkinData.Source.SKINSRESTORER_RECOMMENDATION, slim);
        } catch (Exception ignored) {
            return null;
        }
    }

    private void addIdentifierToMap(SkinStorage storage, SkinIdentifier id, SkinData.Source source, Map<String, SkinData> out) {
        if (id == null) {
            return;
        }
        Optional<SkinProperty> prop = storage.getSkinDataByIdentifier(id);
        if (prop.isEmpty()) {
            return;
        }
        String rawId = id.getIdentifier();
        String label = rawId;
        if (id.getSkinType() == SkinType.URL) {
            label = summarizeUrl(rawId);
        } else if (id.getSkinType() == SkinType.PLAYER) {
            try {
                String offlineName = Bukkit.getOfflinePlayer(UUID.fromString(rawId)).getName();
                if (offlineName != null && !offlineName.isBlank()) {
                    label = offlineName;
                }
            } catch (IllegalArgumentException ignored) {
            }
        }
        String key = source.name() + ":" + rawId.toLowerCase(Locale.ROOT);
        out.putIfAbsent(key, fromProperty(rawId, label, prop.get(), source));
    }

    private static Object getDeclaredFieldValue(Object target, String fieldName) {
        if (target == null) {
            return null;
        }
        Class<?> current = target.getClass();
        while (current != null && current != Object.class) {
            try {
                Field f = current.getDeclaredField(fieldName);
                f.setAccessible(true);
                return f.get(target);
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            } catch (Exception ignored) {
                return null;
            }
        }
        return null;
    }

    private static SkinData fromProperty(String id, String displayName, SkinProperty property, SkinData.Source source) {
        String value = property.getValue();
        String signature = property.getSignature();
        boolean slim = SkinData.detectSlim(value, false);
        return new SkinData(id, displayName, value, signature != null ? signature : "", source, slim);
    }

    private static SkinData.Source mapSource(SkinType type) {
        if (type == null) {
            return SkinData.Source.SKINSRESTORER_CUSTOM;
        }
        return switch (type) {
            case CUSTOM, LEGACY -> SkinData.Source.SKINSRESTORER_CUSTOM;
            case URL -> SkinData.Source.SKINSRESTORER_URL;
            case PLAYER -> SkinData.Source.SKINSRESTORER_CACHE;
        };
    }

    private static String safeUrlDecode(String raw) {
        try {
            return URLDecoder.decode(raw, StandardCharsets.UTF_8);
        } catch (Exception ignored) {
            return raw;
        }
    }

    private static String summarizeUrl(String url) {
        int slash = url.lastIndexOf('/');
        String tail = slash >= 0 && slash + 1 < url.length() ? url.substring(slash + 1) : url;
        if (tail.length() > 18) {
            tail = tail.substring(0, 18);
        }
        return "URL:" + tail;
    }

    private static String extractPlayerSkinLabel(File file, String fallback) {
        try {
            String content = Files.readString(file.toPath(), StandardCharsets.UTF_8);
            JsonObject obj = JsonParser.parseString(content).getAsJsonObject();
            if (obj.has("lastKnownName") && !obj.get("lastKnownName").isJsonNull()) {
                String name = obj.get("lastKnownName").getAsString();
                if (!name.isBlank()) {
                    return name;
                }
            }
            if (obj.has("skinName") && !obj.get("skinName").isJsonNull()) {
                String name = obj.get("skinName").getAsString();
                if (!name.isBlank()) {
                    return name;
                }
            }
        } catch (Exception ignored) {
        }
        return fallback;
    }
}
