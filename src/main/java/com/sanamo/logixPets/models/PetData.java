package com.sanamo.logixPets.models;

import org.bukkit.configuration.serialization.ConfigurationSerializable;
import org.bukkit.configuration.serialization.SerializableAs;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Data class representing a pet's persistent information
 */
@SerializableAs("PetData")
public class PetData implements ConfigurationSerializable {
    private UUID ownerId;
    private UUID petId;
    private PetType petType;
    private String customName;
    private int level;
    private double experience;
    private double maxHealth;
    private double currentHealth;
    private boolean isSitting;
    private boolean isFollowing;
    private boolean isVisible;
    private String customColor;
    private double size;
    private boolean allowCombat; // Whether pet should help in combat
    private long deathCooldownUntil; // Timestamp when pet can respawn after death
    private Map<String, Object> customData;

    public PetData(UUID ownerId, PetType petType) {
        this.ownerId = ownerId;
        this.petType = petType;
        this.petId = UUID.randomUUID();
        this.customName = petType.getDisplayName();
        this.level = 1;
        this.experience = 0.0;
        this.maxHealth = 20.0;
        this.currentHealth = 20.0;
        this.isSitting = false;
        this.isFollowing = true;
        this.isVisible = true;
        this.customColor = petType.getColorCode();
        this.size = 1.0;
        this.allowCombat = true; // Default to allowing combat
        this.deathCooldownUntil = 0; // No cooldown initially
        this.customData = new HashMap<>();
    }

    @SuppressWarnings("unchecked")
    public PetData(Map<String, Object> map) {
        this.ownerId = UUID.fromString((String) map.get("ownerId"));
        this.petId = UUID.fromString((String) map.get("petId"));
        this.petType = PetType.valueOf((String) map.get("petType"));
        this.customName = (String) map.getOrDefault("customName", petType.getDisplayName());
        this.level = (Integer) map.getOrDefault("level", 1);
        this.experience = ((Number) map.getOrDefault("experience", 0.0)).doubleValue();
        this.maxHealth = ((Number) map.getOrDefault("maxHealth", 20.0)).doubleValue();
        this.currentHealth = ((Number) map.getOrDefault("currentHealth", 20.0)).doubleValue();
        this.isSitting = (Boolean) map.getOrDefault("isSitting", false);
        this.isFollowing = (Boolean) map.getOrDefault("isFollowing", true);
        this.isVisible = (Boolean) map.getOrDefault("isVisible", true);
        this.customColor = (String) map.getOrDefault("customColor", petType.getColorCode());
        this.size = ((Number) map.getOrDefault("size", 1.0)).doubleValue();
        this.allowCombat = (Boolean) map.getOrDefault("allowCombat", true);
        this.deathCooldownUntil = ((Number) map.getOrDefault("deathCooldownUntil", 0L)).longValue();
        Object customDataObj = map.getOrDefault("customData", new HashMap<>());
        if (customDataObj instanceof Map) {
            this.customData = (Map<String, Object>) customDataObj;
        } else {
            this.customData = new HashMap<>();
        }
    }

    @Override
    public Map<String, Object> serialize() {
        Map<String, Object> map = new HashMap<>();
        map.put("ownerId", ownerId.toString());
        map.put("petId", petId.toString());
        map.put("petType", petType.name());
        map.put("customName", customName);
        map.put("level", level);
        map.put("experience", experience);
        map.put("maxHealth", maxHealth);
        map.put("currentHealth", currentHealth);
        map.put("isSitting", isSitting);
        map.put("isFollowing", isFollowing);
        map.put("isVisible", isVisible);
        map.put("customColor", customColor);
        map.put("size", size);
        map.put("allowCombat", allowCombat);
        map.put("deathCooldownUntil", deathCooldownUntil);
        map.put("customData", customData);
        return map;
    }

    // Getters and Setters
    public UUID getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(UUID ownerId) {
        this.ownerId = ownerId;
    }

    public UUID getPetId() {
        return petId;
    }

    public void setPetId(UUID petId) {
        this.petId = petId;
    }

    public PetType getPetType() {
        return petType;
    }

    public void setPetType(PetType petType) {
        this.petType = petType;
    }

    public String getCustomName() {
        return customName;
    }

    public void setCustomName(String customName) {
        this.customName = customName;
    }

    public int getLevel() {
        return level;
    }

    public void setLevel(int level) {
        this.level = level;
    }

    public double getExperience() {
        return experience;
    }

    public void setExperience(double experience) {
        this.experience = experience;
    }

    public void addExperience(double amount) {
        this.experience += amount;
    }

    public double getMaxHealth() {
        return maxHealth;
    }

    public void setMaxHealth(double maxHealth) {
        this.maxHealth = maxHealth;
    }

    public double getCurrentHealth() {
        return currentHealth;
    }

    public void setCurrentHealth(double currentHealth) {
        this.currentHealth = Math.min(currentHealth, maxHealth);
    }

    public boolean isSitting() {
        return isSitting;
    }

    public void setSitting(boolean sitting) {
        isSitting = sitting;
    }

    public boolean isFollowing() {
        return isFollowing;
    }

    public void setFollowing(boolean following) {
        isFollowing = following;
    }

    public boolean isVisible() {
        return isVisible;
    }

    public void setVisible(boolean visible) {
        isVisible = visible;
    }

    public String getCustomColor() {
        return customColor;
    }

    public void setCustomColor(String customColor) {
        this.customColor = customColor;
    }

    public double getSize() {
        return size;
    }

    public void setSize(double size) {
        this.size = Math.max(0.1, Math.min(5.0, size));
    }

    public boolean isAllowCombat() {
        return allowCombat;
    }

    public void setAllowCombat(boolean allowCombat) {
        this.allowCombat = allowCombat;
    }

    public long getDeathCooldownUntil() {
        return deathCooldownUntil;
    }

    public void setDeathCooldownUntil(long deathCooldownUntil) {
        this.deathCooldownUntil = deathCooldownUntil;
    }

    public boolean canRespawn() {
        return System.currentTimeMillis() >= deathCooldownUntil;
    }

    public Map<String, Object> getCustomData() {
        return customData;
    }

    public void setCustomData(Map<String, Object> customData) {
        this.customData = customData;
    }

    public double getExperienceForNextLevel() {
        return 100 * Math.pow(1.5, level - 1);
    }

    public boolean canLevelUp() {
        return experience >= getExperienceForNextLevel();
    }

    public void levelUp() {
        if (canLevelUp()) {
            experience -= getExperienceForNextLevel();
            level++;
            updateMaxHealth();
            currentHealth = maxHealth;
        }
    }
    
    /**
     * Updates max health based on current level
     */
    public void updateMaxHealth() {
        // Base health: 20, +2 per level
        this.maxHealth = 20.0 + (level - 1) * 2.0;
    }
}

