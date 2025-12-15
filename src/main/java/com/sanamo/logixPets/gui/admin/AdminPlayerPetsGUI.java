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
 * Admin player pets editor GUI
 */
public class AdminPlayerPetsGUI {
    private final LogixPets plugin;
    private final Player player;
    private final UUID targetPlayerId;
    private Inventory inventory;
    private int currentPage = 0;
    private static final int PETS_PER_PAGE = 28;

    public AdminPlayerPetsGUI(LogixPets plugin, Player player, UUID targetPlayerId, int page) {
        this.plugin = plugin;
        this.player = player;
        this.targetPlayerId = targetPlayerId;
        this.currentPage = page;
        createInventory();
    }

    private void createInventory() {
        OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(targetPlayerId);
        String playerName = offlinePlayer.getName() != null ? offlinePlayer.getName() : "Unknown";
        String title = "§8---------- §6" + playerName + "'s Pets §8----------";
        inventory = Bukkit.createInventory(null, 54, title);
        updateGUI();
    }

    public void updateGUI() {
        inventory.clear();

        plugin.getPetManager().loadPlayerPets(targetPlayerId);
        List<PetData> pets = plugin.getPetManager().getPlayerPets(targetPlayerId);
        Pet activePet = plugin.getPetManager().getActivePet(targetPlayerId);
        UUID activePetId = activePet != null ? activePet.getPetId() : null;

        int startIndex = currentPage * PETS_PER_PAGE;
        int endIndex = Math.min(startIndex + PETS_PER_PAGE, pets.size());

        int slot = 10;
        for (int i = startIndex; i < endIndex; i++) {
            if (slot >= 43) break;

            PetData petData = pets.get(i);
            boolean isActive = petData.getPetId().equals(activePetId);
            inventory.setItem(slot, createPetItem(petData, isActive));

            slot++;
            if ((slot - 10) % 9 == 7) {
                slot += 2;
            }
        }

        // Navigation
        if (currentPage > 0) {
            inventory.setItem(45, createNavItem(Material.ARROW, "§aPrevious Page"));
        }
        if (endIndex < pets.size()) {
            inventory.setItem(53, createNavItem(Material.ARROW, "§aNext Page"));
        }

        // Actions
        inventory.setItem(48, createActionItem(Material.EMERALD, "§aCreate Pet",
            List.of("§7Create a new pet for this player"), "CREATE"));
        inventory.setItem(49, createActionItem(Material.BARRIER, "§cBack",
            List.of("§7Return to player details"), "BACK"));
        inventory.setItem(50, createActionItem(Material.BOOK, "§eInfo",
            List.of("§7View pet statistics"), "INFO"));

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

    private ItemStack createPetItem(PetData petData, boolean isActive) {
        Material material = getMaterialForPetType(petData.getPetType());
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        
        String displayName = (isActive ? "§a● " : "§7") + petData.getCustomColor() + petData.getCustomName();
        meta.setDisplayName(displayName);
        
        List<String> lore = new ArrayList<>();
        lore.add("§7Type: " + petData.getPetType().getColorCode() + petData.getPetType().getDisplayName());
        lore.add("§7Level: §6" + petData.getLevel());
        lore.add("§7Health: §c" + String.format("%.1f", petData.getCurrentHealth()) + " / " + String.format("%.1f", petData.getMaxHealth()));
        lore.add("§7Size: §b" + String.format("%.1f", petData.getSize()) + "x");
        lore.add("");
        if (isActive) {
            lore.add("§a✓ Currently Active");
        }
        lore.add("§eClick to edit this pet");
        lore.add("§7Right-click to delete");
        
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
        if (slot == 48) { // Create Pet
            plugin.getGuiManager().openAdminCreatePetMenu(player, targetPlayerId);
            return;
        }
        if (slot == 49) { // Back
            plugin.getGuiManager().openAdminPlayerDetailsMenu(player, targetPlayerId);
            return;
        }
        if (slot == 50) { // Info
            plugin.getPetManager().loadPlayerPets(targetPlayerId);
            List<PetData> pets = plugin.getPetManager().getPlayerPets(targetPlayerId);
            player.sendMessage("§6=== Pet Statistics ===");
            player.sendMessage("§7Total Pets: §f" + pets.size());
            updateGUI();
            return;
        }

        // Pet items (slots 10-43)
        if (slot >= 10 && slot < 43) {
            plugin.getPetManager().loadPlayerPets(targetPlayerId);
            List<PetData> pets = plugin.getPetManager().getPlayerPets(targetPlayerId);
            int petIndex = currentPage * PETS_PER_PAGE + getPetIndexFromSlot(slot);
            
            if (petIndex >= 0 && petIndex < pets.size()) {
                PetData petData = pets.get(petIndex);
                
                if (isRightClick) {
                    // Delete pet
                    plugin.getPetManager().removePet(targetPlayerId, petData.getPetId());
                    player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.success(
                        "Deleted pet: §6" + petData.getCustomName()));
                    updateGUI();
                } else {
                    // Edit pet
                    plugin.getGuiManager().openAdminPetEditorMenu(player, targetPlayerId, petData);
                }
            }
        }
    }

    private int getPetIndexFromSlot(int slot) {
        int row = (slot / 9) - 1;
        int col = (slot % 9) - 1;
        if (row < 0 || row >= 4 || col < 0 || col >= 7) return -1;
        return row * 7 + col;
    }

    public Inventory getInventory() {
        return inventory;
    }
}

