package me.autobot.playerdoll.api.skin;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import me.autobot.playerdoll.api.PlayerDollAPI;
import me.autobot.playerdoll.api.inv.ItemSetter;
import me.autobot.playerdoll.api.inv.button.InvButton;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.profile.PlayerProfile;
import org.bukkit.profile.PlayerTextures;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

public record SkinData(
        String id,
        String displayName,
        String value,
        String signature,
        Source source,
        boolean slim
) {
    public enum Source {
        SKINSRESTORER_RECOMMENDATION,
        SKINSRESTORER_CUSTOM,
        SKINSRESTORER_FAVOURITE,
        SKINSRESTORER_CACHE,
        SKINSRESTORER_URL,
        CATALOG,
        ONLINE_PLAYER,
        MOJANG,
        DEFAULT
    }

    public record DecodedTexture(String url, boolean slim) {}

    public static NamespacedKey getSkinEntryKey() {
        return new NamespacedKey(PlayerDollAPI.getInstance(), "skin_entry_id");
    }

    public boolean hasTexture() {
        return value != null && !value.isBlank();
    }

    public static DecodedTexture decodeTexture(String base64Value) {
        if (base64Value == null || base64Value.isBlank()) {
            return null;
        }
        try {
            String decoded = new String(Base64.getDecoder().decode(base64Value.trim()), StandardCharsets.UTF_8);
            JsonObject root = JsonParser.parseString(decoded).getAsJsonObject();
            if (!root.has("textures") || !root.get("textures").isJsonObject()) {
                return null;
            }
            JsonObject textures = root.getAsJsonObject("textures");
            if (!textures.has("SKIN") || !textures.get("SKIN").isJsonObject()) {
                return null;
            }
            JsonObject skinObj = textures.getAsJsonObject("SKIN");
            String url = skinObj.has("url") && !skinObj.get("url").isJsonNull()
                    ? skinObj.get("url").getAsString()
                    : null;
            boolean slim = false;
            if (skinObj.has("metadata") && skinObj.get("metadata").isJsonObject()) {
                JsonObject meta = skinObj.getAsJsonObject("metadata");
                if (meta.has("model") && !meta.get("model").isJsonNull()) {
                    slim = "slim".equalsIgnoreCase(meta.get("model").getAsString());
                }
            }
            return url != null && !url.isBlank() ? new DecodedTexture(url, slim) : null;
        } catch (Exception ignored) {
            return null;
        }
    }

    public static boolean detectSlim(String base64Value, boolean fallback) {
        DecodedTexture decoded = decodeTexture(base64Value);
        return decoded != null ? decoded.slim() : fallback;
    }

    public ItemStack createHeadItem(InvButton action, String skinEntryKey, String itemDisplayName, List<String> lore, boolean highlightCurrent) {
        ItemStack head = ItemSetter.setItem(Material.PLAYER_HEAD, action, 1, itemDisplayName, lore);
        if (!(head.getItemMeta() instanceof SkullMeta skullMeta)) {
            return head;
        }

        if (skinEntryKey != null && !skinEntryKey.isEmpty()) {
            skullMeta.getPersistentDataContainer().set(getSkinEntryKey(), PersistentDataType.STRING, skinEntryKey);
        }

        applyTextureToSkullMeta(skullMeta, this.id, this.value, this.slim);

        if (highlightCurrent) {
            skullMeta.addEnchant(Enchantment.MULTISHOT, 1, false);
            skullMeta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        }

        head.setItemMeta(skullMeta);
        return head;
    }

    public static void applyTextureToSkullMeta(SkullMeta skullMeta, String nameHint, String base64Value, boolean fallbackSlim) {
        DecodedTexture decoded = decodeTexture(base64Value);
        if (decoded == null || decoded.url() == null) {
            return;
        }
        try {
            String safeName = sanitizeProfileName(nameHint);
            PlayerProfile profile = Bukkit.createPlayerProfile(UUID.randomUUID(), safeName);
            PlayerTextures textures = profile.getTextures();
            textures.setSkin(URI.create(decoded.url()).toURL(),
                    decoded.slim() || fallbackSlim ? PlayerTextures.SkinModel.SLIM : PlayerTextures.SkinModel.CLASSIC);
            profile.setTextures(textures);
            skullMeta.setOwnerProfile(profile);
        } catch (Exception ignored) {
            // Keep default skull icon if URL cannot be parsed
        }
    }

    private static String sanitizeProfileName(String raw) {
        if (raw == null || raw.isBlank()) {
            return "DollSkin";
        }
        String cleaned = raw.replaceAll("[^a-zA-Z0-9_]", "_");
        if (cleaned.isEmpty()) {
            return "DollSkin";
        }
        return cleaned.length() > 16 ? cleaned.substring(0, 16) : cleaned;
    }
}
