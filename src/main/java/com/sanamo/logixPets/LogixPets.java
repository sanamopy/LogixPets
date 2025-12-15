package com.sanamo.logixPets;

import com.sanamo.logixPets.commands.PetCommand;
import com.sanamo.logixPets.listeners.PetListener;
import com.sanamo.logixPets.managers.ConfigManager;
import com.sanamo.logixPets.managers.DataManager;
import com.sanamo.logixPets.managers.PetManager;
import com.sanamo.logixPets.gui.GUIManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

/**
 * LogixPets - A comprehensive pet management plugin for Minecraft
 */
public final class LogixPets extends JavaPlugin {
    private static LogixPets instance;
    
    private ConfigManager configManager;
    private DataManager dataManager;
    private PetManager petManager;
    private GUIManager guiManager;
    private com.sanamo.logixPets.managers.UnlockManager unlockManager;
    private BukkitTask autoSaveTask;
    private BukkitTask experienceTask;

    @Override
    public void onEnable() {
        instance = this;
        
        getLogger().info("Initializing LogixPets...");
        
        // Initialize managers
        configManager = new ConfigManager(this);
        dataManager = new DataManager(this);
        petManager = new PetManager(this);
        guiManager = new GUIManager(this);
        unlockManager = new com.sanamo.logixPets.managers.UnlockManager(this);
        
        // Register commands
        org.bukkit.command.PluginCommand petCommand = getCommand("pet");
        if (petCommand != null) {
            petCommand.setExecutor(new PetCommand(this));
            petCommand.setTabCompleter(new PetCommand(this));
            getLogger().info("Pet command registered successfully!");
        } else {
            getLogger().severe("Failed to register pet command! Make sure plugin.yml is correct.");
        }

        // Register admin command
        org.bukkit.command.PluginCommand petsConfigCommand = getCommand("petsconfig");
        if (petsConfigCommand != null) {
            petsConfigCommand.setExecutor(new com.sanamo.logixPets.commands.PetsConfigCommand(this));
            petsConfigCommand.setTabCompleter(new com.sanamo.logixPets.commands.PetsConfigCommand(this));
            getLogger().info("PetsConfig command registered successfully!");
        } else {
            getLogger().severe("Failed to register petsconfig command! Make sure plugin.yml is correct.");
        }
        
        // Register listeners
        getServer().getPluginManager().registerEvents(new PetListener(this), this);
        
        // Load pets and unlocks for online players
        for (Player player : Bukkit.getOnlinePlayers()) {
            petManager.loadPlayerPets(player.getUniqueId());
            unlockManager.loadPlayerUnlocks(player.getUniqueId());
        }
        
        // Start auto-save task
        startAutoSave();
        
        // Start experience gain task
        startExperienceTask();
        
        getLogger().info("LogixPets has been enabled successfully!");
        getLogger().info("Version: " + getDescription().getVersion());
    }

    @Override
    public void onDisable() {
        getLogger().info("Shutting down LogixPets...");
        
        // Stop tasks
        if (autoSaveTask != null) {
            autoSaveTask.cancel();
        }
        if (experienceTask != null) {
            experienceTask.cancel();
        }
        
        // Save and despawn all pets
        petManager.despawnAllPets();
        
        // Save all player data
        for (Player player : Bukkit.getOnlinePlayers()) {
            petManager.savePlayerPets(player.getUniqueId());
        }
        
        getLogger().info("LogixPets has been disabled.");
    }

    /**
     * Starts the auto-save task
     */
    private void startAutoSave() {
        int interval = configManager.getAutoSaveInterval() * 20; // Convert seconds to ticks
        
        autoSaveTask = getServer().getScheduler().runTaskTimer(this, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                petManager.savePlayerPets(player.getUniqueId());
            }
            getLogger().fine("Auto-saved all pet data");
        }, interval, interval);
    }

    /**
     * Starts the experience gain task - gives XP to active pets over time
     */
    private void startExperienceTask() {
        if (!configManager.isLevelingEnabled() || !configManager.isExperienceGainEnabled()) {
            return;
        }
        
        // Run every 20 ticks (1 second)
        double xpPerSecond = configManager.getExperienceOnWalk();
        
        experienceTask = getServer().getScheduler().runTaskTimer(this, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                java.util.List<com.sanamo.logixPets.models.Pet> activePets = petManager.getActivePets(player);
                for (com.sanamo.logixPets.models.Pet activePet : activePets) {
                    if (activePet != null && !activePet.getData().isSitting()) {
                        // Only give XP if pet is following (active)
                        if (activePet.getData().isFollowing()) {
                            activePet.getData().addExperience(xpPerSecond);
                            
                            // Check for level up
                            while (activePet.getData().canLevelUp()) {
                                activePet.getData().levelUp();
                                player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.success(
                                    "Your pet leveled up to level §6" + activePet.getData().getLevel() + "§f!"));
                                activePet.applyProperties(); // Update name tag
                            }
                        }
                    }
                }
            }
        }, 0L, 20L); // Every second
    }

    // Getters
    public static LogixPets getInstance() {
        return instance;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public DataManager getDataManager() {
        return dataManager;
    }

    public PetManager getPetManager() {
        return petManager;
    }

    public GUIManager getGuiManager() {
        return guiManager;
    }

    public com.sanamo.logixPets.managers.UnlockManager getUnlockManager() {
        return unlockManager;
    }
}
