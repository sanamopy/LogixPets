package com.sanamo.logixPets.gui;

import com.sanamo.logixPets.LogixPets;
import com.sanamo.logixPets.models.Pet;
import com.sanamo.logixPets.models.PetData;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * GUI for managing individual pet options
 */
public class PetOptionsGUI {
    private final LogixPets plugin;
    private final Player player;
    private final PetData petData;
    private Inventory inventory;

    public PetOptionsGUI(LogixPets plugin, Player player, PetData petData) {
        this.plugin = plugin;
        this.player = player;
        this.petData = petData;
        createInventory();
    }

    private void createInventory() {
        String title = "§8---------- §6" + petData.getCustomName() + " §8----------";
        inventory = Bukkit.createInventory(null, 54, title);
        updateGUI();
    }

    private void updateGUI() {
        inventory.clear();

        // Pet info item
        inventory.setItem(4, createPetInfoItem());

        // Action buttons
        inventory.setItem(19, createActionItem(Material.NAME_TAG, "§aRename Pet", 
            List.of("§7Click to rename your pet", "§7Current name: §f" + petData.getCustomName()), "RENAME"));
        
        // Only show sit/stand button if pet type can sit
        if (petData.getPetType().canSit()) {
            inventory.setItem(20, createActionItem(petData.isSitting() ? Material.RED_BED : Material.GREEN_BED, 
                petData.isSitting() ? "§aMake Pet Stand" : "§aMake Pet Sit",
                List.of("§7Click to toggle sitting"), "SIT"));
        }
        
        inventory.setItem(21, createActionItem(petData.isFollowing() ? Material.LEAD : Material.STRING,
            petData.isFollowing() ? "§cStop Following" : "§aStart Following",
            List.of("§7Click to toggle following"), "FOLLOW"));
        
        inventory.setItem(22, createActionItem(Material.ENDER_PEARL, "§aTeleport Pet",
            List.of("§7Teleport your pet to you"), "TELEPORT"));
        
        inventory.setItem(23, createActionItem(Material.RED_DYE, "§dChange Color",
            List.of("§7Click to change pet color"), "COLOR"));
        
        // Combat toggle
        Material combatMaterial = petData.isAllowCombat() ? Material.IRON_SWORD : Material.WOODEN_SWORD;
        String combatStatus = petData.isAllowCombat() ? "§aEnabled" : "§cDisabled";
        inventory.setItem(25, createActionItem(combatMaterial, "§6Combat Mode: " + combatStatus,
            List.of("§7Toggle if pet should help in combat", "§7Current: " + combatStatus), "COMBAT"));
        
        // Ride button (if enabled in config and pet is rideable)
        if (plugin.getConfigManager().allowPetRiding() && isRideable(petData.getPetType())) {
            Material rideMaterial = getRideMaterial(petData.getPetType());
            inventory.setItem(26, createActionItem(rideMaterial, "§bRide Pet",
                List.of("§7Right-click your pet to ride it", "§7(You may need a saddle for some pets)"), "RIDE"));
        }

        // Delete button (red)
        inventory.setItem(40, createActionItem(Material.LAVA_BUCKET, "§c§lDELETE PET",
            List.of("§c§lWARNING: This cannot be undone!"), "DELETE"));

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
        
        // Back button - set after border to ensure it's visible
        inventory.setItem(49, createActionItem(Material.BARRIER, "§cBack to Main Menu", 
            List.of("§7Return to pet list"), "BACK"));
    }

    private ItemStack createPetInfoItem() {
        Material material = getMaterialForPetType(petData.getPetType());
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        
        meta.setDisplayName(petData.getCustomColor() + petData.getCustomName());
        
        List<String> lore = new ArrayList<>();
        lore.add("§7Type: " + petData.getPetType().getColorCode() + petData.getPetType().getDisplayName());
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
        lore.add("§7Status: " + (petData.isSitting() ? "§7Sitting" : "§aActive"));
        lore.add("§7Following: " + (petData.isFollowing() ? "§aYes" : "§cNo"));
        
        meta.setLore(lore);
        item.setItemMeta(meta);
        
        return item;
    }

    private boolean isRideable(com.sanamo.logixPets.models.PetType petType) {
        return petType == com.sanamo.logixPets.models.PetType.HORSE || 
               petType == com.sanamo.logixPets.models.PetType.DONKEY || 
               petType == com.sanamo.logixPets.models.PetType.MULE || 
               petType == com.sanamo.logixPets.models.PetType.LLAMA ||
               petType == com.sanamo.logixPets.models.PetType.PIG || 
               petType == com.sanamo.logixPets.models.PetType.STRIDER ||
               petType == com.sanamo.logixPets.models.PetType.CAMEL;
    }
    
    private Material getRideMaterial(com.sanamo.logixPets.models.PetType petType) {
        return switch (petType) {
            case HORSE, DONKEY, MULE -> Material.SADDLE;
            case STRIDER -> Material.WARPED_FUNGUS_ON_A_STICK;
            case PIG -> Material.CARROT_ON_A_STICK;
            case LLAMA, CAMEL -> Material.SADDLE;
            default -> Material.SADDLE;
        };
    }
    
    private Material getMaterialForPetType(com.sanamo.logixPets.models.PetType petType) {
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
        if (player.getOpenInventory() != null && player.getOpenInventory().getTopInventory() != null) {
            this.inventory = player.getOpenInventory().getTopInventory();
            String title = player.getOpenInventory().getTitle();
            plugin.getLogger().fine("PetOptionsGUI opened - Title: " + title);
        }
    }

    public void handleClick(int slot) {
        plugin.getLogger().fine("PetOptionsGUI.handleClick called - Slot: " + slot);
        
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

        switch (slot) {
            case 19 -> { // Rename
                player.closeInventory();
                int maxLength = plugin.getConfigManager().getMaxPetNameLength();
                player.sendMessage(plugin.getConfigManager().getPrefix() + 
                    "§7Please type the new name for your pet in chat (max §6" + maxLength + " §7characters, or 'cancel' to cancel):");
                plugin.getGuiManager().setRenamingPet(player, petData);
            }
            case 20 -> { // Sit/Stand (only if pet can sit)
                if (!petData.getPetType().canSit()) {
                    return; // Should not happen, but safety check
                }
                petData.setSitting(!petData.isSitting());
                Pet activePet = plugin.getPetManager().getActivePet(player);
                if (activePet != null && activePet.getPetId().equals(petData.getPetId())) {
                    activePet.toggleSit();
                }
                plugin.getDataManager().savePetData(petData);
                player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.success(
                    petData.isSitting() ? "Your pet is now sitting." : "Your pet is now standing."));
                updateGUI(); // Refresh menu
            }
            case 21 -> { // Follow
                petData.setFollowing(!petData.isFollowing());
                Pet activePet = plugin.getPetManager().getActivePet(player);
                if (activePet != null && activePet.getPetId().equals(petData.getPetId())) {
                    if (petData.isFollowing()) {
                        activePet.startFollowing();
                    } else {
                        activePet.stopFollowing();
                    }
                }
                plugin.getDataManager().savePetData(petData);
                player.sendMessage(plugin.getConfigManager().getPrefix() + 
                    (petData.isFollowing() ? "§aPet will now follow you" : "§cPet will no longer follow you"));
                updateGUI(); // Refresh menu
            }
            case 22 -> { // Teleport
                Pet activePet = plugin.getPetManager().getActivePet(player);
                if (activePet != null && activePet.getPetId().equals(petData.getPetId())) {
                    activePet.teleportToOwner();
                    player.sendMessage(plugin.getConfigManager().getMessage("pet-teleported"));
                } else {
                    player.sendMessage(plugin.getConfigManager().getPrefix() + 
                        "§cYour pet is not currently spawned!");
                }
                updateGUI(); // Refresh menu
            }
            case 23 -> { // Color
                plugin.getGuiManager().openColorSelector(player, petData);
            }
            case 25 -> { // Combat Toggle
                petData.setAllowCombat(!petData.isAllowCombat());
                plugin.getDataManager().savePetData(petData);
                player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.success(
                    petData.isAllowCombat() ? "§aPet combat enabled." : "§cPet combat disabled."));
                updateGUI();
            }
            case 26 -> { // Ride (info only - actual riding is done by right-clicking pet)
                player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.info(
                    "§7Right-click your pet in the world to ride it!"));
            }
            case 40 -> { // Delete
                plugin.getPetManager().removePet(player.getUniqueId(), petData.getPetId());
                player.sendMessage(plugin.getConfigManager().getMessage("pet-deleted", "name", petData.getCustomName()));
                player.closeInventory();
                plugin.getGuiManager().openMainMenu(player);
            }
            case 49 -> { // Back
                player.closeInventory();
                // Wait a tick to ensure inventory closes, then open main menu
                Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    plugin.getGuiManager().openMainMenu(player);
                }, 1L);
            }
        }
    }

    public Inventory getInventory() {
        return inventory;
    }

    public PetData getPetData() {
        return petData;
    }
}

