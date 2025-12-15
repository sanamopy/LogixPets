package com.sanamo.logixPets.gui;

import com.sanamo.logixPets.LogixPets;
import com.sanamo.logixPets.models.PetData;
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

/**
 * GUI for selecting pet type when creating a new pet
 */
public class PetTypeSelectorGUI {
    private final LogixPets plugin;
    private final Player player;
    private Inventory inventory;
    private int currentPage = 0;
    private static final int TYPES_PER_PAGE = 28;

    public PetTypeSelectorGUI(LogixPets plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
        createInventory();
    }

    /**
     * Creates the inventory GUI
     */
    private void createInventory() {
        String title = "§8---------- §6Select Pet Type §8----------";
        inventory = Bukkit.createInventory(null, 54, title);
        updateGUI();
    }

    /**
     * Updates the GUI
     */
    public void updateGUI() {
        inventory.clear();
        
        List<PetType> allTypes = PetType.getAllTypes();
        Set<PetType> unlockedTypes = plugin.getUnlockManager().getUnlockedPets(player.getUniqueId());
        List<com.sanamo.logixPets.models.PetData> ownedPets = plugin.getPetManager().getPlayerPets(player);
        
        int startIndex = currentPage * TYPES_PER_PAGE;
        int endIndex = Math.min(startIndex + TYPES_PER_PAGE, allTypes.size());
        
        int slot = 10;
        for (int i = startIndex; i < endIndex; i++) {
            if (slot >= 43) break;
            
            PetType petType = allTypes.get(i);
            boolean isUnlocked = unlockedTypes.contains(petType);
            boolean isOwned = ownedPets.stream().anyMatch(p -> p.getPetType() == petType);
            ItemStack item = createPetTypeItem(petType, isUnlocked, isOwned);
            inventory.setItem(slot, item);
            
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

        // Back button
        inventory.setItem(49, createNavItem(Material.BARRIER, "§cBack to Main Menu"));

        // Border - draw first, but skip slots where items are placed
        ItemStack border = createBorderItem();
        for (int i = 0; i < 9; i++) {
            // Top row
            if (i != 0 && i != 8) { // Skip corners that might have items
                inventory.setItem(i, border);
            }
            // Bottom row - skip navigation and back button slots
            if (i + 45 != 45 && i + 45 != 49 && i + 45 != 53) {
                inventory.setItem(i + 45, border);
            }
        }
        for (int i = 0; i < 6; i++) {
            // Left and right borders
            int leftSlot = i * 9;
            int rightSlot = i * 9 + 8;
            // Only set border if slot is empty or not in content area
            if (inventory.getItem(leftSlot) == null || inventory.getItem(leftSlot).getType() == Material.AIR) {
                inventory.setItem(leftSlot, border);
            }
            if (inventory.getItem(rightSlot) == null || inventory.getItem(rightSlot).getType() == Material.AIR) {
                inventory.setItem(rightSlot, border);
            }
        }
        
        // Fill any remaining empty slots with border to prevent barrier blocks
        for (int i = 0; i < inventory.getSize(); i++) {
            ItemStack currentItem = inventory.getItem(i);
            if (currentItem == null || currentItem.getType() == Material.AIR || 
                (currentItem.getType() == Material.BARRIER && 
                 (currentItem.getItemMeta() == null || currentItem.getItemMeta().getDisplayName() == null || 
                  currentItem.getItemMeta().getDisplayName().isEmpty()))) {
                // Only fill if it's not in the content area (slots 10-43)
                if (i < 10 || i >= 43 || (i % 9 == 0 || i % 9 == 8)) {
                    inventory.setItem(i, border);
                }
            }
        }
    }

    /**
     * Creates item for pet type
     */
    private ItemStack createPetTypeItem(PetType petType, boolean isUnlocked, boolean isOwned) {
        Material material = getMaterialForPetType(petType);
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        
        String displayName = petType.getColorCode() + petType.getDisplayName();
        if (!isUnlocked) {
            displayName = "§8§m" + displayName + " §c[LOCKED]";
            item.setType(Material.BARRIER);
            meta.setDisplayName(displayName);
        } else if (isOwned) {
            displayName = "§7§m" + displayName + " §8[OWNED]";
            item.setType(Material.GRAY_DYE);
            meta.setDisplayName(displayName);
        } else {
            meta.setDisplayName(displayName);
        }
        
        List<String> lore = new ArrayList<>();
        lore.add("§7" + petType.getDescription());
        lore.add("");
        lore.add("§7Entity: §f" + petType.getEntityType().name());
        lore.add("§7Can Sit: " + (petType.canSit() ? "§aYes" : "§cNo"));
        lore.add("");
        
        if (!isUnlocked) {
            lore.add("§c§lLOCKED");
            lore.add("§7Contact an admin to unlock this pet!");
        } else if (isOwned) {
            lore.add("§8§lALREADY OWNED");
            lore.add("§7You can only have one pet of each type!");
        } else {
            lore.add("§aClick to create this pet!");
        }
        
        meta.setLore(lore);
        item.setItemMeta(meta);
        
        return item;
    }

    /**
     * Gets material for pet type
     */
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
        if (player.getOpenInventory() != null && player.getOpenInventory().getTopInventory() != null) {
            this.inventory = player.getOpenInventory().getTopInventory();
        }
    }

    public void handleClick(int slot, boolean isRightClick) {
        plugin.getLogger().fine("PetTypeSelectorGUI.handleClick called - Slot: " + slot);
        
        if (slot < 0 || slot >= inventory.getSize()) {
            plugin.getLogger().fine("Invalid slot: " + slot + " for inventory size: " + inventory.getSize());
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
        
        plugin.getLogger().fine("Processing click on item: " + item.getType() + " at slot: " + slot);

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

        if (slot == 49) { // Back
            player.closeInventory();
            // Wait a tick to ensure inventory closes, then open main menu
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                plugin.getGuiManager().openMainMenu(player);
            }, 1L);
            return;
        }

        // Pet type selection
        if (slot >= 10 && slot < 43) {
            List<PetType> allTypes = PetType.getAllTypes();
            int typeIndex = currentPage * TYPES_PER_PAGE + getTypeIndexFromSlot(slot);
            
            if (typeIndex >= 0 && typeIndex < allTypes.size()) {
                PetType selectedType = allTypes.get(typeIndex);
                
                // Check if unlocked
                if (!plugin.getUnlockManager().hasUnlocked(player.getUniqueId(), selectedType)) {
                    player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.error(
                        "You haven't unlocked this pet type!"));
                    return;
                }
                
                // Check if player already has this pet type
                if (plugin.getPetManager().hasPetOfType(player.getUniqueId(), selectedType)) {
                    player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.error(
                        "You already own a §6" + selectedType.getDisplayName() + " §fpet! You can only have one of each type."));
                    return;
                }
                
                // Check max pets (effective limit: min of unlocked count and config limit)
                int currentPets = plugin.getPetManager().getPlayerPets(player).size();
                int effectiveLimit = plugin.getPetManager().getEffectivePetLimit(player.getUniqueId());
                if (currentPets >= effectiveLimit) {
                    player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.error(
                        "§cYou have reached your pet limit! (§6" + currentPets + "/" + effectiveLimit + "§c)"));
                    player.closeInventory();
                    return;
                }
                
                // Create pet
                PetData createdPet = plugin.getPetManager().createPet(player, selectedType);
                if (createdPet != null) {
                    player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.success(
                        "You have created a new pet: §6" + selectedType.getDisplayName()));
                    player.closeInventory();
                    plugin.getGuiManager().openMainMenu(player);
                } else {
                    player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.error(
                        "Failed to create pet. You may already own this pet type."));
                }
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

