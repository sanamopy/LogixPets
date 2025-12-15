package com.sanamo.logixPets.managers;

import com.sanamo.logixPets.LogixPets;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.List;

/**
 * Manages plugin configuration
 */
public class ConfigManager {
    private final LogixPets plugin;
    private FileConfiguration config;

    public ConfigManager(LogixPets plugin) {
        this.plugin = plugin;
        loadConfig();
    }

    /**
     * Loads or creates the configuration file
     */
    public void loadConfig() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        config = plugin.getConfig();
        
        // Set defaults if not present
        setDefaults();
    }

    /**
     * Sets default configuration values
     */
    private void setDefaults() {
        config.addDefault("settings.max-pets-per-player", 10);
        config.addDefault("settings.pet-follow-distance", 50.0);
        config.addDefault("settings.pet-teleport-distance", 50.0);
        config.addDefault("settings.pet-sit-distance", 3.0);
        config.addDefault("settings.auto-save-interval", 300); // 5 minutes
        config.addDefault("settings.enable-leveling", true);
        config.addDefault("settings.enable-experience-gain", true);
        config.addDefault("settings.experience-on-kill", 10.0);
        config.addDefault("settings.experience-on-walk", 0.1);
        config.addDefault("settings.pet-invulnerable", true);
        config.addDefault("settings.pet-pvp", false);
        config.addDefault("settings.show-pet-names", true);
        config.addDefault("settings.pet-name-format", "&7[&6Lv{level}&7] &{color}{name}");
        config.addDefault("settings.allow-pet-riding", true);
        config.addDefault("settings.allow-pet-combat", true);
        config.addDefault("settings.pet-combat-range", 15.0);
        config.addDefault("settings.experience-on-pet-kill", 25.0); // Bonus XP if pet gets kill
        config.addDefault("settings.max-pet-name-length", 32); // Maximum characters for pet names
        config.addDefault("settings.max-active-pets", 1); // Maximum number of pets spawned at the same time
        config.addDefault("settings.gui.title", "&8[&6LogixPets&8]");
        config.addDefault("settings.gui.size", 54);
        config.addDefault("messages.prefix", "&8[&6LogixPets&8] &7");
        config.addDefault("messages.pet-spawned", "&aYour pet has been spawned!");
        config.addDefault("messages.pet-despawned", "&cYour pet has been despawned.");
        config.addDefault("messages.pet-not-found", "&cPet not found!");
        config.addDefault("messages.pet-created", "&aYou have created a new pet: &6{type}");
        config.addDefault("messages.pet-deleted", "&cPet deleted: &6{name}");
        config.addDefault("messages.pet-renamed", "&aPet renamed to: &6{name}");
        config.addDefault("messages.pet-sitting", "&aYour pet is now sitting.");
        config.addDefault("messages.pet-standing", "&aYour pet is now standing.");
        config.addDefault("messages.pet-teleported", "&aYour pet has been teleported to you.");
        config.addDefault("messages.pet-called", "&aYou called your pet!");
        config.addDefault("messages.no-permission", "&cYou don't have permission to do that!");
        config.addDefault("messages.max-pets-reached", "&cYou have reached the maximum number of pets!");
        config.addDefault("messages.invalid-pet-type", "&cInvalid pet type: &6{type}");
        config.addDefault("messages.pet-list-header", "&6--- Your Pets ---");
        config.addDefault("messages.pet-list-item", "&7- &6{name} &7(&{color}{type}&7) &8[Lv {level}]");
        config.addDefault("messages.no-pets", "&cYou don't have any pets!");
        config.addDefault("messages.pet-leveled-up", "&a&lYour pet leveled up to level {level}!");
        config.addDefault("messages.pet-experience-gained", "&7+{amount} XP");
        
        config.options().copyDefaults(true);
        plugin.saveConfig();
    }

    // Getters
    public int getMaxPetsPerPlayer() {
        return config.getInt("settings.max-pets-per-player", 10);
    }

    public double getPetFollowDistance() {
        return config.getDouble("settings.pet-follow-distance", 50.0);
    }

    public double getPetTeleportDistance() {
        return config.getDouble("settings.pet-teleport-distance", 50.0);
    }

    public double getPetSitDistance() {
        return config.getDouble("settings.pet-sit-distance", 3.0);
    }

    public int getAutoSaveInterval() {
        return config.getInt("settings.auto-save-interval", 300);
    }

    public boolean isLevelingEnabled() {
        return config.getBoolean("settings.enable-leveling", true);
    }

    public boolean isExperienceGainEnabled() {
        return config.getBoolean("settings.enable-experience-gain", true);
    }

    public double getExperienceOnKill() {
        return config.getDouble("settings.experience-on-kill", 10.0);
    }

    public double getExperienceOnWalk() {
        return config.getDouble("settings.experience-on-walk", 0.1);
    }

    public boolean isPetInvulnerable() {
        return config.getBoolean("settings.pet-invulnerable", true);
    }

    public boolean isPetPvP() {
        return config.getBoolean("settings.pet-pvp", false);
    }

    public boolean showPetNames() {
        return config.getBoolean("settings.show-pet-names", true);
    }

    public String getPetNameFormat() {
        return config.getString("settings.pet-name-format", "&7[&6Lv{level}&7] &{color}{name}");
    }

    public String formatPetName(int level, String color, String name, double currentHealth, double maxHealth) {
        // Format: Everything on one line since multi-line name tags may not work reliably
        // Format: "Lvl. X | Name | HP"
        String levelColor = "§6"; // Gold for level
        // Handle color - if empty or null, use white
        String nameColor = (color == null || color.trim().isEmpty()) ? "§f" : color;
        // Ensure name is not empty
        String petName = (name == null || name.trim().isEmpty()) ? "Pet" : name;
        
        // Health color based on percentage
        String healthColor = "§a"; // Green by default
        double healthPercent = (maxHealth > 0) ? (currentHealth / maxHealth) * 100 : 100;
        if (healthPercent < 25) {
            healthColor = "§c"; // Red if below 25%
        } else if (healthPercent < 50) {
            healthColor = "§e"; // Yellow if below 50%
        } else if (healthPercent < 75) {
            healthColor = "§6"; // Gold if below 75%
        }
        
        // Format health as whole number (only show current health)
        int healthInt = (int) Math.ceil(currentHealth);
        
        // Format as single line: "Lvl. X | Name | HP" (current health only)
        return levelColor + "Lvl. " + level + " §7| " + nameColor + petName + " §7| " + 
               healthColor + healthInt + " HP";
    }

    public boolean allowPetRiding() {
        return config.getBoolean("settings.allow-pet-riding", true);
    }

    public boolean allowPetCombat() {
        return config.getBoolean("settings.allow-pet-combat", true);
    }

    public double getPetCombatRange() {
        return config.getDouble("settings.pet-combat-range", 15.0);
    }

    public double getExperienceOnPetKill() {
        return config.getDouble("settings.experience-on-pet-kill", 25.0);
    }

    public int getMaxPetNameLength() {
        return config.getInt("settings.max-pet-name-length", 32);
    }

    public int getMaxActivePets() {
        return config.getInt("settings.max-active-pets", 1);
    }

    public String getGuiTitle() {
        return colorize(config.getString("settings.gui.title", "&8[&6LogixPets&8]"));
    }

    public int getGuiSize() {
        return config.getInt("settings.gui.size", 54);
    }

    public String getMessage(String key) {
        return colorize(config.getString("messages." + key, "&cMessage not found: " + key));
    }

    public String getMessage(String key, String... replacements) {
        String message = getMessage(key);
        for (int i = 0; i < replacements.length; i += 2) {
            if (i + 1 < replacements.length) {
                message = message.replace("{" + replacements[i] + "}", replacements[i + 1]);
            }
        }
        return message;
    }

    public String getPrefix() {
        return getMessage("prefix");
    }

    public List<String> getPetTypes() {
        return config.getStringList("settings.enabled-pet-types");
    }

    /**
     * Colorizes a string with Minecraft color codes
     */
    private String colorize(String text) {
        if (text == null) return "";
        return text.replace('&', '§');
    }

    public void reload() {
        loadConfig();
    }
}

