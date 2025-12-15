package com.sanamo.logixPets.managers;

import com.sanamo.logixPets.LogixPets;
import com.sanamo.logixPets.models.PetType;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;

/**
 * Manages pet unlocks for players
 */
public class UnlockManager {
    private final LogixPets plugin;
    private File unlockFile;
    private FileConfiguration unlockConfig;
    private final Map<UUID, Set<PetType>> playerUnlocks;

    public UnlockManager(LogixPets plugin) {
        this.plugin = plugin;
        this.playerUnlocks = new HashMap<>();
        setupUnlockFile();
        loadAllUnlocks();
    }

    private void setupUnlockFile() {
        unlockFile = new File(plugin.getDataFolder(), "unlocks.yml");
        if (!unlockFile.exists()) {
            try {
                unlockFile.getParentFile().mkdirs();
                unlockFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().severe("Could not create unlocks.yml file!");
                e.printStackTrace();
            }
        }
        unlockConfig = YamlConfiguration.loadConfiguration(unlockFile);
    }

    /**
     * Gets all unlocked pet types for a player
     */
    public Set<PetType> getUnlockedPets(UUID playerId) {
        return playerUnlocks.getOrDefault(playerId, getDefaultUnlocks());
    }
    
    /**
     * Gets the count of unlocked pet types for a player
     */
    public int getUnlockedCount(UUID playerId) {
        return getUnlockedPets(playerId).size();
    }

    /**
     * Gets default unlocks (only WOLF for new players)
     */
    public Set<PetType> getDefaultUnlocks() {
        Set<PetType> defaults = new HashSet<>();
        defaults.add(PetType.WOLF);
        return defaults;
    }

    /**
     * Checks if a player has unlocked a pet type
     */
    public boolean hasUnlocked(UUID playerId, PetType petType) {
        Set<PetType> unlocks = getUnlockedPets(playerId);
        return unlocks.contains(petType);
    }

    /**
     * Unlocks a pet type for a player
     */
    public void unlockPet(UUID playerId, PetType petType) {
        Set<PetType> unlocks = playerUnlocks.computeIfAbsent(playerId, k -> new HashSet<>(getDefaultUnlocks()));
        unlocks.add(petType);
        savePlayerUnlocks(playerId);
    }

    /**
     * Locks a pet type for a player (removes unlock)
     */
    public void lockPet(UUID playerId, PetType petType) {
        Set<PetType> unlocks = playerUnlocks.get(playerId);
        if (unlocks != null) {
            unlocks.remove(petType);
            // Don't remove WOLF if it's the only one left
            if (unlocks.isEmpty()) {
                unlocks.add(PetType.WOLF);
            }
            savePlayerUnlocks(playerId);
        }
    }

    /**
     * Unlocks all pets for a player
     */
    public void unlockAll(UUID playerId) {
        Set<PetType> unlocks = new HashSet<>(Arrays.asList(PetType.values()));
        playerUnlocks.put(playerId, unlocks);
        savePlayerUnlocks(playerId);
    }

    /**
     * Resets a player's unlocks to default
     */
    public void resetUnlocks(UUID playerId) {
        playerUnlocks.put(playerId, new HashSet<>(getDefaultUnlocks()));
        savePlayerUnlocks(playerId);
    }

    /**
     * Loads all unlocks from file
     */
    private void loadAllUnlocks() {
        if (unlockConfig.getConfigurationSection("unlocks") == null) {
            return;
        }

        for (String playerIdStr : unlockConfig.getConfigurationSection("unlocks").getKeys(false)) {
            try {
                UUID playerId = UUID.fromString(playerIdStr);
                List<String> petTypeStrs = unlockConfig.getStringList("unlocks." + playerIdStr);
                Set<PetType> unlocks = new HashSet<>();
                
                for (String petTypeStr : petTypeStrs) {
                    try {
                        unlocks.add(PetType.valueOf(petTypeStr.toUpperCase()));
                    } catch (IllegalArgumentException e) {
                        plugin.getLogger().warning("Invalid pet type in unlocks: " + petTypeStr);
                    }
                }
                
                // Ensure at least WOLF is unlocked
                if (unlocks.isEmpty()) {
                    unlocks.add(PetType.WOLF);
                }
                
                playerUnlocks.put(playerId, unlocks);
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Invalid UUID in unlocks: " + playerIdStr);
            }
        }
    }

    /**
     * Saves a player's unlocks
     */
    private void savePlayerUnlocks(UUID playerId) {
        Set<PetType> unlocks = playerUnlocks.getOrDefault(playerId, getDefaultUnlocks());
        List<String> petTypeStrs = new ArrayList<>();
        for (PetType type : unlocks) {
            petTypeStrs.add(type.name());
        }
        unlockConfig.set("unlocks." + playerId.toString(), petTypeStrs);
        saveUnlockFile();
    }

    /**
     * Saves the unlock file
     */
    private void saveUnlockFile() {
        try {
            unlockConfig.save(unlockFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save unlocks.yml file!");
            e.printStackTrace();
        }
    }

    /**
     * Loads unlocks for a specific player
     */
    public void loadPlayerUnlocks(UUID playerId) {
        if (playerUnlocks.containsKey(playerId)) {
            return; // Already loaded
        }

        List<String> petTypeStrs = unlockConfig.getStringList("unlocks." + playerId.toString());
        Set<PetType> unlocks = new HashSet<>();
        
        if (!petTypeStrs.isEmpty()) {
            for (String petTypeStr : petTypeStrs) {
                try {
                    unlocks.add(PetType.valueOf(petTypeStr.toUpperCase()));
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("Invalid pet type in unlocks: " + petTypeStr);
                }
            }
        }
        
        // If no unlocks found, use default (new player)
        if (unlocks.isEmpty()) {
            unlocks = getDefaultUnlocks();
            // Save default unlocks for new players
            savePlayerUnlocks(playerId);
        }
        
        playerUnlocks.put(playerId, unlocks);
    }

    /**
     * Gets all players with unlocks
     */
    public Set<UUID> getAllPlayersWithUnlocks() {
        return new HashSet<>(playerUnlocks.keySet());
    }
}

