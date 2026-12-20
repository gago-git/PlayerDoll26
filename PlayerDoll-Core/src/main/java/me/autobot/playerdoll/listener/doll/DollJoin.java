package me.autobot.playerdoll.listener.doll;

import me.autobot.playerdoll.api.LangFormatter;
import me.autobot.playerdoll.api.PlayerDollAPI;
import me.autobot.playerdoll.api.config.impl.BasicConfig;
import me.autobot.playerdoll.api.config.impl.PermConfig;
import me.autobot.playerdoll.api.constant.AbsServerBranch;
import me.autobot.playerdoll.api.doll.Doll;
import me.autobot.playerdoll.api.doll.DollConfig;
import me.autobot.playerdoll.api.doll.DollSetting;
import me.autobot.playerdoll.api.doll.DollStorage;
import me.autobot.playerdoll.api.event.doll.DollJoinEvent;
import me.autobot.playerdoll.api.event.doll.DollSettingEvent;
import me.autobot.playerdoll.api.inv.DollMenuHolder;
import me.autobot.playerdoll.api.inv.button.PersonalFlagButton;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.plugin.Plugin;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public class DollJoin implements Listener {

    @EventHandler
    public void onDollJoin(DollJoinEvent event) {
        Player player = event.getPlayer();
        if (player.isOp()) {
            Runnable runnable = () -> player.setGameMode(GameMode.SURVIVAL);
            PlayerDollAPI.getScheduler().entityTask(runnable, player);
        }

        Player caller = event.getCaller();
        Doll doll = event.getDoll();

        DollStorage.ONLINE_DOLLS.put(player.getUniqueId(), doll);
        new DollMenuHolder(event.getDoll());

        if (caller != null && caller.isOnline()) {
            caller.sendMessage(LangFormatter.YAMLReplaceMessage("spawn-success"));
        }

        BasicConfig basicConfig = PlayerDollAPI.getConfigLoader().getBasicConfig();
        if (basicConfig.adjustableMaxPlayer.getValue()) {
            Runnable adjustMax = () -> Bukkit.setMaxPlayers(Bukkit.getMaxPlayers() + 1);
            if (PlayerDollAPI.getServerBranch() == AbsServerBranch.FOLIA) {
                PlayerDollAPI.getScheduler().globalTask(adjustMax);
            } else {
                adjustMax.run();
            }
        }

        Plugin plugin = PlayerDollAPI.getInstance();
        PermissionAttachment attachment = player.addAttachment(plugin);

        for (String perm : basicConfig.dollPermission.getValue()) {
            if (perm.isEmpty()) {
                continue;
            }
            attachment.setPermission(perm, true);
        }

        DollStorage.DOLL_PERMISSIONS.put(player.getUniqueId(), attachment);

        FixedMetadataValue metadataValue = new FixedMetadataValue(plugin, null);
        for (String metadata : basicConfig.dollMetadata.getValue()) {
            if (metadata.isEmpty()) {
                continue;
            }
            player.setMetadata(metadata, metadataValue);
        }

        player.setSleepingIgnored(true);

        DollConfig dollConfig = DollConfig.getOnlineConfig(player.getUniqueId());

        // Hide players
        boolean hide = dollConfig.generalSetting.getOrDefault(PersonalFlagButton.HIDDEN, false);
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            if (DollStorage.ONLINE_DOLLS.containsKey(onlinePlayer.getUniqueId())) {
                continue;
            }
            if (onlinePlayer.isOp() && basicConfig.opCanSeeHiddenDoll.getValue()) {
                continue;
            }
            Map<PersonalFlagButton, Boolean> playerSettings = dollConfig.playerSetting.get(onlinePlayer.getUniqueId());
            boolean shouldHide = playerSettings == null
                    ? hide
                    : playerSettings.getOrDefault(PersonalFlagButton.HIDDEN, false);
            Runnable visibilityTask = () -> {
                if (!onlinePlayer.isOnline() || !player.isOnline()) {
                    return;
                }
                if (shouldHide) {
                    onlinePlayer.hidePlayer(plugin, player);
                } else {
                    onlinePlayer.showPlayer(plugin, player);
                }
            };
            if (PlayerDollAPI.getServerBranch() == AbsServerBranch.FOLIA) {
                PlayerDollAPI.getScheduler().entityTask(visibilityTask, onlinePlayer);
            } else {
                visibilityTask.run();
            }
        }

        // Sync data from saved config (respecting persisted pushable setting)
        DollSetting.SETTINGS.forEach(s -> {
            boolean value = dollConfig.dollSetting.get(s.getType()).getValue();
            DollSettingEvent e = new DollSettingEvent(null, doll, s, value);
            Bukkit.getPluginManager().callEvent(e);
        });

        PermConfig permConfig = PlayerDollAPI.getConfigLoader().getPermConfig();

        String prefix = permConfig.dollPrefixes.getOrDefault("default", "[BOT]");
        String suffix = permConfig.dollSuffixes.getOrDefault("default", "");

        OfflinePlayer offlineOwner = Bukkit.getOfflinePlayer(UUID.fromString(dollConfig.ownerUUID.getValue()));
        if (offlineOwner.isOnline()) {
            Player owner = offlineOwner.getPlayer();
            if (owner != null && permConfig.enable.getValue()) {
                Map<String, String> prefixes = permConfig.dollPrefixes;
                for (String group : prefixes.keySet()) {
                    if (owner.hasPermission(PermConfig.PERM_PREFIX_STRING + group)) {
                        prefix = prefixes.get(group);
                    }
                }
                Map<String, String> suffixes = permConfig.dollSuffixes;
                for (String group : suffixes.keySet()) {
                    if (owner.hasPermission(PermConfig.PERM_SUFFIX_STRING + group)) {
                        suffix = suffixes.get(group);
                    }
                }
            }
        } else if (caller != null && caller.isOnline()) {
            caller.sendMessage(LangFormatter.YAMLReplaceMessage("owner-offline"));
        }

        prefix = ChatColor.translateAlternateColorCodes('&', prefix);
        suffix = ChatColor.translateAlternateColorCodes('&', suffix);
        player.setDisplayName(prefix + player.getName() + suffix);
        player.setPlayerListName(prefix + player.getName() + suffix);

        if (Bukkit.hasWhitelist() && player.isWhitelisted()) {
            Runnable whitelistTask = () -> {
                player.setWhitelisted(false);
                Bukkit.reloadWhitelist();
            };
            if (PlayerDollAPI.getServerBranch() == AbsServerBranch.FOLIA) {
                PlayerDollAPI.getScheduler().globalTask(whitelistTask);
            } else {
                whitelistTask.run();
            }
        }

        List<String> messageList = basicConfig.dollChatWhenJoin.getValue();
        if (!messageList.isEmpty()) {
            long count = 0;
            long interval = basicConfig.dollChatWhenJoinInterval.getValue();
            for (String s : messageList) {
                if (s.isEmpty()) {
                    continue;
                }
                String replaced = s.replace("%name%", player.getName()).replace("%uuid%", player.getUniqueId().toString());
                Runnable task = () -> player.chat(replaced);
                PlayerDollAPI.getScheduler().entityTaskDelayed(task, player, 1 + count * interval);
                count++;
            }
        }
    }
}
