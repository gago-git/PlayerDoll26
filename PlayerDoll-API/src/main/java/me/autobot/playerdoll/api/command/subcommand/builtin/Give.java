package me.autobot.playerdoll.api.command.subcommand.builtin;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.context.CommandContext;
import me.autobot.playerdoll.api.FileUtil;
import me.autobot.playerdoll.api.LangFormatter;
import me.autobot.playerdoll.api.PlayerDollAPI;
import me.autobot.playerdoll.api.ReflectionUtil;
import me.autobot.playerdoll.api.command.DollCommandExecutor;
import me.autobot.playerdoll.api.command.subcommand.SubCommand;
import me.autobot.playerdoll.api.doll.DollConfig;
import me.autobot.playerdoll.api.doll.DollNameUtil;
import me.autobot.playerdoll.api.doll.DollStorage;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;

public class Give extends SubCommand implements DollCommandExecutor {
    private CommandSender sender;
    private final GameProfile profile;
    private DollConfig dollConfig;

    public Give(String target, Collection<GameProfile> profiles) {
        super(target);
        profile = profiles.stream().findFirst().orElseThrow();
    }

    @Override
    public void execute() {
        if (PlayerDollAPI.getConfigLoader().getPermConfig().enable.getValue()) {
            Map<UUID, Integer> creationCounts = DollStorage.PLAYER_CREATION_COUNTS;
            UUID oldOwnerUUID = UUID.fromString(dollConfig.ownerUUID.getValue());
            UUID newOwnerUUID = ReflectionUtil.getGameProfileId(profile);

            if (!oldOwnerUUID.equals(newOwnerUUID)) {
                int oldOwnerCount = creationCounts.getOrDefault(oldOwnerUUID, 0);
                int newOwnerCount = creationCounts.getOrDefault(newOwnerUUID, 0);

                creationCounts.put(oldOwnerUUID, Math.max(0, oldOwnerCount - 1));
                creationCounts.put(newOwnerUUID, newOwnerCount + 1);
            }
        }

        dollConfig.ownerName.setNewValue(ReflectionUtil.getGameProfileName(profile));
        dollConfig.ownerUUID.setNewValue(ReflectionUtil.getGameProfileId(profile).toString());
        dollConfig.saveConfig();
        sender.sendMessage(LangFormatter.YAMLReplaceMessage("DollGiver", targetString));
    }

    @Override
    public int onCommand(CommandSender sender, CommandContext<Object> context) {
        this.sender = sender;
        if (targetString == null) {
            sender.sendMessage(LangFormatter.YAMLReplaceMessage("no-target"));
            return 0;
        }
        FileUtil fileUtil = PlayerDollAPI.getFileUtil();
        File dollFile = fileUtil.getFile(fileUtil.getDollDir(), targetString + ".yml");
        if (!dollFile.exists()) {
            sender.sendMessage(LangFormatter.YAMLReplaceMessage("no-target"));
            return 0;
        }
        String[] splitInput = context.getInput().split(" ");
        if (splitInput.length == 4 && splitInput[3].startsWith("@")) {
            sender.sendMessage(LangFormatter.YAMLReplaceMessage("multi-select"));
            return 0;
        }
        if (!outputValidProfile(sender, profile)) {
            return 0;
        }

        Player newOwner = Bukkit.getPlayer(ReflectionUtil.getGameProfileId(profile));
        if (newOwner == null) {
            sender.sendMessage(LangFormatter.YAMLReplaceMessage("player-offline"));
            return 0;
        }

        if (targetString.equalsIgnoreCase(ReflectionUtil.getGameProfileName(profile))) {
            sender.sendMessage(LangFormatter.YAMLReplaceMessage("self-give"));
            return 0;
        }

        if (fileUtil.getFile(fileUtil.getDollDir(), DollNameUtil.dollShortName(ReflectionUtil.getGameProfileName(profile)) + ".yml").exists()) {
            sender.sendMessage(LangFormatter.YAMLReplaceMessage("doll-give"));
            return 0;
        }

        dollConfig = DollConfig.getTemporaryConfig(targetString);
        UUID dollUuid = UUID.fromString(dollConfig.dollUUID.getValue());
        if (DollStorage.ONLINE_DOLLS.containsKey(dollUuid)) {
            sender.sendMessage(LangFormatter.YAMLReplaceMessage("in-world"));
            return 0;
        }

        if (executeIfManage(context.getInput())) {
            return 1;
        }

        if (!isOwnerOrOp(sender, dollConfig)) {
            sender.sendMessage(LangFormatter.YAMLReplaceMessage("not-owner"));
            return 0;
        }

        if (!newOwner.hasPermission("playerdoll.command.create")) {
            sender.sendMessage(LangFormatter.YAMLReplaceMessage("cannot-create"));
            return 0;
        }

        execute();
        return 1;
    }
}
