package me.autobot.playerdoll.api.command.subcommand.builtin;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.brigadier.context.CommandContext;
import me.autobot.playerdoll.api.FileUtil;
import me.autobot.playerdoll.api.LangFormatter;
import me.autobot.playerdoll.api.PlayerDollAPI;
import me.autobot.playerdoll.api.ReflectionUtil;
import me.autobot.playerdoll.api.SkinFactory;
import me.autobot.playerdoll.api.command.DollCommandExecutor;
import me.autobot.playerdoll.api.command.subcommand.SubCommand;
import me.autobot.playerdoll.api.config.impl.PermConfig;
import me.autobot.playerdoll.api.doll.DollConfig;
import me.autobot.playerdoll.api.doll.DollNameUtil;
import me.autobot.playerdoll.api.doll.DollStorage;
import me.autobot.playerdoll.api.skin.SkinData;
import me.autobot.playerdoll.api.skin.SkinService;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

public class Create extends SubCommand implements DollCommandExecutor {
    private Player sender;
    private final GameProfile profile;
    private final String externalName;

    private GameProfile fetchProfile;
    private SkinData fetchedSkin;
    private DollConfig dollConfig;

    public Create(String targetString) {
        super(targetString);
        profile = null;
        externalName = null;
    }

    public Create(String targetString, Collection<GameProfile> gameProfiles) {
        super(targetString);
        profile = gameProfiles.stream().findFirst().orElseThrow();
        externalName = null;
    }

    public Create(String targetString, String external) {
        super(targetString);
        profile = null;
        externalName = external;
    }

    @Override
    public void execute() {
        dollConfig.dollUUID.setNewValue(UUID.randomUUID().toString());
        dollConfig.dollName.setNewValue(targetString);
        dollConfig.ownerName.setNewValue(sender.getName());
        dollConfig.ownerUUID.setNewValue(sender.getUniqueId().toString());
        if (fetchedSkin != null && fetchedSkin.hasTexture()) {
            dollConfig.skinName.setNewValue(fetchedSkin.displayName());
            dollConfig.skinProperty.setNewValue(fetchedSkin.value());
            dollConfig.skinSignature.setNewValue(fetchedSkin.signature());
        } else {
            GameProfile textureSource = profile != null ? profile : fetchProfile;
            if (textureSource != null) {
                var textures = ReflectionUtil.getGameProfileProperties(textureSource).get("textures");
                if (textures != null && !textures.isEmpty()) {
                    Property property = textures.iterator().next();
                    dollConfig.skinName.setNewValue(ReflectionUtil.getGameProfileName(textureSource));
                    dollConfig.skinProperty.setNewValue(property.value());
                    dollConfig.skinSignature.setNewValue(property.signature());
                }
            }
        }
        dollConfig.saveConfig();
        if (sender.isOnline()) {
            sender.sendMessage(LangFormatter.YAMLReplaceMessage("success-create"));
        }
    }

    @Override
    public int onCommand(CommandSender sender, CommandContext<Object> context) {
        if (!(sender instanceof Player playerSender)) {
            sender.sendMessage(LangFormatter.YAMLReplaceMessage("require-player"));
            return 0;
        }
        if (targetString == null) {
            playerSender.sendMessage(LangFormatter.YAMLReplaceMessage("no-target"));
            return 0;
        }
        if (targetString.length() > 15) {
            playerSender.sendMessage(LangFormatter.YAMLReplaceMessage("long-name"));
            return 0;
        }
        if (DollNameUtil.validateDollName(targetString)) {
            playerSender.sendMessage(LangFormatter.YAMLReplaceMessage("regex-fail"));
            return 0;
        }
        if (PlayerDollAPI.getConfigLoader().getBasicConfig().preservedDollName.getValue().contains(targetString.toLowerCase())) {
            playerSender.sendMessage(LangFormatter.YAMLReplaceMessage("preserved-name"));
            return 0;
        }

        if (profile != null && !outputValidProfile(playerSender, profile)) {
            return 0;
        }
        this.sender = playerSender;

        FileUtil fileUtil = PlayerDollAPI.getFileUtil();
        File dollConfigFile = fileUtil.getFile(fileUtil.getDollDir(), DollNameUtil.dollShortName(targetString) + ".yml");
        if (dollConfigFile.exists()) {
            playerSender.sendMessage(LangFormatter.YAMLReplaceMessage("dupe-name"));
            return 0;
        }

        String[] splitInput = context.getInput().split(" ");
        boolean isManage = fromManageCommand(context.getInput());

        if (!isManage) {
            if (splitInput.length == 4 && splitInput[3].startsWith("@")) {
                playerSender.sendMessage(LangFormatter.YAMLReplaceMessage("multi-select"));
                return 0;
            }
            if (!canPlayerCreateDoll(playerSender, false)) {
                playerSender.sendMessage(LangFormatter.YAMLReplaceMessage("max-create"));
                return 0;
            }
        }

        if (externalName != null) {
            SkinService skinService = PlayerDollAPI.getSkinService();
            boolean srHooked = skinService != null && skinService.isSkinsRestorerHooked();
            if (!srHooked && (externalName.length() < 2 || externalName.length() > 16)) {
                sender.sendMessage(LangFormatter.YAMLReplaceMessage("skin-name"));
                return 0;
            }
            CompletableFuture<SkinData> skinFuture = skinService != null
                    ? skinService.resolveSkinAsync(externalName, false).thenApply(opt -> opt.orElse(null))
                    : CompletableFuture.supplyAsync(() -> {
                        GameProfile p = SkinFactory.getProfileFromName(externalName);
                        var tex = ReflectionUtil.getGameProfileProperties(p).get("textures");
                        if (tex != null && !tex.isEmpty()) {
                            Property prop = tex.iterator().next();
                            return new SkinData(externalName, externalName, prop.value(), prop.signature(), SkinData.Source.MOJANG, false);
                        }
                        return null;
                    });
            skinFuture.whenComplete((resolvedSkin, throwable) -> PlayerDollAPI.getScheduler().entityTask(() -> {
                if (throwable != null || resolvedSkin == null || !resolvedSkin.hasTexture()) {
                    if (throwable != null) {
                        PlayerDollAPI.getLogger().log(Level.WARNING, "Failed to fetch external skin for " + externalName, throwable);
                    }
                    if (playerSender.isOnline()) {
                        playerSender.sendMessage(LangFormatter.YAMLReplaceMessage(srHooked ? "skin-not-found" : "skin-name", externalName));
                    }
                    return;
                }
                if (dollConfigFile.exists()) {
                    if (playerSender.isOnline()) {
                        playerSender.sendMessage(LangFormatter.YAMLReplaceMessage("dupe-name"));
                    }
                    return;
                }
                if (!isManage && !canPlayerCreateDoll(playerSender, true)) {
                    if (playerSender.isOnline()) {
                        playerSender.sendMessage(LangFormatter.YAMLReplaceMessage("max-create"));
                    }
                    return;
                }
                fetchedSkin = resolvedSkin;
                dollConfig = DollConfig.getTemporaryConfig(fileUtil.getOrCreateFile(fileUtil.getDollDir(), dollConfigFile));
                execute();
            }, playerSender));
            return 1;
        }

        if (!isManage && !canPlayerCreateDoll(playerSender, true)) {
            playerSender.sendMessage(LangFormatter.YAMLReplaceMessage("max-create"));
            return 0;
        }
        dollConfig = DollConfig.getTemporaryConfig(fileUtil.getOrCreateFile(fileUtil.getDollDir(), dollConfigFile));
        execute();
        return 1;
    }

    private boolean canPlayerCreateDoll(Player player, boolean increment) {
        PermConfig permConfig = PlayerDollAPI.getConfigLoader().getPermConfig();
        if (!permConfig.enable.getValue()) {
            return true;
        }

        Map<UUID, Integer> countMap = DollStorage.PLAYER_CREATION_COUNTS;
        int currentCount = countMap.getOrDefault(player.getUniqueId(), 0);
        int futureCount = currentCount + 1;

        int maxAllowed = Integer.MIN_VALUE;
        boolean matchedGroup = false;
        Map<String, Integer> maxCreationMap = permConfig.groupPerCreateLimits;
        for (Map.Entry<String, Integer> entry : maxCreationMap.entrySet()) {
            if (player.hasPermission(PermConfig.PERM_CREATE_STRING + entry.getKey())) {
                matchedGroup = true;
                maxAllowed = Math.max(maxAllowed, entry.getValue());
            }
        }
        if (matchedGroup && futureCount > maxAllowed) {
            return false;
        }
        if (increment) {
            countMap.put(player.getUniqueId(), futureCount);
        }
        return true;
    }
}
