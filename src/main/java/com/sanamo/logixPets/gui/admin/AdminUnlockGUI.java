package com.sanamo.logixPets.gui.admin;

import com.sanamo.logixPets.LogixPets;
import com.sanamo.logixPets.models.PetType;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Admin unlock manager GUI
 */
public class AdminUnlockGUI {
    private final LogixPets plugin;
    private final Player player;
    private Inventory inventory;
    private UUID targetPlayerId;
    private String targetPlayerName;
    private int currentPage = 0;
    private static final int TYPES_PER_PAGE = 28;

    public AdminUnlockGUI(LogixPets plugin, Player player, UUID targetPlayerId, String targetPlayerName) {
        this.plugin = plugin;
        this.player = player;
        this.targetPlayerId = targetPlayerId;
        this.targetPlayerName = targetPlayerName;
        createInventory();
    }

    private void createInventory() {
        String title = "§8---------- §6Unlock Manager §8----------";
        inventory = Bukkit.createInventory(null, 54, title);
        updateGUI();
    }

    public void updateGUI() {
        inventory.clear();

        // Player info at top
        ItemStack playerInfo = new ItemStack(Material.PLAYER_HEAD);
        ItemMeta playerMeta = playerInfo.getItemMeta();
        playerMeta.setDisplayName("§6Managing: §f" + targetPlayerName);
        List<String> playerLore = new ArrayList<>();
        plugin.getUnlockManager().loadPlayerUnlocks(targetPlayerId);
        Set<PetType> unlocked = plugin.getUnlockManager().getUnlockedPets(targetPlayerId);
        playerLore.add("§7Unlocked: §a" + unlocked.size() + " §7/ §f" + PetType.getAllTypes().size());
        playerMeta.setLore(playerLore);
        playerInfo.setItemMeta(playerMeta);
        inventory.setItem(4, playerInfo);

        List<PetType> allTypes = PetType.getAllTypes();
        int startIndex = currentPage * TYPES_PER_PAGE;
        int endIndex = Math.min(startIndex + TYPES_PER_PAGE, allTypes.size());

        int slot = 10;
        for (int i = startIndex; i < endIndex; i++) {
            if (slot >= 43) break;

            PetType petType = allTypes.get(i);
            boolean isUnlocked = unlocked.contains(petType);
            inventory.setItem(slot, createPetTypeItem(petType, isUnlocked));

            slot++;
            if ((slot - 10) % 9 == 7) {
                slot += 2;
            }
        }

        // Navigation
        if (currentPage > 0) {
            inventory.setItem(45, createNavItem(Material.ARROW, "§aPrevious Page"));
        }
        if (endIndex < allTypes.size()) {
            inventory.setItem(53, createNavItem(Material.ARROW, "§aNext Page"));
        }

        // Actions
        inventory.setItem(48, createActionItem(Material.EMERALD_BLOCK, "§aUnlock All",
            List.of("§7Unlock all pets for this player"), "UNLOCKALL"));
        inventory.setItem(49, createActionItem(Material.BARRIER, "§cBack",
            List.of("§7Return to main menu"), "BACK"));
        inventory.setItem(50, createActionItem(Material.REDSTONE_BLOCK, "§cReset",
            List.of("§7Reset to default unlocks"), "RESET"));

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

    private ItemStack createPetTypeItem(PetType petType, boolean isUnlocked) {
        Material material = isUnlocked ? getMaterialForPetType(petType) : Material.BARRIER;
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        
        String displayName = (isUnlocked ? "§a✓ " : "§c✗ ") + petType.getColorCode() + petType.getDisplayName();
        meta.setDisplayName(displayName);
        
        List<String> lore = new ArrayList<>();
        lore.add("§7" + petType.getDescription());
        lore.add("");
        lore.add("§7Status: " + (isUnlocked ? "§aUnlocked" : "§cLocked"));
        lore.add("");
        if (isUnlocked) {
            lore.add("§cClick to lock this pet");
        } else {
            lore.add("§aClick to unlock this pet");
        }
        
        meta.setLore(lore);
        item.setItemMeta(meta);
        
        return item;
    }

    private Material getMaterialForPetType(PetType petType) {
        return switch (petType) {
            case WOLF -> Material.BONE;
            case CAT -> Material.SALMON;
            case PARROT -> Material.FEATHER;
            case HORSE -> Material.SADDLE;
            case DONKEY, MULE -> Material.CHEST;
            case LLAMA -> Material.LEAD;
            case FOX -> Material.SWEET_BERRIES;
            case PANDA -> Material.BAMBOO;
            case POLAR_BEAR -> Material.COD;
            case RABBIT -> Material.CARROT;
            case TURTLE -> Material.SEAGRASS;
            case AXOLOTL -> Material.TROPICAL_FISH;
            case FROG -> Material.SLIME_BALL;
            case CAMEL -> Material.SAND;
            case IRON_GOLEM -> Material.IRON_INGOT;
            case SNOW_GOLEM -> Material.SNOWBALL;
            case ALLAY -> Material.AMETHYST_SHARD;
            case BEE -> Material.HONEYCOMB;
            case CHICKEN -> Material.EGG;
            case COW -> Material.LEATHER;
            case PIG -> Material.PORKCHOP;
            case SHEEP -> Material.WHITE_WOOL;
            case GOAT -> Material.GOAT_HORN;
            case MOOSHROOM -> Material.RED_MUSHROOM;
            case STRIDER -> Material.WARPED_FUNGUS_ON_A_STICK;
            case VILLAGER -> Material.EMERALD;
            case WANDERING_TRADER -> Material.EMERALD_BLOCK;
        };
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

    public void handleClick(int slot) {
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
        if (slot == 48) { // Unlock All
            plugin.getUnlockManager().unlockAll(targetPlayerId);
            player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.success(
                "Unlocked all pets for §6" + targetPlayerName));
            updateGUI();
            return;
        }
        if (slot == 49) { // Back
            // Go back to player details or player list
            plugin.getGuiManager().openAdminPlayerDetailsMenu(player, targetPlayerId);
            return;
        }
        if (slot == 50) { // Reset
            plugin.getUnlockManager().resetUnlocks(targetPlayerId);
            player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.success(
                "Reset unlocks for §6" + targetPlayerName));
            updateGUI();
            return;
        }

        // Pet type items (slots 10-43)
        if (slot >= 10 && slot < 43) {
            List<PetType> allTypes = PetType.getAllTypes();
            int typeIndex = currentPage * TYPES_PER_PAGE + getTypeIndexFromSlot(slot);
            
            if (typeIndex >= 0 && typeIndex < allTypes.size()) {
                PetType petType = allTypes.get(typeIndex);
                Set<PetType> unlocked = plugin.getUnlockManager().getUnlockedPets(targetPlayerId);
                boolean isUnlocked = unlocked.contains(petType);
                
                if (isUnlocked) {
                    if (petType == com.sanamo.logixPets.models.PetType.WOLF) {
                        player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.error(
                            "Cannot lock the default pet (Wolf)!"));
                        return;
                    }
                    plugin.getUnlockManager().lockPet(targetPlayerId, petType);
                    player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.success(
                        "Locked §6" + petType.getDisplayName() + " §ffor §6" + targetPlayerName));
                } else {
                    plugin.getUnlockManager().unlockPet(targetPlayerId, petType);
                    player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.success(
                        "Unlocked §6" + petType.getDisplayName() + " §ffor §6" + targetPlayerName));
                }
                updateGUI();
            }
        }
    }

    private int getTypeIndexFromSlot(int slot) {
        int row = (slot / 9) - 1;
        int col = (slot % 9) - 1;
        if (row < 0 || row >= 4 || col < 0 || col >= 7) return -1;
        return row * 7 + col;
    }

    public Inventory getInventory() {
        return inventory;
    }
}

