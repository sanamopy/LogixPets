package com.sanamo.logixPets.gui;

import com.sanamo.logixPets.LogixPets;
import com.sanamo.logixPets.models.Pet;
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
import java.util.UUID;

/**
 * Beautiful GUI for managing pets
 */
public class PetGUI {
    private final LogixPets plugin;
    private final Player player;
    private Inventory inventory;
    private int currentPage = 0;
    private static final int PETS_PER_PAGE = 28;

    public PetGUI(LogixPets plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
        createInventory();
    }

    /**
     * Creates the inventory GUI
     */
    private void createInventory() {
        String title = "§8---------- §6LogixPets §8----------";
        int size = plugin.getConfigManager().getGuiSize();
        inventory = Bukkit.createInventory(null, size, title);
        updateGUI();
    }

    /**
     * Updates the GUI with current pet data
     */
    public void updateGUI() {
        inventory.clear();
        
        List<PetData> pets = plugin.getPetManager().getPlayerPets(player);
        List<Pet> activePets = plugin.getPetManager().getActivePets(player);
        java.util.Set<UUID> activePetIds = new java.util.HashSet<>();
        for (Pet activePet : activePets) {
            activePetIds.add(activePet.getPetId());
        }

        int startIndex = 0;
        int endIndex = 0;

        // If no pets, show a message
        if (pets.isEmpty()) {
            ItemStack noPetsItem = new ItemStack(Material.BARRIER);
            ItemMeta noPetsMeta = noPetsItem.getItemMeta();
            noPetsMeta.setDisplayName("§cNo Pets Yet!");
            noPetsMeta.setLore(List.of(
                "§7You don't have any pets yet.",
                "§7Click the §aCreate New Pet §7button below",
                "§7to get started!"
            ));
            noPetsItem.setItemMeta(noPetsMeta);
            inventory.setItem(22, noPetsItem); // Center of the GUI
        } else {
            // Add pet items
            startIndex = currentPage * PETS_PER_PAGE;
            endIndex = Math.min(startIndex + PETS_PER_PAGE, pets.size());
            
            int slot = 10; // Start at row 2, column 2
            for (int i = startIndex; i < endIndex; i++) {
                if (slot >= 43) break; // Don't go into bottom row
                
                PetData petData = pets.get(i);
                ItemStack petItem = createPetItem(petData, activePetIds.contains(petData.getPetId()));
                inventory.setItem(slot, petItem);
                
                slot++;
                if ((slot - 10) % 9 == 7) { // Skip to next row (avoid border)
                    slot += 2;
                }
            }
        }

        // Add navigation buttons
        if (currentPage > 0) {
            inventory.setItem(45, createNavigationItem(Material.ARROW, "§aPrevious Page", "§7Go to previous page"));
        }
        
        if (!pets.isEmpty() && endIndex < pets.size()) {
            inventory.setItem(53, createNavigationItem(Material.ARROW, "§aNext Page", "§7Go to next page"));
        }

        // Add decorative border FIRST (so buttons can overwrite where needed)
        ItemStack border = createBorderItem();
        for (int i = 0; i < 9; i++) {
            inventory.setItem(i, border); // Top row
        }
        // Bottom row - but skip slots 48, 49, 50 where buttons go
        for (int i = 0; i < 9; i++) {
            int slot = i + 45;
            if (slot != 48 && slot != 49 && slot != 50) {
                inventory.setItem(slot, border);
            }
        }
        for (int i = 0; i < 6; i++) {
            inventory.setItem(i * 9, border); // Left column
            inventory.setItem(i * 9 + 8, border); // Right column
        }

        // Add action buttons (always show these) - AFTER border so they overwrite
        ItemStack createButton = createActionItem(Material.EMERALD, "§aCreate New Pet", "§7Click to create a new pet", "CREATE");
        ItemStack closeButton = createActionItem(Material.BARRIER, "§cClose Menu", "§7Click to close this menu", "CLOSE");
        ItemStack infoButton = createActionItem(Material.BOOK, "§ePet Information", 
            "§7You have §6" + pets.size() + " §7pet" + (pets.size() != 1 ? "s" : ""), "INFO");
        
        inventory.setItem(48, createButton);
        inventory.setItem(49, closeButton);
        inventory.setItem(50, infoButton);
    }

    /**
     * Creates an item representing a pet
     */
    private ItemStack createPetItem(PetData petData, boolean isActive) {
        PetType petType = petData.getPetType();
        Material material = getMaterialForPetType(petType);
        
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        
        String displayName = (isActive ? "§a● " : "§7") + petData.getCustomColor() + petData.getCustomName();
        meta.setDisplayName(displayName);
        
        List<String> lore = new ArrayList<>();
        lore.add("§7Type: " + petType.getColorCode() + petType.getDisplayName());
        lore.add("§7Level: §6" + petData.getLevel());
        lore.add("§7Experience: §e" + String.format("%.1f", petData.getExperience()) + " / " + 
                 String.format("%.1f", petData.getExperienceForNextLevel()));
        
        // Show health - if pet is regenerating (on cooldown), show as 0/{max}
        if (!petData.canRespawn()) {
            lore.add("§7Health: §c0.0 / " + String.format("%.1f", petData.getMaxHealth()));
        } else {
            lore.add("§7Health: §c" + String.format("%.1f", petData.getCurrentHealth()) + " / " + 
                     String.format("%.1f", petData.getMaxHealth()));
        }
        
        // Show cooldown if pet cannot respawn
        if (!petData.canRespawn()) {
            long remaining = (petData.getDeathCooldownUntil() - System.currentTimeMillis()) / 1000;
            long minutes = remaining / 60;
            long seconds = remaining % 60;
            lore.add("");
            lore.add("§c§lCannot Respawn!");
            lore.add("§7Time remaining: §c" + minutes + "m " + seconds + "s");
        }
        
        lore.add("");
        
        if (isActive) {
            lore.add("§a✓ Currently Active");
        } else {
            lore.add("§7Click to spawn this pet");
        }
        
        lore.add("§7Right-click for options");
        
        meta.setLore(lore);
        item.setItemMeta(meta);
        
        return item;
    }

    /**
     * Gets material for pet type (for GUI display)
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

    /**
     * Creates a navigation item
     */
    private ItemStack createNavigationItem(Material material, String name, String lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(List.of(lore));
        item.setItemMeta(meta);
        return item;
    }

    /**
     * Creates an action item
     */
    private ItemStack createActionItem(Material material, String name, String lore, String action) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(List.of(lore));
        item.setItemMeta(meta);
        return item;
    }

    /**
     * Creates a border item
     */
    private ItemStack createBorderItem() {
        ItemStack item = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(" ");
        item.setItemMeta(meta);
        return item;
    }

    /**
     * Opens the GUI for the player
     */
    public void open() {
        if (inventory == null) {
            plugin.getLogger().severe("Inventory is null for player: " + player.getName());
            return;
        }
        
        // Ensure GUI is updated before opening
        updateGUI();
        
        player.openInventory(inventory);
        // Update inventory reference to match what was actually opened
        if (player.getOpenInventory() != null && player.getOpenInventory().getTopInventory() != null) {
            this.inventory = player.getOpenInventory().getTopInventory();
        }
        plugin.getLogger().fine("Opened inventory for " + player.getName() + " with " + inventory.getSize() + " slots");
    }

    /**
     * Handles click events
     */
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

        // Action buttons
        if (slot == 48) { // Create pet
            player.closeInventory();
            plugin.getGuiManager().openPetTypeSelector(player);
            return;
        }
        
        if (slot == 49) { // Close
            player.closeInventory();
            return;
        }
        
        if (slot == 50) { // Info
            player.sendMessage(plugin.getConfigManager().getPrefix() + 
                "§7You have §6" + plugin.getPetManager().getPlayerPets(player).size() + " §7pets.");
            updateGUI(); // Refresh menu instead of closing
            return;
        }

        // Pet selection (slots 10-43)
        if (slot >= 10 && slot < 43) {
            List<PetData> pets = plugin.getPetManager().getPlayerPets(player);
            int petIndex = currentPage * PETS_PER_PAGE + getPetIndexFromSlot(slot);
            
            if (petIndex >= 0 && petIndex < pets.size()) {
                PetData petData = pets.get(petIndex);
                
                if (isRightClick) {
                    // Open pet options menu
                    player.closeInventory();
                    plugin.getGuiManager().openPetOptionsMenu(player, petData);
                } else {
                    // Spawn/despawn pet
                    if (plugin.getPetManager().isPetActive(player.getUniqueId(), petData.getPetId())) {
                        // Pet is active, despawn it
                        plugin.getPetManager().despawnPet(player, petData);
                        player.sendMessage(plugin.getConfigManager().getMessage("pet-despawned"));
                    } else {
                        // Pet is not active, spawn it
                        if (plugin.getPetManager().spawnPet(player, petData)) {
                            player.sendMessage(plugin.getConfigManager().getMessage("pet-spawned"));
                        }
                    }
                    updateGUI(); // Refresh menu instead of closing
                }
            }
        }
    }

    /**
     * Gets pet index from slot number
     */
    private int getPetIndexFromSlot(int slot) {
        int row = (slot / 9) - 1; // Row 0-3
        int col = (slot % 9) - 1; // Col 0-7
        
        if (row < 0 || row >= 4 || col < 0 || col >= 7) return -1;
        
        return row * 7 + col;
    }

    public Inventory getInventory() {
        return inventory;
    }
}

