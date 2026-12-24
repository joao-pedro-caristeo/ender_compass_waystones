# Ender Compass

**Ender Compass is a community-focused Minecraft mod created by The Steel Soul.**

This project was made for the Minecraft modding community. If you like the idea and want to help develop, improve, fix, translate, balance, or expand the mod, feel free to explore the code and contribute.

The project is inspired by the quality, attention to detail, and community-driven philosophy of mods such as Iron's Spells 'n Spellbooks.

The goal of Ender Compass is simple: **expand Minecraft's existing compass mechanics instead of replacing them.**

Rather than introducing an entirely disconnected navigation system, Ender Compass builds upon the vanilla **Compass** and **Recovery Compass**, giving these items new progression, memory, navigation, and teleportation mechanics while keeping the experience as vanilla-friendly as possible.

Ideas, pull requests, bug reports, translations, compatibility improvements, and new navigation mechanics are welcome.

---

## About Ender Compass

Ender Compass expands the vanilla **Compass** and **Recovery Compass** using persistent, synchronized item memory. Minecraft 1.20.1 uses item NBT; newer versions use Minecraft Data Components.

The mod is designed around three main concepts:

**Remember. Navigate. Travel.**

Players can save important locations, configure a compass to guide them toward stored coordinates, and use Ender-based resources to teleport to previously discovered locations.

The system is designed to complement exploration instead of removing it.

---

## Vanilla-Friendly Design

Ender Compass does not replace Minecraft's Compass or Recovery Compass with custom copies.

Instead, the mod expands the existing vanilla items.

There are:

* No replacement compass items.
* No replacement Recovery Compass.
* Vanilla Compass and Recovery Compass remain the registered items.

Each loader uses its supported item extension mechanism for compass durability and stack size.

The goal is to make the mod feel like a natural extension of Minecraft.

---

## Location Memory

Compasses can store persistent location data using Minecraft Data Components.

Stored locations are designed to contain validated navigation information such as:

* Location name
* Dimension
* Coordinates
* Location metadata
* Navigation state

Location data is persistent and synchronized between the server and client.

Private mod data uses persistent and network-synchronized `DataComponentType` implementations.

Each component provides:

* `Codec`
* `StreamCodec`
* Validation limits
* Defensive immutable copies

Serialized data is validated before being trusted by the game.

---

## Navigation

Stored locations can be selected from the compass interface.

Each saved location provides three primary actions:

### Go

Configures the compass to guide the player toward the selected location.

The compass needle points toward the stored coordinates.

The player must travel to the destination normally.

### Teleport

Teleports the player to the selected location when the required Ender resource is available.

Teleportation is designed around Minecraft's existing Ender mechanics.

The server validates the teleport request, destination, dimension, required resource, and player state.

The client never sends destination coordinates.

### Delete

Removes the selected location from the compass memory.

Deleted locations are permanently removed from the item's Data Component.

---

## Recovery Compass Integration

The vanilla Recovery Compass receives special integration with Ender Compass.

When the player dies, the death location can be stored as a temporary priority location.

The death location appears at the top of the compass location list and is visually highlighted.

The Recovery Compass continues to serve its original purpose: helping the player recover from death.

Once the player reaches the death location or teleports to it, the stored death location is automatically cleared.

The location is then removed from the priority list.

This system is designed to expand the Recovery Compass without removing its vanilla identity.

---

## Ender-Based Teleportation

Teleportation is intentionally resource-based.

Ender Compass is not designed to provide unlimited free teleportation.

The system is built around existing Minecraft Ender resources such as:

* Ender Pearls
* Chorus Fruit
* Other configurable Ender-based items

Required resources can be inserted into the compass interface and stored for teleportation use.

Teleportation consumes the appropriate resource.

The goal is to create a useful travel system while preserving exploration, resource management, and Minecraft progression.

---

## Server-Authoritative Teleportation

Ender Compass is designed with multiplayer and dedicated servers in mind.

The client never provides teleport coordinates.

A teleport request only identifies the selected stored location.

The server then:

1. Finds the compass used by the player.
2. Reads its synchronized Data Component.
3. Validates the requested location index.
4. Reads the stored server-trusted location.
5. Validates the destination dimension.
6. Checks the required Ender resource.
7. Validates player state.
8. Validates teleportation rules.
9. Consumes the required resource.
10. Performs the teleportation.

This architecture prevents clients from requesting arbitrary coordinates.

---

## Supported versions and installation

Install the matching Ender Compass JAR on both client and server. Fabric builds also require Fabric API.

| Minecraft | Loader(s) | Java |
| --- | --- | --- |
| 1.20.1 | Forge, Fabric | 17 |
| 1.21.1 | NeoForge, Fabric | 21 |
| 1.21.11 | Forge, Fabric, NeoForge | 21 |
| 26.2 | Forge, Fabric, NeoForge | 25 |
| 26.3 | Forge, Fabric, NeoForge | 25 |
| 26.4 | Forge, Fabric, NeoForge | 25 |

Register a Lodestone or a charged Nether Respawn Anchor with a nearby named Banner by sneaking and using a Compass on the block. Right-click the Compass to open destinations; sneak and right-click to open the refill interface. An installed Recovery Compass enables death-location tracking and teleportation.

Teleportation requires one Ender Pearl; crossing dimensions also consumes eight Chorus Fruit. A channel can be interrupted by movement, damage or an invalid destination. The compass has 128 durability.

## Development

The root project is NeoForge 1.21.1. Other loader and Minecraft targets are under `targets/`.

Set `JAVA_HOME_17`, `JAVA_HOME_21`, and `JAVA_HOME_25` to installed JDKs, then run:

```sh
./scripts/build-all.sh
```

The 16 release JARs and SHA-256 checksums are collected into `dist/`.

For one target, for example Fabric 1.21.1:

```sh
JAVA_HOME="$JAVA_HOME_25" ./targets/gradlew -p targets -Ptarget=fabric-1.21.1 :fabric-1.21.1:build
```

For NeoForge 1.21.1, use `JAVA_HOME="$JAVA_HOME_21" ./gradlew build`.

---

## Technical Decisions

Ender Compass follows several architectural principles.

### No Replacement Items

The mod does not register replacement versions of the vanilla Compass or Recovery Compass.

Each loader extends the vanilla item registrations through its version-specific APIs or a scoped compatibility hook.

### Loader compatibility

Loader integrations use supported events, data storage, networking APIs, and vanilla systems wherever available.

### Data Components

Private mod data uses persistent and synchronized `DataComponentType` implementations on 1.21.1 and newer, and NBT on 1.20.1.

Data structures provide:

* Disk `Codec`
* Network `StreamCodec`
* Validation
* Explicit limits
* Immutable copies

Item data is never trusted without validation.

### Server Authority

Navigation and teleportation systems are designed to be server-authoritative.

The client never provides a teleport destination coordinate.

The server always resolves the destination using data stored in the validated compass Data Component.

---

## Project Philosophy

Ender Compass should feel like a Minecraft feature.

New mechanics should build upon existing vanilla systems whenever possible.

Compass navigation should still encourage exploration.

Teleportation should consume meaningful resources.

The Recovery Compass should remain connected to death recovery.

Ender Pearls and Chorus Fruit should gain additional utility.

Progression should be understandable without requiring an external wiki.

When choosing between a completely new system and expanding an existing Minecraft mechanic, Ender Compass should prefer the existing mechanic.

---

## Contributing

Ender Compass is a community-focused project.

If you want to help improve the mod, feel free to explore the code and contribute.

Contributions may include:

* Bug fixes
* Performance improvements
* Multiplayer testing
* NeoForge compatibility
* Mod compatibility
* Translations
* Pixel art
* Interface improvements
* Animations
* Balancing
* Navigation mechanics
* Vanilla-friendly Ender mechanics
* Documentation

Ideas and experiments are welcome.

The goal is to build a polished navigation and travel system together with the Minecraft modding community.

---

## Credits

**Ender Compass was created and developed by The Steel Soul.**

Inspired by the quality, attention to detail, and community-driven spirit of Iron's Spells 'n Spellbooks and the wider Minecraft modding community.

Built for Forge, Fabric, and NeoForge using Minecraft item data and loader APIs.

Temporary project assets may include original AI-assisted pixel-art assets.

---

**Created by The Steel Soul.**
