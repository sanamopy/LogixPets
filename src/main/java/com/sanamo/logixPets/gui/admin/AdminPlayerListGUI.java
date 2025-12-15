package com.sanamo.logixPets.gui.admin;

import com.sanamo.logixPets.LogixPets;
import com.sanamo.logixPets.models.Pet;
import com.sanamo.logixPets.models.PetData;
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
import java.util.UUID;

/**
 * Admin player list viewer GUI
 */
public class AdminPlayerListGUI {
    private final LogixPets plugin;
    private final Player player;
    private Inventory inventory;
    private int currentPage = 0;
    private static final int PLAYERS_PER_PAGE = 28;
    
    /**
     * Updates the inventory reference (used by GUIManager)
     */
    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    public AdminPlayerListGUI(LogixPets plugin, Player player, int page) {
        this.plugin = plugin;
        this.player = player;
        this.currentPage = page;
        createInventory();
    }

    private void createInventory() {
        String title = "§8---------- §6Player Viewer §8----------";
        inventory = Bukkit.createInventory(null, 54, title);
        updateGUI();
    }

    public void updateGUI() {
        inventory.clear();

        // Use a Set to avoid duplicates
        java.util.Set<UUID> playerSet = new java.util.HashSet<>();
        // Add online players
        for (Player p : Bukkit.getOnlinePlayers()) {
            playerSet.add(p.getUniqueId());
        }
        // Add offline players with pets/unlocks
        playerSet.addAll(plugin.getUnlockManager().getAllPlayersWithUnlocks());
        
        // Convert to list for indexing
        List<UUID> allPlayers = new ArrayList<>(playerSet);

        int startIndex = currentPage * PLAYERS_PER_PAGE;
        int endIndex = Math.min(startIndex + PLAYERS_PER_PAGE, allPlayers.size());

        int slot = 10;
        for (int i = startIndex; i < endIndex; i++) {
            if (slot >= 43) break;

            UUID playerId = allPlayers.get(i);
            inventory.setItem(slot, createPlayerItem(playerId));

            slot++;
            if ((slot - 10) % 9 == 7) {
                slot += 2;
            }
        }

        // Navigation
        if (currentPage > 0) {
            inventory.setItem(45, createNavItem(Material.ARROW, "§aPrevious Page"));
        }
        if (endIndex < allPlayers.size()) {
            inventory.setItem(53, createNavItem(Material.ARROW, "§aNext Page"));
        }

        // Border - draw first, but skip slot 49 where back button goes
        ItemStack border = createBorderItem();
        for (int i = 0; i < 9; i++) {
            inventory.setItem(i, border);
            if (i + 45 != 49) { // Don't overwrite back button
                inventory.setItem(i + 45, border);
            }
        }
        for (int i = 0; i < 6; i++) {
            inventory.setItem(i * 9, border);
            inventory.setItem(i * 9 + 8, border);
        }

        // Actions - set after border to ensure visibility
        inventory.setItem(49, createActionItem(Material.BARRIER, "§cBack",
            List.of("§7Return to admin menu"), "BACK"));
    }

    private ItemStack createPlayerItem(UUID playerId) {
        OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(playerId);
        String playerName = offlinePlayer.getName() != null ? offlinePlayer.getName() : "Unknown";
        boolean isOnline = offlinePlayer.isOnline();

        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) item.getItemMeta();
        meta.setDisplayName((isOnline ? "§a" : "§7") + playerName);
        
        if (offlinePlayer.getPlayer() != null) {
            meta.setOwningPlayer(offlinePlayer.getPlayer());
        }

        plugin.getUnlockManager().loadPlayerUnlocks(playerId);
        plugin.getPetManager().loadPlayerPets(playerId);

        List<PetData> pets = plugin.getPetManager().getPlayerPets(playerId);
        Pet activePet = plugin.getPetManager().getActivePet(playerId);
        int unlockedCount = plugin.getUnlockManager().getUnlockedPets(playerId).size();

        List<String> lore = new ArrayList<>();
        lore.add("§7Status: " + (isOnline ? "§aOnline" : "§7Offline"));
        lore.add("");
        lore.add("§7Unlocked Pets: §f" + unlockedCount);
        lore.add("§7Total Pets: §f" + pets.size());
        
        if (activePet != null) {
            lore.add("§7Active Pet: §a" + activePet.getData().getCustomName());
            lore.add("§7  Level: §6" + activePet.getData().getLevel());
            lore.add("§7  Type: §f" + activePet.getData().getPetType().getDisplayName());
        } else {
            lore.add("§7Active Pet: §cNone");
        }
        lore.add("");
        lore.add("§eClick to view details");
        lore.add("§7Right-click to edit pets");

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
        // Update inventory reference to match what was actually opened
        // Use a delayed task to ensure the inventory is fully opened
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.getOpenInventory() != null && player.getOpenInventory().getTopInventory() != null) {
                this.inventory = player.getOpenInventory().getTopInventory();
            }
        }, 1L);
    }

    public void handleClick(int slot, boolean isRightClick) {
        // Ensure we're using the correct inventory reference
        if (player.getOpenInventory() != null && player.getOpenInventory().getTopInventory() != null) {
            this.inventory = player.getOpenInventory().getTopInventory();
        }
        
        if (slot < 0 || slot >= inventory.getSize()) return;
        
        ItemStack item = inventory.getItem(slot);
        if (item == null || item.getType() == Material.GRAY_STAINED_GLASS_PANE) return;

        // Navigation
        if (slot == 45 && item.getType() == Material.ARROW) {
            currentPage--;
            updateGUI();
            // Ensure inventory reference is updated after GUI update
            if (player.getOpenInventory() != null && player.getOpenInventory().getTopInventory() != null) {
                this.inventory = player.getOpenInventory().getTopInventory();
            }
            return;
        }
        if (slot == 53 && item.getType() == Material.ARROW) {
            currentPage++;
            updateGUI();
            // Ensure inventory reference is updated after GUI update
            if (player.getOpenInventory() != null && player.getOpenInventory().getTopInventory() != null) {
                this.inventory = player.getOpenInventory().getTopInventory();
            }
            return;
        }

        // Back
        if (slot == 49) {
            plugin.getGuiManager().openAdminMainMenu(player);
            return;
        }

        // Player items (slots 10-43)
        if (slot >= 10 && slot < 43 && item.getType() == Material.PLAYER_HEAD) {
            int playerIndex = currentPage * PLAYERS_PER_PAGE + getPlayerIndexFromSlot(slot);
            // Use a Set to avoid duplicates
            java.util.Set<UUID> playerSet = new java.util.HashSet<>();
            for (Player p : Bukkit.getOnlinePlayers()) {
                playerSet.add(p.getUniqueId());
            }
            playerSet.addAll(plugin.getUnlockManager().getAllPlayersWithUnlocks());
            List<UUID> allPlayers = new ArrayList<>(playerSet);

            if (playerIndex >= 0 && playerIndex < allPlayers.size()) {
                UUID targetId = allPlayers.get(playerIndex);
                
                if (isRightClick) {
                    // Edit player's pets
                    plugin.getGuiManager().openAdminPlayerPetsMenu(player, targetId, 0);
                } else {
                    // View player details
                    plugin.getGuiManager().openAdminPlayerDetailsMenu(player, targetId);
                }
            }
        }
    }

    private int getPlayerIndexFromSlot(int slot) {
        int row = (slot / 9) - 1;
        int col = (slot % 9) - 1;
        if (row < 0 || row >= 4 || col < 0 || col >= 7) return -1;
        return row * 7 + col;
    }

    public Inventory getInventory() {
        return inventory;
    }
}

