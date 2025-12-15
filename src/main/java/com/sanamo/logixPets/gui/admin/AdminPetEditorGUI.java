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

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Admin pet editor GUI - allows admins to edit other players' pets including XP
 */
public class AdminPetEditorGUI {
    private final LogixPets plugin;
    private final Player player;
    private final UUID targetPlayerId;
    private final PetData petData;
    private Inventory inventory;

    public AdminPetEditorGUI(LogixPets plugin, Player player, UUID targetPlayerId, PetData petData) {
        this.plugin = plugin;
        this.player = player;
        this.targetPlayerId = targetPlayerId;
        this.petData = petData;
        createInventory();
    }

    private void createInventory() {
        String title = "§8---------- §6" + petData.getCustomName() + " §8(Admin) §8----------";
        inventory = Bukkit.createInventory(null, 54, title);
        updateGUI();
    }

    private void updateGUI() {
        inventory.clear();

        // Pet info item
        inventory.setItem(4, createPetInfoItem());

        // Action buttons
        inventory.setItem(19, createActionItem(Material.NAME_TAG, "§aRename Pet", 
            List.of("§7Click to rename this pet", "§7Current name: §f" + petData.getCustomName()), "RENAME"));
        
        inventory.setItem(20, createActionItem(petData.isSitting() ? Material.RED_BED : Material.GREEN_BED, 
            petData.isSitting() ? "§aMake Pet Stand" : "§aMake Pet Sit",
            List.of("§7Click to toggle sitting"), "SIT"));
        
        inventory.setItem(21, createActionItem(petData.isFollowing() ? Material.LEAD : Material.STRING,
            petData.isFollowing() ? "§cStop Following" : "§aStart Following",
            List.of("§7Click to toggle following"), "FOLLOW"));
        
        inventory.setItem(22, createActionItem(Material.ENDER_PEARL, "§aTeleport Pet",
            List.of("§7Teleport pet to owner"), "TELEPORT"));
        
        inventory.setItem(23, createActionItem(Material.RED_DYE, "§dChange Color",
            List.of("§7Click to change pet color"), "COLOR"));
        
        // XP Management (Admin only)
        inventory.setItem(25, createActionItem(Material.EXPERIENCE_BOTTLE, "§bManage Experience",
            List.of("§7Current XP: §e" + String.format("%.1f", petData.getExperience()),
                    "§7XP to next level: §e" + String.format("%.1f", petData.getExperienceForNextLevel()),
                    "§7Level: §6" + petData.getLevel()),
            "XP"));

        // Delete button (red)
        inventory.setItem(40, createActionItem(Material.LAVA_BUCKET, "§c§lDELETE PET",
            List.of("§c§lWARNING: This cannot be undone!"), "DELETE"));

        // Back button
        inventory.setItem(49, createActionItem(Material.BARRIER, "§cBack to Pet List", 
            List.of("§7Return to player's pets"), "BACK"));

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

    private ItemStack createPetInfoItem() {
        Material material = getMaterialForPetType(petData.getPetType());
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        
        OfflinePlayer owner = Bukkit.getOfflinePlayer(targetPlayerId);
        String ownerName = owner.getName() != null ? owner.getName() : "Unknown";
        
        meta.setDisplayName(petData.getCustomColor() + petData.getCustomName());
        
        List<String> lore = new ArrayList<>();
        lore.add("§7Owner: §f" + ownerName);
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
    }

    public void handleClick(int slot) {
        if (slot < 0 || slot >= inventory.getSize()) return;
        
        ItemStack item = inventory.getItem(slot);
        if (item == null || item.getType() == Material.GRAY_STAINED_GLASS_PANE) return;

        switch (slot) {
            case 19 -> { // Rename
                player.closeInventory();
                player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.info(
                    "Please type the new name for this pet in chat (or 'cancel' to cancel):"));
                plugin.getGuiManager().setRenamingPet(player, petData);
            }
            case 20 -> { // Sit/Stand
                petData.setSitting(!petData.isSitting());
                Pet activePet = plugin.getPetManager().getActivePet(targetPlayerId);
                if (activePet != null && activePet.getPetId().equals(petData.getPetId())) {
                    activePet.toggleSit();
                }
                plugin.getDataManager().savePetData(petData);
                player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.success(
                    petData.isSitting() ? "Pet is now sitting." : "Pet is now standing."));
                updateGUI();
            }
            case 21 -> { // Follow
                petData.setFollowing(!petData.isFollowing());
                Pet activePet = plugin.getPetManager().getActivePet(targetPlayerId);
                if (activePet != null && activePet.getPetId().equals(petData.getPetId())) {
                    if (petData.isFollowing()) {
                        activePet.startFollowing();
                    } else {
                        activePet.stopFollowing();
                    }
                }
                plugin.getDataManager().savePetData(petData);
                player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.success(
                    petData.isFollowing() ? "Pet is now following." : "Pet stopped following."));
                updateGUI();
            }
            case 22 -> { // Teleport
                Pet activePet = plugin.getPetManager().getActivePet(targetPlayerId);
                if (activePet != null && activePet.getPetId().equals(petData.getPetId())) {
                    activePet.teleportToOwner();
                    player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.success("Pet teleported to owner."));
                } else {
                    player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.error("Pet is not currently active."));
                }
            }
            case 23 -> { // Color
                player.closeInventory();
                // Wait a tick, then open color selector
                Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    plugin.getGuiManager().openColorSelector(player, petData);
                }, 1L);
            }
            case 25 -> { // XP Management
                player.closeInventory();
                player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.info(
                    "Please enter the amount of experience to add (use negative to remove):"));
                player.sendMessage("§7Current XP: §e" + String.format("%.1f", petData.getExperience()));
                player.sendMessage("§7Type 'cancel' to cancel");
                plugin.getGuiManager().setAddingXP(player, petData);
            }
            case 40 -> { // Delete
                plugin.getPetManager().removePet(targetPlayerId, petData.getPetId());
                player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.success(
                    "Deleted pet: §6" + petData.getCustomName()));
                player.closeInventory();
                plugin.getGuiManager().openAdminPlayerPetsMenu(player, targetPlayerId, 0);
            }
            case 49 -> { // Back
                plugin.getGuiManager().openAdminPlayerPetsMenu(player, targetPlayerId, 0);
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

