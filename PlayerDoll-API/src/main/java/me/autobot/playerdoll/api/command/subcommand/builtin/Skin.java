package me.autobot.playerdoll.api.command.subcommand.builtin;

import com.mojang.brigadier.context.CommandContext;
import me.autobot.playerdoll.api.FileUtil;
import me.autobot.playerdoll.api.LangFormatter;
import me.autobot.playerdoll.api.PlayerDollAPI;
import me.autobot.playerdoll.api.command.DollCommandExecutor;
import me.autobot.playerdoll.api.command.subcommand.SubCommand;
import me.autobot.playerdoll.api.doll.Doll;
import me.autobot.playerdoll.api.doll.DollConfig;
import me.autobot.playerdoll.api.doll.DollNameUtil;
import me.autobot.playerdoll.api.doll.DollStorage;
import me.autobot.playerdoll.api.inv.DollMenuHolder;
import me.autobot.playerdoll.api.inv.button.PersonalFlagButton;
import me.autobot.playerdoll.api.skin.SkinData;
import me.autobot.playerdoll.api.skin.SkinService;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.Optional;
import java.util.UUID;

public class Skin extends SubCommand implements DollCommandExecutor {

    private final String skinArg;
    private CommandSender sender;
    private DollConfig resolvedConfig;
    private UUID dollUUID;

    public Skin(String targetShortName) {
        this(targetShortName, null);
    }

    public Skin(String targetShortName, String skinArg) {
        super(targetShortName);
        this.skinArg = skinArg != null ? skinArg.trim() : null;
    }

    @Override
    public void execute() {
        SkinService skinService = PlayerDollAPI.getSkinService();
        if (skinService == null) {
            return;
        }

        // Case 1: Open Skin Picker GUI (/doll skin <doll>)
        if (skinArg == null || skinArg.isEmpty()) {
            if (!(sender instanceof Player playerSender)) {
                sender.sendMessage(LangFormatter.YAMLReplaceMessage("require-player"));
                return;
            }
            Doll onlineDoll = DollStorage.ONLINE_DOLLS.get(dollUUID);
            if (onlineDoll == null) {
                playerSender.sendMessage(LangFormatter.YAMLReplaceMessage("skin-menu-requires-online", targetString));
                return;
            }
            DollMenuHolder holder = DollMenuHolder.HOLDERS.computeIfAbsent(dollUUID, id -> new DollMenuHolder(onlineDoll));
            holder.openSkinMenu(playerSender);
            return;
        }

        // Case 2: Reset skin (/doll skin <doll> reset)
        if (skinArg.equalsIgnoreCase("reset") || skinArg.equalsIgnoreCase("clear") || skinArg.equalsIgnoreCase("default")) {
            skinService.applySkinToDoll(targetString, resolvedConfig, null);
            sender.sendMessage(LangFormatter.YAMLReplaceMessage("skin-reset", targetString));
            return;
        }

        // Case 3: Use sender's own skin (/doll skin <doll> self)
        if (skinArg.equalsIgnoreCase("self")) {
            if (!(sender instanceof Player playerSender)) {
                sender.sendMessage(LangFormatter.YAMLReplaceMessage("require-player"));
                return;
            }
            playerSender.sendMessage(LangFormatter.YAMLReplaceMessage("skin-loading", playerSender.getName()));
            skinService.resolvePlayerSelfSkinAsync(playerSender).whenComplete((optSkin, throwable) ->
                    PlayerDollAPI.getScheduler().entityTask(() -> {
                        if (throwable != null || optSkin == null || optSkin.isEmpty()) {
                            if (playerSender.isOnline()) {
                                playerSender.sendMessage(LangFormatter.YAMLReplaceMessage("skin-not-found", playerSender.getName()));
                            }
                            return;
                        }
                        applyResolvedSkin(optSkin.get(), playerSender.getName());
                    }, playerSender));
            return;
        }

        // Case 4: Resolve by SkinsRestorer custom name, Mojang username, or URL
        String input = skinArg;
        boolean forceSlim = false;
        int lastSpace = input.lastIndexOf(' ');
        if (lastSpace > 0) {
            String tail = input.substring(lastSpace + 1).trim();
            if (tail.equalsIgnoreCase("slim") || tail.equalsIgnoreCase("alex")) {
                forceSlim = true;
                input = input.substring(0, lastSpace).trim();
            } else if (tail.equalsIgnoreCase("classic") || tail.equalsIgnoreCase("steve")) {
                input = input.substring(0, lastSpace).trim();
            }
        }

        boolean isUrl = SkinService.isUrl(input);
        if (isUrl) {
            if (sender instanceof Player p && !p.isOp() && !p.hasPermission("playerdoll.skin.url")) {
                sender.sendMessage(LangFormatter.YAMLReplaceMessage("skin-url-no-permission"));
                return;
            }
            if (!skinService.isSkinsRestorerHooked()) {
                sender.sendMessage(LangFormatter.YAMLReplaceMessage("skin-url-requires-sr"));
                return;
            }
        }

        final String finalInput = input;
        sender.sendMessage(LangFormatter.YAMLReplaceMessage("skin-loading", finalInput));
        skinService.resolveSkinAsync(finalInput, forceSlim).whenComplete((optSkin, throwable) -> {
            Runnable callback = () -> {
                if (throwable != null || optSkin == null || optSkin.isEmpty()) {
                    if (!(sender instanceof Player p) || p.isOnline()) {
                        sender.sendMessage(LangFormatter.YAMLReplaceMessage("skin-not-found", finalInput));
                    }
                    return;
                }
                applyResolvedSkin(optSkin.get(), finalInput);
            };
            if (sender instanceof Player playerSender) {
                PlayerDollAPI.getScheduler().entityTask(callback, playerSender);
            } else {
                PlayerDollAPI.getScheduler().globalTask(callback);
            }
        });
    }

    private void applyResolvedSkin(SkinData skinData, String fallbackLabel) {
        DollConfig activeConfig = DollStorage.ONLINE_DOLLS.containsKey(dollUUID)
                ? DollConfig.getOnlineConfig(dollUUID)
                : resolvedConfig;
        PlayerDollAPI.getSkinService().applySkinToDoll(targetString, activeConfig, skinData);
        if (!(sender instanceof Player p) || p.isOnline()) {
            String display = skinData.displayName() != null && !skinData.displayName().isBlank()
                    ? ChatColor.stripColor(ChatColor.translateAlternateColorCodes('&', skinData.displayName()))
                    : fallbackLabel;
            sender.sendMessage(LangFormatter.YAMLReplaceMessage("skin-applied", targetString, display));
        }
    }

    @Override
    public int onCommand(CommandSender sender, CommandContext<Object> context) {
        this.sender = sender;
        if (targetString == null || targetString.isBlank()) {
            sender.sendMessage(LangFormatter.YAMLReplaceMessage("no-target"));
            return 0;
        }

        String shortName = DollNameUtil.dollShortName(targetString);
        FileUtil fileUtil = PlayerDollAPI.getFileUtil();
        File dollFile = fileUtil.getFile(fileUtil.getDollDir(), shortName + ".yml");
        if (!dollFile.exists()) {
            sender.sendMessage(LangFormatter.YAMLReplaceMessage("no-target"));
            return 0;
        }

        DollConfig tempConfig = DollConfig.getTemporaryConfig(shortName);
        try {
            this.dollUUID = UUID.fromString(tempConfig.dollUUID.getValue());
        } catch (IllegalArgumentException e) {
            sender.sendMessage(LangFormatter.YAMLReplaceMessage("null-uuid"));
            return 0;
        }

        this.resolvedConfig = DollStorage.ONLINE_DOLLS.containsKey(dollUUID)
                ? DollConfig.getOnlineConfig(dollUUID)
                : tempConfig;

        if (executeIfManage(context.getInput())) {
            return 1;
        }

        if (sender instanceof Player playerSender && !outputHasPerm(playerSender, resolvedConfig, PersonalFlagButton.SKIN)) {
            return 0;
        }

        execute();
        return 1;
    }
}
