package me.autobot.playerdoll.listener.bukkit;

import me.autobot.playerdoll.api.LangFormatter;
import me.autobot.playerdoll.api.PlayerDollAPI;
import me.autobot.playerdoll.api.ReflectionUtil;
import me.autobot.playerdoll.api.config.impl.BasicConfig;
import me.autobot.playerdoll.api.constant.AbsServerBranch;
import me.autobot.playerdoll.api.doll.Doll;
import me.autobot.playerdoll.api.doll.DollConfig;
import me.autobot.playerdoll.api.doll.DollStorage;
import me.autobot.playerdoll.api.inv.DollMenuHolder;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.permissions.PermissionAttachment;

import java.util.List;
import java.util.UUID;

public class PlayerDisconnect implements Listener {
    @EventHandler
    public void onDisconnect(PlayerQuitEvent event) {
        BasicConfig basicConfig = PlayerDollAPI.getConfigLoader().getBasicConfig();
        Player player = event.getPlayer();
        UUID playerUUID = player.getUniqueId();
        if (!DollStorage.ONLINE_DOLLS.containsKey(playerUUID)) {
            if (basicConfig.convertPlayer.getValue()) {
                DollStorage.ONLINE_TRANSFORMS.remove(playerUUID);
            }
            return;
        }
        Doll doll = DollStorage.ONLINE_DOLLS.get(playerUUID);

        try {
            Player caller = doll.getCaller();
            if (caller != null && caller.isOnline()) {
                caller.sendMessage(LangFormatter.YAMLReplaceMessage("doll-disconnect", player.getName()));
            }

            Entity riding = player.getVehicle();
            if (riding != null) {
                riding.removePassenger(player);
            }
            List<Entity> passengers = List.copyOf(player.getPassengers());
            for (Entity p : passengers) {
                player.removePassenger(p);
            }

            if (basicConfig.adjustableMaxPlayer.getValue()) {
                Runnable adjustMax = () -> Bukkit.setMaxPlayers(Math.max(1, Bukkit.getMaxPlayers() - 1));
                if (PlayerDollAPI.getServerBranch() == AbsServerBranch.FOLIA) {
                    PlayerDollAPI.getScheduler().globalTask(adjustMax);
                } else {
                    adjustMax.run();
                }
            }

            if (!basicConfig.broadcastDollDisconnect.getValue()) {
                event.setQuitMessage(null);
            }

            double maxHealth = ReflectionUtil.getMaxHealth(player);
            if (!player.isDead() && maxHealth > 0) {
                player.setHealth(maxHealth);
            }
            player.setFoodLevel(20);
            player.setExhaustion(0.0f);
            player.setSaturation(0.0f);
        } finally {
            PermissionAttachment attachment = DollStorage.DOLL_PERMISSIONS.remove(playerUUID);
            if (attachment != null) {
                try {
                    player.removeAttachment(attachment);
                } catch (IllegalArgumentException ignored) {
                }
            }

            DollConfig dollConfig = DollConfig.DOLL_CONFIGS.remove(playerUUID);
            if (dollConfig != null) {
                dollConfig.setLastLocation(player.getLocation());
                dollConfig.saveConfig();
            }
            DollStorage.ONLINE_DOLLS.remove(playerUUID);

            DollMenuHolder holder = DollMenuHolder.HOLDERS.get(playerUUID);
            if (holder != null) {
                holder.onDisconnect();
            }
        }
    }
}
