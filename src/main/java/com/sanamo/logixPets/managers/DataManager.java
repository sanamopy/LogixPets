package com.sanamo.logixPets.managers;

import com.sanamo.logixPets.LogixPets;
import com.sanamo.logixPets.models.PetData;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.configuration.serialization.ConfigurationSerialization;

import java.io.File;
import java.io.IOException;
import java.util.*;

/**
 * Manages pet data persistence
 */
public class DataManager {
    private final LogixPets plugin;
    private File dataFile;
    private FileConfiguration dataConfig;

    public DataManager(LogixPets plugin) {
        this.plugin = plugin;
        ConfigurationSerialization.registerClass(PetData.class);
        setupDataFile();
    }

    /**
     * Sets up the data file
     */
    private void setupDataFile() {
        dataFile = new File(plugin.getDataFolder(), "pets.yml");
        if (!dataFile.exists()) {
            try {
                dataFile.getParentFile().mkdirs();
                dataFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().severe("Could not create pets.yml file!");
                e.printStackTrace();
            }
        }
        dataConfig = YamlConfiguration.loadConfiguration(dataFile);
    }

    /**
     * Loads all pets for a player
     */
    public List<PetData> loadPlayerPets(UUID playerId) {
        List<PetData> pets = new ArrayList<>();
        ConfigurationSection playerSection = dataConfig.getConfigurationSection("pets." + playerId.toString());
        
        if (playerSection != null) {
            Set<String> petKeys = playerSection.getKeys(false);
            for (String petKey : petKeys) {
                try {
                    ConfigurationSection petSection = playerSection.getConfigurationSection(petKey);
                    if (petSection != null) {
                        Map<String, Object> petMap = petSection.getValues(true);
                        PetData petData = new PetData(petMap);
                        pets.add(petData);
                    } else {
                        // Try loading as direct map (fallback for old format)
                        Object petObj = playerSection.get(petKey);
                        if (petObj instanceof Map) {
                            @SuppressWarnings("unchecked")
                            Map<String, Object> petMap = (Map<String, Object>) petObj;
                            PetData petData = new PetData(petMap);
                            pets.add(petData);
                        } else {
                            plugin.getLogger().warning("Pet " + petKey + " for player " + playerId + " is not in a valid format, skipping.");
                        }
                    }
                } catch (Exception e) {
                    plugin.getLogger().warning("Failed to load pet " + petKey + " for player " + playerId + ": " + e.getMessage());
                    e.printStackTrace();
                }
            }
        }
        
        return pets;
    }

    /**
     * Saves pet data
     */
    public void savePetData(PetData petData) {
        String path = "pets." + petData.getOwnerId().toString() + "." + petData.getPetId().toString();
        dataConfig.set(path, petData.serialize());
        saveDataFile();
    }

    /**
     * Deletes pet data
     */
    public void deletePetData(PetData petData) {
        String path = "pets." + petData.getOwnerId().toString() + "." + petData.getPetId().toString();
        dataConfig.set(path, null);
        
        // Clean up empty sections
        ConfigurationSection ownerSection = dataConfig.getConfigurationSection("pets." + petData.getOwnerId().toString());
        if (ownerSection != null && ownerSection.getKeys(false).isEmpty()) {
            dataConfig.set("pets." + petData.getOwnerId().toString(), null);
        }
        
        saveDataFile();
    }

    /**
     * Saves the data file
     */
    private void saveDataFile() {
        try {
            dataConfig.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save pets.yml file!");
            e.printStackTrace();
        }
    }

    /**
     * Saves all pets for a player
     */
    public void savePlayerPets(UUID playerId, List<PetData> pets) {
        String basePath = "pets." + playerId.toString();
        dataConfig.set(basePath, null); // Clear existing
        
        for (PetData petData : pets) {
            String path = basePath + "." + petData.getPetId().toString();
            dataConfig.set(path, petData.serialize());
        }
        
        saveDataFile();
    }

    /**
     * Gets pet data by ID
     */
    public PetData getPetData(UUID playerId, UUID petId) {
        String path = "pets." + playerId.toString() + "." + petId.toString();
        ConfigurationSection petSection = dataConfig.getConfigurationSection(path);
        
        if (petSection != null) {
            try {
                Map<String, Object> petMap = petSection.getValues(true);
                return new PetData(petMap);
            } catch (Exception e) {
                plugin.getLogger().warning("Failed to load pet " + petId + " for player " + playerId + ": " + e.getMessage());
            }
        }
        
        return null;
    }
}

