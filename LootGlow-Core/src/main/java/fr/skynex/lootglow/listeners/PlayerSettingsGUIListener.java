package fr.skynex.lootglow.listeners;

import fr.skynex.lootglow.LootGlow;
import fr.skynex.lootglow.config.LootGlowConfigManager;
import fr.skynex.lootglow.database.DatabaseManager;
import fr.skynex.lootglow.gui.PlayerSettingsGUI;
import fr.skynex.lootglow.service.MessageService;
import fr.skynex.lootglow.state.LootStateRepository;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.UUID;

/**
 * Handles clicks inside the PlayerSettingsGUI (/lg gui).
 */
public class PlayerSettingsGUIListener implements Listener {

    private final LootGlow plugin;

    public PlayerSettingsGUIListener(LootGlow plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof PlayerSettingsGUI.Holder holder)) {
            return;
        }
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getClickedInventory() == null || !event.getClickedInventory().equals(event.getInventory())) {
            return;
        }

        int slot = event.getSlot();
        LootStateRepository repo = plugin.getStateRepository();
        DatabaseManager db = plugin.getService(DatabaseManager.class);
        MessageService msgSvc = plugin.getService(MessageService.class);
        PlayerSettingsGUI gui = new PlayerSettingsGUI(plugin);
        UUID uuid = player.getUniqueId();

        if (holder.getPage() == PlayerSettingsGUI.Page.MAIN) {
            if (slot == 11) {
                if (!player.hasPermission("lootglow.toggle")) {
                    if (msgSvc != null) msgSvc.sendMessage(player, "no-permission");
                    return;
                }
                if (!repo.getHiddenVisuals().remove(uuid)) {
                    repo.getHiddenVisuals().add(uuid);
                }
                if (db != null) db.saveAllPlayerSettings(uuid, repo);
                var visSvc = plugin.getService(fr.skynex.lootglow.service.EntityVisibilityService.class);
                var cfgMgr = plugin.getConfigManager();
                if (visSvc != null && cfgMgr != null) {
                    var trackedMgr = plugin.getService(fr.skynex.lootglow.managers.TrackedItemManager.class);
                    var activeItems = trackedMgr != null ? trackedMgr.getActiveItems() : repo.getActiveItems();
                    visSvc.refreshGlowForPlayer(player, !repo.getHiddenVisuals().contains(uuid),
                            repo.getHiddenVanillaItems(), repo.getEntityIdMap(), repo.getVisibleEntities(),
                            cfgMgr.getFarmingViewDistance(), activeItems, repo.getGroupedItems(),
                            cfgMgr.getLodHoloDistSq(), cfgMgr.getLodBeamDistSq(), repo.getActiveCropSymbols());
                }
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.1f);
                gui.populateMain(player, event.getInventory());
            } else if (slot == 13) {
                LootGlowConfigManager cfgMgr = plugin.getConfigManager();
                String magnetPerm = cfgMgr != null ? cfgMgr.getMagnetPermission() : "lootglow.magnet";
                if (!player.hasPermission(magnetPerm)) {
                    if (msgSvc != null) msgSvc.sendMessage(player, "no-permission");
                    return;
                }
                if (!repo.getDisabledMagnets().remove(uuid)) {
                    repo.getDisabledMagnets().add(uuid);
                }
                if (db != null) db.saveAllPlayerSettings(uuid, repo);
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.1f);
                gui.populateMain(player, event.getInventory());
            } else if (slot == 15) {
                if (!repo.getDisabledActionbars().remove(uuid)) {
                    repo.getDisabledActionbars().add(uuid);
                }
                if (db != null) db.saveAllPlayerSettings(uuid, repo);
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.1f);
                gui.populateMain(player, event.getInventory());
            } else if (slot == 22) {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
                gui.openFilter(player);
            }
        } else if (holder.getPage() == PlayerSettingsGUI.Page.FILTER) {
            if (slot == 22) {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 0.9f);
                gui.openMain(player);
                return;
            }
            String category = holder.getSlotCategories().get(slot);
            if (category != null) {
                repo.toggleIgnoredCategory(uuid, category);
                if (db != null) db.saveAllPlayerSettings(uuid, repo);
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.1f);
                gui.populateFilter(player, event.getInventory(), holder);
            }
        }
    }
}
