package com.sanamo.logixPets.commands;

import com.sanamo.logixPets.LogixPets;
import com.sanamo.logixPets.models.PetData;
import com.sanamo.logixPets.models.PetType;
import com.sanamo.logixPets.utils.MessageFormatter;
import org.bukkit.Bukkit;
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
 * Admin command for pet configuration and management
 */
public class PetsConfigCommand implements CommandExecutor, TabCompleter {
    private final LogixPets plugin;

    public PetsConfigCommand(LogixPets plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("logixpets.admin")) {
            sender.sendMessage(MessageFormatter.error("You don't have permission to use this command!"));
            return true;
        }

        if (args.length == 0) {
            if (sender instanceof Player player) {
                plugin.getGuiManager().openAdminMainMenu(player);
            } else {
                sendHelp(sender);
            }
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "gui", "menu" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(MessageFormatter.error("This command can only be used by players!"));
                    return true;
                }
                plugin.getGuiManager().openAdminMainMenu(player);
                return true;
            }
            case "reload" -> {
                plugin.getConfigManager().reload();
                sender.sendMessage(MessageFormatter.success("Plugin configuration refreshed successfully!"));
                return true;
            }
            case "unlock" -> {
                if (args.length < 3) {
                    sender.sendMessage(MessageFormatter.error("Usage: /petsconfig unlock <player> <pettype>"));
                    return true;
                }
                handleUnlock(sender, args[1], args[2]);
                return true;
            }
            case "lock" -> {
                if (args.length < 3) {
                    sender.sendMessage(MessageFormatter.error("Usage: /petsconfig lock <player> <pettype>"));
                    return true;
                }
                handleLock(sender, args[1], args[2]);
                return true;
            }
            case "unlockall" -> {
                if (args.length < 2) {
                    sender.sendMessage(MessageFormatter.error("Usage: /petsconfig unlockall <player>"));
                    return true;
                }
                handleUnlockAll(sender, args[1]);
                return true;
            }
            case "reset" -> {
                if (args.length < 2) {
                    sender.sendMessage(MessageFormatter.error("Usage: /petsconfig reset <player>"));
                    return true;
                }
                handleReset(sender, args[1]);
                return true;
            }
            case "player", "view" -> {
                if (args.length < 2) {
                    sender.sendMessage(MessageFormatter.error("Usage: /petsconfig player <player>"));
                    return true;
                }
                handleViewPlayer(sender, args[1]);
                return true;
            }
            case "set" -> {
                if (args.length < 4) {
                    sender.sendMessage(MessageFormatter.error("Usage: /petsconfig set <key> <value>"));
                    return true;
                }
                handleSetConfig(sender, args[1], String.join(" ", Arrays.copyOfRange(args, 2, args.length)));
                return true;
            }
            case "create" -> {
                if (args.length < 3) {
                    sender.sendMessage(MessageFormatter.error("Usage: /petsconfig create <player> <pettype>"));
                    return true;
                }
                handleCreatePet(sender, args[1], args[2]);
                return true;
            }
            default -> {
                sendHelp(sender);
                return true;
            }
        }
    }

    private void handleUnlock(CommandSender sender, String playerName, String petTypeStr) {
        Player target = Bukkit.getPlayer(playerName);
        if (target == null) {
            sender.sendMessage(MessageFormatter.error("Player not found: " + playerName));
            return;
        }

        PetType petType = PetType.fromString(petTypeStr);
        if (petType == null) {
            sender.sendMessage(MessageFormatter.error("Invalid pet type: " + petTypeStr));
            return;
        }

        plugin.getUnlockManager().unlockPet(target.getUniqueId(), petType);
        sender.sendMessage(MessageFormatter.success("Unlocked §6" + petType.getDisplayName() + " §ffor §6" + target.getName()));
        target.sendMessage(MessageFormatter.success("You have unlocked the §6" + petType.getDisplayName() + " §fpet!"));
    }

    private void handleLock(CommandSender sender, String playerName, String petTypeStr) {
        Player target = Bukkit.getPlayer(playerName);
        if (target == null) {
            sender.sendMessage(MessageFormatter.error("Player not found: " + playerName));
            return;
        }

        PetType petType = PetType.fromString(petTypeStr);
        if (petType == null) {
            sender.sendMessage(MessageFormatter.error("Invalid pet type: " + petTypeStr));
            return;
        }

        if (petType == PetType.WOLF) {
            sender.sendMessage(MessageFormatter.error("Cannot lock the default pet (Wolf)!"));
            return;
        }

        plugin.getUnlockManager().lockPet(target.getUniqueId(), petType);
        sender.sendMessage(MessageFormatter.success("Locked §6" + petType.getDisplayName() + " §ffor §6" + target.getName()));
    }

    private void handleUnlockAll(CommandSender sender, String playerName) {
        Player target = Bukkit.getPlayer(playerName);
        if (target == null) {
            sender.sendMessage(MessageFormatter.error("Player not found: " + playerName));
            return;
        }

        plugin.getUnlockManager().unlockAll(target.getUniqueId());
        sender.sendMessage(MessageFormatter.success("Unlocked all pets for §6" + target.getName()));
        target.sendMessage(MessageFormatter.success("All pets have been unlocked for you!"));
    }

    private void handleReset(CommandSender sender, String playerName) {
        Player target = Bukkit.getPlayer(playerName);
        if (target == null) {
            sender.sendMessage(MessageFormatter.error("Player not found: " + playerName));
            return;
        }

        plugin.getUnlockManager().resetUnlocks(target.getUniqueId());
        sender.sendMessage(MessageFormatter.success("Reset unlocks for §6" + target.getName() + " §fto default"));
    }

    private void handleViewPlayer(CommandSender sender, String playerName) {
        Player target = Bukkit.getPlayer(playerName);
        UUID targetId = null;
        String displayName = playerName;

        if (target != null) {
            targetId = target.getUniqueId();
        } else {
            // Try to find offline player by iterating through known players
            // Note: This is a simplified approach - in production you might want to use a better method
            for (org.bukkit.OfflinePlayer offlinePlayer : Bukkit.getOfflinePlayers()) {
                if (offlinePlayer.getName() != null && offlinePlayer.getName().equalsIgnoreCase(playerName)) {
                    if (offlinePlayer.hasPlayedBefore()) {
                        targetId = offlinePlayer.getUniqueId();
                        displayName = offlinePlayer.getName();
                        break;
                    }
                }
            }
        }

        if (targetId == null) {
            sender.sendMessage(MessageFormatter.error("Player not found: " + playerName));
            return;
        }

        plugin.getUnlockManager().loadPlayerUnlocks(targetId);
        plugin.getPetManager().loadPlayerPets(targetId);

        sender.sendMessage("§6=== Player Info: " + displayName + " ===");
        sender.sendMessage("§7Unlocked Pets: §f" + plugin.getUnlockManager().getUnlockedPets(targetId).size());
        sender.sendMessage("§7Total Pets: §f" + plugin.getPetManager().getPlayerPets(targetId).size());
        
        com.sanamo.logixPets.models.Pet activePet = plugin.getPetManager().getActivePet(targetId);
        if (activePet != null) {
            PetData petData = activePet.getData();
            sender.sendMessage("§7Active Pet: §a" + petData.getCustomName() + 
                " §7(Type: §6" + petData.getPetType().getDisplayName() + "§7) §7(Lv" + petData.getLevel() + ")");
        } else {
            sender.sendMessage("§7Active Pet: §cNone");
        }
        
        // Show all pets with their types
        List<PetData> allPets = plugin.getPetManager().getPlayerPets(targetId);
        if (!allPets.isEmpty()) {
            sender.sendMessage("§7All Pets:");
            for (PetData petData : allPets) {
                String activeMarker = (activePet != null && activePet.getPetId().equals(petData.getPetId())) ? "§a● " : "§7";
                sender.sendMessage("  " + activeMarker + petData.getCustomName() + 
                    " §7(Type: §6" + petData.getPetType().getDisplayName() + "§7) §7(Lv" + petData.getLevel() + ")");
            }
        }
    }

    private void handleSetConfig(CommandSender sender, String key, String value) {
        try {
            plugin.getConfig().set(key, value);
            plugin.saveConfig();
            sender.sendMessage(MessageFormatter.success("Set §6" + key + " §fto §6" + value));
        } catch (Exception e) {
            sender.sendMessage(MessageFormatter.error("Failed to set config: " + e.getMessage()));
        }
    }

    private void handleCreatePet(CommandSender sender, String playerName, String petTypeStr) {
        Player target = Bukkit.getPlayer(playerName);
        if (target == null) {
            sender.sendMessage(MessageFormatter.error("Player not found: " + playerName));
            return;
        }

        PetType petType = PetType.fromString(petTypeStr);
        if (petType == null) {
            sender.sendMessage(MessageFormatter.error("Invalid pet type: " + petTypeStr));
            return;
        }

        // Check if player already has this pet type
        if (plugin.getPetManager().hasPetOfType(target.getUniqueId(), petType)) {
            sender.sendMessage(MessageFormatter.error(
                "Player already owns a §6" + petType.getDisplayName() + " §fpet! They can only have one of each type."));
            return;
        }
        
        int currentPets = plugin.getPetManager().getPlayerPets(target).size();
        int effectiveLimit = plugin.getPetManager().getEffectivePetLimit(target.getUniqueId());
        if (currentPets >= effectiveLimit) {
            sender.sendMessage(MessageFormatter.error(
                "Player has reached their pet limit! (§6" + currentPets + "/" + effectiveLimit + "§c)"));
            return;
        }

        PetData createdPet = plugin.getPetManager().createPet(target, petType);
        if (createdPet != null) {
            sender.sendMessage(MessageFormatter.success("Created §6" + petType.getDisplayName() + " §fpet for §6" + target.getName()));
            target.sendMessage(MessageFormatter.success("An admin created a §6" + petType.getDisplayName() + " §fpet for you!"));
        } else {
            sender.sendMessage(MessageFormatter.error("Failed to create pet. Player may already own this pet type."));
        }
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage("§6=== PetsConfig Commands ===");
        sender.sendMessage("§e/petsconfig §7- Open admin GUI");
        sender.sendMessage("§e/petsconfig reload §7- Reload configuration");
        sender.sendMessage("§e/petsconfig unlock <player> <type> §7- Unlock pet for player");
        sender.sendMessage("§e/petsconfig lock <player> <type> §7- Lock pet for player");
        sender.sendMessage("§e/petsconfig unlockall <player> §7- Unlock all pets");
        sender.sendMessage("§e/petsconfig reset <player> §7- Reset player unlocks");
        sender.sendMessage("§e/petsconfig player <player> §7- View player info");
        sender.sendMessage("§e/petsconfig set <key> <value> §7- Set config value");
        sender.sendMessage("§e/petsconfig create <player> <type> §7- Create pet for player");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("logixpets.admin")) {
            return new ArrayList<>();
        }

        if (args.length == 1) {
            return Arrays.asList("gui", "reload", "unlock", "lock", "unlockall", "reset", "player", "set", "create")
                    .stream()
                    .filter(s -> s.toLowerCase().startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }

        if (args.length == 2) {
            if (args[0].equalsIgnoreCase("unlock") || args[0].equalsIgnoreCase("lock") || 
                args[0].equalsIgnoreCase("unlockall") || args[0].equalsIgnoreCase("reset") ||
                args[0].equalsIgnoreCase("player")) {
                return Bukkit.getOnlinePlayers().stream()
                        .map(Player::getName)
                        .filter(s -> s.toLowerCase().startsWith(args[1].toLowerCase()))
                        .collect(Collectors.toList());
            }
        }

        if (args.length == 3) {
            if (args[0].equalsIgnoreCase("unlock") || args[0].equalsIgnoreCase("lock")) {
                return PetType.getAllTypes().stream()
                        .map(PetType::name)
                        .filter(s -> s.toLowerCase().startsWith(args[2].toLowerCase()))
                        .collect(Collectors.toList());
            }
        }

        return new ArrayList<>();
    }
}

