package com.sanamo.logixPets.models;

import org.bukkit.entity.EntityType;

import java.util.Arrays;
import java.util.List;

/**
 * Enum representing all available pet types in the plugin
 */
public enum PetType {
    // Passive Pets
    // Only WOLF, CAT, and PARROT can actually sit in Minecraft
    WOLF("Wolf", EntityType.WOLF, "A loyal companion that follows you", "§7", true),
    CAT("Cat", EntityType.CAT, "A playful feline friend", "§e", true),
    PARROT("Parrot", EntityType.PARROT, "A colorful bird that mimics sounds", "§a", true),
    HORSE("Horse", EntityType.HORSE, "A majestic steed for travel", "§6", false),
    DONKEY("Donkey", EntityType.DONKEY, "A sturdy pack animal", "§8", false),
    MULE("Mule", EntityType.MULE, "A hybrid pack animal", "§8", false),
    LLAMA("Llama", EntityType.LLAMA, "A fluffy pack animal", "§d", false),
    FOX("Fox", EntityType.FOX, "A clever and agile friend", "§6", false),
    PANDA("Panda", EntityType.PANDA, "A gentle giant", "§f", false),
    POLAR_BEAR("Polar Bear", EntityType.POLAR_BEAR, "A powerful arctic companion", "§b", false),
    RABBIT("Rabbit", EntityType.RABBIT, "A quick and nimble pet", "§f", false),
    TURTLE("Turtle", EntityType.TURTLE, "A slow but steady companion", "§a", false),
    AXOLOTL("Axolotl", EntityType.AXOLOTL, "An aquatic friend", "§d", false),
    FROG("Frog", EntityType.FROG, "A hopping companion", "§a", false),
    CAMEL("Camel", EntityType.CAMEL, "A desert traveler", "§6", false),
    
    // Hostile (but tamed)
    IRON_GOLEM("Iron Golem", EntityType.IRON_GOLEM, "A powerful guardian", "§7", false),
    SNOW_GOLEM("Snow Golem", EntityType.SNOW_GOLEM, "A chilly companion", "§b", false),
    
    // Special
    ALLAY("Allay", EntityType.ALLAY, "A helpful item collector", "§d", false),
    BEE("Bee", EntityType.BEE, "A buzzing pollinator", "§e", false),
    CHICKEN("Chicken", EntityType.CHICKEN, "A clucking companion", "§f", false),
    COW("Cow", EntityType.COW, "A mooing friend", "§7", false),
    PIG("Pig", EntityType.PIG, "An oinking companion", "§d", false),
    SHEEP("Sheep", EntityType.SHEEP, "A fluffy friend", "§f", false),
    GOAT("Goat", EntityType.GOAT, "A rambunctious companion", "§7", false),
    MOOSHROOM("Mooshroom", EntityType.MOOSHROOM, "A fungal friend", "§c", false),
    STRIDER("Strider", EntityType.STRIDER, "A lava-walking companion", "§c", false),
    VILLAGER("Villager", EntityType.VILLAGER, "A helpful NPC companion", "§e", false),
    WANDERING_TRADER("Wandering Trader", EntityType.WANDERING_TRADER, "A trading companion", "§6", false);

    private final String displayName;
    private final EntityType entityType;
    private final String description;
    private final String colorCode;
    private final boolean canSit;
    private final double baseDamage; // Base damage this pet type deals

    PetType(String displayName, EntityType entityType, String description, String colorCode, boolean canSit) {
        this.displayName = displayName;
        this.entityType = entityType;
        this.description = description;
        this.colorCode = colorCode;
        this.canSit = canSit;
        // Set base damage based on pet type
        this.baseDamage = calculateBaseDamage(displayName);
    }
    
    private double calculateBaseDamage(String name) {
        // Strong pets
        if (name.contains("Iron Golem")) return 15.0;
        if (name.contains("Polar Bear")) return 6.0;
        if (name.contains("Wolf")) return 4.0;
        if (name.contains("Fox")) return 2.0;
        
        // Medium pets
        if (name.contains("Horse") || name.contains("Donkey") || name.contains("Mule") || 
            name.contains("Llama") || name.contains("Camel")) return 1.0;
        if (name.contains("Panda")) return 1.5;
        if (name.contains("Goat")) return 1.0;
        
        // Weak pets (default)
        return 0.5;
    }
    
    public double getBaseDamage() {
        return baseDamage;
    }

    public String getDisplayName() {
        return displayName;
    }

    public EntityType getEntityType() {
        return entityType;
    }

    public String getDescription() {
        return description;
    }

    public String getColorCode() {
        return colorCode;
    }

    public boolean canSit() {
        return canSit;
    }

    public static PetType fromString(String name) {
        try {
            return valueOf(name.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public static List<PetType> getAllTypes() {
        return Arrays.asList(values());
    }
}

