# LogixPets - Comprehensive Pet Management Plugin

A feature-rich, beautifully designed pet management plugin for Minecraft servers running Spigot/Paper 1.21+.

## Features

### 🐾 **30+ Pet Types**
- **Passive Pets**: Wolf, Cat, Parrot, Horse, Donkey, Mule, Llama, Fox, Panda, Polar Bear, Rabbit, Turtle, Axolotl, Frog, Camel
- **Special Pets**: Iron Golem, Snow Golem, Allay, Bee, Chicken, Cow, Pig, Sheep, Goat, Mooshroom, Strider, Villager, Wandering Trader

### 🎨 **Beautiful GUI System**
- **Main Menu**: Browse all your pets with pagination
- **Pet Type Selector**: Choose from 30+ pet types when creating new pets
- **Pet Options Menu**: Customize individual pets with extensive options
- **Color Selector**: Choose from 16 different colors for your pet names

### ⚙️ **Extensive Customization**
- **Custom Names**: Rename your pets to anything you want
- **Size Control**: Adjust pet size from 0.1x (tiny) to 5.0x (huge)
- **Color Customization**: 16 different color options for pet names
- **Sit/Stand Control**: Make your pet sit or follow you
- **Follow Toggle**: Control whether your pet follows you or stays put

### 📈 **Leveling & Experience System**
- **Experience Gain**: Pets gain experience when you kill mobs
- **Leveling System**: Pets level up and gain increased health
- **Manual XP**: Admins can manually add experience to pets
- **Level Display**: See your pet's level in the GUI and name tags

### 🛡️ **Pet Protection**
- **Invulnerability**: Option to make pets invulnerable to damage
- **PvP Control**: Configure whether pets can be damaged by players
- **Auto-Save**: Automatic saving of pet data at configurable intervals
- **Persistent Storage**: All pet data is saved to YAML files

### 📋 **Commands**
- `/pet` or `/pet menu` - Open the pet management GUI
- `/pet spawn <petId>` - Spawn a specific pet
- `/pet despawn` - Despawn your active pet
- `/pet call` or `/pet tp` - Teleport your pet to you
- `/pet sit` - Toggle pet sitting
- `/pet create <type>` - Create a new pet
- `/pet list` - List all your pets
- `/pet rename <name>` - Rename your active pet
- `/pet delete <petId>` - Delete a pet
- `/pet info` - Show information about your active pet
- `/pet reload` - Reload configuration (admin only)

### 🔐 **Permissions**
- `logixpets.use` - Basic permission to use pet commands (default: true)
- `logixpets.create` - Create new pets (default: true)
- `logixpets.spawn` - Spawn pets (default: true)
- `logixpets.despawn` - Despawn pets (default: true)
- `logixpets.delete` - Delete pets (default: true)
- `logixpets.rename` - Rename pets (default: true)
- `logixpets.customize` - Customize pets (size, color, etc.) (default: true)
- `logixpets.admin` - Admin permissions (reload, etc.) (default: op)
- `logixpets.*` - All permissions (default: op)

## Installation

1. Download the latest `LogixPets.jar` file
2. Place it in your server's `plugins` folder
3. Restart your server
4. Configure the plugin in `plugins/LogixPets/config.yml`
5. Enjoy!

## Configuration

All settings can be customized in `plugins/LogixPets/config.yml`:

### Key Settings
- `max-pets-per-player`: Maximum number of pets per player (default: 10)
- `pet-follow-distance`: Maximum distance before pet teleports (default: 50.0)
- `enable-leveling`: Enable the leveling system (default: true)
- `pet-invulnerable`: Make pets invulnerable (default: true)
- `pet-pvp`: Allow players to damage pets (default: false)

### Messages
All messages are customizable in the config file. Use `&` for color codes.

## Data Storage

Pet data is stored in `plugins/LogixPets/pets.yml`. The plugin automatically:
- Saves pet data when pets are despawned
- Saves all pet data on server shutdown
- Auto-saves at configurable intervals (default: 5 minutes)

## Building from Source

```bash
mvn clean package
```

The compiled JAR will be in the `target` directory.

## Requirements

- **Minecraft Version**: 1.21+
- **Server Software**: Spigot or Paper
- **Java Version**: 21+

## Project Structure

```
LogixPets/
├── src/main/java/com/sanamo/logixPets/
│   ├── models/          # Core data models (Pet, PetData, PetType)
│   ├── managers/         # Manager classes (PetManager, ConfigManager, DataManager)
│   ├── gui/             # GUI system (PetGUI, PetTypeSelectorGUI, etc.)
│   ├── commands/        # Command handlers
│   ├── listeners/       # Event listeners
│   └── utils/           # Utility classes
├── src/main/resources/
│   ├── plugin.yml       # Plugin metadata
│   └── config.yml       # Default configuration
└── pom.xml              # Maven configuration
```

## Features in Detail

### Pet Following System
Pets intelligently follow their owners:
- Automatic pathfinding
- Teleportation if too far away
- Respects sit/stand state
- Configurable follow distance

### GUI Features
- **Pagination**: Navigate through multiple pages of pets
- **Visual Indicators**: See which pet is currently active
- **Quick Actions**: Right-click for options, left-click to spawn/despawn
- **Beautiful Design**: Clean, modern interface with color-coded elements

### Experience System
- Experience gained from killing mobs (configurable amount)
- Experience required increases exponentially with level
- Level ups increase max health
- Visual feedback when pets level up

## Support

For issues, suggestions, or contributions, please contact the plugin author.

## License

This plugin is provided as-is for use on Minecraft servers.

---

**Enjoy your pets! 🐾**

