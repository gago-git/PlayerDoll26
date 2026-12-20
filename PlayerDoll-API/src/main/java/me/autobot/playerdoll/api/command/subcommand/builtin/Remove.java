package me.autobot.playerdoll.api.command.subcommand.builtin;

import com.mojang.brigadier.context.CommandContext;
import me.autobot.playerdoll.api.FileUtil;
import me.autobot.playerdoll.api.LangFormatter;
import me.autobot.playerdoll.api.PlayerDollAPI;
import me.autobot.playerdoll.api.command.DollCommandExecutor;
import me.autobot.playerdoll.api.command.subcommand.SubCommand;
import me.autobot.playerdoll.api.config.impl.PermConfig;
import me.autobot.playerdoll.api.doll.Doll;
import me.autobot.playerdoll.api.doll.DollConfig;
import me.autobot.playerdoll.api.doll.DollStorage;
import me.autobot.playerdoll.api.inv.DollMenuHolder;
import org.bukkit.command.CommandSender;

import java.io.File;
import java.util.UUID;

public class Remove extends SubCommand implements DollCommandExecutor {
    private CommandSender sender;
    private DollConfig dollConfig;

    public Remove(String target) {
        super(target);
    }

    @Override
    public void execute() {
        String dollUUIDStr = dollConfig.dollUUID.getValue();
        UUID dollUUID = UUID.fromString(dollUUIDStr);
        UUID ownerUUID = UUID.fromString(dollConfig.ownerUUID.getValue());

        // Remove cached config first so disconnect / shutdown does not re-create the deleted .yml file
        DollConfig.DOLL_CONFIGS.remove(dollUUID);

        DollMenuHolder holder = DollMenuHolder.HOLDERS.get(dollUUID);
        if (holder != null) {
            holder.onDisconnect();
        }

        Doll onlineDoll = DollStorage.ONLINE_DOLLS.get(dollUUID);
        if (onlineDoll != null) {
            onlineDoll.dollDisconnect();
        }

        FileUtil fileUtil = PlayerDollAPI.getFileUtil();
        File configFile = fileUtil.getFile(fileUtil.getDollDir(), dollConfig.dollName.getValue() + ".yml");
        File dataFile = fileUtil.getFile(fileUtil.getPlayerDataDir(), dollUUIDStr + ".dat");
        File dataOldFile = fileUtil.getFile(fileUtil.getPlayerDataDir(), dollUUIDStr + ".dat_old");

        // Delete config immediately and schedule playerdata cleanup after disconnect flush
        configFile.delete();
        PlayerDollAPI.getScheduler().globalTaskDelayed(() -> {
            configFile.delete();
            dataFile.delete();
            dataOldFile.delete();
        }, 40L);

        PermConfig permConfig = PlayerDollAPI.getConfigLoader().getPermConfig();
        if (permConfig.enable.getValue()) {
            DollStorage.PLAYER_CREATION_COUNTS.computeIfPresent(ownerUUID, (k, v) -> Math.max(0, v - 1));
        }
    }

    @Override
    public int onCommand(CommandSender sender, CommandContext<Object> context) {
        this.sender = sender;
        if (targetString == null) {
            sender.sendMessage(LangFormatter.YAMLReplaceMessage("no-target"));
            return 0;
        }

        FileUtil fileUtil = PlayerDollAPI.getFileUtil();
        File file = fileUtil.getFile(fileUtil.getDollDir(), targetString + ".yml");
        if (!file.exists()) {
            sender.sendMessage(LangFormatter.YAMLReplaceMessage("no-target"));
            return 0;
        }

        dollConfig = DollConfig.getTemporaryConfig(targetString);
        if (executeIfManage(context.getInput())) {
            return 1;
        }

        if (!isOwnerOrOp(sender, dollConfig)) {
            sender.sendMessage(LangFormatter.YAMLReplaceMessage("not-owner"));
            return 0;
        }

        execute();
        return 1;
    }
}
