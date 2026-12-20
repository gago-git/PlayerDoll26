package me.autobot.playerdoll.api;

import org.bukkit.Bukkit;
import org.bukkit.World;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Level;

public final class FileUtil {

    private final Path pluginPath;
    private Path dollDir;
    private Path languageDir;
    private Path addonDir;
    private Path loggedNoticesFile;
    private final Set<String> loggedNotices = new LinkedHashSet<>();

    public FileUtil() {
        pluginPath = PlayerDollAPI.getInstance().getDataFolder().toPath();
        setupDirectories();
        loadLoggedNotices();
    }

    private void loadLoggedNotices() {
        loggedNoticesFile = pluginPath.resolve(".logged-notices.txt");
        if (Files.exists(loggedNoticesFile)) {
            try {
                for (String line : Files.readAllLines(loggedNoticesFile, StandardCharsets.UTF_8)) {
                    String trimmed = line.trim();
                    if (!trimmed.isEmpty()) {
                        loggedNotices.add(trimmed);
                    }
                }
            } catch (IOException ignored) {
            }
        }
    }

    public synchronized void logOnce(String noticeKey, Level level, String message) {
        if (noticeKey == null || noticeKey.isBlank() || loggedNotices.contains(noticeKey)) {
            return;
        }
        loggedNotices.add(noticeKey);
        PlayerDollAPI.getLogger().log(level, message);
        try {
            Files.write(loggedNoticesFile, loggedNotices, StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }

    public void setupDirectories() {
        dollDir = pluginPath.resolve("doll");
        languageDir = pluginPath.resolve("language");
        addonDir = pluginPath.resolve("addon");

        checkExist(dollDir);
        checkExist(languageDir);
        checkExist(addonDir);
    }

    private void checkExist(Path path) {
        File file = path.toFile();
        if (!file.exists()) {
            file.mkdirs();
        }
    }

    public File getOrCreateFile(Path path, File fileName) {
        return getOrCreateFile(path, fileName.getName());
    }

    public File getOrCreateFile(Path path, String fileName) {
        File file = path.resolve(fileName).toFile();
        if (!file.exists()) {
            try {
                file.createNewFile();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        return file;
    }

    public File getFile(Path path, String fileName) {
        return path.resolve(fileName).toFile();
    }

    public Path getPluginPath() {
        return pluginPath;
    }

    public Path getDollDir() {
        return dollDir;
    }

    public Path getLanguageDir() {
        return languageDir;
    }

    public Path getAddonDir() {
        return addonDir;
    }

    public Path getPlayerDataDir() {
        List<World> worlds = Bukkit.getWorlds();
        if (!worlds.isEmpty()) {
            Path folder = worlds.get(0).getWorldFolder().toPath().toAbsolutePath().normalize();
            Path cursor = folder;
            for (int i = 0; i < 4 && cursor != null; i++) {
                Path modern = cursor.resolve("players").resolve("data");
                if (modern.toFile().isDirectory()) {
                    return modern;
                }
                Path legacy = cursor.resolve("playerdata");
                if (legacy.toFile().isDirectory()) {
                    return legacy;
                }
                cursor = cursor.getParent();
            }
            return Bukkit.getServer().getWorldContainer().toPath()
                    .resolve(worlds.get(0).getName())
                    .resolve("players")
                    .resolve("data");
        }
        return Bukkit.getServer().getWorldContainer().toPath().resolve("world").resolve("players").resolve("data");
    }
}
