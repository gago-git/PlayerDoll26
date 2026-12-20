package me.autobot.playerdoll.api;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;

import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;

public class SkinFactory {
    private static final int TIMEOUT_MS = 5000;

    public static UUID getUUIDFromStripedUUID(String stripedUUID) {
        String formattedUUID = stripedUUID.replaceFirst("(\\w{8})(\\w{4})(\\w{4})(\\w{4})(\\w{12})", "$1-$2-$3-$4-$5");
        return UUID.fromString(formattedUUID);
    }

    public static String getStringUUIDFromName(String name) {
        String encoded = URLEncoder.encode(name, StandardCharsets.UTF_8);
        try (InputStreamReader reader = urlToJson("https://api.minetools.eu/uuid/", encoded)) {
            UUIDRespond respond = new Gson().fromJson(reader, UUIDRespond.class);
            if (respond == null || respond.status == null || !respond.status.equalsIgnoreCase("OK") || respond.id == null) {
                throw new NoSuchElementException("Cannot Fetch UUID From name: " + name);
            }
            return respond.id;
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static GameProfile getProfileFromName(String name) {
        String stringUUID = getStringUUIDFromName(name);
        UUID parsedUuid = getUUIDFromStripedUUID(stringUUID);

        try (InputStreamReader reader = urlToJson("https://api.minetools.eu/profile/", stringUUID)) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            if (!json.has("decoded") || json.get("decoded").isJsonNull()) {
                throw new NoSuchElementException("\"decoded\" key is missing or empty");
            }
            JsonElement rawElem = json.get("raw");
            if (rawElem == null || !rawElem.isJsonObject()) {
                return new GameProfile(parsedUuid, name);
            }
            JsonObject rawObj = rawElem.getAsJsonObject();
            JsonArray properties = rawObj.has("properties") && rawObj.get("properties").isJsonArray()
                    ? rawObj.getAsJsonArray("properties")
                    : null;
            if (properties == null || properties.isEmpty()) {
                return new GameProfile(parsedUuid, name);
            }
            JsonObject propertyObject = properties.get(0).getAsJsonObject();
            String propertyValue = propertyObject.has("value") && !propertyObject.get("value").isJsonNull()
                    ? propertyObject.getAsJsonPrimitive("value").getAsString()
                    : "";
            String propertySignature = propertyObject.has("signature") && !propertyObject.get("signature").isJsonNull()
                    ? propertyObject.getAsJsonPrimitive("signature").getAsString()
                    : "";

            return ReflectionUtil.createGameProfileWithTextures(
                    parsedUuid,
                    name,
                    propertyValue,
                    propertySignature
            );
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static InputStreamReader urlToJson(String website, String addition) {
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL(website + addition).openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(TIMEOUT_MS);
            conn.setReadTimeout(TIMEOUT_MS);
            conn.setRequestProperty("User-Agent", "PlayerDoll26/3.0");
            int status = conn.getResponseCode();
            if (status < 200 || status >= 300) {
                throw new IOException("HTTP error " + status + " fetching " + website + addition);
            }
            return new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static class UUIDRespond {
        public Map<String, Object> cache;
        public String id;
        public String name;
        public String status;
    }
}
