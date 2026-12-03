package fr.skynex.lootglow.commands;

import fr.skynex.lootglow.LootGlow;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Handles command execution and tab completion for /lootglow commands.
 */
public class LootGlowCommandManager implements CommandExecutor, TabCompleter {

    private final LootGlow plugin;

    public LootGlowCommandManager(LootGlow plugin) {
        this.plugin = plugin;
    }

    private void sendMessage(CommandSender sender, String key) {
        var msgSvc = plugin.getService(fr.skynex.lootglow.service.MessageService.class);
        if (msgSvc != null) msgSvc.sendMessage(sender, key);
    }

    private void sendMessage(CommandSender sender, String key, Map<String, String> placeholders) {
        var msgSvc = plugin.getService(fr.skynex.lootglow.service.MessageService.class);
        if (msgSvc != null) msgSvc.sendMessage(sender, key, placeholders);
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            Map<String, String> info = new HashMap<>();
            info.put("version", plugin.getPluginMeta().getVersion());
            info.put("author", String.join(", ", plugin.getPluginMeta().getAuthors()));
            sendMessage(sender, "plugin-info", info);
            return true;
        }

        if (args.length >= 1) {
            if (args[0].equalsIgnoreCase("reload")) {
                if (!sender.hasPermission("lootglow.admin")) {
                    sendMessage(sender, "no-permission");
                    return true;
                }
                plugin.loadConfiguration();
                sendMessage(sender, "config-reloaded");
                return true;
            } else if (args[0].equalsIgnoreCase("toggle") && sender instanceof Player p) {
                if (!p.hasPermission("lootglow.toggle")) {
                    sendMessage(p, "no-permission");
                    return true;
                }
                var stateRepo = plugin.getStateRepository();
                var db = plugin.getService(fr.skynex.lootglow.database.DatabaseManager.class);
                if (stateRepo != null && stateRepo.getHiddenVisuals().contains(p.getUniqueId())) {
                    stateRepo.getHiddenVisuals().remove(p.getUniqueId());
                    if (db != null) db.savePlayerData(p.getUniqueId(), true, stateRepo.getDisabledMagnets().contains(p.getUniqueId()));
                    sendMessage(p, "toggle-on");
                } else if (stateRepo != null) {
                    stateRepo.getHiddenVisuals().add(p.getUniqueId());
                    if (db != null) db.savePlayerData(p.getUniqueId(), false, stateRepo.getDisabledMagnets().contains(p.getUniqueId()));
                    sendMessage(p, "toggle-off");
                }
                return true;
            } else if (args[0].equalsIgnoreCase("magnet") && sender instanceof Player p) {
                if (!p.hasPermission("lootglow.magnet")) {
                    sendMessage(p, "no-permission");
                    return true;
                }
                var stateRepo = plugin.getStateRepository();
                var db = plugin.getService(fr.skynex.lootglow.database.DatabaseManager.class);
                if (stateRepo != null && stateRepo.getDisabledMagnets().contains(p.getUniqueId())) {
                    stateRepo.getDisabledMagnets().remove(p.getUniqueId());
                    if (db != null) db.savePlayerData(p.getUniqueId(), !stateRepo.getHiddenVisuals().contains(p.getUniqueId()), false);
                    sendMessage(p, "magnet-on");
                } else if (stateRepo != null) {
                    stateRepo.getDisabledMagnets().add(p.getUniqueId());
                    if (db != null) db.savePlayerData(p.getUniqueId(), !stateRepo.getHiddenVisuals().contains(p.getUniqueId()), true);
                    sendMessage(p, "magnet-off");
                }
                return true;
            } else if (args[0].equalsIgnoreCase("stats") && sender instanceof Player p) {
                var dbMgr = plugin.getService(fr.skynex.lootglow.database.DatabaseManager.class);
                if (dbMgr != null) {
                    dbMgr.getPlayerLootStats(p.getUniqueId(), stats -> {
                        if (!p.isOnline()) return;
                        sendMessage(p, "stats-header");
                        if (stats.isEmpty()) {
                            sendMessage(p, "stats-empty");
                        } else {
                            stats.forEach((cat, count) -> {
                                Map<String, String> ph = new HashMap<>();
                                ph.put("category", cat);
                                ph.put("count", String.valueOf(count));
                                sendMessage(p, "stats-line", ph);
                            });
                        }
                    });
                }
                return true;
            } else if (args[0].equalsIgnoreCase("top")) {
                String cat = args.length >= 2 ? args[1] : "ALL";
                var dbMgr = plugin.getService(fr.skynex.lootglow.database.DatabaseManager.class);
                if (dbMgr != null) {
                    dbMgr.getTopLooters(cat, 10, top -> {
                        Map<String, String> headerPh = new HashMap<>();
                        headerPh.put("category", cat.toUpperCase());
                        sendMessage(sender, "top-header", headerPh);
                        if (top.isEmpty()) {
                            sendMessage(sender, "top-empty");
                        } else {
                            int rank = 1;
                            for (fr.skynex.lootglow.database.DatabaseManager.LooterStat stat : top) {
                                String name;
                                try {
                                    org.bukkit.OfflinePlayer op = org.bukkit.Bukkit.getOfflinePlayer(UUID.fromString(stat.uuid()));
                                    name = op.getName() != null ? op.getName() : stat.uuid().substring(0, Math.min(8, stat.uuid().length()));
                                } catch (IllegalArgumentException ex) {
                                    name = stat.uuid();
                                }
                                Map<String, String> ph = new HashMap<>();
                                ph.put("rank", String.valueOf(rank));
                                ph.put("name", name);
                                ph.put("count", String.valueOf(stat.count()));
                                sendMessage(sender, "top-line", ph);
                                rank++;
                            }
                        }
                    });
                }
                return true;
            } else if (args[0].equalsIgnoreCase("gui") || args[0].equalsIgnoreCase("settings")) {
                if (!(sender instanceof Player p)) {
                    sendMessage(sender, "player-only");
                    return true;
                }
                if (!p.hasPermission("lootglow.gui")) {
                    sendMessage(p, "no-permission");
                    return true;
                }
                new fr.skynex.lootglow.gui.PlayerSettingsGUI(plugin).openMain(p);
                return true;
            } else if (args[0].equalsIgnoreCase("debug")) {
                if (!sender.hasPermission("lootglow.admin")) {
                    sendMessage(sender, "no-permission");
                    return true;
                }
                boolean next = !plugin.getConfig().getBoolean("settings.debug", false);
                plugin.getConfig().set("settings.debug", next);
                sendMessage(sender, next ? "debug-on" : "debug-off");
                return true;
            } else if (args[0].equalsIgnoreCase("test")) {
                if (!sender.hasPermission("lootglow.admin")) {
                    sendMessage(sender, "no-permission");
                    return true;
                }
                if (!(sender instanceof Player p)) {
                    sendMessage(sender, "player-only");
                    return true;
                }
                var cfgMgr = plugin.getService(fr.skynex.lootglow.config.LootGlowConfigManager.class);
                var categories = cfgMgr != null ? cfgMgr.getCategoryColors().keySet() : Collections.<String>emptySet();
                String category = args.length >= 2 ? args[1].toLowerCase()
                        : (categories.contains("legendary") ? "legendary" : categories.stream().findFirst().orElse("legendary"));
                if (!categories.isEmpty() && !categories.contains(category)) {
                    sendMessage(p, "test-invalid-category", Map.of("category", category));
                    return true;
                }
                org.bukkit.inventory.ItemStack hand = p.getInventory().getItemInMainHand();
                org.bukkit.inventory.ItemStack testItem = (hand != null && !hand.getType().isAir())
                        ? hand.clone()
                        : new org.bukkit.inventory.ItemStack(defaultTestMaterial(category));
                testItem.setAmount(1);
                org.bukkit.util.Vector dir = p.getLocation().getDirection().setY(0);
                if (dir.lengthSquared() < 1e-4) dir = new org.bukkit.util.Vector(0, 0, 1);
                org.bukkit.Location spawnLoc = p.getLocation().add(dir.normalize().multiply(2.0)).add(0, 0.5, 0);
                plugin.spawnGlowItem(spawnLoc, testItem, category);
                sendMessage(p, "test-spawned", Map.of("category", category));
                return true;
            } else if (args[0].equalsIgnoreCase("help")) {
                sendHelp(sender);
                return true;
            }
        }
        sendHelp(sender);
        return true;
    }

    private void sendHelp(CommandSender sender) {
        sendMessage(sender, "help-header");
        sendMessage(sender, "help-gui");
        sendMessage(sender, "help-reload");
        sendMessage(sender, "help-toggle");
        sendMessage(sender, "help-magnet");
        sendMessage(sender, "help-stats");
        sendMessage(sender, "help-top");
        if (sender.hasPermission("lootglow.admin")) {
            sendMessage(sender, "help-debug");
            sendMessage(sender, "help-test");
        }
    }

    private org.bukkit.Material defaultTestMaterial(String category) {
        return switch (category.toLowerCase()) {
            case "mythic" -> org.bukkit.Material.NETHER_STAR;
            case "legendary" -> org.bukkit.Material.NETHERITE_INGOT;
            case "epic" -> org.bukkit.Material.DIAMOND;
            case "rare" -> org.bukkit.Material.EMERALD;
            case "uncommon" -> org.bukkit.Material.IRON_INGOT;
            default -> org.bukkit.Material.DIAMOND;
        };
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            List<String> list = new ArrayList<>();
            if (sender.hasPermission("lootglow.admin")) {
                list.add("reload");
                list.add("debug");
                list.add("test");
            }
            if (sender.hasPermission("lootglow.gui")) list.add("gui");
            if (sender.hasPermission("lootglow.toggle")) list.add("toggle");
            if (sender.hasPermission("lootglow.magnet")) list.add("magnet");
            list.add("stats");
            list.add("top");
            list.add("help");
            return list;
        } else if (args.length == 2 && args[0].equalsIgnoreCase("top")) {
            var cfgMgr = plugin.getService(fr.skynex.lootglow.config.LootGlowConfigManager.class);
            List<String> list = cfgMgr != null ? new ArrayList<>(cfgMgr.getCategoryColors().keySet()) : new ArrayList<>();
            list.add("ALL");
            return list;
        } else if (args.length == 2 && args[0].equalsIgnoreCase("test") && sender.hasPermission("lootglow.admin")) {
            var cfgMgr = plugin.getService(fr.skynex.lootglow.config.LootGlowConfigManager.class);
            return cfgMgr != null ? new ArrayList<>(cfgMgr.getCategoryColors().keySet()) : Collections.emptyList();
        }
        return Collections.emptyList();
    }
}
