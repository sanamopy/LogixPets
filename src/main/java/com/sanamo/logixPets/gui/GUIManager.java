package com.sanamo.logixPets.gui;

import com.sanamo.logixPets.LogixPets;
import com.sanamo.logixPets.models.Pet;
import com.sanamo.logixPets.models.PetData;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Manages all GUI interactions
 */
public class GUIManager {
    private final LogixPets plugin;
    private final Map<UUID, PetData> renamingPets = new HashMap<>();
    private final Map<UUID, PetData> addingXPPets = new HashMap<>();
    private final Map<UUID, PetGUI> openMainMenus = new HashMap<>();
    private final Map<UUID, PetTypeSelectorGUI> openTypeSelectors = new HashMap<>();
    private final Map<UUID, PetOptionsGUI> openOptionsMenus = new HashMap<>();
    private final Map<UUID, PetData> colorSelectingPets = new HashMap<>();
    private final Map<UUID, String> currentOpenGUITitle = new HashMap<>(); // Track current GUI by title
    private final Map<UUID, com.sanamo.logixPets.gui.admin.AdminMainGUI> openAdminMenus = new HashMap<>();
    private final Map<UUID, com.sanamo.logixPets.gui.admin.AdminConfigGUI> openAdminConfigMenus = new HashMap<>();
    private final Map<UUID, com.sanamo.logixPets.gui.admin.AdminPlayerListGUI> openAdminPlayerListMenus = new HashMap<>();
    private final Map<UUID, com.sanamo.logixPets.gui.admin.AdminUnlockGUI> openAdminUnlockMenus = new HashMap<>();
    private final Map<UUID, com.sanamo.logixPets.gui.admin.AdminPlayerDetailsGUI> openAdminPlayerDetailsMenus = new HashMap<>();
    private final Map<UUID, com.sanamo.logixPets.gui.admin.AdminPlayerPetsGUI> openAdminPlayerPetsMenus = new HashMap<>();
    private final Map<UUID, com.sanamo.logixPets.gui.admin.AdminPetEditorGUI> openAdminPetEditorMenus = new HashMap<>();
    private final Map<UUID, String> editingConfig = new HashMap<>();
    private final Map<UUID, Object> editingConfigValue = new HashMap<>();

    public GUIManager(LogixPets plugin) {
        this.plugin = plugin;
    }

    /**
     * Opens the main pet menu
     */
    public void openMainMenu(Player player) {
        try {
            // Close current inventory first to ensure clean state
            if (player.getOpenInventory() != null && 
                player.getOpenInventory().getTopInventory() != null) {
                player.closeInventory();
                // Wait a tick for inventory to close
                Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    openMainMenuInternal(player);
                }, 1L);
            } else {
                openMainMenuInternal(player);
            }
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to open pet GUI for " + player.getName() + ": " + e.getMessage());
            e.printStackTrace();
            player.sendMessage(plugin.getConfigManager().getPrefix() + "§cFailed to open pet menu! Check console for errors.");
        }
    }
    
    private void openMainMenuInternal(Player player) {
        // Clear other GUI references
        openTypeSelectors.remove(player.getUniqueId());
        openOptionsMenus.remove(player.getUniqueId());
        colorSelectingPets.remove(player.getUniqueId());
        
        PetGUI gui = new PetGUI(plugin, player);
        openMainMenus.put(player.getUniqueId(), gui);
        gui.open();
        currentOpenGUITitle.put(player.getUniqueId(), "LogixPets");
        plugin.getLogger().fine("Opened pet GUI for player: " + player.getName());
    }

    /**
     * Opens the pet type selector
     */
    public void openPetTypeSelector(Player player) {
        // Clear other GUI references
        openMainMenus.remove(player.getUniqueId());
        openOptionsMenus.remove(player.getUniqueId());
        colorSelectingPets.remove(player.getUniqueId());
        
        PetTypeSelectorGUI gui = new PetTypeSelectorGUI(plugin, player);
        openTypeSelectors.put(player.getUniqueId(), gui);
        gui.open();
        currentOpenGUITitle.put(player.getUniqueId(), "Select Pet Type");
    }

    /**
     * Opens pet options menu
     */
    public void openPetOptionsMenu(Player player, PetData petData) {
        // Clear other GUI references
        openMainMenus.remove(player.getUniqueId());
        openTypeSelectors.remove(player.getUniqueId());
        colorSelectingPets.remove(player.getUniqueId());
        
        PetOptionsGUI gui = new PetOptionsGUI(plugin, player, petData);
        openOptionsMenus.put(player.getUniqueId(), gui);
        gui.open();
        
        // Update title tracking after opening
        String actualTitle = player.getOpenInventory() != null ? player.getOpenInventory().getTitle() : "PetOptions";
        currentOpenGUITitle.put(player.getUniqueId(), actualTitle);
        plugin.getLogger().fine("Opened pet options menu for " + player.getName() + " - Title: " + actualTitle);
    }

    /**
     * Opens color selector GUI
     */
    public void openColorSelector(Player player, PetData petData) {
        // Don't clear admin pet editor if it exists - we want to return to it
        // Only clear other menus
        openMainMenus.remove(player.getUniqueId());
        openTypeSelectors.remove(player.getUniqueId());
        
        Inventory inv = plugin.getServer().createInventory(null, 54, 
            "§8---------- §6Select Color §8----------");

        ChatColor[] colors = {
            ChatColor.BLACK, ChatColor.DARK_BLUE, ChatColor.DARK_GREEN, ChatColor.DARK_AQUA,
            ChatColor.DARK_RED, ChatColor.DARK_PURPLE, ChatColor.GOLD, ChatColor.GRAY,
            ChatColor.DARK_GRAY, ChatColor.BLUE, ChatColor.GREEN, ChatColor.AQUA,
            ChatColor.RED, ChatColor.LIGHT_PURPLE, ChatColor.YELLOW, ChatColor.WHITE
        };

        String[] colorNames = {
            "Black", "Dark Blue", "Dark Green", "Dark Aqua",
            "Dark Red", "Dark Purple", "Gold", "Gray",
            "Dark Gray", "Blue", "Green", "Aqua",
            "Red", "Light Purple", "Yellow", "White"
        };

        Material[] colorMaterials = {
            Material.BLACK_DYE, Material.BLUE_DYE, Material.GREEN_DYE, Material.CYAN_DYE,
            Material.RED_DYE, Material.PURPLE_DYE, Material.ORANGE_DYE, Material.LIGHT_GRAY_DYE,
            Material.GRAY_DYE, Material.LAPIS_LAZULI, Material.EMERALD, Material.DIAMOND,
            Material.REDSTONE, Material.MAGENTA_DYE, Material.YELLOW_DYE, Material.WHITE_DYE
        };

        for (int i = 0; i < colors.length; i++) {
            ItemStack item = new ItemStack(colorMaterials[i]);
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName(colors[i] + colorNames[i]);
            meta.setLore(List.of("§7Click to set this color"));
            item.setItemMeta(meta);
            inv.setItem(10 + i + (i / 7) * 2, item);
        }

        // Back button
        ItemStack back = new ItemStack(Material.BARRIER);
        ItemMeta backMeta = back.getItemMeta();
        backMeta.setDisplayName("§cBack");
        back.setItemMeta(backMeta);
        inv.setItem(49, back);

        colorSelectingPets.put(player.getUniqueId(), petData);
        player.openInventory(inv);
    }

    /**
     * Handles GUI click for a player
     */
    public boolean handleGUIClick(Player player, int slot, boolean isRightClick) {
        String title = player.getOpenInventory().getTitle();
        
        plugin.getLogger().fine("Handling GUI click - Title: " + title + ", Slot: " + slot);
        
        // Update current GUI title
        currentOpenGUITitle.put(player.getUniqueId(), title);
        
        // Check type selector first (most specific title)
        if (title.contains("Select Pet Type")) {
            PetTypeSelectorGUI typeSelector = openTypeSelectors.get(player.getUniqueId());
            if (typeSelector != null) {
                plugin.getLogger().fine("Routing to type selector handler");
                typeSelector.handleClick(slot, isRightClick);
                return true;
            } else {
                plugin.getLogger().warning("Type selector GUI not found in map for player: " + player.getName());
            }
        }
        
        // Check options menu - title format is "---------- [PetName] ----------"
        // Options menu has dashes, doesn't contain "LogixPets", "Select", "Config", etc.
        // and is not an admin menu
        boolean isOptionsMenuTitle = title.contains("----------") && 
                                    !title.contains("LogixPets") && 
                                    !title.contains("Select Pet Type") &&
                                    !title.contains("Select Color") &&
                                    !title.contains("Config Editor") && 
                                    !title.contains("Player Viewer") &&
                                    !title.contains("Unlock Manager") && 
                                    !title.contains("LogixPets Admin") &&
                                    !title.contains("'s Pets") &&
                                    !title.contains("(Admin)");
        
        if (isOptionsMenuTitle) {
            PetOptionsGUI optionsMenu = openOptionsMenus.get(player.getUniqueId());
            if (optionsMenu != null) {
                plugin.getLogger().fine("Routing to options menu handler - Title: " + title);
                optionsMenu.handleClick(slot);
                return true;
            } else {
                plugin.getLogger().warning("Options menu title detected but no menu found in map for player: " + player.getName());
            }
        }
        
        // Check main menu (title contains "LogixPets" and "----------" but not other keywords)
        if (title.contains("LogixPets") && title.contains("----------") && 
            !title.contains("Admin") && !title.contains("Select") && 
            !title.contains("'s Pets") && !title.contains("Config") &&
            !title.contains("Player Viewer") && !title.contains("Unlock Manager")) {
            PetGUI mainMenu = openMainMenus.get(player.getUniqueId());
            if (mainMenu != null) {
                plugin.getLogger().fine("Routing to main menu handler");
                mainMenu.handleClick(slot, isRightClick);
                return true;
            }
        }

        plugin.getLogger().warning("GUI click not handled - Title: " + title + ", Slot: " + slot + 
            ", Player: " + player.getName() + 
            ", HasTypeSelector: " + (openTypeSelectors.containsKey(player.getUniqueId())) +
            ", HasOptionsMenu: " + (openOptionsMenus.containsKey(player.getUniqueId())) +
            ", HasMainMenu: " + (openMainMenus.containsKey(player.getUniqueId())));
        return false;
    }

    /**
     * Handles color selection
     */
    public void handleColorSelection(Player player, org.bukkit.ChatColor color) {
        PetData petData = colorSelectingPets.get(player.getUniqueId());
        if (petData == null) {
            plugin.getLogger().warning("Color selection: No pet data found for player " + player.getName() + 
                ". Attempting to find pet from active pet or options menu...");
            
            // Try to recover: check if player has an active pet or open options menu
            com.sanamo.logixPets.models.Pet activePet = plugin.getPetManager().getActivePet(player);
            PetData recoveredPetData = null;
            if (activePet != null) {
                recoveredPetData = activePet.getData();
                plugin.getLogger().fine("Color selection: Recovered pet data from active pet");
            } else {
                PetOptionsGUI optionsMenu = openOptionsMenus.get(player.getUniqueId());
                if (optionsMenu != null) {
                    recoveredPetData = optionsMenu.getPetData();
                    plugin.getLogger().fine("Color selection: Recovered pet data from options menu");
                }
            }
            
            if (recoveredPetData == null) {
                plugin.getLogger().severe("Color selection: Could not recover pet data for player " + player.getName());
                player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.error("§cError: Pet data not found! Please try again."));
                return;
            }
            
            petData = recoveredPetData;
        }
        
        // Make final for lambda usage
        final PetData finalPetData = petData;

        plugin.getLogger().fine("Color selection: Setting color " + color + " for pet " + finalPetData.getCustomName());
        
        // Set the color (format: § + color char, e.g., "§0" for black)
        String colorCode = "§" + color.getChar();
        finalPetData.setCustomColor(colorCode);
        
        plugin.getLogger().fine("Color selection: Pet color set to: " + colorCode);
        
        // Save the pet data
        plugin.getDataManager().savePetData(finalPetData);
        
        // Apply to active pet if it's spawned
        com.sanamo.logixPets.models.Pet activePet = plugin.getPetManager().getActivePet(player);
        if (activePet != null && activePet.getPetId().equals(finalPetData.getPetId())) {
            plugin.getLogger().fine("Color selection: Applying color to active pet");
            activePet.applyProperties();
            player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.success(
                "§aPet color changed to " + color + color.name()));
        } else {
            plugin.getLogger().fine("Color selection: Pet not active, color saved for next spawn");
            player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.success(
                "§aPet color changed to " + color + color.name() + " §7(Color will apply when pet is spawned)"));
        }
        
        // Remove from color selecting map
        colorSelectingPets.remove(player.getUniqueId());
        
        player.closeInventory();
        
        // If we came from options menu or admin editor, reopen it
        if (openOptionsMenus.containsKey(player.getUniqueId())) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                openPetOptionsMenu(player, finalPetData);
            }, 2L);
        } else if (openAdminPetEditorMenus.containsKey(player.getUniqueId())) {
            // Reopen admin pet editor
            com.sanamo.logixPets.gui.admin.AdminPetEditorGUI editor = openAdminPetEditorMenus.get(player.getUniqueId());
            if (editor != null) {
                final PetData editorPetData = editor.getPetData();
                Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    openAdminPetEditorMenu(player, editorPetData.getOwnerId(), editorPetData);
                }, 2L);
            }
        }
    }

    /**
     * Opens the admin main menu
     */
    public void openAdminMainMenu(Player player) {
        // Close current inventory first to ensure clean state
        if (player.getOpenInventory() != null && 
            player.getOpenInventory().getTopInventory() != null) {
            player.closeInventory();
            // Wait a tick for inventory to close
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                openAdminMainMenuInternal(player);
            }, 1L);
        } else {
            openAdminMainMenuInternal(player);
        }
    }
    
    private void openAdminMainMenuInternal(Player player) {
        // Clear other GUI references
        openAdminConfigMenus.remove(player.getUniqueId());
        openAdminPlayerListMenus.remove(player.getUniqueId());
        openAdminUnlockMenus.remove(player.getUniqueId());
        openAdminPlayerDetailsMenus.remove(player.getUniqueId());
        openAdminPlayerPetsMenus.remove(player.getUniqueId());
        openAdminPetEditorMenus.remove(player.getUniqueId());
        
        com.sanamo.logixPets.gui.admin.AdminMainGUI gui = new com.sanamo.logixPets.gui.admin.AdminMainGUI(plugin, player);
        openAdminMenus.put(player.getUniqueId(), gui);
        gui.open();
    }

    /**
     * Opens admin config menu
     */
    public void openAdminConfigMenu(Player player) {
        // Clear other GUI references
        openAdminMenus.remove(player.getUniqueId());
        openAdminPlayerListMenus.remove(player.getUniqueId());
        openAdminUnlockMenus.remove(player.getUniqueId());
        openAdminPlayerDetailsMenus.remove(player.getUniqueId());
        openAdminPlayerPetsMenus.remove(player.getUniqueId());
        openAdminPetEditorMenus.remove(player.getUniqueId());
        
        com.sanamo.logixPets.gui.admin.AdminConfigGUI gui = new com.sanamo.logixPets.gui.admin.AdminConfigGUI(plugin, player);
        openAdminConfigMenus.put(player.getUniqueId(), gui);
        gui.open();
    }

    /**
     * Opens admin player list menu
     */
    public void openAdminPlayerListMenu(Player player, int page) {
        // Clear other GUI references
        openAdminMenus.remove(player.getUniqueId());
        openAdminConfigMenus.remove(player.getUniqueId());
        openAdminUnlockMenus.remove(player.getUniqueId());
        openAdminPlayerDetailsMenus.remove(player.getUniqueId());
        openAdminPlayerPetsMenus.remove(player.getUniqueId());
        openAdminPetEditorMenus.remove(player.getUniqueId());
        
        com.sanamo.logixPets.gui.admin.AdminPlayerListGUI gui = new com.sanamo.logixPets.gui.admin.AdminPlayerListGUI(plugin, player, page);
        openAdminPlayerListMenus.put(player.getUniqueId(), gui);
        gui.open();
    }

    /**
     * Opens admin unlock menu
     */
    public void openAdminUnlockMenu(Player player) {
        // Need target player - open player selector first
        openAdminPlayerListMenu(player, 0);
    }

    /**
     * Opens admin unlock menu for specific player
     */
    public void openAdminUnlockMenu(Player player, java.util.UUID targetPlayerId, String targetPlayerName) {
        com.sanamo.logixPets.gui.admin.AdminUnlockGUI gui = new com.sanamo.logixPets.gui.admin.AdminUnlockGUI(plugin, player, targetPlayerId, targetPlayerName);
        openAdminUnlockMenus.put(player.getUniqueId(), gui);
        gui.open();
    }

    /**
     * Opens admin player details menu
     */
    public void openAdminPlayerDetailsMenu(Player player, java.util.UUID targetPlayerId) {
        com.sanamo.logixPets.gui.admin.AdminPlayerDetailsGUI gui = new com.sanamo.logixPets.gui.admin.AdminPlayerDetailsGUI(plugin, player, targetPlayerId);
        openAdminPlayerDetailsMenus.put(player.getUniqueId(), gui);
        gui.open();
    }

    /**
     * Opens admin player pets menu
     */
    public void openAdminPlayerPetsMenu(Player player, java.util.UUID targetPlayerId, int page) {
        com.sanamo.logixPets.gui.admin.AdminPlayerPetsGUI gui = new com.sanamo.logixPets.gui.admin.AdminPlayerPetsGUI(plugin, player, targetPlayerId, page);
        openAdminPlayerPetsMenus.put(player.getUniqueId(), gui);
        gui.open();
    }

    /**
     * Opens admin create pet menu (uses regular type selector but for target player)
     */
    public void openAdminCreatePetMenu(Player player, java.util.UUID targetPlayerId) {
        player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.info("Use /petsconfig create <player> <type> to create pets for other players."));
        player.closeInventory();
    }

    /**
     * Opens admin pet editor menu (allows XP management)
     */
    public void openAdminPetEditorMenu(Player player, java.util.UUID targetPlayerId, com.sanamo.logixPets.models.PetData petData) {
        // Clear other GUI references
        openMainMenus.remove(player.getUniqueId());
        openTypeSelectors.remove(player.getUniqueId());
        openOptionsMenus.remove(player.getUniqueId());
        colorSelectingPets.remove(player.getUniqueId());
        openAdminMenus.remove(player.getUniqueId());
        openAdminConfigMenus.remove(player.getUniqueId());
        openAdminPlayerListMenus.remove(player.getUniqueId());
        openAdminUnlockMenus.remove(player.getUniqueId());
        openAdminPlayerDetailsMenus.remove(player.getUniqueId());
        openAdminPlayerPetsMenus.remove(player.getUniqueId());
        
        com.sanamo.logixPets.gui.admin.AdminPetEditorGUI gui = new com.sanamo.logixPets.gui.admin.AdminPetEditorGUI(plugin, player, targetPlayerId, petData);
        openAdminPetEditorMenus.put(player.getUniqueId(), gui);
        gui.open();
    }

    /**
     * Sets editing config state
     */
    public void setEditingConfig(Player player, String configPath, Object currentValue) {
        editingConfig.put(player.getUniqueId(), configPath);
        editingConfigValue.put(player.getUniqueId(), currentValue);
    }

    /**
     * Handles config value edit
     */
    public void handleConfigEdit(Player player, String message) {
        String configPath = editingConfig.remove(player.getUniqueId());
        Object oldValue = editingConfigValue.remove(player.getUniqueId());
        
        if (configPath == null) return;

        if (message.equalsIgnoreCase("cancel")) {
            player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.info("Config edit cancelled."));
            return;
        }

        try {
            // Try to parse as appropriate type
            Object newValue;
            if (oldValue instanceof Integer) {
                newValue = Integer.parseInt(message);
            } else if (oldValue instanceof Double) {
                newValue = Double.parseDouble(message);
            } else if (oldValue instanceof Boolean) {
                newValue = Boolean.parseBoolean(message);
            } else {
                newValue = message;
            }

            plugin.getConfig().set(configPath, newValue);
            plugin.saveConfig();
            plugin.getConfigManager().reload();
            
            player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.success(
                "Set §6" + configPath + " §fto §6" + newValue));
        } catch (Exception e) {
            player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.error(
                "Invalid value! Expected type: " + oldValue.getClass().getSimpleName()));
        }
    }

    public boolean isEditingConfig(Player player) {
        return editingConfig.containsKey(player.getUniqueId());
    }

    /**
     * Checks if player has an open options menu
     */
    public boolean hasOpenOptionsMenu(Player player) {
        return openOptionsMenus.containsKey(player.getUniqueId());
    }

    /**
     * Gets the pet data for color selection (for back button)
     */
    public PetData getColorSelectingPet(Player player) {
        return colorSelectingPets.get(player.getUniqueId());
    }
    
    /**
     * Checks if player has an admin pet editor menu open
     */
    public boolean hasAdminPetEditor(Player player) {
        return openAdminPetEditorMenus.containsKey(player.getUniqueId());
    }

    /**
     * Handles admin GUI clicks
     */
    public boolean handleAdminGUIClick(Player player, int slot, boolean isRightClick) {
        String title = player.getOpenInventory().getTitle();
        plugin.getLogger().fine("Handling admin GUI click - Title: " + title + ", Slot: " + slot);
        
        // Admin Main Menu - title is "---------- LogixPets Admin ----------"
        if (title.contains("LogixPets Admin") && !title.contains("Config") && 
            !title.contains("Player Viewer") && !title.contains("Unlock Manager") &&
            !title.contains("'s Pets") && !title.contains("Details")) {
            com.sanamo.logixPets.gui.admin.AdminMainGUI adminMenu = openAdminMenus.get(player.getUniqueId());
            if (adminMenu != null) {
                plugin.getLogger().fine("Routing to admin main menu handler");
                adminMenu.handleClick(slot);
                return true;
            }
        }

        // Admin Config Menu - check by title pattern and stored GUI
        if (title.contains("Config Editor") || (title.contains("----------") && title.contains("Config"))) {
            com.sanamo.logixPets.gui.admin.AdminConfigGUI configMenu = openAdminConfigMenus.get(player.getUniqueId());
            if (configMenu != null) {
                plugin.getLogger().fine("Routing to admin config menu handler");
                configMenu.handleClick(slot, isRightClick);
                return true;
            } else {
                // Try to create if not stored (fallback)
                plugin.getLogger().warning("Config menu not found in map, creating new one");
                configMenu = new com.sanamo.logixPets.gui.admin.AdminConfigGUI(plugin, player);
                openAdminConfigMenus.put(player.getUniqueId(), configMenu);
                configMenu.handleClick(slot, isRightClick);
                return true;
            }
        }

        // Admin Player List Menu - check by title pattern and stored GUI
        if (title.contains("Player Viewer") || (title.contains("----------") && title.contains("Player Viewer"))) {
            com.sanamo.logixPets.gui.admin.AdminPlayerListGUI playerListMenu = openAdminPlayerListMenus.get(player.getUniqueId());
            if (playerListMenu != null) {
                plugin.getLogger().fine("Routing to admin player list menu handler");
                // Update inventory reference to ensure we're working with the correct inventory
                if (player.getOpenInventory() != null && player.getOpenInventory().getTopInventory() != null) {
                    playerListMenu.setInventory(player.getOpenInventory().getTopInventory());
                }
                playerListMenu.handleClick(slot, isRightClick);
                return true;
            } else {
                // Menu not found - this shouldn't happen, but create it and attach to current inventory
                plugin.getLogger().warning("Player list menu not found in map, creating and attaching to current inventory");
                
                // Get current page by checking if there's a previous arrow
                int currentPage = 0;
                if (player.getOpenInventory() != null && player.getOpenInventory().getTopInventory() != null) {
                    org.bukkit.inventory.ItemStack prevArrow = player.getOpenInventory().getTopInventory().getItem(45);
                    if (prevArrow != null && prevArrow.getType() == Material.ARROW) {
                        // Has previous button, try to determine page
                        // For now, default to 0 - the menu will handle navigation correctly
                        currentPage = 0;
                    }
                }
                
                // Create new menu and store it
                com.sanamo.logixPets.gui.admin.AdminPlayerListGUI newMenu = new com.sanamo.logixPets.gui.admin.AdminPlayerListGUI(plugin, player, currentPage);
                openAdminPlayerListMenus.put(player.getUniqueId(), newMenu);
                // Attach to the currently open inventory instead of creating a new one
                if (player.getOpenInventory() != null && player.getOpenInventory().getTopInventory() != null) {
                    newMenu.setInventory(player.getOpenInventory().getTopInventory());
                }
                // Now handle the click without closing/reopening
                newMenu.handleClick(slot, isRightClick);
                return true;
            }
        }

        // Admin Unlock Menu
        if (title.contains("Unlock Manager")) {
            com.sanamo.logixPets.gui.admin.AdminUnlockGUI unlockMenu = openAdminUnlockMenus.get(player.getUniqueId());
            if (unlockMenu != null) {
                plugin.getLogger().fine("Routing to admin unlock menu handler");
                unlockMenu.handleClick(slot);
                return true;
            }
        }

        // Admin Player Details Menu - title contains "----------" with player name (not "Player Viewer", "Config Editor", etc.)
        if (title.contains("----------") && !title.contains("Player Viewer") && 
            !title.contains("Config Editor") && !title.contains("LogixPets Admin") &&
            !title.contains("'s Pets") && !title.contains("(Admin)") &&
            !title.contains("Select Color") && !title.contains("Pet Options")) {
            com.sanamo.logixPets.gui.admin.AdminPlayerDetailsGUI playerDetailsMenu = openAdminPlayerDetailsMenus.get(player.getUniqueId());
            if (playerDetailsMenu != null) {
                plugin.getLogger().fine("Routing to admin player details menu handler");
                // Update inventory reference to ensure we're working with the correct inventory
                if (player.getOpenInventory() != null && player.getOpenInventory().getTopInventory() != null) {
                    playerDetailsMenu.setInventory(player.getOpenInventory().getTopInventory());
                }
                playerDetailsMenu.handleClick(slot);
                return true;
            } else {
                // Try to recover - this shouldn't happen but handle it gracefully
                plugin.getLogger().warning("Player details menu not found in map, but title matches: " + title);
            }
        }

        // Admin Player Details Menu - title contains "----------" and a player name (not "Player Viewer")
        if (title.contains("----------") && !title.contains("Player Viewer") && 
            !title.contains("Config Editor") && !title.contains("LogixPets Admin") &&
            !title.contains("'s Pets") && !title.contains("(Admin)")) {
            com.sanamo.logixPets.gui.admin.AdminPlayerDetailsGUI playerDetailsMenu = openAdminPlayerDetailsMenus.get(player.getUniqueId());
            if (playerDetailsMenu != null) {
                plugin.getLogger().fine("Routing to admin player details menu handler");
                // Update inventory reference to ensure we're working with the correct inventory
                if (player.getOpenInventory() != null && player.getOpenInventory().getTopInventory() != null) {
                    playerDetailsMenu.setInventory(player.getOpenInventory().getTopInventory());
                }
                playerDetailsMenu.handleClick(slot);
                return true;
            } else {
                // Try to recover - this shouldn't happen but handle it gracefully
                plugin.getLogger().warning("Player details menu not found in map, but title matches");
            }
        }

        // Admin Player Pets Menu - title contains "'s Pets"
        if (title.contains("'s Pets")) {
            com.sanamo.logixPets.gui.admin.AdminPlayerPetsGUI playerPetsMenu = openAdminPlayerPetsMenus.get(player.getUniqueId());
            if (playerPetsMenu != null) {
                plugin.getLogger().fine("Routing to admin player pets menu handler");
                playerPetsMenu.handleClick(slot, isRightClick);
                return true;
            }
        }

        // Admin Pet Editor Menu - title contains "(Admin)"
        if (title.contains("(Admin)") && title.contains("----------")) {
            com.sanamo.logixPets.gui.admin.AdminPetEditorGUI petEditorMenu = openAdminPetEditorMenus.get(player.getUniqueId());
            if (petEditorMenu != null) {
                plugin.getLogger().fine("Routing to admin pet editor menu handler");
                petEditorMenu.handleClick(slot);
                return true;
            } else {
                // Try to find by checking if we have a stored pet editor
                plugin.getLogger().warning("Admin pet editor menu not found in map, but title matches");
            }
        }

        plugin.getLogger().warning("Admin GUI click not handled - Title: " + title + ", Slot: " + slot);
        return false;
    }

    /**
     * Cleans up GUI references when inventory closes
     */
    public void onInventoryClose(Player player) {
        // Only clear menus if the inventory is actually closing (not just updating)
        // Check if player still has an open inventory with a custom GUI title
        String currentTitle = player.getOpenInventory() != null ? player.getOpenInventory().getTitle() : "";
        boolean isAdminMenu = currentTitle.contains("LogixPets Admin") || 
                             currentTitle.contains("Player Viewer") ||
                             currentTitle.contains("Config Editor") ||
                             currentTitle.contains("'s Pets") ||
                             currentTitle.contains("(Admin)");
        
        // Only clear if it's not an admin menu (admin menus should persist through updates)
        if (!isAdminMenu) {
            openMainMenus.remove(player.getUniqueId());
            openTypeSelectors.remove(player.getUniqueId());
            openOptionsMenus.remove(player.getUniqueId());
        }
        
        // Don't clear colorSelectingPets here - it's cleared after color selection is handled
        // Clearing it here causes issues if inventory closes before click is processed
        // colorSelectingPets.remove(player.getUniqueId());
        currentOpenGUITitle.remove(player.getUniqueId());
        
        // Don't clear admin menus on close - they might be updating
        // They'll be cleared when a new menu is opened or when the player disconnects
        // openAdminMenus.remove(player.getUniqueId());
        // openAdminConfigMenus.remove(player.getUniqueId());
        // openAdminPlayerListMenus.remove(player.getUniqueId());
        // openAdminUnlockMenus.remove(player.getUniqueId());
        // openAdminPlayerDetailsMenus.remove(player.getUniqueId());
        // openAdminPlayerPetsMenus.remove(player.getUniqueId());
        // openAdminPetEditorMenus.remove(player.getUniqueId());
    }

    /**
     * Handles chat input for renaming
     */
    public void handleRename(Player player, String message) {
        PetData petData = renamingPets.remove(player.getUniqueId());
        if (petData == null) return;

        if (message.equalsIgnoreCase("cancel")) {
            player.sendMessage(plugin.getConfigManager().getPrefix() + "§cRename cancelled.");
            return;
        }

        // Validate name length
        int maxNameLength = plugin.getConfigManager().getMaxPetNameLength();
        if (message.length() > maxNameLength) {
            player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.error(
                "§cPet name is too long! Maximum length is §6" + maxNameLength + " §ccharacters."));
            // Re-add to renaming map so they can try again
            renamingPets.put(player.getUniqueId(), petData);
            player.sendMessage(plugin.getConfigManager().getPrefix() + 
                "§7Please type a new name (max " + maxNameLength + " characters) or 'cancel' to cancel:");
            return;
        }

        // Validate name is not empty
        if (message.trim().isEmpty()) {
            player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.error(
                "§cPet name cannot be empty!"));
            renamingPets.put(player.getUniqueId(), petData);
            player.sendMessage(plugin.getConfigManager().getPrefix() + 
                "§7Please type a new name or 'cancel' to cancel:");
            return;
        }

        petData.setCustomName(message.trim());
        plugin.getDataManager().savePetData(petData);
        
        Pet activePet = plugin.getPetManager().getActivePet(player);
        if (activePet != null && activePet.getPetId().equals(petData.getPetId())) {
            activePet.applyProperties();
        }

        player.sendMessage(plugin.getConfigManager().getMessage("pet-renamed", "name", message.trim()));
    }


    /**
     * Handles chat input for adding XP (admin only)
     */
    public void handleAddXP(Player player, String message) {
        PetData petData = addingXPPets.remove(player.getUniqueId());
        if (petData == null) return;

        if (message.equalsIgnoreCase("cancel")) {
            player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.info("XP edit cancelled."));
            return;
        }

        try {
            double xp = Double.parseDouble(message);
            petData.addExperience(xp);
            
            // Handle level ups
            while (petData.canLevelUp()) {
                petData.levelUp();
                player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.success(
                    "Pet leveled up to level §6" + petData.getLevel() + "§f!"));
            }
            
            // Handle level downs if negative XP
            while (petData.getExperience() < 0 && petData.getLevel() > 1) {
                petData.setLevel(petData.getLevel() - 1);
                petData.setExperience(petData.getExperienceForNextLevel() + petData.getExperience());
                // Recalculate max health based on new level
                double newMaxHealth = 20.0 + (petData.getLevel() - 1) * 2.0;
                petData.setMaxHealth(newMaxHealth);
                if (petData.getCurrentHealth() > newMaxHealth) {
                    petData.setCurrentHealth(newMaxHealth);
                }
                player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.info(
                    "Pet leveled down to level §6" + petData.getLevel() + "§f."));
            }
            
            // Ensure XP doesn't go below 0
            if (petData.getExperience() < 0) {
                petData.setExperience(0);
            }
            
            plugin.getDataManager().savePetData(petData);
            
            // Update pet name if active
            Pet activePet = plugin.getPetManager().getActivePet(petData.getOwnerId());
            if (activePet != null && activePet.getPetId().equals(petData.getPetId())) {
                activePet.applyProperties();
            }
            
            if (xp >= 0) {
                player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.success(
                    "Added §e" + String.format("%.1f", xp) + " §fexperience!"));
            } else {
                player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.success(
                    "Removed §e" + String.format("%.1f", Math.abs(xp)) + " §fexperience!"));
            }
        } catch (NumberFormatException e) {
            player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.error("Invalid number!"));
        }
    }

    // Getters and setters for chat input tracking
    public void setRenamingPet(Player player, PetData petData) {
        renamingPets.put(player.getUniqueId(), petData);
    }


    public void setAddingXP(Player player, PetData petData) {
        addingXPPets.put(player.getUniqueId(), petData);
    }

    public boolean isRenamingPet(Player player) {
        return renamingPets.containsKey(player.getUniqueId());
    }


    public boolean isAddingXP(Player player) {
        return addingXPPets.containsKey(player.getUniqueId());
    }
}

