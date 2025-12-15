package com.sanamo.logixPets.listeners;

import com.sanamo.logixPets.LogixPets;
import com.sanamo.logixPets.models.Pet;
import com.sanamo.logixPets.models.PetData;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.UUID;

/**
 * Handles all pet-related events
 */
public class PetListener implements Listener {
    private final LogixPets plugin;

    public PetListener(LogixPets plugin) {
        this.plugin = plugin;
    }

    /**
     * Prevents pet damage if configured
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onPetDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof LivingEntity entity)) return;
        
        UUID entityId = entity.getUniqueId();
        if (!plugin.getPetManager().isPet(entityId)) return;

        if (plugin.getConfigManager().isPetInvulnerable()) {
            event.setCancelled(true);
            return;
        }
    }
    
    /**
     * Updates pet health and name tag after damage is applied
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPetDamageApplied(EntityDamageEvent event) {
        if (event.isCancelled()) return;
        if (!(event.getEntity() instanceof LivingEntity entity)) return;
        
        UUID entityId = entity.getUniqueId();
        if (!plugin.getPetManager().isPet(entityId)) return;
        
        // Update pet health and name tag after damage is applied
        UUID ownerId = plugin.getPetManager().getPetOwner(entityId);
        if (ownerId != null) {
            Pet pet = plugin.getPetManager().getActivePet(ownerId);
            if (pet != null && pet.getEntity() != null && pet.getEntity().getUniqueId().equals(entityId)) {
                // Get health after damage is applied
                double newHealth = Math.max(0, entity.getHealth());
                pet.getData().setCurrentHealth(newHealth);
                
                // Update only the name tag to reflect new health (don't reset entity health)
                // Use a delayed task to ensure health is fully updated
                Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    if (pet.getEntity() != null && !pet.getEntity().isDead()) {
                        // Only update the name tag, don't reset the entity's health
                        String displayName = pet.formatPetName(pet.getData());
                        pet.getEntity().setCustomName(displayName);
                    }
                }, 1L);
            }
        }
    }
    
    /**
     * Handles pet riding - allows players to ride their pets
     * PlayerInteractEntityEvent is always triggered by right-clicking an entity
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
        if (!plugin.getConfigManager().allowPetRiding()) return;
        
        if (!(event.getRightClicked() instanceof LivingEntity clicked)) return;
        
        UUID entityId = clicked.getUniqueId();
        if (!plugin.getPetManager().isPet(entityId)) return;
        
        Player player = event.getPlayer();
        UUID ownerId = plugin.getPetManager().getPetOwner(entityId);
        
        // Only owner can ride
        if (!player.getUniqueId().equals(ownerId)) return;
        
        // Check if player is already riding this entity
        if (clicked.equals(player.getVehicle())) {
            return; // Already riding, don't do anything
        }
        
        // Mount the pet - works for ALL pets
        event.setCancelled(true); // Prevent other interactions
        
        // Use a delayed task to ensure smooth mounting
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (clicked.isDead() || !clicked.isValid()) return;
            if (player.isDead() || !player.isOnline()) return;
            
            // Mount the player on the pet
            clicked.addPassenger(player);
        }, 1L);
    }

    /**
     * Prevents pet PvP if configured
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onPetDamageByEntity(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof LivingEntity entity)) return;
        
        UUID entityId = entity.getUniqueId();
        if (!plugin.getPetManager().isPet(entityId)) return;

        if (!plugin.getConfigManager().isPetPvP()) {
            if (event.getDamager() instanceof Player) {
                event.setCancelled(true);
            }
        }
    }

    /**
     * Prevents pets from being targeted by mobs
     * Also prevents pets from targeting their owner
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onEntityTarget(EntityTargetEvent event) {
        if (!(event.getTarget() instanceof LivingEntity target)) return;
        
        UUID targetId = target.getUniqueId();
        
        // Prevent mobs from targeting pets
        if (plugin.getPetManager().isPet(targetId)) {
            event.setCancelled(true);
            return;
        }
        
        // Prevent pets from targeting their owner
        if (plugin.getPetManager().isPet(event.getEntity().getUniqueId())) {
            if (target instanceof Player targetPlayer) {
                UUID ownerId = plugin.getPetManager().getPetOwner(event.getEntity().getUniqueId());
                if (ownerId != null && ownerId.equals(targetPlayer.getUniqueId())) {
                    event.setCancelled(true);
                }
            }
        }
    }

    /**
     * Handles pet death with penalty system
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onPetDeath(EntityDeathEvent event) {
        LivingEntity entity = event.getEntity();
        UUID entityId = entity.getUniqueId();
        
        if (!plugin.getPetManager().isPet(entityId)) return;

        UUID ownerId = plugin.getPetManager().getPetOwner(entityId);
        if (ownerId != null) {
            Pet pet = plugin.getPetManager().getActivePet(ownerId);
            if (pet != null) {
                PetData petData = pet.getData();
                
                // Apply death penalty: lose 50% of levels
                int currentLevel = petData.getLevel();
                int newLevel = Math.max(1, (int) Math.floor(currentLevel * 0.5));
                int levelsLost = currentLevel - newLevel;
                
                petData.setLevel(newLevel);
                petData.updateMaxHealth(); // Recalculate health based on new level
                petData.setCurrentHealth(petData.getMaxHealth());
                
                // Set 5 minute respawn cooldown (300 seconds = 5 minutes)
                long cooldownTime = System.currentTimeMillis() + (5 * 60 * 1000);
                petData.setDeathCooldownUntil(cooldownTime);
                
                // Save pet data
                plugin.getDataManager().savePetData(petData);
                
                // Despawn pet
                pet.despawn();
                Player owner = plugin.getServer().getPlayer(ownerId);
                if (owner != null) {
                    plugin.getPetManager().despawnPet(owner, petData);
                }
                
                // Send message to owner
                if (owner != null && owner.isOnline()) {
                    owner.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.error(
                        "§cYour pet §6" + petData.getCustomName() + " §chas died!"));
                    owner.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.error(
                        "§cLost §6" + levelsLost + " §clevels. Your pet is now level §6" + newLevel + "§c."));
                    owner.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.info(
                        "§7Your pet cannot respawn for §65 minutes§7."));
                }
            }
        }
    }
    
    /**
     * Handles pet combat - makes pets attack mobs the owner is attacking
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        if (!plugin.getConfigManager().allowPetCombat()) return;
        
        // Check if a player is attacking a mob
        if (!(event.getDamager() instanceof Player player)) return;
        if (!(event.getEntity() instanceof LivingEntity target)) return;
        
        // Don't attack other players (unless PvP is enabled)
        if (target instanceof Player) return;
        
        // Don't attack pets
        if (plugin.getPetManager().isPet(target.getUniqueId())) return;
        
        // Get player's active pet
        Pet pet = plugin.getPetManager().getActivePet(player);
        if (pet == null) return;
        
        // IMPORTANT: Don't let pet attack its owner
        if (target instanceof Player targetPlayer && targetPlayer.getUniqueId().equals(pet.getData().getOwnerId())) {
            return; // Pet should never attack owner
        }
        
        // Check if pet allows combat
        if (!pet.getData().isAllowCombat()) return;
        
        // Check if pet is sitting
        if (pet.getData().isSitting()) return;
        
        // Check range
        double combatRange = plugin.getConfigManager().getPetCombatRange();
        if (pet.getEntity().getLocation().distance(target.getLocation()) > combatRange) return;
        
        // For all pets, use the combat task to ensure consistent behavior
        // This works for both Mob entities (like frogs) and passive entities (like cows)
        // Some mobs like frogs don't have proper attack AI even though they're Mob entities
        pet.startCombat(target);
    }
    
    /**
     * Handles when owner is attacked - makes pet attack the attacker
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onOwnerAttacked(EntityDamageByEntityEvent event) {
        if (!plugin.getConfigManager().allowPetCombat()) return;
        
        // Check if owner is being attacked
        if (!(event.getEntity() instanceof Player owner)) return;
        if (!(event.getDamager() instanceof LivingEntity attacker)) return;
        
        // Don't attack if attacker is a player (unless PvP is enabled)
        if (attacker instanceof Player) return;
        
        // Don't attack pets
        if (plugin.getPetManager().isPet(attacker.getUniqueId())) return;
        
        // Get owner's active pet
        Pet pet = plugin.getPetManager().getActivePet(owner);
        if (pet == null) return;
        
        // Check if pet allows combat
        if (!pet.getData().isAllowCombat()) return;
        
        // Check if pet is sitting
        if (pet.getData().isSitting()) return;
        
        // Check range
        double combatRange = plugin.getConfigManager().getPetCombatRange();
        if (pet.getEntity().getLocation().distance(attacker.getLocation()) > combatRange) return;
        
        // Make pet attack the attacker - use combat task for all pets
        pet.startCombat(attacker);
    }
    
    /**
     * Gives bonus XP if pet gets the kill
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onEntityKillByPet(EntityDeathEvent event) {
        if (!plugin.getConfigManager().isExperienceGainEnabled()) return;
        
        LivingEntity killed = event.getEntity();
        
        // Check if last damage was from a pet (even if killer is null or different)
        org.bukkit.event.entity.EntityDamageEvent lastDamage = killed.getLastDamageCause();
        if (lastDamage instanceof org.bukkit.event.entity.EntityDamageByEntityEvent damageEvent) {
            if (damageEvent.getDamager() instanceof LivingEntity damager) {
                UUID damagerId = damager.getUniqueId();
                if (plugin.getPetManager().isPet(damagerId)) {
                    UUID ownerId = plugin.getPetManager().getPetOwner(damagerId);
                    if (ownerId != null) {
                        Pet pet = plugin.getPetManager().getActivePet(ownerId);
                        if (pet != null && pet.getData().isAllowCombat()) {
                            // Pet got the kill - give bonus XP
                            double bonusXP = plugin.getConfigManager().getExperienceOnPetKill();
                            pet.getData().addExperience(bonusXP);
                            
                            Player owner = plugin.getServer().getPlayer(ownerId);
                            if (owner != null && owner.isOnline()) {
                                owner.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.success(
                                    "§aYour pet got a kill! +§6" + String.format("%.1f", bonusXP) + " §aXP"));
                            }
                            
                            // Check for level up
                            while (pet.getData().canLevelUp()) {
                                pet.getData().levelUp();
                                if (owner != null && owner.isOnline()) {
                                    owner.sendMessage(plugin.getConfigManager().getMessage("pet-leveled-up", 
                                        "level", String.valueOf(pet.getData().getLevel())));
                                }
                                pet.applyProperties();
                            }
                            
                            plugin.getDataManager().savePetData(pet.getData());
                        }
                    }
                }
            }
        }
    }

    /**
     * Handles GUI clicks
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        
        String title = event.getView().getTitle();
        // Check if this is one of our GUIs by title pattern
        // Options menu has format "---------- [PetName] ----------" which doesn't contain "LogixPets"
        // So we need to check if we have a GUI stored for this player
        boolean isOurGUI = title.contains("LogixPets") || 
                          title.contains("LogixPets Admin") ||
                          title.contains("Select Pet Type") ||
                          title.contains("Select Color") ||
                          title.contains("Config Editor") ||
                          title.contains("Player Viewer") ||
                          title.contains("Unlock Manager") ||
                          title.contains("'s Pets") ||
                          // Check if it's an options menu (has dashes and we have a stored options menu)
                          (title.contains("----------") && 
                           plugin.getGuiManager().hasOpenOptionsMenu(player));
        
        if (!isOurGUI) return;

        // Cancel the event first to prevent item movement
        event.setCancelled(true);

        if (event.getClickedInventory() == null) return;
        
        // Only handle clicks in the top inventory (the GUI itself)
        // Allow clicks in bottom inventory (player inventory) to work normally
        if (!event.getClickedInventory().equals(event.getView().getTopInventory())) {
            return;
        }

        int slot = event.getSlot();
        boolean isRightClick = event.isRightClick();
        
        plugin.getLogger().fine("GUI click detected - Title: " + title + ", Slot: " + slot + ", Player: " + player.getName());

        // Handle color selector
        if (title.contains("Select Color")) {
            ItemStack item = event.getCurrentItem();
            if (item == null || item.getType() == Material.AIR) {
                plugin.getLogger().fine("Color selector: null or air item clicked");
                return;
            }
            
            // Handle back button
            if (item.getType() == Material.BARRIER) {
                // Go back to previous menu
                PetData petData = plugin.getGuiManager().getColorSelectingPet(player);
                if (petData != null) {
                    player.closeInventory();
                    // Check if we came from admin pet editor
                    if (plugin.getGuiManager().hasAdminPetEditor(player)) {
                        Bukkit.getScheduler().runTaskLater(plugin, () -> {
                            plugin.getGuiManager().openAdminPetEditorMenu(player, petData.getOwnerId(), petData);
                        }, 1L);
                    } else {
                        // Otherwise go to options menu or main menu
                        Bukkit.getScheduler().runTaskLater(plugin, () -> {
                            plugin.getGuiManager().openPetOptionsMenu(player, petData);
                        }, 1L);
                    }
                } else {
                    player.closeInventory();
                    Bukkit.getScheduler().runTaskLater(plugin, () -> {
                        plugin.getGuiManager().openMainMenu(player);
                    }, 1L);
                }
                return;
            }

            // Handle color dye clicks
            ItemMeta meta = item.getItemMeta();
            if (meta == null) {
                plugin.getLogger().fine("Color selector: item has no meta");
                return;
            }
            
            String displayName = meta.getDisplayName();
            if (displayName == null || displayName.isEmpty()) {
                plugin.getLogger().fine("Color selector: item has no display name");
                return;
            }
            
            plugin.getLogger().fine("Color selector: clicked item with display name: " + displayName);
            
            // Extract color from display name
            // Display name format is like "§0Black" where §0 is the color code
            ChatColor color = null;
            
            // Method 1: Check if it starts with color code (§ followed by char)
            if (displayName.length() > 1 && displayName.charAt(0) == '§') {
                char colorChar = displayName.charAt(1);
                color = ChatColor.getByChar(colorChar);
                plugin.getLogger().fine("Color selector: extracted color char: " + colorChar + ", color: " + color);
            }
            
            // Method 2: If that didn't work, try to match by color name in the display name
            if (color == null) {
                String colorName = org.bukkit.ChatColor.stripColor(displayName);
                plugin.getLogger().fine("Color selector: trying to match by name: " + colorName);
                
                // Map color names to ChatColor
                java.util.Map<String, ChatColor> colorMap = new java.util.HashMap<>();
                colorMap.put("Black", ChatColor.BLACK);
                colorMap.put("Dark Blue", ChatColor.DARK_BLUE);
                colorMap.put("Dark Green", ChatColor.DARK_GREEN);
                colorMap.put("Dark Aqua", ChatColor.DARK_AQUA);
                colorMap.put("Dark Red", ChatColor.DARK_RED);
                colorMap.put("Dark Purple", ChatColor.DARK_PURPLE);
                colorMap.put("Gold", ChatColor.GOLD);
                colorMap.put("Gray", ChatColor.GRAY);
                colorMap.put("Dark Gray", ChatColor.DARK_GRAY);
                colorMap.put("Blue", ChatColor.BLUE);
                colorMap.put("Green", ChatColor.GREEN);
                colorMap.put("Aqua", ChatColor.AQUA);
                colorMap.put("Red", ChatColor.RED);
                colorMap.put("Light Purple", ChatColor.LIGHT_PURPLE);
                colorMap.put("Yellow", ChatColor.YELLOW);
                colorMap.put("White", ChatColor.WHITE);
                
                color = colorMap.get(colorName);
            }
            
            // Method 3: Try to get color from item type (fallback)
            if (color == null) {
                Material mat = item.getType();
                if (mat == Material.BLACK_DYE) color = ChatColor.BLACK;
                else if (mat == Material.BLUE_DYE || mat == Material.LAPIS_LAZULI) color = ChatColor.BLUE;
                else if (mat == Material.GREEN_DYE || mat == Material.EMERALD) color = ChatColor.GREEN;
                else if (mat == Material.CYAN_DYE || mat == Material.DIAMOND) color = ChatColor.AQUA;
                else if (mat == Material.RED_DYE || mat == Material.REDSTONE) color = ChatColor.RED;
                else if (mat == Material.PURPLE_DYE || mat == Material.MAGENTA_DYE) color = ChatColor.DARK_PURPLE;
                else if (mat == Material.ORANGE_DYE) color = ChatColor.GOLD;
                else if (mat == Material.LIGHT_GRAY_DYE) color = ChatColor.GRAY;
                else if (mat == Material.GRAY_DYE) color = ChatColor.DARK_GRAY;
                else if (mat == Material.YELLOW_DYE) color = ChatColor.YELLOW;
                else if (mat == Material.WHITE_DYE) color = ChatColor.WHITE;
                
                plugin.getLogger().fine("Color selector: matched by material: " + mat + " -> " + color);
            }
            
            if (color != null) {
                plugin.getLogger().fine("Color selector: calling handleColorSelection with color: " + color);
                plugin.getGuiManager().handleColorSelection(player, color);
            } else {
                plugin.getLogger().warning("Color selector: Could not parse color from display name: " + displayName + ", material: " + item.getType());
                player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.error("§cFailed to select color. Please try again."));
            }
            return;
        }

        // Handle admin GUIs - check for all admin GUI patterns
        // Player Details GUI has "----------" with player name (but not "Player Viewer")
        boolean isAdminGUI = title.contains("LogixPets Admin") || 
                            title.contains("Config Editor") || 
                            title.contains("Player Viewer") || 
                            title.contains("Unlock Manager") ||
                            title.contains("'s Pets") || 
                            title.contains("(Admin)") ||
                            (title.contains("----------") && !title.contains("Select Color") && 
                             !title.contains("LogixPets") && !title.contains("Pet Options"));
        
        if (isAdminGUI) {
            event.setCancelled(true); // Prevent moving items in admin GUIs
            plugin.getGuiManager().handleAdminGUIClick(player, slot, isRightClick);
            return;
        }

        // Handle other GUIs (pet menus) - call handleGUIClick for all non-admin, non-color GUIs
        // This includes: main menu, type selector, options menu
        if (!title.contains("Select Color") && !title.contains("LogixPets Admin") &&
            !title.contains("Config Editor") && !title.contains("Player Viewer") &&
            !title.contains("Unlock Manager")) {
            boolean handled = plugin.getGuiManager().handleGUIClick(player, slot, isRightClick);
            if (!handled) {
                plugin.getLogger().warning("Unhandled GUI click for title: " + title + ", slot: " + slot);
            }
        }
    }

    /**
     * Cleans up GUI references on inventory close
     */
    @EventHandler
    public void onInventoryClose(org.bukkit.event.inventory.InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player player) {
            plugin.getGuiManager().onInventoryClose(player);
        }
    }

    /**
     * Handles chat input for pet customization and config editing
     */
    @EventHandler
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        
        if (plugin.getGuiManager().isEditingConfig(player)) {
            event.setCancelled(true);
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                plugin.getGuiManager().handleConfigEdit(player, event.getMessage());
            });
            return;
        }

        if (plugin.getGuiManager().isRenamingPet(player)) {
            event.setCancelled(true);
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                plugin.getGuiManager().handleRename(player, event.getMessage());
            });
            return;
        }


        if (plugin.getGuiManager().isAddingXP(player)) {
            event.setCancelled(true);
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                plugin.getGuiManager().handleAddXP(player, event.getMessage());
            });
            return;
        }
    }

    /**
     * Gives experience when player kills mobs
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onEntityKill(EntityDeathEvent event) {
        if (!plugin.getConfigManager().isExperienceGainEnabled()) return;
        
        LivingEntity killed = event.getEntity();
        Player killer = killed.getKiller();
        
        if (killer == null) return;

        Pet pet = plugin.getPetManager().getActivePet(killer);
        if (pet == null) return;

        double xp = plugin.getConfigManager().getExperienceOnKill();
        pet.getData().addExperience(xp);
        
        // Check for level up
        while (pet.getData().canLevelUp()) {
            pet.getData().levelUp();
            killer.sendMessage(plugin.getConfigManager().getMessage("pet-leveled-up", 
                "level", String.valueOf(pet.getData().getLevel())));
            // Update pet name to show new level
            pet.applyProperties();
        }

        plugin.getDataManager().savePetData(pet.getData());
    }

    /**
     * Loads player pets and unlocks on join
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        plugin.getPetManager().loadPlayerPets(player.getUniqueId());
        plugin.getUnlockManager().loadPlayerUnlocks(player.getUniqueId());
    }

    /**
     * Saves player pets on quit
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        plugin.getPetManager().despawnPet(player);
        plugin.getPetManager().savePlayerPets(player.getUniqueId());
    }

    /**
     * Prevents pets from despawning naturally
     * Note: This is handled by the pet management system, but we keep this as a safety measure
     */
    // EntityDespawnEvent/EntityRemoveEvent handling removed due to API differences
    // Pets are managed entities and should not despawn naturally
}

