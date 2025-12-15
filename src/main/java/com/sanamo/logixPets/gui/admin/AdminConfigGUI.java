package com.sanamo.logixPets.gui.admin;

import com.sanamo.logixPets.LogixPets;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * Admin configuration editor GUI
 */
public class AdminConfigGUI {
    private final LogixPets plugin;
    private final Player player;
    private Inventory inventory;
    private int currentPage = 0;
    private static final int ITEMS_PER_PAGE = 28;

    public AdminConfigGUI(LogixPets plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
        createInventory();
    }

    private void createInventory() {
        String title = "§8---------- §6Config Editor §8----------";
        inventory = Bukkit.createInventory(null, 54, title);
        updateGUI();
    }

    public void updateGUI() {
        inventory.clear();

        List<ConfigItem> configItems = getConfigItems();
        int startIndex = currentPage * ITEMS_PER_PAGE;
        int endIndex = Math.min(startIndex + ITEMS_PER_PAGE, configItems.size());

        int slot = 10;
        for (int i = startIndex; i < endIndex; i++) {
            if (slot >= 43) break;

            ConfigItem configItem = configItems.get(i);
            inventory.setItem(slot, createConfigItem(configItem));

            slot++;
            if ((slot - 10) % 9 == 7) {
                slot += 2;
            }
        }

        // Navigation
        if (currentPage > 0) {
            inventory.setItem(45, createNavItem(Material.ARROW, "§aPrevious Page"));
        }
        if (endIndex < configItems.size()) {
            inventory.setItem(53, createNavItem(Material.ARROW, "§aNext Page"));
        }

        // Border - draw first, but skip slots where buttons go
        ItemStack border = createBorderItem();
        for (int i = 0; i < 9; i++) {
            inventory.setItem(i, border);
            if (i + 45 != 48 && i + 45 != 49 && i + 45 != 50) { // Don't overwrite action buttons
                inventory.setItem(i + 45, border);
            }
        }
        for (int i = 0; i < 6; i++) {
            inventory.setItem(i * 9, border);
            inventory.setItem(i * 9 + 8, border);
        }

        // Action buttons - set after border to ensure visibility
        inventory.setItem(48, createActionItem(Material.EMERALD, "§aReload Config",
            List.of("§7Reload configuration from file"), "RELOAD"));
        inventory.setItem(49, createActionItem(Material.BARRIER, "§cBack",
            List.of("§7Return to admin menu"), "BACK"));
        inventory.setItem(50, createActionItem(Material.BOOK, "§eSave Config",
            List.of("§7Save current changes"), "SAVE"));
    }

    private List<ConfigItem> getConfigItems() {
        List<ConfigItem> items = new ArrayList<>();
        
        // Settings
        items.add(new ConfigItem("settings.max-pets-per-player", Material.PLAYER_HEAD, "§6Max Pets Per Player",
            "§7Maximum number of pets a player can own", plugin.getConfig().getInt("settings.max-pets-per-player", 10)));
        
        items.add(new ConfigItem("settings.pet-follow-distance", Material.LEAD, "§6Follow Distance",
            "§7Maximum distance before pet teleports", plugin.getConfig().getDouble("settings.pet-follow-distance", 50.0)));
        
        items.add(new ConfigItem("settings.pet-teleport-distance", Material.ENDER_PEARL, "§6Teleport Distance",
            "§7Distance threshold for teleportation", plugin.getConfig().getDouble("settings.pet-teleport-distance", 50.0)));
        
        items.add(new ConfigItem("settings.auto-save-interval", Material.CLOCK, "§6Auto-Save Interval",
            "§7Interval in seconds for auto-saving", plugin.getConfig().getInt("settings.auto-save-interval", 300)));
        
        items.add(new ConfigItem("settings.enable-leveling", Material.EXPERIENCE_BOTTLE, "§6Enable Leveling",
            "§7Enable pet leveling system", plugin.getConfig().getBoolean("settings.enable-leveling", true)));
        
        items.add(new ConfigItem("settings.experience-on-kill", Material.DIAMOND_SWORD, "§6XP on Kill",
            "§7Experience gained per mob kill", plugin.getConfig().getDouble("settings.experience-on-kill", 10.0)));
        
        items.add(new ConfigItem("settings.pet-invulnerable", Material.SHIELD, "§6Pet Invulnerable",
            "§7Make pets invulnerable to damage", plugin.getConfig().getBoolean("settings.pet-invulnerable", true)));
        
        items.add(new ConfigItem("settings.pet-pvp", Material.IRON_SWORD, "§6Pet PvP",
            "§7Allow players to damage pets", plugin.getConfig().getBoolean("settings.pet-pvp", false)));
        
        items.add(new ConfigItem("settings.show-pet-names", Material.NAME_TAG, "§6Show Pet Names",
            "§7Display pet names above head", plugin.getConfig().getBoolean("settings.show-pet-names", true)));
        
        items.add(new ConfigItem("settings.allow-pet-riding", Material.SADDLE, "§6Allow Pet Riding",
            "§7Allow players to ride pets", plugin.getConfig().getBoolean("settings.allow-pet-riding", true)));
        
        items.add(new ConfigItem("settings.max-active-pets", Material.WOLF_SPAWN_EGG, "§6Max Active Pets",
            "§7Maximum number of pets spawned at the same time", plugin.getConfig().getInt("settings.max-active-pets", 1)));

        return items;
    }

    private ItemStack createConfigItem(ConfigItem configItem) {
        Material material = configItem.material;
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        
        meta.setDisplayName(configItem.displayName);
        
        List<String> lore = new ArrayList<>();
        lore.add(configItem.description);
        lore.add("");
        lore.add("§7Current Value: §f" + configItem.value);
        lore.add("§7Config Path: §8" + configItem.path);
        lore.add("");
        lore.add("§eLeft-click to edit");
        lore.add("§7Right-click for info");
        
        meta.setLore(lore);
        item.setItemMeta(meta);
        
        return item;
    }

    private ItemStack createNavItem(Material material, String name) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createActionItem(Material material, String name, List<String> lore, String action) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createBorderItem() {
        ItemStack item = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(" ");
        item.setItemMeta(meta);
        return item;
    }

    public void open() {
        player.openInventory(inventory);
    }

    public void handleClick(int slot, boolean isRightClick) {
        if (slot < 0 || slot >= inventory.getSize()) return;
        
        ItemStack item = inventory.getItem(slot);
        if (item == null || item.getType() == Material.GRAY_STAINED_GLASS_PANE) return;

        // Navigation
        if (slot == 45 && item.getType() == Material.ARROW) {
            currentPage--;
            updateGUI();
            return;
        }
        if (slot == 53 && item.getType() == Material.ARROW) {
            currentPage++;
            updateGUI();
            return;
        }

        // Actions
        if (slot == 48) { // Reload
            plugin.getConfigManager().reload();
            player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.success("Configuration reloaded!"));
            updateGUI();
            return;
        }
        if (slot == 49) { // Back
            plugin.getGuiManager().openAdminMainMenu(player);
            return;
        }
        if (slot == 50) { // Save
            plugin.saveConfig();
            player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.success("Configuration saved!"));
            return;
        }

        // Config items (slots 10-43)
        if (slot >= 10 && slot < 43) {
            List<ConfigItem> configItems = getConfigItems();
            int itemIndex = currentPage * ITEMS_PER_PAGE + getItemIndexFromSlot(slot);
            
            if (itemIndex >= 0 && itemIndex < configItems.size()) {
                ConfigItem configItem = configItems.get(itemIndex);
                
                if (isRightClick) {
                    // Show info
                    player.sendMessage("§6=== " + configItem.displayName + " ===");
                    player.sendMessage("§7Path: §f" + configItem.path);
                    player.sendMessage("§7Value: §f" + configItem.value);
                    player.sendMessage("§7Description: §f" + configItem.description);
                } else {
                    // Edit value - check if it's a boolean and toggle it
                    if (configItem.value instanceof Boolean) {
                        // Toggle boolean value
                        boolean newValue = !((Boolean) configItem.value);
                        plugin.getConfig().set(configItem.path, newValue);
                        plugin.saveConfig();
                        plugin.getConfigManager().reload();
                        player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.success(
                            "§6" + configItem.displayName + " §fis now set to: §6" + newValue));
                        updateGUI(); // Refresh the menu
                    } else {
                        // For non-boolean values, ask for input in chat
                        player.closeInventory();
                        player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.info(
                            "Please enter the new value for §6" + configItem.displayName + " §fin chat:"));
                        player.sendMessage("§7Current value: §f" + configItem.value);
                        player.sendMessage("§7Type 'cancel' to cancel");
                        plugin.getGuiManager().setEditingConfig(player, configItem.path, configItem.value);
                    }
                }
            }
        }
    }

    private int getItemIndexFromSlot(int slot) {
        int row = (slot / 9) - 1;
        int col = (slot % 9) - 1;
        if (row < 0 || row >= 4 || col < 0 || col >= 7) return -1;
        return row * 7 + col;
    }

    public Inventory getInventory() {
        return inventory;
    }

    static class ConfigItem {
        final String path;
        final Material material;
        final String displayName;
        final String description;
        final Object value;

        ConfigItem(String path, Material material, String displayName, String description, Object value) {
            this.path = path;
            this.material = material;
            this.displayName = displayName;
            this.description = description;
            this.value = value;
        }
    }
}

