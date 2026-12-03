package fr.skynex.lootglow.gui;

import fr.skynex.lootglow.LootGlow;
import fr.skynex.lootglow.config.LootGlowConfigManager;
import fr.skynex.lootglow.service.MessageService;
import fr.skynex.lootglow.state.LootStateRepository;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Interactive player settings and loot rarity filter GUI (/lg gui).
 */
public class PlayerSettingsGUI {

    public enum Page { MAIN, FILTER }

    public static class Holder implements InventoryHolder {
        private final Page page;
        private final Map<Integer, String> slotCategories = new LinkedHashMap<>();
        private Inventory inventory;

        public Holder(Page page) {
            this.page = page;
        }

        public Page getPage() { return page; }
        public Map<Integer, String> getSlotCategories() { return slotCategories; }
        public void setInventory(Inventory inventory) { this.inventory = inventory; }

        @Override
        public @NotNull Inventory getInventory() { return inventory; }
    }

    private final LootGlow plugin;

    public PlayerSettingsGUI(LootGlow plugin) {
        this.plugin = plugin;
    }

    public void openMain(Player player) {
        Holder holder = new Holder(Page.MAIN);
        Component title = msg("gui-main-title", "<gradient:gold:white><bold>LootGlow Settings</bold></gradient>");
        Inventory inv = Bukkit.createInventory(holder, 27, title);
        holder.setInventory(inv);
        populateMain(player, inv);
        player.openInventory(inv);
    }

    public void openFilter(Player player) {
        Holder holder = new Holder(Page.FILTER);
        Component title = msg("gui-filter-title", "<gradient:gold:white><bold>Loot Filter</bold></gradient>");
        Inventory inv = Bukkit.createInventory(holder, 27, title);
        holder.setInventory(inv);
        populateFilter(player, inv, holder);
        player.openInventory(inv);
    }

    public void populateMain(Player player, Inventory inv) {
        fillBorder(inv);
        UUID uuid = player.getUniqueId();
        LootStateRepository repo = plugin.getStateRepository();
        LootGlowConfigManager cfgMgr = plugin.getConfigManager();

        boolean visualsOn = !repo.getHiddenVisuals().contains(uuid);
        boolean magnetAllowed = player.hasPermission(cfgMgr != null ? cfgMgr.getMagnetPermission() : "lootglow.magnet");
        boolean magnetOn = magnetAllowed && !repo.getDisabledMagnets().contains(uuid);
        boolean actionbarOn = !repo.getDisabledActionbars().contains(uuid);

        inv.setItem(11, buildToggleItem(
                Material.ENDER_EYE,
                "gui-item-visuals-name", "<yellow>Visual Effects</yellow>",
                "gui-item-visuals-lore", "<gray>Toggle glow, holograms, beams and particles.",
                visualsOn, true
        ));

        inv.setItem(13, buildToggleItem(
                Material.COMPASS,
                "gui-item-magnet-name", "<aqua>Item Magnet</aqua>",
                "gui-item-magnet-lore", "<gray>Automatically attract nearby loot.",
                magnetOn, magnetAllowed
        ));

        inv.setItem(15, buildToggleItem(
                Material.BELL,
                "gui-item-actionbar-name", "<gold>Actionbar Alerts</gold>",
                "gui-item-actionbar-lore", "<gray>Show actionbar notifications on rare drops.",
                actionbarOn, true
        ));

        int ignoredCount = repo.getIgnoredLootCategories().getOrDefault(uuid, Set.of()).size();
        inv.setItem(22, buildItem(
                Material.HOPPER,
                msg("gui-item-filter-name", "<light_purple>Loot Rarity Filter</light_purple>"),
                List.of(
                        noItalic(msg("gui-item-filter-lore", "<gray>Choose which rarities to ignore.")),
                        Component.empty(),
                        noItalic(msg("gui-item-filter-count", "<gray>Ignored rarities: <yellow><count></yellow>",
                                Map.of("count", String.valueOf(ignoredCount)))),
                        noItalic(msg("gui-click-open", "<yellow>▸ Click to configure</yellow>"))
                )
        ));
    }

    public void populateFilter(Player player, Inventory inv, Holder holder) {
        fillBorder(inv);
        holder.getSlotCategories().clear();

        LootGlowConfigManager cfgMgr = plugin.getConfigManager();
        LootStateRepository repo = plugin.getStateRepository();
        UUID uuid = player.getUniqueId();

        Set<String> categories = cfgMgr != null ? cfgMgr.getCategoryColors().keySet() : Set.of();
        int[] slots = {10, 11, 12, 13, 14, 15, 16};
        int idx = 0;

        for (String cat : categories) {
            if (idx >= slots.length) break;
            int slot = slots[idx++];
            boolean ignored = repo.isCategoryIgnored(uuid, cat);
            holder.getSlotCategories().put(slot, cat);

            Material icon = ignored ? Material.BARRIER : categoryMaterial(cat);
            Component status = ignored
                    ? msg("gui-filter-ignored", "<red>✘ Ignored</red>")
                    : msg("gui-filter-allowed", "<green>✔ Allowed</green>");

            inv.setItem(slot, buildItem(
                    icon,
                    noItalic(msg("gui-filter-cat-name", "<gold><category></gold>", Map.of("category", cat.toUpperCase()))),
                    List.of(
                            noItalic(status),
                            Component.empty(),
                            noItalic(msg("gui-click-toggle", "<yellow>▸ Click to toggle</yellow>"))
                    )
            ));
        }

        inv.setItem(22, buildItem(
                Material.ARROW,
                noItalic(msg("gui-item-back", "<red>← Back</red>")),
                List.of()
        ));
    }

    private ItemStack buildToggleItem(Material mat, String nameKey, String defName, String loreKey, String defLore, boolean enabled, boolean permitted) {
        List<Component> lore = new ArrayList<>();
        lore.add(noItalic(msg(loreKey, defLore)));
        lore.add(Component.empty());
        if (!permitted) {
            lore.add(noItalic(msg("gui-no-permission", "<red>✘ No permission</red>")));
        } else {
            lore.add(noItalic(enabled
                    ? msg("gui-state-on", "<green>✔ Enabled</green>")
                    : msg("gui-state-off", "<red>✘ Disabled</red>")));
            lore.add(noItalic(msg("gui-click-toggle", "<yellow>▸ Click to toggle</yellow>")));
        }
        return buildItem(mat, noItalic(msg(nameKey, defName)), lore);
    }

    private void fillBorder(Inventory inv) {
        ItemStack pane = buildItem(Material.GRAY_STAINED_GLASS_PANE, Component.text(" "), List.of());
        for (int i = 0; i < inv.getSize(); i++) {
            if (i < 9 || i >= inv.getSize() - 9 || i % 9 == 0 || i % 9 == 8) {
                inv.setItem(i, pane);
            }
        }
    }

    private ItemStack buildItem(Material mat, Component name, List<Component> lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(noItalic(name));
            if (lore != null && !lore.isEmpty()) {
                meta.lore(lore);
            }
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
            item.setItemMeta(meta);
        }
        return item;
    }

    private Material categoryMaterial(String category) {
        return switch (category.toLowerCase()) {
            case "mythic" -> Material.NETHER_STAR;
            case "legendary" -> Material.NETHERITE_INGOT;
            case "epic" -> Material.DIAMOND;
            case "rare" -> Material.EMERALD;
            case "uncommon" -> Material.IRON_INGOT;
            case "common" -> Material.COBBLESTONE;
            default -> Material.CHEST;
        };
    }

    private String rawStatus(boolean ignored, boolean useOnOff) {
        MessageService msgSvc = plugin.getService(MessageService.class);
        if (msgSvc == null) return ignored ? "OFF" : "ON";
        if (useOnOff) {
            return ignored
                    ? msgSvc.getRawMessage("gui-state-off", "<red>✘ Disabled</red>")
                    : msgSvc.getRawMessage("gui-state-on", "<green>✔ Enabled</green>");
        }
        return ignored
                ? msgSvc.getRawMessage("gui-filter-ignored", "<red>✘ Ignored</red>")
                : msgSvc.getRawMessage("gui-filter-allowed", "<green>✔ Allowed</green>");
    }

    private Component msg(String key, String def) {
        return msg(key, def, null);
    }

    private Component msg(String key, String def, Map<String, String> ph) {
        MessageService msgSvc = plugin.getService(MessageService.class);
        if (msgSvc != null) return msgSvc.getComponent(key, def, ph);
        return fr.skynex.lootglow.util.ColorUtil.parse(def);
    }

    private Component noItalic(Component c) {
        return c.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }
}
