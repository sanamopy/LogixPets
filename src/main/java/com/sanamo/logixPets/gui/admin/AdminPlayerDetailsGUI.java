package com.sanamo.logixPets.gui.admin;

import com.sanamo.logixPets.LogixPets;
import com.sanamo.logixPets.models.Pet;
import com.sanamo.logixPets.models.PetData;
import com.sanamo.logixPets.models.PetType;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Admin player details viewer GUI
 */
public class AdminPlayerDetailsGUI {
    private final LogixPets plugin;
    private final Player player;
    private final UUID targetPlayerId;
    private Inventory inventory;

    public AdminPlayerDetailsGUI(LogixPets plugin, Player player, UUID targetPlayerId) {
        this.plugin = plugin;
        this.player = player;
        this.targetPlayerId = targetPlayerId;
        createInventory();
    }

    private void createInventory() {
        OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(targetPlayerId);
        String playerName = offlinePlayer.getName() != null ? offlinePlayer.getName() : "Unknown";
        String title = "§8---------- §6" + playerName + " §8----------";
        inventory = Bukkit.createInventory(null, 54, title);
        updateGUI();
    }

    public void updateGUI() {
        inventory.clear();

        plugin.getUnlockManager().loadPlayerUnlocks(targetPlayerId);
        plugin.getPetManager().loadPlayerPets(targetPlayerId);

        OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(targetPlayerId);
        String playerName = offlinePlayer.getName() != null ? offlinePlayer.getName() : "Unknown";
        boolean isOnline = offlinePlayer.isOnline();

        // Player info
        ItemStack playerHead = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta headMeta = (SkullMeta) playerHead.getItemMeta();
        headMeta.setDisplayName("§6" + playerName);
        if (offlinePlayer.getPlayer() != null) {
            headMeta.setOwningPlayer(offlinePlayer.getPlayer());
        }
        List<String> headLore = new ArrayList<>();
        headLore.add("§7Status: " + (isOnline ? "§aOnline" : "§7Offline"));
        headLore.add("§7UUID: §8" + targetPlayerId.toString());
        headMeta.setLore(headLore);
        playerHead.setItemMeta(headMeta);
        inventory.setItem(4, playerHead);

        // Stats
        Set<PetType> unlocked = plugin.getUnlockManager().getUnlockedPets(targetPlayerId);
        List<PetData> pets = plugin.getPetManager().getPlayerPets(targetPlayerId);
        Pet activePet = plugin.getPetManager().getActivePet(targetPlayerId);

        inventory.setItem(19, createInfoItem(Material.EMERALD, "§6Unlocked Pets",
            List.of("§7Total: §f" + unlocked.size() + " §7/ §f" + PetType.getAllTypes().size())));
        
        inventory.setItem(21, createInfoItem(Material.BONE, "§6Total Pets",
            List.of("§7Owned: §f" + pets.size())));
        
        inventory.setItem(23, createInfoItem(Material.DIAMOND, "§6Active Pet",
            List.of(activePet != null ? "§a" + activePet.getData().getCustomName() : "§cNone")));

        // Action buttons
        inventory.setItem(37, createActionItem(Material.PLAYER_HEAD, "§bView Pets",
            List.of("§7View and edit this player's pets"), "VIEWPETS"));
        
        inventory.setItem(39, createActionItem(Material.EMERALD, "§aManage Unlocks",
            List.of("§7Manage pet unlocks for this player"), "UNLOCKS"));
        
        inventory.setItem(41, createActionItem(Material.BOOK, "§ePet Info",
            List.of("§7View detailed pet information"), "INFO"));
        
        inventory.setItem(43, createActionItem(Material.BARRIER, "§cBack",
            List.of("§7Return to player list"), "BACK"));

        // Border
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

    private ItemStack createInfoItem(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(lore);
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

    public void handleClick(int slot) {
        if (slot < 0 || slot >= inventory.getSize()) return;
        
        ItemStack item = inventory.getItem(slot);
        if (item == null || item.getType() == Material.GRAY_STAINED_GLASS_PANE) return;

        switch (slot) {
            case 37 -> // View Pets
                plugin.getGuiManager().openAdminPlayerPetsMenu(player, targetPlayerId, 0);
            case 39 -> { // Unlocks
                OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(targetPlayerId);
                String playerName = offlinePlayer.getName() != null ? offlinePlayer.getName() : "Unknown";
                plugin.getGuiManager().openAdminUnlockMenu(player, targetPlayerId, playerName);
            }
            case 41 -> { // Info
                // Send detailed info to chat
                plugin.getUnlockManager().loadPlayerUnlocks(targetPlayerId);
                plugin.getPetManager().loadPlayerPets(targetPlayerId);
                List<PetData> pets = plugin.getPetManager().getPlayerPets(targetPlayerId);
                Pet activePet = plugin.getPetManager().getActivePet(targetPlayerId);
                Set<PetType> unlocked = plugin.getUnlockManager().getUnlockedPets(targetPlayerId);
                
                OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(targetPlayerId);
                String playerName = offlinePlayer.getName() != null ? offlinePlayer.getName() : "Unknown";
                
                player.sendMessage("§6=== Player Details: " + playerName + " ===");
                player.sendMessage("§7Unlocked Pets: §f" + unlocked.size());
                player.sendMessage("§7Total Pets: §f" + pets.size());
                if (activePet != null) {
                    PetData data = activePet.getData();
                    player.sendMessage("§7Active Pet: §a" + data.getCustomName());
                    player.sendMessage("§7  Type: §f" + data.getPetType().getDisplayName());
                    player.sendMessage("§7  Level: §6" + data.getLevel());
                    player.sendMessage("§7  Health: §c" + String.format("%.1f", data.getCurrentHealth()) + " / " + String.format("%.1f", data.getMaxHealth()));
                } else {
                    player.sendMessage("§7Active Pet: §cNone");
                }
            }
            case 43 -> // Back
                plugin.getGuiManager().openAdminPlayerListMenu(player, 0);
        }
    }

    public Inventory getInventory() {
        return inventory;
    }
    
    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }
}

