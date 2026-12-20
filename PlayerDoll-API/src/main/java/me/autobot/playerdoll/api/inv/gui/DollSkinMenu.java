package me.autobot.playerdoll.api.inv.gui;

import me.autobot.playerdoll.api.LangFormatter;
import me.autobot.playerdoll.api.PlayerDollAPI;
import me.autobot.playerdoll.api.doll.Doll;
import me.autobot.playerdoll.api.doll.DollConfig;
import me.autobot.playerdoll.api.doll.DollNameUtil;
import me.autobot.playerdoll.api.doll.DollStorage;
import me.autobot.playerdoll.api.inv.DollMenuHolder;
import me.autobot.playerdoll.api.inv.ItemSetter;
import me.autobot.playerdoll.api.inv.button.ActionButton;
import me.autobot.playerdoll.api.inv.button.InvButton;
import me.autobot.playerdoll.api.skin.SkinData;
import me.autobot.playerdoll.api.skin.SkinService;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.chat.hover.content.Text;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.*;
import java.util.concurrent.CompletableFuture;

public class DollSkinMenu extends AbstractMenu {

    public enum Tab {
        SKINSRESTORER_RECOMMENDATIONS,
        SKINSRESTORER_CUSTOM,
        CATALOG,
        ONLINE_PLAYERS
    }

    private static final int PAGE_SIZE = 36;

    private final Player dollPlayer;
    private final UUID dollUUID;
    private final String dollShortName;
    private final Player viewer;

    private Tab activeTab;
    private int currentPage = 0;
    private boolean loading = false;
    private int loadGeneration = 0;

    private List<SkinData> tabEntries = List.of();
    private final Map<String, SkinData> displayedById = new HashMap<>();

    public DollSkinMenu(Doll doll, DollMenuHolder holder, Player viewer) {
        super(doll, holder);
        this.dollPlayer = doll.getBukkitPlayer();
        this.dollUUID = dollPlayer.getUniqueId();
        this.dollShortName = DollNameUtil.dollShortName(dollPlayer.getName());
        this.viewer = viewer;

        SkinService skinService = PlayerDollAPI.getSkinService();
        if (skinService != null && skinService.isSkinsRestorerHooked()) {
            this.activeTab = Tab.SKINSRESTORER_RECOMMENDATIONS;
        } else if (!PlayerDollAPI.getConfigLoader().getSkinsConfig().getEntries().isEmpty()) {
            this.activeTab = Tab.CATALOG;
        } else {
            this.activeTab = Tab.ONLINE_PLAYERS;
        }

        inventory = Bukkit.createInventory(dollPlayer, 54, LangFormatter.YAMLReplace("inv-name.skin", dollPlayer.getName()));
        registerButtonHandlers();
    }

    private void registerButtonHandlers() {
        buttonMap.put(ActionButton.SKIN_TAB_SR_RECOMMENDATIONS, p -> switchTab(Tab.SKINSRESTORER_RECOMMENDATIONS));
        buttonMap.put(ActionButton.SKIN_TAB_SR, p -> switchTab(Tab.SKINSRESTORER_CUSTOM));
        buttonMap.put(ActionButton.SKIN_TAB_CATALOG, p -> switchTab(Tab.CATALOG));
        buttonMap.put(ActionButton.SKIN_TAB_ONLINE, p -> switchTab(Tab.ONLINE_PLAYERS));

        buttonMap.put(ActionButton.PREVIOUS_PAGE, p -> {
            int totalPages = getTotalPages();
            if (totalPages > 1) {
                currentPage = (currentPage - 1 + totalPages) % totalPages;
                renderMenu();
            }
        });

        buttonMap.put(ActionButton.NEXT_PAGE, p -> {
            int totalPages = getTotalPages();
            if (totalPages > 1) {
                currentPage = (currentPage + 1) % totalPages;
                renderMenu();
            }
        });

        buttonMap.put(ActionButton.PAGE_DISPLAY, p -> {});

        buttonMap.put(ActionButton.SKIN_USE_SELF, this::applyViewerOwnSkin);
        buttonMap.put(ActionButton.SKIN_INPUT_PROMPT, this::sendInputPrompt);
        buttonMap.put(ActionButton.SKIN_RESET, this::resetDollSkin);
        buttonMap.put(ActionButton.RETURN, p -> {
            List<AbstractMenu> infoMenus = dollMenuHolder.inventoryStorage.get(DollInfoMenu.class);
            if (infoMenus != null && !infoMenus.isEmpty()) {
                p.openInventory(infoMenus.get(0).getInventory());
            } else {
                p.closeInventory();
            }
        });
        buttonMap.put(ActionButton.APPLY_SKIN, p -> {});
    }

    @Override
    public void initialGUIContent() {
        loadCurrentTab();
    }

    @Override
    public void updateGUIContent() {
        renderMenu();
    }

    @Override
    public void onClickOutside(Player player) {
        List<AbstractMenu> infoMenus = dollMenuHolder.inventoryStorage.get(DollInfoMenu.class);
        if (infoMenus != null && !infoMenus.isEmpty()) {
            player.openInventory(infoMenus.get(0).getInventory());
        }
    }

    @Override
    public void click(InventoryClickEvent event) {
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getClickedInventory() == null) {
            onClickOutside(player);
            return;
        }
        if (disableBottomInventory() && event.getClickedInventory() == event.getView().getBottomInventory()) {
            return;
        }
        ItemStack item = event.getCurrentItem();
        if (item == null || item.getItemMeta() == null) {
            return;
        }
        InvButton action = getPDC(item);
        if (action == null) {
            return;
        }
        if (action == ActionButton.APPLY_SKIN) {
            String key = item.getItemMeta().getPersistentDataContainer().get(SkinData.getSkinEntryKey(), PersistentDataType.STRING);
            if (key != null) {
                SkinData chosen = displayedById.get(key);
                if (chosen != null) {
                    applyChosenSkin(player, chosen);
                }
            }
            return;
        }
        var handler = buttonMap.get(action);
        if (handler != null) {
            handler.accept(player);
        }
    }

    @Override
    public void close(InventoryCloseEvent event) {
        if (event.getPlayer() != null) {
            dollMenuHolder.removeSkinMenu(event.getPlayer().getUniqueId(), this);
        }
    }

    private void switchTab(Tab nextTab) {
        if (activeTab == nextTab && !loading) {
            return;
        }
        activeTab = nextTab;
        currentPage = 0;
        loadCurrentTab();
    }

    private void loadCurrentTab() {
        SkinService skinService = PlayerDollAPI.getSkinService();
        if (skinService == null) {
            tabEntries = List.of();
            loading = false;
            renderMenu();
            return;
        }

        final int gen = ++loadGeneration;
        loading = true;
        tabEntries = List.of();
        renderMenu();

        CompletableFuture<List<SkinData>> future = switch (activeTab) {
            case SKINSRESTORER_RECOMMENDATIONS -> skinService.loadSkinsRestorerRecommendationsAsync();
            case SKINSRESTORER_CUSTOM -> skinService.loadSkinsRestorerSkinsAsync(viewer.getUniqueId());
            case CATALOG -> skinService.loadCatalogSkinsAsync();
            case ONLINE_PLAYERS -> skinService.loadOnlinePlayerSkinsAsync();
        };

        future.whenComplete((skins, throwable) -> PlayerDollAPI.getScheduler().entityTask(() -> {
            if (gen != loadGeneration) {
                return;
            }
            loading = false;
            tabEntries = (throwable == null && skins != null) ? skins : List.of();
            currentPage = 0;
            if (viewer.isOnline() && viewer.getOpenInventory().getTopInventory() == inventory) {
                renderMenu();
            }
        }, viewer));
    }

    private void renderMenu() {
        // Clear skin grid slots (0..35)
        for (int i = 0; i < PAGE_SIZE; i++) {
            inventory.setItem(i, null);
        }
        // Fill footer rows (36..53) with separator glass
        for (int i = PAGE_SIZE; i < 54; i++) {
            inventory.setItem(i, EMPTY_ITEM);
        }
        displayedById.clear();

        DollConfig dollConfig = DollStorage.ONLINE_DOLLS.containsKey(dollUUID)
                ? DollConfig.getOnlineConfig(dollUUID)
                : DollConfig.getTemporaryConfig(dollShortName);
        String currentValue = dollConfig.skinProperty.getValue();
        String currentName = dollConfig.skinName.getValue();

        if (loading) {
            ItemStack loadingItem = ItemSetter.setItem(
                    Material.CLOCK,
                    ActionButton.NONE,
                    1,
                    LangFormatter.YAMLReplace("skin-menu.loading"),
                    null
            );
            inventory.setItem(13, loadingItem);
        } else if (tabEntries.isEmpty()) {
            boolean srHooked = PlayerDollAPI.getSkinService() != null && PlayerDollAPI.getSkinService().isSkinsRestorerHooked();
            String emptyKey = switch (activeTab) {
                case SKINSRESTORER_RECOMMENDATIONS -> srHooked
                        ? "skin-menu.empty-sr-recommendations"
                        : "skin-menu.sr-not-installed";
                case SKINSRESTORER_CUSTOM -> srHooked
                        ? "skin-menu.empty-sr"
                        : "skin-menu.sr-not-installed";
                case CATALOG -> "skin-menu.empty-catalog";
                case ONLINE_PLAYERS -> "skin-menu.empty-online";
            };
            ItemStack emptyItem = ItemSetter.setItem(
                    Material.BOOK,
                    ActionButton.NONE,
                    1,
                    LangFormatter.YAMLReplace("skin-menu.empty-title"),
                    Arrays.asList(LangFormatter.splitter(LangFormatter.YAMLReplace(emptyKey)))
            );
            inventory.setItem(13, emptyItem);
        } else {
            int totalPages = getTotalPages();
            if (currentPage >= totalPages) {
                currentPage = Math.max(0, totalPages - 1);
            }
            int start = currentPage * PAGE_SIZE;
            int end = Math.min(start + PAGE_SIZE, tabEntries.size());
            for (int i = 0; i < end - start; i++) {
                SkinData skin = tabEntries.get(start + i);
                String entryKey = activeTab.name() + ":" + (start + i) + ":" + skin.id();
                displayedById.put(entryKey, skin);

                boolean equipped = currentValue != null && !currentValue.isBlank() && currentValue.equals(skin.value());
                String titleColor = equipped ? ChatColor.GREEN.toString() : ChatColor.YELLOW.toString();
                String itemTitle = titleColor + ChatColor.translateAlternateColorCodes('&', skin.displayName());

                List<String> lore = new ArrayList<>();
                lore.add(LangFormatter.YAMLReplace("skin-menu.source-label", formatSource(skin.source())));
                lore.add(LangFormatter.YAMLReplace("skin-menu.variant-label",
                        LangFormatter.YAMLReplace(skin.slim() ? "skin-menu.variant-slim" : "skin-menu.variant-classic")));
                if (equipped) {
                    lore.add(LangFormatter.YAMLReplace("skin-menu.equipped"));
                } else {
                    lore.add(LangFormatter.YAMLReplace("skin-menu.click-apply"));
                }

                ItemStack head = skin.createHeadItem(ActionButton.APPLY_SKIN, entryKey, itemTitle, lore, equipped);
                inventory.setItem(i, head);
            }
        }

        renderTabs();
        renderFooter(currentName);
    }

    private void renderTabs() {
        SkinService skinService = PlayerDollAPI.getSkinService();
        boolean srHooked = skinService != null && skinService.isSkinsRestorerHooked();
        String srStatus = srHooked
                ? LangFormatter.YAMLReplace("skin-menu.sr-status-ok", skinService.getSkinsRestorerVersion())
                : LangFormatter.YAMLReplace("skin-menu.sr-status-missing");

        inventory.setItem(37, buildTabItem(
                Material.BOOKSHELF,
                ActionButton.SKIN_TAB_SR_RECOMMENDATIONS,
                LangFormatter.YAMLReplace("skin-menu.tab-sr-rec"),
                Arrays.asList(LangFormatter.splitter(LangFormatter.YAMLReplace("skin-menu.tab-sr-rec-desc", srStatus))),
                activeTab == Tab.SKINSRESTORER_RECOMMENDATIONS
        ));

        inventory.setItem(39, buildTabItem(
                Material.ENCHANTING_TABLE,
                ActionButton.SKIN_TAB_SR,
                LangFormatter.YAMLReplace("skin-menu.tab-sr"),
                Arrays.asList(LangFormatter.splitter(LangFormatter.YAMLReplace("skin-menu.tab-sr-desc", srStatus))),
                activeTab == Tab.SKINSRESTORER_CUSTOM
        ));

        inventory.setItem(41, buildTabItem(
                Material.PAINTING,
                ActionButton.SKIN_TAB_CATALOG,
                LangFormatter.YAMLReplace("skin-menu.tab-catalog"),
                Arrays.asList(LangFormatter.splitter(LangFormatter.YAMLReplace("skin-menu.tab-catalog-desc"))),
                activeTab == Tab.CATALOG
        ));

        inventory.setItem(43, buildTabItem(
                Material.PLAYER_HEAD,
                ActionButton.SKIN_TAB_ONLINE,
                LangFormatter.YAMLReplace("skin-menu.tab-online"),
                Arrays.asList(LangFormatter.splitter(LangFormatter.YAMLReplace("skin-menu.tab-online-desc"))),
                activeTab == Tab.ONLINE_PLAYERS
        ));
    }

    private void renderFooter(String currentName) {
        int totalPages = getTotalPages();

        inventory.setItem(45, ItemSetter.setItem(
                Material.ECHO_SHARD,
                ActionButton.PREVIOUS_PAGE,
                1,
                LangFormatter.YAMLReplace("control-button.prev"),
                null
        ));

        ItemStack selfHead = ItemSetter.setItem(
                Material.PLAYER_HEAD,
                ActionButton.SKIN_USE_SELF,
                1,
                LangFormatter.YAMLReplace("skin-menu.use-self"),
                Arrays.asList(LangFormatter.splitter(LangFormatter.YAMLReplace("skin-menu.use-self-desc")))
        );
        if (selfHead.getItemMeta() instanceof SkullMeta skullMeta) {
            String[] viewerTex = SkinService.extractPlayerProfileTextures(viewer);
            if (viewerTex[0] != null && !viewerTex[0].isBlank()) {
                SkinData.applyTextureToSkullMeta(skullMeta, viewer.getName(), viewerTex[0], false);
                selfHead.setItemMeta(skullMeta);
            }
        }
        inventory.setItem(46, selfHead);

        inventory.setItem(48, ItemSetter.setItem(
                Material.NAME_TAG,
                ActionButton.SKIN_INPUT_PROMPT,
                1,
                LangFormatter.YAMLReplace("skin-menu.input-custom"),
                Arrays.asList(LangFormatter.splitter(LangFormatter.YAMLReplace("skin-menu.input-custom-desc")))
        ));

        String skinLabel = (currentName != null && !currentName.isBlank())
                ? ChatColor.translateAlternateColorCodes('&', currentName)
                : LangFormatter.YAMLReplace("skin-menu.current-default");
        inventory.setItem(49, ItemSetter.setItem(
                Material.PAPER,
                ActionButton.PAGE_DISPLAY,
                Math.min(64, currentPage + 1),
                LangFormatter.YAMLReplace("control-button.curr", currentPage + 1, totalPages),
                List.of(LangFormatter.YAMLReplace("skin-menu.current-skin", skinLabel))
        ));

        inventory.setItem(50, ItemSetter.setItem(
                Material.MILK_BUCKET,
                ActionButton.SKIN_RESET,
                1,
                LangFormatter.YAMLReplace("skin-menu.reset"),
                Arrays.asList(LangFormatter.splitter(LangFormatter.YAMLReplace("skin-menu.reset-desc")))
        ));

        inventory.setItem(52, ItemSetter.setItem(
                Material.ARROW,
                ActionButton.RETURN,
                1,
                LangFormatter.YAMLReplace("control-button.back"),
                null
        ));

        inventory.setItem(53, ItemSetter.setItem(
                Material.AMETHYST_SHARD,
                ActionButton.NEXT_PAGE,
                1,
                LangFormatter.YAMLReplace("control-button.next"),
                null
        ));
    }

    private ItemStack buildTabItem(Material material, ActionButton action, String title, List<String> lore, boolean selected) {
        String coloredTitle = (selected ? ChatColor.GREEN : ChatColor.YELLOW) + ChatColor.stripColor(title);
        ItemStack item = ItemSetter.setItem(material, action, 1, coloredTitle, lore);
        if (selected && item.getItemMeta() != null) {
            ItemMeta meta = item.getItemMeta();
            meta.addEnchant(Enchantment.MULTISHOT, 1, false);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            item.setItemMeta(meta);
        }
        return item;
    }

    private void applyChosenSkin(Player player, SkinData chosen) {
        if (!DollStorage.ONLINE_DOLLS.containsKey(dollUUID)) {
            player.closeInventory();
            player.sendMessage(LangFormatter.YAMLReplaceMessage("no-target"));
            return;
        }
        DollConfig config = DollConfig.getOnlineConfig(dollUUID);
        player.closeInventory();
        PlayerDollAPI.getSkinService().applySkinToDoll(dollShortName, config, chosen);
        player.sendMessage(LangFormatter.YAMLReplaceMessage("skin-applied", dollShortName, ChatColor.stripColor(ChatColor.translateAlternateColorCodes('&', chosen.displayName()))));
    }

    private void applyViewerOwnSkin(Player player) {
        player.closeInventory();
        player.sendMessage(LangFormatter.YAMLReplaceMessage("skin-loading", player.getName()));
        PlayerDollAPI.getSkinService().resolvePlayerSelfSkinAsync(player).whenComplete((optSkin, throwable) ->
                PlayerDollAPI.getScheduler().entityTask(() -> {
                    if (throwable != null || optSkin == null || optSkin.isEmpty()) {
                        if (player.isOnline()) {
                            player.sendMessage(LangFormatter.YAMLReplaceMessage("skin-not-found", player.getName()));
                        }
                        return;
                    }
                    DollConfig config = DollStorage.ONLINE_DOLLS.containsKey(dollUUID)
                            ? DollConfig.getOnlineConfig(dollUUID)
                            : DollConfig.getTemporaryConfig(dollShortName);
                    PlayerDollAPI.getSkinService().applySkinToDoll(dollShortName, config, optSkin.get());
                    if (player.isOnline()) {
                        player.sendMessage(LangFormatter.YAMLReplaceMessage("skin-applied", dollShortName, player.getName()));
                    }
                }, player));
    }

    private void sendInputPrompt(Player player) {
        player.closeInventory();
        String suggestedCmd = "/doll skin " + dollShortName + " ";
        TextComponent message = new TextComponent(LangFormatter.YAMLReplaceMessage("skin-input-prompt", dollShortName));
        message.setClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, suggestedCmd));
        message.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new Text(LangFormatter.YAMLReplace("skin-menu.input-hover", suggestedCmd))));
        player.spigot().sendMessage(message);
    }

    private void resetDollSkin(Player player) {
        player.closeInventory();
        DollConfig config = DollStorage.ONLINE_DOLLS.containsKey(dollUUID)
                ? DollConfig.getOnlineConfig(dollUUID)
                : DollConfig.getTemporaryConfig(dollShortName);
        PlayerDollAPI.getSkinService().applySkinToDoll(dollShortName, config, null);
        player.sendMessage(LangFormatter.YAMLReplaceMessage("skin-reset", dollShortName));
    }

    private int getTotalPages() {
        return Math.max(1, (int) Math.ceil((double) tabEntries.size() / PAGE_SIZE));
    }

    private String formatSource(SkinData.Source source) {
        return switch (source) {
            case SKINSRESTORER_RECOMMENDATION -> LangFormatter.YAMLReplace("skin-menu.src-sr-rec");
            case SKINSRESTORER_CUSTOM -> LangFormatter.YAMLReplace("skin-menu.src-sr-custom");
            case SKINSRESTORER_FAVOURITE -> LangFormatter.YAMLReplace("skin-menu.src-sr-fav");
            case SKINSRESTORER_CACHE -> LangFormatter.YAMLReplace("skin-menu.src-sr-cache");
            case SKINSRESTORER_URL -> LangFormatter.YAMLReplace("skin-menu.src-sr-url");
            case CATALOG -> LangFormatter.YAMLReplace("skin-menu.src-catalog");
            case ONLINE_PLAYER -> LangFormatter.YAMLReplace("skin-menu.src-online");
            case MOJANG -> LangFormatter.YAMLReplace("skin-menu.src-mojang");
            case DEFAULT -> LangFormatter.YAMLReplace("skin-menu.current-default");
        };
    }
}
