package me.autobot.playerdoll.api.inv.gui;

import me.autobot.playerdoll.api.LangFormatter;
import me.autobot.playerdoll.api.PlayerDollAPI;
import me.autobot.playerdoll.api.doll.Doll;
import me.autobot.playerdoll.api.inv.DollMenuHolder;
import me.autobot.playerdoll.api.inv.ItemSetter;
import me.autobot.playerdoll.api.inv.button.ActionButton;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

public class DollBackpackMenu extends AbstractMenu {
    private final Player dollPlayer;
    private final PlayerInventory dollInventory;

    public DollBackpackMenu(Doll doll, DollMenuHolder holder) {
        super(doll, holder);
        this.dollPlayer = doll.getBukkitPlayer();
        this.dollInventory = dollPlayer.getInventory();
        inventory = Bukkit.createInventory(dollPlayer, 45, LangFormatter.YAMLReplace("inv-name.backpack", dollPlayer.getName()));
    }

    @Override
    public void initialGUIContent() {
        super.initialGUIContent();
        updateGUIContent();
    }

    @Override
    public void updateGUIContent() {
        if (!dollPlayer.isOnline() || dollPlayer.isDead()) {
            return;
        }
        inventory.setContents(updateInventory());
    }

    @Override
    public void onClickOutside(Player player) {
        PlayerDollAPI.getScheduler().entityTask(() -> {
            if (player.isOnline()) {
                player.openInventory(dollMenuHolder.inventoryStorage.get(DollDataMenu.class).get(0).inventory);
            }
        }, player);
    }

    @Override
    public void click(InventoryClickEvent event) {
        Player whoClicked = (Player) event.getWhoClicked();
        if (!dollPlayer.isOnline() || dollPlayer.isDead()) {
            event.setCancelled(true);
            PlayerDollAPI.getScheduler().entityTask(whoClicked::closeInventory, whoClicked);
            return;
        }
        if (event.getClickedInventory() == null) {
            event.setCancelled(true);
            onClickOutside(whoClicked);
            return;
        }
        // Prevent collect-to-cursor pulling decorative glass panes or desyncing top/bottom inventories
        if (event.getClick() == ClickType.DOUBLE_CLICK) {
            event.setCancelled(true);
            return;
        }

        if (event.getClickedInventory() == event.getView().getBottomInventory()) {
            if (event.isShiftClick()) {
                ItemStack moving = event.getCurrentItem();
                if (moving != null && !moving.getType().isAir()) {
                    if (moving.getType() == Material.GRAY_STAINED_GLASS_PANE || moving.getType() == Material.CHEST) {
                        event.setCancelled(true);
                        return;
                    }
                    // Prevent shift-click placing non-armor items into empty armor slots 0..3
                    for (int armorSlot = 0; armorSlot <= 3; armorSlot++) {
                        ItemStack existing = inventory.getItem(armorSlot);
                        if (existing == null || existing.getType().isAir()) {
                            if (!isValidForArmorSlot(armorSlot, moving)) {
                                event.setCancelled(true);
                                return;
                            }
                            break;
                        }
                    }
                }
            }
            event.setCancelled(false);
            scheduleSync();
            return;
        }

        int slot = event.getSlot();
        if (slot >= 5 && slot <= 7) {
            event.setCancelled(true);
            return;
        }
        if (slot == 8) {
            event.setCancelled(true);
            PlayerDollAPI.getScheduler().entityTask(() -> {
                if (!whoClicked.isOnline() || !dollPlayer.isOnline() || dollPlayer.isDead()) {
                    return;
                }
                if (dollInventory.getSize() % 9 == 0) {
                    whoClicked.openInventory(dollInventory);
                } else {
                    updateGUIContent();
                    whoClicked.openInventory(inventory);
                }
            }, whoClicked);
            return;
        }

        if (slot >= 0 && slot <= 3) {
            ItemStack incoming = resolveIncomingItem(event);
            if (incoming != null && !incoming.getType().isAir() && !isValidForArmorSlot(slot, incoming)) {
                event.setCancelled(true);
                return;
            }
        }

        event.setCancelled(false);
        scheduleSync();
    }

    @Override
    public void drag(InventoryDragEvent event) {
        if (!dollPlayer.isOnline() || dollPlayer.isDead()) {
            event.setCancelled(true);
            return;
        }
        ItemStack dragged = event.getOldCursor();
        for (Integer rawSlot : event.getRawSlots()) {
            if (rawSlot >= 5 && rawSlot <= 8) {
                event.setCancelled(true);
                return;
            }
            if (rawSlot >= 0 && rawSlot <= 3 && !isValidForArmorSlot(rawSlot, dragged)) {
                event.setCancelled(true);
                return;
            }
        }
        event.setCancelled(false);
        scheduleSync();
    }

    @Override
    public void close(InventoryCloseEvent event) {
        if (dollPlayer.isOnline() && !dollPlayer.isDead()) {
            scheduleSync();
        }
    }

    private void scheduleSync() {
        PlayerDollAPI.getScheduler().entityTask(() -> {
            if (!dollPlayer.isOnline() || dollPlayer.isDead()) {
                return;
            }
            syncMenuToDollInventory();
            updateGUIContent();
        }, dollPlayer);
    }

    private ItemStack resolveIncomingItem(InventoryClickEvent event) {
        if (event.getClick() == ClickType.NUMBER_KEY && event.getHotbarButton() >= 0) {
            return event.getWhoClicked().getInventory().getItem(event.getHotbarButton());
        }
        if (event.getClick() == ClickType.SWAP_OFFHAND) {
            return event.getWhoClicked().getInventory().getItemInOffHand();
        }
        return event.getCursor();
    }

    private boolean isValidForArmorSlot(int slot, ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return true;
        }
        if (item.getAmount() > 1) {
            return false;
        }
        Material type = item.getType();
        EquipmentSlot equipSlot = type.getEquipmentSlot();
        return switch (slot) {
            case 0 -> equipSlot == EquipmentSlot.HEAD || type == Material.CARVED_PUMPKIN || type.name().endsWith("_HEAD") || type.name().endsWith("_SKULL");
            case 1 -> equipSlot == EquipmentSlot.CHEST || type == Material.ELYTRA;
            case 2 -> equipSlot == EquipmentSlot.LEGS;
            case 3 -> equipSlot == EquipmentSlot.FEET;
            default -> true;
        };
    }

    private void syncMenuToDollInventory() {
        ItemStack[] items = inventory.getContents();
        dollInventory.setHelmet(isValidForArmorSlot(0, items[0]) ? items[0] : dollInventory.getHelmet());
        dollInventory.setChestplate(isValidForArmorSlot(1, items[1]) ? items[1] : dollInventory.getChestplate());
        dollInventory.setLeggings(isValidForArmorSlot(2, items[2]) ? items[2] : dollInventory.getLeggings());
        dollInventory.setBoots(isValidForArmorSlot(3, items[3]) ? items[3] : dollInventory.getBoots());
        dollInventory.setItemInOffHand(items[4]);
        for (int i = 0; i < 9; i++) {
            dollInventory.setItem(i + 9, items[9 + i]);
            dollInventory.setItem(i + 18, items[18 + i]);
            dollInventory.setItem(i + 27, items[27 + i]);
            dollInventory.setItem(i, items[36 + i]);
        }
    }

    private ItemStack[] updateInventory() {
        ItemStack[] items = new ItemStack[45];
        ItemStack[] dollInvItems = dollInventory.getContents();
        items[0] = dollInventory.getArmorContents()[3]; // Helmet
        items[1] = dollInventory.getArmorContents()[2]; // Chestplate
        items[2] = dollInventory.getArmorContents()[1]; // Leggings
        items[3] = dollInventory.getArmorContents()[0]; // Boots
        items[4] = dollInventory.getItemInOffHand();
        items[5] = EMPTY_ITEM;
        items[6] = EMPTY_ITEM;
        items[7] = EMPTY_ITEM;
        items[8] = ItemSetter.setItem(Material.CHEST, ActionButton.NONE, 1, LangFormatter.YAMLReplace("inv-menu.real-inv"), null);

        for (int i = 0; i < 9; i++) {
            items[9 + i] = dollInvItems[i + 9];   // inv row 1
            items[18 + i] = dollInvItems[i + 18]; // inv row 2
            items[27 + i] = dollInvItems[i + 27]; // inv row 3
            items[36 + i] = dollInvItems[i];      // hotbar
        }
        return items;
    }
}
