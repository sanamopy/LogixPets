package com.sanamo.logixPets.gui.admin;

import com.sanamo.logixPets.LogixPets;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

/**
 * Main admin GUI menu
 */
public class AdminMainGUI {
    private final LogixPets plugin;
    private final Player player;
    private Inventory inventory;

    public AdminMainGUI(LogixPets plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
        createInventory();
    }

    private void createInventory() {
        String title = "§8---------- §6LogixPets Admin §8----------";
        inventory = Bukkit.createInventory(null, 54, title);
        updateGUI();
    }

    public void updateGUI() {
        inventory.clear();

        // Main action buttons
        inventory.setItem(10, createActionItem(Material.WRITABLE_BOOK, "§eConfiguration",
            List.of("§7Click to edit plugin configuration", "§7values and settings"), "CONFIG"));
        
        inventory.setItem(13, createActionItem(Material.PLAYER_HEAD, "§bView Players",
            List.of("§7View all players and their pets", "§7unlock status and information"), "PLAYERS"));
        
        inventory.setItem(16, createActionItem(Material.REPEATING_COMMAND_BLOCK, "§dReload Config",
            List.of("§7Reload plugin configuration", "§7and refresh all settings"), "RELOAD"));

        // Stats section
        int onlinePlayers = Bukkit.getOnlinePlayers().size();
        int totalPets = 0;
        for (Player p : Bukkit.getOnlinePlayers()) {
            totalPets += plugin.getPetManager().getPlayerPets(p).size();
        }

        inventory.setItem(28, createInfoItem(Material.GOLD_INGOT, "§6Online Players",
            List.of("§7Currently online: §f" + onlinePlayers)));
        
        inventory.setItem(30, createInfoItem(Material.BONE, "§6Total Active Pets",
            List.of("§7Active pets: §f" + plugin.getPetManager().getAllActivePets().size())));
        
        inventory.setItem(32, createInfoItem(Material.CHEST, "§6Total Pet Instances",
            List.of("§7All pets owned: §f" + totalPets)));
        
        inventory.setItem(34, createInfoItem(Material.BOOK, "§6Plugin Version",
            List.of("§7Version: §f" + plugin.getDescription().getVersion())));

        // Close button
        inventory.setItem(49, createActionItem(Material.BARRIER, "§cClose",
            List.of("§7Close this menu"), "CLOSE"));

        // Decorative border
        ItemStack border = createBorderItem();
        for (int i = 0; i < 9; i++) {
            inventory.setItem(i, border);
            inventory.setItem(i + 45, border);
        }
        for (int i = 0; i < 6; i++) {
            inventory.setItem(i * 9, border);
            inventory.setItem(i * 9 + 8, border);
        }
    }

    private ItemStack createActionItem(Material material, String name, List<String> lore, String action) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createInfoItem(Material material, String name, List<String> lore) {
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

    public void handleClick(int slot) {
        plugin.getLogger().fine("AdminMainGUI.handleClick called - Slot: " + slot);
        
        if (slot < 0 || slot >= inventory.getSize()) {
            plugin.getLogger().fine("Invalid slot: " + slot);
            return;
        }
        
        ItemStack item = inventory.getItem(slot);
        if (item == null) {
            plugin.getLogger().fine("No item at slot: " + slot);
            return;
        }
        
        if (item.getType() == Material.GRAY_STAINED_GLASS_PANE) {
            return;
        }
        
        plugin.getLogger().fine("Processing admin click on item: " + item.getType() + " at slot: " + slot);

        switch (slot) {
            case 10 -> // Config
                plugin.getGuiManager().openAdminConfigMenu(player);
            case 13 -> // Players
                plugin.getGuiManager().openAdminPlayerListMenu(player, 0);
            case 16 -> { // Reload
                plugin.getConfigManager().reload();
                player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.success("Plugin configuration refreshed successfully!"));
                updateGUI();
            }
            case 49 -> // Close
                player.closeInventory();
        }
    }

    public Inventory getInventory() {
        return inventory;
    }
}

