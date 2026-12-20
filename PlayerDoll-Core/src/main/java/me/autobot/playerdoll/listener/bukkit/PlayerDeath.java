package me.autobot.playerdoll.listener.bukkit;

import me.autobot.playerdoll.api.PlayerDollAPI;
import me.autobot.playerdoll.api.doll.DollStorage;
import me.autobot.playerdoll.api.inv.DollMenuHolder;
import org.bukkit.entity.HumanEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

import java.util.ArrayList;
import java.util.UUID;

public class PlayerDeath implements Listener {
    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        UUID uuid = event.getEntity().getUniqueId();
        if (!DollStorage.ONLINE_DOLLS.containsKey(uuid)) {
            return;
        }
        if (!PlayerDollAPI.getConfigLoader().getBasicConfig().broadcastDollDeath.getValue()) {
            event.setDeathMessage(null);
        }
        // Close open backpack/menu viewers immediately on death to prevent item duplication
        DollMenuHolder holder = DollMenuHolder.HOLDERS.get(uuid);
        if (holder != null) {
            holder.inventoryStorage.values().forEach(menus -> menus.forEach(menu ->
                    new ArrayList<>(menu.getInventory().getViewers()).forEach(HumanEntity::closeInventory)));
        }
    }
}
