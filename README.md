# Ender Compass

**Ender Compass is a community-focused Minecraft mod created by The Steel Soul.**

This project was made for the Minecraft modding community. If you like the idea and want to help develop, improve, fix, translate, balance, or expand the mod, feel free to explore the code and contribute.

The project is inspired by the quality, attention to detail, and community-driven philosophy of mods such as Iron's Spells 'n Spellbooks.

The goal of Ender Compass is simple: **expand Minecraft's existing compass mechanics instead of replacing them.**

Rather than introducing an entirely disconnected navigation system, Ender Compass builds upon the vanilla **Compass** and **Recovery Compass**, giving these items new progression, memory, navigation, and teleportation mechanics while keeping the experience as vanilla-friendly as possible.

Ideas, pull requests, bug reports, translations, compatibility improvements, and new navigation mechanics are welcome.

---

## About Ender Compass

Ender Compass is a NeoForge mod for Minecraft Java 1.21.1 that expands the vanilla **Compass** and **Recovery Compass** using persistent memory powered by Minecraft Data Components.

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
* No Mixins required for the core item modifications.

Vanilla item behavior is extended using NeoForge's `ModifyDefaultComponentsEvent`.

This allows Ender Compass to modify the default component configuration of the existing Minecraft item registrations while preserving compatibility with the vanilla item system.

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

## Current Development Status

Ender Compass is currently under active development.

The repository contains the compilable technical foundation of the mod.

Currently implemented foundations include:

* Official NeoForge MDK structure
* Server configuration
* Safe modification of vanilla item default components
* Persistent Data Components
* Network synchronization codecs
* Immutable and validated data models
* Translation infrastructure

The following systems are still under development:

* Complete location anchor flow
* Compass interface
* Location navigation
* Compass needle targeting
* Teleportation system
* Recovery Compass death integration
* Ender resource storage
* Smithing Table progression
* Complete multiplayer validation
* Full GameTest coverage

See `PLAN.md` for the current implementation roadmap.

---

## Development

Ender Compass requires **JDK 21**.

Configure `JAVA_HOME`:

```sh id="9dzp6m"
export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
```

Available Gradle tasks:

```sh id="a7p4x1"
./gradlew build
./gradlew runClient
./gradlew runServer
./gradlew runGameTestServer
./gradlew runData
```

The compiled mod artifact is generated in:

```text
build/libs/
```

---

## Technical Decisions

Ender Compass follows several architectural principles.

### No Replacement Items

The mod does not register replacement versions of the vanilla Compass or Recovery Compass.

NeoForge's `ModifyDefaultComponentsEvent` is used to safely modify the default components of the vanilla item registrations.

### No Core Mixins

The core compass extension architecture does not depend on Mixins.

Whenever possible, NeoForge events, Data Components, networking APIs, and vanilla systems are preferred.

### Data Components

Private mod data uses persistent and synchronized `DataComponentType` implementations.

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

Built using NeoForge and Minecraft's Data Component system.

Temporary project assets may include original AI-assisted pixel-art assets.

---

**Created by The Steel Soul.**
