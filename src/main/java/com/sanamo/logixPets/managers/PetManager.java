package com.sanamo.logixPets.managers;

import com.sanamo.logixPets.LogixPets;
import com.sanamo.logixPets.models.Pet;
import com.sanamo.logixPets.models.PetData;
import com.sanamo.logixPets.models.PetType;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages all active pets in the server
 */
public class PetManager {
    private final LogixPets plugin;
    private final Map<UUID, List<Pet>> activePets; // Owner UUID -> List of Active Pets
    private final Map<UUID, List<PetData>> playerPets; // Owner UUID -> List of PetData
    private final Map<UUID, UUID> petEntityToOwner; // Pet Entity UUID -> Owner UUID

    public PetManager(LogixPets plugin) {
        this.plugin = plugin;
        this.activePets = new ConcurrentHashMap<>();
        this.playerPets = new ConcurrentHashMap<>();
        this.petEntityToOwner = new ConcurrentHashMap<>();
    }

    /**
     * Creates a new pet for a player
     * @return The created pet data, or null if player already has a pet of this type or limit reached
     */
    public PetData createPet(Player player, PetType petType) {
        // Check if player already has a pet of this type
        if (hasPetOfType(player.getUniqueId(), petType)) {
            return null;
        }
        
        // Check pet limit: min(unlocked pets count, config limit)
        int currentPets = getPlayerPets(player.getUniqueId()).size();
        int configLimit = plugin.getConfigManager().getMaxPetsPerPlayer();
        int unlockedCount = plugin.getUnlockManager().getUnlockedCount(player.getUniqueId());
        int effectiveLimit = Math.min(unlockedCount, configLimit);
        
        if (currentPets >= effectiveLimit) {
            return null; // Limit reached
        }
        
        PetData petData = new PetData(player.getUniqueId(), petType);
        addPetData(player.getUniqueId(), petData);
        plugin.getDataManager().savePetData(petData);
        return petData;
    }
    
    /**
     * Gets the effective pet limit for a player (min of unlocked count and config limit)
     */
    public int getEffectivePetLimit(UUID playerId) {
        int configLimit = plugin.getConfigManager().getMaxPetsPerPlayer();
        int unlockedCount = plugin.getUnlockManager().getUnlockedCount(playerId);
        return Math.min(unlockedCount, configLimit);
    }

    /**
     * Checks if a player already has a pet of the given type
     */
    public boolean hasPetOfType(UUID playerId, PetType petType) {
        List<PetData> pets = getPlayerPets(playerId);
        return pets.stream().anyMatch(p -> p.getPetType() == petType);
    }

    /**
     * Spawns a pet for a player
     */
    public boolean spawnPet(Player player, PetData petData) {
        if (!petData.getOwnerId().equals(player.getUniqueId())) {
            return false;
        }
        
        // Check respawn cooldown
        if (!petData.canRespawn()) {
            long remaining = (petData.getDeathCooldownUntil() - System.currentTimeMillis()) / 1000;
            long minutes = remaining / 60;
            long seconds = remaining % 60;
            player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.error(
                "§cYour pet cannot respawn yet! Wait §6" + minutes + "m " + seconds + "s§c."));
            return false;
        }

        // Check if this pet is already spawned
        List<Pet> playerActivePets = activePets.getOrDefault(player.getUniqueId(), new ArrayList<>());
        for (Pet existingPet : playerActivePets) {
            if (existingPet.getPetId().equals(petData.getPetId())) {
                player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.error(
                    "§cThis pet is already spawned!"));
                return false;
            }
        }

        // Check max active pets limit
        int maxActivePets = plugin.getConfigManager().getMaxActivePets();
        if (playerActivePets.size() >= maxActivePets) {
            player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.error(
                "§cYou can only have §6" + maxActivePets + " §cpet(s) spawned at the same time!"));
            return false;
        }

        Pet pet = new Pet(petData);
        Location spawnLoc = player.getLocation();
        
        if (pet.spawn(spawnLoc)) {
            playerActivePets.add(pet);
            activePets.put(player.getUniqueId(), playerActivePets);
            petEntityToOwner.put(pet.getEntity().getUniqueId(), player.getUniqueId());
            return true;
        }
        
        return false;
    }

    /**
     * Despawns a player's active pet by PetData
     */
    public void despawnPet(Player player, PetData petData) {
        List<Pet> playerActivePets = activePets.get(player.getUniqueId());
        if (playerActivePets == null) return;
        
        Pet toRemove = null;
        for (Pet pet : playerActivePets) {
            if (pet.getPetId().equals(petData.getPetId())) {
                toRemove = pet;
                break;
            }
        }
        
        if (toRemove != null) {
            playerActivePets.remove(toRemove);
            if (playerActivePets.isEmpty()) {
                activePets.remove(player.getUniqueId());
            }
            if (toRemove.getEntity() != null) {
                petEntityToOwner.remove(toRemove.getEntity().getUniqueId());
            }
            toRemove.despawn();
            plugin.getDataManager().savePetData(toRemove.getData());
        }
    }
    
    /**
     * Despawns all of a player's active pets
     */
    public void despawnPet(Player player) {
        List<Pet> playerActivePets = activePets.remove(player.getUniqueId());
        if (playerActivePets == null) return;
        
        for (Pet pet : playerActivePets) {
            if (pet.getEntity() != null) {
                petEntityToOwner.remove(pet.getEntity().getUniqueId());
            }
            pet.despawn();
            plugin.getDataManager().savePetData(pet.getData());
        }
    }

    /**
     * Gets a player's active pet (returns first active pet, for backwards compatibility)
     */
    public Pet getActivePet(Player player) {
        List<Pet> pets = activePets.get(player.getUniqueId());
        return (pets != null && !pets.isEmpty()) ? pets.get(0) : null;
    }

    /**
     * Gets a player's active pet (returns first active pet, for backwards compatibility)
     */
    public Pet getActivePet(UUID playerId) {
        List<Pet> pets = activePets.get(playerId);
        return (pets != null && !pets.isEmpty()) ? pets.get(0) : null;
    }
    
    /**
     * Gets a specific active pet by PetData
     */
    public Pet getActivePet(UUID playerId, UUID petId) {
        List<Pet> pets = activePets.get(playerId);
        if (pets == null) return null;
        return pets.stream()
                .filter(p -> p.getPetId().equals(petId))
                .findFirst()
                .orElse(null);
    }
    
    /**
     * Gets all active pets for a player
     */
    public List<Pet> getActivePets(Player player) {
        return activePets.getOrDefault(player.getUniqueId(), new ArrayList<>());
    }
    
    /**
     * Gets all active pets for a player
     */
    public List<Pet> getActivePets(UUID playerId) {
        return activePets.getOrDefault(playerId, new ArrayList<>());
    }

    /**
     * Gets all pet data for a player
     */
    public List<PetData> getPlayerPets(Player player) {
        return playerPets.getOrDefault(player.getUniqueId(), new ArrayList<>());
    }

    /**
     * Gets all pet data for a player
     */
    public List<PetData> getPlayerPets(UUID playerId) {
        return playerPets.getOrDefault(playerId, new ArrayList<>());
    }

    /**
     * Adds pet data to a player's collection
     */
    public void addPetData(UUID playerId, PetData petData) {
        playerPets.computeIfAbsent(playerId, k -> new ArrayList<>()).add(petData);
    }

    /**
     * Removes a pet from a player's collection
     */
    public boolean removePet(UUID playerId, UUID petId) {
        List<PetData> pets = playerPets.get(playerId);
        if (pets == null) return false;

        PetData toRemove = pets.stream()
                .filter(p -> p.getPetId().equals(petId))
                .findFirst()
                .orElse(null);

        if (toRemove != null) {
            pets.remove(toRemove);
            plugin.getDataManager().deletePetData(toRemove);
            
            // Despawn if active
            List<Pet> playerActivePets = activePets.get(playerId);
            if (playerActivePets != null) {
                Pet activePet = playerActivePets.stream()
                        .filter(p -> p.getPetId().equals(petId))
                        .findFirst()
                        .orElse(null);
                if (activePet != null) {
                    Player owner = plugin.getServer().getPlayer(playerId);
                    if (owner != null) {
                        despawnPet(owner, toRemove);
                    }
                }
            }
            
            return true;
        }
        
        return false;
    }

    /**
     * Gets pet data by ID
     */
    public PetData getPetData(UUID playerId, UUID petId) {
        return getPlayerPets(playerId).stream()
                .filter(p -> p.getPetId().equals(petId))
                .findFirst()
                .orElse(null);
    }

    /**
     * Checks if a player has an active pet
     */
    public boolean hasActivePet(Player player) {
        List<Pet> pets = activePets.get(player.getUniqueId());
        return pets != null && !pets.isEmpty() && pets.stream().anyMatch(Pet::isActive);
    }
    
    /**
     * Checks if a specific pet is active
     */
    public boolean isPetActive(UUID playerId, UUID petId) {
        List<Pet> pets = activePets.get(playerId);
        if (pets == null) return false;
        return pets.stream()
                .anyMatch(p -> p.getPetId().equals(petId) && p.isActive());
    }

    /**
     * Gets the owner of a pet entity
     */
    public UUID getPetOwner(UUID entityId) {
        return petEntityToOwner.get(entityId);
    }

    /**
     * Checks if an entity is a pet
     */
    public boolean isPet(UUID entityId) {
        return petEntityToOwner.containsKey(entityId);
    }

    /**
     * Loads all pets for a player
     */
    public void loadPlayerPets(UUID playerId) {
        List<PetData> pets = plugin.getDataManager().loadPlayerPets(playerId);
        playerPets.put(playerId, pets);
    }

    /**
     * Saves all pets for a player
     */
    public void savePlayerPets(UUID playerId) {
        List<PetData> pets = getPlayerPets(playerId);
        for (PetData petData : pets) {
            plugin.getDataManager().savePetData(petData);
        }
    }

    /**
     * Despawns all pets (used on server shutdown)
     */
    public void despawnAllPets() {
        for (List<Pet> pets : new ArrayList<>(activePets.values())) {
            for (Pet pet : pets) {
                pet.despawn();
                plugin.getDataManager().savePetData(pet.getData());
            }
        }
        activePets.clear();
        petEntityToOwner.clear();
    }

    /**
     * Gets all active pets
     */
    public Collection<Pet> getAllActivePets() {
        List<Pet> allPets = new ArrayList<>();
        for (List<Pet> pets : activePets.values()) {
            allPets.addAll(pets);
        }
        return allPets;
    }
}

