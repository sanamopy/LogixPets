package com.sanamo.logixPets.models;

import com.sanamo.logixPets.LogixPets;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.*;
import org.bukkit.scheduler.BukkitTask;

import java.util.UUID;

/**
 * Represents an active pet entity in the world
 */
public class Pet {
    private final PetData data;
    private LivingEntity entity;
    private BukkitTask followTask;
    private BukkitTask sitTask; // Task to keep non-sittable entities stationary
    private BukkitTask combatTask; // Task for passive mobs to attack
    private LivingEntity combatTarget; // Current combat target
    private boolean isActive;

    public Pet(PetData data) {
        this.data = data;
        this.isActive = false;
    }

    /**
     * Spawns the pet at the given location
     */
    public boolean spawn(Location location) {
        if (isActive && entity != null && !entity.isDead()) {
            return false;
        }

        try {
            entity = (LivingEntity) location.getWorld().spawnEntity(location, data.getPetType().getEntityType());
            
            // Apply pet properties
            applyProperties();
            
            // Make it tameable if possible
            if (entity instanceof Tameable tameable) {
                tameable.setTamed(true);
                tameable.setOwner(Bukkit.getOfflinePlayer(data.getOwnerId()));
            }
            
            // Enable AI for mobs to allow pathfinding
            if (entity instanceof Mob mob) {
                mob.setAI(true);
                // Prevent pet from targeting its owner
                mob.setTarget(null);
            }
            
            // Enable riding for rideable pets
            if (LogixPets.getInstance().getConfigManager().allowPetRiding()) {
                if (entity instanceof Steerable steerable) {
                    // For horses, donkeys, mules, llamas, pigs, striders, etc.
                    steerable.setSaddle(true);
                }
                // Other rideable entities (like camels) don't need special setup
            }

            // Set custom name with level
            String displayName = formatPetName(data);
            entity.setCustomName(displayName);
            // Check both per-pet visibility setting AND global config
            boolean shouldShowName = data.isVisible() && LogixPets.getInstance().getConfigManager().showPetNames();
            entity.setCustomNameVisible(shouldShowName);

            // Set health using attributes (non-deprecated method)
            org.bukkit.attribute.AttributeInstance maxHealthAttr = entity.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH);
            if (maxHealthAttr != null) {
                maxHealthAttr.setBaseValue(data.getMaxHealth());
            }
            entity.setHealth(Math.min(data.getCurrentHealth(), data.getMaxHealth()));

            // Set sitting state
            if (entity instanceof Sittable sittable) {
                sittable.setSitting(data.isSitting());
            } else if (entity instanceof Wolf wolf) {
                wolf.setSitting(data.isSitting());
            } else if (entity instanceof Cat cat) {
                cat.setSitting(data.isSitting());
            } else if (entity instanceof Parrot parrot) {
                parrot.setSitting(data.isSitting());
            }

        // Size feature removed - not reliably supported by Bukkit API

            isActive = true;
            startFollowing();
            
            return true;
        } catch (Exception e) {
            LogixPets.getInstance().getLogger().severe("Failed to spawn pet: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Despawns the pet
     */
    public void despawn() {
        stopFollowing();
        stopSitTask();
        stopCombatTask();
        
        if (entity != null && !entity.isDead()) {
            // Save current state
            data.setCurrentHealth(entity.getHealth());
            org.bukkit.attribute.AttributeInstance maxHealthAttr = entity.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH);
            if (maxHealthAttr != null) {
                data.setMaxHealth(maxHealthAttr.getBaseValue());
            }
            
            if (entity instanceof Sittable sittable) {
                data.setSitting(sittable.isSitting());
            } else if (entity instanceof Wolf wolf) {
                data.setSitting(wolf.isSitting());
            } else if (entity instanceof Cat cat) {
                data.setSitting(cat.isSitting());
            } else if (entity instanceof Parrot parrot) {
                data.setSitting(parrot.isSitting());
            }
            
            entity.remove();
        }
        
        entity = null;
        isActive = false;
    }

    /**
     * Applies all pet properties to the entity
     */
    public void applyProperties() {
        if (entity == null || entity.isDead()) return;

        String displayName = formatPetName(data);
        entity.setCustomName(displayName);
        // Check both per-pet visibility setting AND global config
        boolean shouldShowName = data.isVisible() && LogixPets.getInstance().getConfigManager().showPetNames();
        entity.setCustomNameVisible(shouldShowName);
        org.bukkit.attribute.AttributeInstance maxHealthAttr = entity.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH);
        if (maxHealthAttr != null) {
            maxHealthAttr.setBaseValue(data.getMaxHealth());
        }
        // Only set health if it's significantly different (to avoid healing pets that just took damage)
        // Get current entity health
        double currentEntityHealth = entity.getHealth();
        double targetHealth = Math.min(data.getCurrentHealth(), data.getMaxHealth());
        
        // Only update if the difference is more than 0.5 (to account for natural regeneration)
        // Or if the entity is dead/dying and we're respawning
        if (Math.abs(currentEntityHealth - targetHealth) > 0.5 || entity.isDead() || currentEntityHealth <= 0) {
            entity.setHealth(targetHealth);
        }

        // Size feature removed - not reliably supported by Bukkit API

        // Apply sitting
        if (data.isSitting()) {
            // For entities that support native sitting
            if (entity instanceof Sittable sittable) {
                sittable.setSitting(true);
            } else if (entity instanceof Wolf wolf) {
                wolf.setSitting(true);
            } else if (entity instanceof Cat cat) {
                cat.setSitting(true);
            } else if (entity instanceof Parrot parrot) {
                parrot.setSitting(true);
            } else {
                // For entities without native sitting (like Iron Golems), keep them stationary
                keepStationary();
            }
        } else {
            // Make sure sitting is disabled for entities that support it
            if (entity instanceof Sittable sittable) {
                sittable.setSitting(false);
            } else if (entity instanceof Wolf wolf) {
                wolf.setSitting(false);
            } else if (entity instanceof Cat cat) {
                cat.setSitting(false);
            } else if (entity instanceof Parrot parrot) {
                parrot.setSitting(false);
            }
        }
    }

    /**
     * Starts the following behavior using proper pathfinding
     */
    public void startFollowing() {
        if (!data.isFollowing() || data.isSitting()) {
            return;
        }

        stopFollowing();

        Player owner = Bukkit.getPlayer(data.getOwnerId());
        if (owner == null) {
            return;
        }

        // Use proper pathfinding for mobs
        if (entity instanceof Mob mob) {
            // Enable AI if it was disabled
            mob.setAI(true);
            
            // Set up pathfinding to follow owner
            followTask = Bukkit.getScheduler().runTaskTimer(LogixPets.getInstance(), () -> {
                if (entity == null || entity.isDead() || !isActive) {
                    stopFollowing();
                    return;
                }

                Player currentOwner = Bukkit.getPlayer(data.getOwnerId());
                if (currentOwner == null || !currentOwner.isOnline()) {
                    stopFollowing();
                    return;
                }

                if (data.isSitting()) {
                    // Keep entity stationary when sitting
                    keepStationary();
                    if (mob.getTarget() != null) {
                        mob.setTarget(null);
                    }
                    return;
                }

                Location ownerLoc = currentOwner.getLocation();
                Location petLoc = entity.getLocation();

                // Teleport if too far (different worlds or beyond configured distance)
                double teleportDistance = LogixPets.getInstance().getConfigManager().getPetTeleportDistance();
                if (!petLoc.getWorld().equals(ownerLoc.getWorld()) || petLoc.distance(ownerLoc) > teleportDistance) {
                    entity.teleport(ownerLoc);
                    return;
                }

                // Use pathfinding to get near the owner (within 3-5 blocks)
                double distance = petLoc.distance(ownerLoc);
                
                if (distance > 5) {
                    // Pathfind to a location near the owner (not directly on them)
                    Location targetLoc = ownerLoc.clone();
                    // Add some randomness so pets don't all cluster in the same spot
                    double angle = Math.random() * Math.PI * 2;
                    double offset = 2 + Math.random() * 2; // 2-4 blocks away
                    targetLoc.add(Math.cos(angle) * offset, 0, Math.sin(angle) * offset);
                    
                    // Find a safe location (not in blocks)
                    targetLoc = findSafeLocation(targetLoc);
                    
                    // Use natural movement approach (only if not already close to target)
                    Location current = mob.getLocation();
                    if (current.distance(targetLoc) > 1.0) {
                        moveEntityToward(mob, targetLoc);
                    }
                } else if (distance < 2) {
                    // If too close, stop moving and clear target
                    mob.setTarget(null);
                    // Stop velocity to prevent sliding
                    if (mob.getVelocity().length() > 0.1) {
                        mob.setVelocity(mob.getVelocity().multiply(0.5));
                    }
                }
            }, 0L, 20L); // Every second (20 ticks) - less frequent updates
        } else if (entity instanceof Tameable tameable) {
            // For tameable entities, use their built-in following behavior
            tameable.setTamed(true);
            tameable.setOwner(Bukkit.getOfflinePlayer(data.getOwnerId()));
            
            // Tameable entities (like Wolf, Cat, Parrot) have built-in pathfinding
            // We just need to make sure they're set up correctly
            followTask = Bukkit.getScheduler().runTaskTimer(LogixPets.getInstance(), () -> {
                if (entity == null || entity.isDead() || !isActive) {
                    stopFollowing();
                    return;
                }

                Player currentOwner = Bukkit.getPlayer(data.getOwnerId());
                if (currentOwner == null || !currentOwner.isOnline()) {
                    stopFollowing();
                    return;
                }

                if (data.isSitting()) {
                    keepStationary();
                    return;
                }

                Location ownerLoc = currentOwner.getLocation();
                Location petLoc = entity.getLocation();

                // Teleport if too far
                double teleportDistance = LogixPets.getInstance().getConfigManager().getPetTeleportDistance();
                if (!petLoc.getWorld().equals(ownerLoc.getWorld()) || petLoc.distance(ownerLoc) > teleportDistance) {
                    entity.teleport(ownerLoc);
                }
            }, 0L, 40L); // Check every 2 seconds for tameable entities
        } else {
            // For other entities (like Iron Golem, Villager), use basic pathfinding
            followTask = Bukkit.getScheduler().runTaskTimer(LogixPets.getInstance(), () -> {
                if (entity == null || entity.isDead() || !isActive) {
                    stopFollowing();
                    return;
                }

                Player currentOwner = Bukkit.getPlayer(data.getOwnerId());
                if (currentOwner == null || !currentOwner.isOnline()) {
                    stopFollowing();
                    return;
                }

                if (data.isSitting()) {
                    keepStationary();
                    return;
                }

                Location ownerLoc = currentOwner.getLocation();
                Location petLoc = entity.getLocation();

                // Teleport if too far
                double teleportDistance = LogixPets.getInstance().getConfigManager().getPetTeleportDistance();
                if (!petLoc.getWorld().equals(ownerLoc.getWorld()) || petLoc.distance(ownerLoc) > teleportDistance) {
                    entity.teleport(ownerLoc);
                    return;
                }

                // For non-mob entities, use a simple approach with lookAt
                double distance = petLoc.distance(ownerLoc);
                if (distance > 5) {
                    // Make entity look at owner
                    org.bukkit.util.Vector direction = ownerLoc.toVector().subtract(petLoc.toVector()).normalize();
                    Location lookAt = petLoc.clone().setDirection(direction);
                    entity.teleport(lookAt);
                    
                    // Move forward slightly
                    org.bukkit.util.Vector velocity = direction.multiply(0.2);
                    entity.setVelocity(velocity);
                }
            }, 0L, 10L); // Every 0.5 seconds
        }
    }

    /**
     * Moves entity toward target location using natural pathfinding
     */
    private void moveEntityToward(Mob mob, Location target) {
        Location current = mob.getLocation();
        
        // Calculate direction
        double dx = target.getX() - current.getX();
        double dz = target.getZ() - current.getZ();
        double distance = Math.sqrt(dx * dx + dz * dz);
        
        if (distance < 0.5) {
            return; // Already close enough
        }
        
        // Normalize direction
        dx /= distance;
        dz /= distance;
        
        // Check for obstacles ahead and adjust path
        org.bukkit.util.Vector direction = new org.bukkit.util.Vector(dx, 0, dz);
        Location checkAhead = current.clone().add(direction.clone().multiply(1.5));
        
        // If there's a block ahead, try to go around it
        if (!checkAhead.getBlock().isPassable() || !checkAhead.getBlock().getRelative(0, 1, 0).isPassable()) {
            // Try left or right
            org.bukkit.util.Vector perpendicular = new org.bukkit.util.Vector(-dz, 0, dx);
            Location leftCheck = current.clone().add(perpendicular.clone().multiply(1.5));
            Location rightCheck = current.clone().add(perpendicular.clone().multiply(-1.5));
            
            if (leftCheck.getBlock().isPassable() && leftCheck.getBlock().getRelative(0, 1, 0).isPassable()) {
                direction = perpendicular.normalize();
            } else if (rightCheck.getBlock().isPassable() && rightCheck.getBlock().getRelative(0, 1, 0).isPassable()) {
                direction = perpendicular.multiply(-1).normalize();
            } else {
                // Try jumping
                direction = new org.bukkit.util.Vector(dx, 0.3, dz).normalize();
            }
        }
        
        // Don't constantly update rotation - let the entity move naturally
        // Only apply smooth forward movement
        org.bukkit.util.Vector currentVel = mob.getVelocity();
        double currentSpeed = Math.sqrt(currentVel.getX() * currentVel.getX() + currentVel.getZ() * currentVel.getZ());
        
        // Use faster movement for combat - pets should move quickly to targets
        if (currentSpeed < 0.3) {
            double speed = 0.3; // Faster speed for combat movement
            org.bukkit.util.Vector velocity = direction.multiply(speed);
            
            // Only add upward component if there's a solid block directly in front
            Location headCheck = current.clone().add(direction.clone().multiply(1.0));
            if (!headCheck.getBlock().isPassable() || !headCheck.getBlock().getRelative(0, 1, 0).isPassable()) {
                velocity.setY(0.1); // Very small jump only when needed
            }
            
            // Apply velocity smoothly
            mob.setVelocity(velocity);
        }
        
        // Update rotation less frequently to prevent jittery movement
        // Only update if significantly off target
        double currentYaw = current.getYaw();
        double targetYaw = Math.toDegrees(Math.atan2(-dx, dz));
        double yawDiff = Math.abs(currentYaw - targetYaw);
        if (yawDiff > 30) { // Only update if more than 30 degrees off
            try {
                java.lang.reflect.Method setLocationMethod = mob.getClass().getMethod("setLocation", 
                    double.class, double.class, double.class, float.class, float.class);
                setLocationMethod.invoke(mob, current.getX(), current.getY(), current.getZ(), 
                    (float)targetYaw, 0.0f);
            } catch (Exception e) {
                // Skip rotation update if reflection fails
            }
        }
    }
    
    /**
     * Finds a safe location (not inside blocks)
     */
    private Location findSafeLocation(Location loc) {
        org.bukkit.block.Block block = loc.getBlock();
        
        // Check if location is safe
        if (block.isPassable() && block.getRelative(0, 1, 0).isPassable()) {
            return loc;
        }
        
        // Try to find a nearby safe location
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                Location testLoc = loc.clone().add(x, 0, z);
                if (testLoc.getBlock().isPassable() && testLoc.getBlock().getRelative(0, 1, 0).isPassable()) {
                    return testLoc;
                }
            }
        }
        
        // If no safe location found, return original
        return loc;
    }

    /**
     * Starts combat task for passive mobs to attack targets
     */
    public void startCombat(LivingEntity target) {
        if (!data.isAllowCombat() || data.isSitting()) return;
        if (!(entity instanceof LivingEntity)) return;
        
        // For Mob entities that don't have proper attack AI (like frogs, passive mobs)
        // We need to check if they can actually attack
        if (entity instanceof Mob mob) {
            // Some mobs like frogs don't have proper attack AI, so we need to use the task
            // Check if the mob can actually set a target and attack
            try {
                mob.setTarget(target);
                // If setTarget works, the mob will attack naturally
                // But some mobs (like frogs) won't actually attack even with a target
                // So we'll use the combat task for all non-hostile mobs
                // Only let hostile mobs (zombies, skeletons, etc.) use natural AI
                // For now, use combat task for all pets to ensure they attack
            } catch (Exception e) {
                // If setting target fails, use combat task
            }
        }
        
        // Use combat task for all pets to ensure consistent behavior
        stopCombatTask();
        combatTarget = target;
        
        // Melee attack range (pets need to be close to attack)
        final double meleeRange = 2.0; // 2 blocks for melee attacks
        
        combatTask = Bukkit.getScheduler().runTaskTimer(LogixPets.getInstance(), () -> {
            if (entity == null || entity.isDead() || !isActive || combatTarget == null || combatTarget.isDead()) {
                stopCombatTask();
                return;
            }
            
            Location petLoc = entity.getLocation();
            Location targetLoc = combatTarget.getLocation();
            
            // Check if target is in different world or too far
            if (!petLoc.getWorld().equals(targetLoc.getWorld())) {
                stopCombatTask();
                return;
            }
            
            double distance = petLoc.distance(targetLoc);
            double combatRange = LogixPets.getInstance().getConfigManager().getPetCombatRange();
            
            // If target is out of combat range, stop combat
            if (distance > combatRange) {
                stopCombatTask();
                return;
            }
            
            // If pet is close enough to attack (melee range), deal damage
            if (distance <= meleeRange) {
                // Pet is close enough - attack!
                double baseDamage = data.getPetType().getBaseDamage();
                double levelMultiplier = 1.0 + (data.getLevel() * 0.1);
                double finalDamage = baseDamage * levelMultiplier;
                
                if (combatTarget.getHealth() > 0) {
                    combatTarget.damage(finalDamage, entity);
                }
                
                // Make pet look at target
                org.bukkit.util.Vector direction = targetLoc.toVector().subtract(petLoc.toVector()).normalize();
                Location lookAt = petLoc.clone().setDirection(direction);
                try {
                    java.lang.reflect.Method setLocationMethod = entity.getClass().getMethod("setLocation", 
                        double.class, double.class, double.class, float.class, float.class);
                    setLocationMethod.invoke(entity, petLoc.getX(), petLoc.getY(), petLoc.getZ(), 
                        lookAt.getYaw(), lookAt.getPitch());
                } catch (Exception e) {
                    // Skip rotation update if reflection fails
                }
            } else {
                // Pet needs to pathfind closer to the target
                // For Mob entities, try to use built-in pathfinding
                if (entity instanceof Mob mob) {
                    // Try to use the mob's pathfinding
                    try {
                        mob.setTarget(combatTarget);
                        // Some mobs will pathfind naturally with setTarget
                        // For passive mobs that don't attack, we'll use manual pathfinding below
                    } catch (Exception e) {
                        // If setTarget fails, use manual pathfinding
                    }
                }
                
                // Use manual pathfinding to move toward target
                // Calculate direction to target
                double dx = targetLoc.getX() - petLoc.getX();
                double dz = targetLoc.getZ() - petLoc.getZ();
                double horizontalDistance = Math.sqrt(dx * dx + dz * dz);
                
                if (horizontalDistance > 0.1) {
                    // Normalize direction
                    dx /= horizontalDistance;
                    dz /= horizontalDistance;
                    
                    // Create target location (slightly before the actual target to avoid collision)
                    Location moveTarget = targetLoc.clone().subtract(dx * 1.5, 0, dz * 1.5);
                    moveTarget.setY(petLoc.getY()); // Keep same Y level initially
                    
                    // Find safe location
                    moveTarget = findSafeLocation(moveTarget);
                    
                    // For Mob entities, use the moveEntityToward method
                    if (entity instanceof Mob mob) {
                        moveEntityToward(mob, moveTarget);
                    } else {
                        // For non-mob entities, use velocity-based movement
                        org.bukkit.util.Vector direction = new org.bukkit.util.Vector(dx, 0, dz);
                        direction.normalize();
                        
                        // Check for obstacles
                        Location checkAhead = petLoc.clone().add(direction.clone().multiply(1.5));
                        if (!checkAhead.getBlock().isPassable() || !checkAhead.getBlock().getRelative(0, 1, 0).isPassable()) {
                            // Try to go around obstacle
                            org.bukkit.util.Vector perpendicular = new org.bukkit.util.Vector(-dz, 0, dx);
                            Location leftCheck = petLoc.clone().add(perpendicular.clone().multiply(1.5));
                            Location rightCheck = petLoc.clone().add(perpendicular.clone().multiply(-1.5));
                            
                            if (leftCheck.getBlock().isPassable() && leftCheck.getBlock().getRelative(0, 1, 0).isPassable()) {
                                direction = perpendicular.normalize();
                            } else if (rightCheck.getBlock().isPassable() && rightCheck.getBlock().getRelative(0, 1, 0).isPassable()) {
                                direction = perpendicular.multiply(-1).normalize();
                            } else {
                                // Try jumping
                                direction = new org.bukkit.util.Vector(dx, 0.3, dz).normalize();
                            }
                        }
                        
                        // Apply movement - faster for combat
                        org.bukkit.util.Vector velocity = direction.multiply(0.4); // Faster movement speed for combat
                        entity.setVelocity(velocity);
                        
                        // Make entity look at target
                        Location lookAt = petLoc.clone().setDirection(direction);
                        try {
                            java.lang.reflect.Method setLocationMethod = entity.getClass().getMethod("setLocation", 
                                double.class, double.class, double.class, float.class, float.class);
                            setLocationMethod.invoke(entity, petLoc.getX(), petLoc.getY(), petLoc.getZ(), 
                                lookAt.getYaw(), lookAt.getPitch());
                        } catch (Exception e) {
                            // Skip rotation update if reflection fails
                        }
                    }
                }
            }
        }, 0L, 5L); // Update every 0.25 seconds for faster, smoother movement
    }
    
    /**
     * Stops combat task
     */
    public void stopCombatTask() {
        if (combatTask != null) {
            combatTask.cancel();
            combatTask = null;
        }
        combatTarget = null;
    }

    /**
     * Keeps the entity stationary (for entities that can't sit natively)
     */
    private void keepStationary() {
        if (entity == null || entity.isDead()) return;
        
        // Stop all movement by zeroing velocity
        entity.setVelocity(entity.getVelocity().zero());
        
        // For mobs, clear targets
        if (entity instanceof Mob mob) {
            mob.setTarget(null);
        } else if (entity instanceof Tameable tameable) {
            tameable.setTarget(null);
        }
        
        // Stop combat
        stopCombatTask();
    }

    // Size feature removed - not reliably supported by Bukkit API
    /*
    private void applySize() {
        if (entity == null || entity.isDead()) return;
        
        double size = data.getSize();
        
        // For Ageable entities, use baby/adult as a fallback for very small sizes
        if (entity instanceof Ageable ageable) {
            if (size < 0.5) {
                ageable.setBaby();
            } else if (size >= 1.0) {
                ageable.setAdult();
            }
        }
        
        // Try to use NMS to set entity scale (works in 1.19+)
        try {
            // Get the CraftEntity handle using reflection (to avoid compile-time dependency)
            Class<?> craftEntityClass = Class.forName("org.bukkit.craftbukkit.entity.CraftEntity");
            java.lang.reflect.Method getHandleMethod = craftEntityClass.getMethod("getHandle");
            Object nmsEntity = getHandleMethod.invoke(entity);
            
            // Try to find and call setScale method (available in 1.19+)
            try {
                java.lang.reflect.Method setScaleMethod = nmsEntity.getClass().getMethod("setScale", float.class);
                setScaleMethod.invoke(nmsEntity, (float) size);
                LogixPets.getInstance().getLogger().fine("Applied size " + size + " to " + entity.getType());
                return;
            } catch (NoSuchMethodException e) {
                // Fallback: try to set scale using EntityDataAccessor
                try {
                    // Get the entity's class
                    Class<?> entityClass = nmsEntity.getClass();
                    
                    // Try to find DATA_SCALE field (1.19+)
                    java.lang.reflect.Field scaleField = null;
                    for (java.lang.reflect.Field field : entityClass.getDeclaredFields()) {
                        if (field.getType().getName().contains("EntityDataAccessor") && 
                            field.getName().contains("SCALE")) {
                            scaleField = field;
                            break;
                        }
                    }
                    
                    if (scaleField != null) {
                        scaleField.setAccessible(true);
                        Object scaleAccessor = scaleField.get(null);
                        
                        // Get EntityDataAccessor
                        java.lang.reflect.Method getDataMethod = entityClass.getMethod("getEntityData");
                        Object entityData = getDataMethod.invoke(nmsEntity);
                        
                        // Set the scale value - need to find the right set method
                        for (java.lang.reflect.Method method : entityData.getClass().getMethods()) {
                            if (method.getName().equals("set") && method.getParameterCount() == 2) {
                                try {
                                    method.invoke(entityData, scaleAccessor, (float) size);
                                    LogixPets.getInstance().getLogger().fine("Applied size " + size + " via DataWatcher to " + entity.getType());
                                    return;
                                } catch (Exception ignored) {
                                    // Try next method
                                }
                            }
                        }
                    }
                } catch (Exception e2) {
                    // Continue to next fallback
                }
                
                // Final fallback: use baby/adult for Ageable entities
                if (entity instanceof Ageable) {
                    LogixPets.getInstance().getLogger().fine(
                        "Using baby/adult size for " + entity.getType() + " (NMS scaling not available)");
                } else {
                    LogixPets.getInstance().getLogger().warning(
                        "Could not apply size scaling to " + entity.getType() + 
                        ". Size scaling requires Minecraft 1.19+ or NMS access.");
                }
            }
        } catch (ClassNotFoundException e) {
            // CraftEntity not found - might be using a different server implementation
            LogixPets.getInstance().getLogger().fine("CraftEntity class not found, using fallback size method");
        } catch (Exception e) {
            // If reflection fails, log but don't crash
            LogixPets.getInstance().getLogger().fine(
                "Size scaling not available for " + entity.getType() + ": " + e.getMessage());
        }
    }

    /**
     * Stops the following behavior
     */
    public void stopFollowing() {
        if (followTask != null) {
            followTask.cancel();
            followTask = null;
        }
    }

    /**
     * Stops the sitting task (for non-sittable entities)
     */
    private void stopSitTask() {
        if (sitTask != null) {
            sitTask.cancel();
            sitTask = null;
        }
    }

    /**
     * Makes the pet sit or stand
     */
    public void toggleSit() {
        // Only allow sitting if pet type supports it
        if (!data.getPetType().canSit()) {
            return;
        }
        
        data.setSitting(!data.isSitting());
        
        if (data.isSitting()) {
            stopFollowing();
            stopSitTask();
            stopCombatTask(); // Stop combat when sitting
            
            // Set sitting for entities that support it natively
            if (entity instanceof Sittable sittable) {
                sittable.setSitting(true);
            } else if (entity instanceof Wolf wolf) {
                wolf.setSitting(true);
            } else if (entity instanceof Cat cat) {
                cat.setSitting(true);
            } else if (entity instanceof Parrot parrot) {
                parrot.setSitting(true);
            } else {
                // For entities without native sitting (like Iron Golems), start a task to keep them stationary
                sitTask = Bukkit.getScheduler().runTaskTimer(LogixPets.getInstance(), () -> {
                    if (entity != null && !entity.isDead() && data.isSitting() && isActive) {
                        keepStationary();
                    } else {
                        stopSitTask();
                    }
                }, 0L, 5L); // Every 0.25 seconds
            }
        } else {
            stopSitTask();
            
            // Disable sitting for entities that support it natively
            if (entity instanceof Sittable sittable) {
                sittable.setSitting(false);
            } else if (entity instanceof Wolf wolf) {
                wolf.setSitting(false);
            } else if (entity instanceof Cat cat) {
                cat.setSitting(false);
            } else if (entity instanceof Parrot parrot) {
                parrot.setSitting(false);
            }
            
            if (data.isFollowing()) {
                startFollowing();
            }
        }
        
        applyProperties();
    }

    /**
     * Teleports the pet to the owner
     */
    public void teleportToOwner() {
        Player owner = Bukkit.getPlayer(data.getOwnerId());
        if (owner != null && entity != null && !entity.isDead()) {
            entity.teleport(owner.getLocation());
        }
    }

    // Getters
    public PetData getData() {
        return data;
    }

    public LivingEntity getEntity() {
        return entity;
    }

    public boolean isActive() {
        return isActive && entity != null && !entity.isDead();
    }

    public UUID getPetId() {
        return data.getPetId();
    }

    public UUID getOwnerId() {
        return data.getOwnerId();
    }

    /**
     * Formats the pet's display name with level
     */
    public String formatPetName(PetData petData) {
        // Get current health from entity if active, otherwise use stored health
        double currentHealth = petData.getCurrentHealth();
        if (entity != null && !entity.isDead()) {
            currentHealth = entity.getHealth();
        }
        
        return LogixPets.getInstance().getConfigManager().formatPetName(
            petData.getLevel(), 
            petData.getCustomColor(), 
            petData.getCustomName(),
            currentHealth,
            petData.getMaxHealth()
        );
    }
}

