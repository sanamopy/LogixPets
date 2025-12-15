package com.sanamo.logixPets.commands;

import com.sanamo.logixPets.LogixPets;
import com.sanamo.logixPets.models.Pet;
import com.sanamo.logixPets.models.PetData;
import com.sanamo.logixPets.models.PetType;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Main command handler for pet management
 */
public class PetCommand implements CommandExecutor, TabCompleter {
    private final LogixPets plugin;

    public PetCommand(LogixPets plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.error("This command can only be used by players!"));
            return true;
        }

        if (args.length == 0) {
            // Open GUI
            plugin.getGuiManager().openMainMenu(player);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "menu", "gui" -> {
                plugin.getGuiManager().openMainMenu(player);
                return true;
            }
            case "spawn" -> {
                if (args.length < 2) {
                    player.sendMessage(plugin.getConfigManager().getPrefix() + 
                        "§cUsage: /pet spawn <petId>");
                    return true;
                }
                handleSpawn(player, args[1]);
                return true;
            }
            case "despawn", "remove" -> {
                handleDespawn(player);
                return true;
            }
            case "call", "tp" -> {
                handleCall(player);
                return true;
            }
            case "sit" -> {
                handleSit(player);
                return true;
            }
            case "create" -> {
                if (args.length < 2) {
                    player.sendMessage(plugin.getConfigManager().getPrefix() + 
                        "§cUsage: /pet create <type>");
                    return true;
                }
                handleCreate(player, args[1]);
                return true;
            }
            case "list" -> {
                handleList(player);
                return true;
            }
            case "rename" -> {
                if (args.length < 2) {
                    player.sendMessage(plugin.getConfigManager().getPrefix() + 
                        "§cUsage: /pet rename <name>");
                    return true;
                }
                handleRename(player, String.join(" ", Arrays.copyOfRange(args, 1, args.length)));
                return true;
            }
            case "delete" -> {
                if (args.length < 2) {
                    player.sendMessage(plugin.getConfigManager().getPrefix() + 
                        "§cUsage: /pet delete <petId>");
                    return true;
                }
                handleDelete(player, args[1]);
                return true;
            }
            case "info" -> {
                handleInfo(player);
                return true;
            }
            case "reload" -> {
                if (!player.hasPermission("logixpets.admin")) {
                    player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.error("You don't have permission to do that!"));
                    return true;
                }
                plugin.getConfigManager().reload();
                player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.success("Configuration reloaded!"));
                return true;
            }
            default -> {
                sendHelp(player);
                return true;
            }
        }
    }

    private void handleSpawn(Player player, String petIdStr) {
        try {
            java.util.UUID petId = java.util.UUID.fromString(petIdStr);
            PetData petData = plugin.getPetManager().getPetData(player.getUniqueId(), petId);
            
            if (petData == null) {
                player.sendMessage(plugin.getConfigManager().getMessage("pet-not-found"));
                return;
            }

            if (plugin.getPetManager().spawnPet(player, petData)) {
                player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.success("Your pet has been spawned!"));
            } else {
                player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.error("Failed to spawn pet!"));
            }
        } catch (IllegalArgumentException e) {
            player.sendMessage(plugin.getConfigManager().getPrefix() + "§cInvalid pet ID!");
        }
    }

    private void handleDespawn(Player player) {
        if (!plugin.getPetManager().hasActivePet(player)) {
            player.sendMessage(plugin.getConfigManager().getPrefix() + 
                "§cYou don't have an active pet!");
            return;
        }

        plugin.getPetManager().despawnPet(player);
        player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.success("Your pet has been despawned."));
    }

    private void handleCall(Player player) {
        Pet pet = plugin.getPetManager().getActivePet(player);
        if (pet == null) {
            player.sendMessage(plugin.getConfigManager().getPrefix() + 
                "§cYou don't have an active pet!");
            return;
        }

        pet.teleportToOwner();
        player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.success("Your pet has been teleported to you."));
    }

    private void handleSit(Player player) {
        Pet pet = plugin.getPetManager().getActivePet(player);
        if (pet == null) {
            player.sendMessage(plugin.getConfigManager().getPrefix() + 
                "§cYou don't have an active pet!");
            return;
        }

        pet.toggleSit();
        player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.success(
            pet.getData().isSitting() ? "Your pet is now sitting." : "Your pet is now standing."));
    }

    private void handleCreate(Player player, String typeStr) {
        PetType petType = PetType.fromString(typeStr);
        if (petType == null) {
            player.sendMessage(plugin.getConfigManager().getMessage("invalid-pet-type", "type", typeStr));
            return;
        }

        // Check if player has unlocked this pet type
        if (!plugin.getUnlockManager().hasUnlocked(player.getUniqueId(), petType)) {
            player.sendMessage(plugin.getConfigManager().getPrefix() + 
                "§cYou haven't unlocked this pet type! Contact an admin to unlock it.");
            return;
        }

        int currentPets = plugin.getPetManager().getPlayerPets(player).size();
        int effectiveLimit = plugin.getPetManager().getEffectivePetLimit(player.getUniqueId());
        if (currentPets >= effectiveLimit) {
            player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.error(
                "§cYou have reached your pet limit! (§6" + currentPets + "/" + effectiveLimit + "§c)"));
            return;
        }

        // Check if player already has this pet type
        if (plugin.getPetManager().hasPetOfType(player.getUniqueId(), petType)) {
            player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.error(
                "You already own a §6" + petType.getDisplayName() + " §fpet! You can only have one of each type."));
            return;
        }
        
        PetData createdPet = plugin.getPetManager().createPet(player, petType);
        if (createdPet != null) {
            player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.success(
                "You have created a new pet: §6" + petType.getDisplayName()));
        } else {
            player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.error(
                "Failed to create pet. You may already own this pet type."));
        }
    }

    private void handleList(Player player) {
        List<PetData> pets = plugin.getPetManager().getPlayerPets(player);
        
        if (pets.isEmpty()) {
            player.sendMessage(plugin.getConfigManager().getMessage("no-pets"));
            return;
        }

        player.sendMessage(plugin.getConfigManager().getMessage("pet-list-header"));
        Pet activePet = plugin.getPetManager().getActivePet(player);
        UUID activePetId = activePet != null ? activePet.getPetId() : null;

        for (PetData petData : pets) {
            String status = petData.getPetId().equals(activePetId) ? "§a[ACTIVE]" : "§7[Inactive]";
            player.sendMessage(plugin.getConfigManager().getMessage("pet-list-item")
                .replace("{name}", petData.getCustomName())
                .replace("{type}", petData.getPetType().getDisplayName())
                .replace("{color}", petData.getPetType().getColorCode())
                .replace("{level}", String.valueOf(petData.getLevel())) + " " + status);
        }
    }

    private void handleRename(Player player, String name) {
        Pet pet = plugin.getPetManager().getActivePet(player);
        if (pet == null) {
            player.sendMessage(plugin.getConfigManager().getPrefix() + 
                "§cYou don't have an active pet!");
            return;
        }

        // Validate name length
        int maxNameLength = plugin.getConfigManager().getMaxPetNameLength();
        if (name.length() > maxNameLength) {
            player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.error(
                "§cPet name is too long! Maximum length is §6" + maxNameLength + " §ccharacters."));
            return;
        }

        if (name.trim().isEmpty()) {
            player.sendMessage(com.sanamo.logixPets.utils.MessageFormatter.error(
                "§cPet name cannot be empty!"));
            return;
        }

        pet.getData().setCustomName(name.trim());
        pet.applyProperties();
        plugin.getDataManager().savePetData(pet.getData());
        player.sendMessage(plugin.getConfigManager().getMessage("pet-renamed", "name", name.trim()));
    }

    private void handleDelete(Player player, String petIdStr) {
        try {
            java.util.UUID petId = java.util.UUID.fromString(petIdStr);
            PetData petData = plugin.getPetManager().getPetData(player.getUniqueId(), petId);
            
            if (petData == null) {
                player.sendMessage(plugin.getConfigManager().getMessage("pet-not-found"));
                return;
            }

            plugin.getPetManager().removePet(player.getUniqueId(), petId);
            player.sendMessage(plugin.getConfigManager().getMessage("pet-deleted", "name", petData.getCustomName()));
        } catch (IllegalArgumentException e) {
            player.sendMessage(plugin.getConfigManager().getPrefix() + "§cInvalid pet ID!");
        }
    }

    private void handleInfo(Player player) {
        Pet pet = plugin.getPetManager().getActivePet(player);
        if (pet == null) {
            player.sendMessage(plugin.getConfigManager().getPrefix() + 
                "§cYou don't have an active pet!");
            return;
        }

        PetData data = pet.getData();
        player.sendMessage("§6=== Pet Information ===");
        player.sendMessage("§7Name: " + data.getCustomColor() + data.getCustomName());
        player.sendMessage("§7Type: " + data.getPetType().getColorCode() + data.getPetType().getDisplayName());
        player.sendMessage("§7Level: §6" + data.getLevel());
        player.sendMessage("§7Experience: §e" + String.format("%.1f", data.getExperience()) + " / " + 
            String.format("%.1f", data.getExperienceForNextLevel()));
        player.sendMessage("§7Health: §c" + String.format("%.1f", data.getCurrentHealth()) + " / " + 
            String.format("%.1f", data.getMaxHealth()));
        player.sendMessage("§7Size: §b" + String.format("%.1f", data.getSize()) + "x");
        player.sendMessage("§7Status: " + (data.isSitting() ? "§7Sitting" : "§aActive"));
    }

    private void sendHelp(Player player) {
        player.sendMessage("§6=== LogixPets Commands ===");
        player.sendMessage("§e/pet §7- Open pet menu");
        player.sendMessage("§e/pet menu §7- Open pet menu");
        player.sendMessage("§e/pet spawn <id> §7- Spawn a pet");
        player.sendMessage("§e/pet despawn §7- Despawn your active pet");
        player.sendMessage("§e/pet call §7- Teleport pet to you");
        player.sendMessage("§e/pet sit §7- Toggle pet sitting");
        player.sendMessage("§e/pet create <type> §7- Create a new pet");
        player.sendMessage("§e/pet list §7- List all your pets");
        player.sendMessage("§e/pet rename <name> §7- Rename your active pet");
        player.sendMessage("§e/pet delete <id> §7- Delete a pet");
        player.sendMessage("§e/pet info §7- Show active pet info");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!(sender instanceof Player)) {
            return new ArrayList<>();
        }

        if (args.length == 1) {
            return Arrays.asList("menu", "spawn", "despawn", "call", "sit", "create", "list", "rename", "delete", "info", "reload")
                    .stream()
                    .filter(s -> s.toLowerCase().startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }

        if (args.length == 2) {
            if (args[0].equalsIgnoreCase("create")) {
                return PetType.getAllTypes().stream()
                        .map(PetType::name)
                        .filter(s -> s.toLowerCase().startsWith(args[1].toLowerCase()))
                        .collect(Collectors.toList());
            }
        }

        return new ArrayList<>();
    }
}

