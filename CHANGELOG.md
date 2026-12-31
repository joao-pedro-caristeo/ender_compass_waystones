# Changelog

## 1.3.0 (in progress, not released)

New
- Teleport loading. While the teleport channels, purple portal waves close in from the edges of the screen and end in a flash as you arrive. Press Esc to cancel.
- Glowing destinations. Saving a Lodestone, Respawn Anchor or named Banner sends enchantment glyphs and sparkles into it, like an enchanting table. On 1.20.6 and newer the block also shines with the enchantment glint, and keeps it while you hold the Compass nearby. On older versions the active destination gives off a few glyphs instead.

Changed
- The Compass screen now stays open while the teleport channels, instead of closing.

Fixed
- German, Spanish, French, Italian, Japanese, Korean, European Portuguese, Russian and Chinese now show every text of the new screens, the dimension names and the Banner messages, instead of English.
- On 1.12.2, 1.14.4 and 1.15.2 an empty Compass now says it saves named Banners, not Lodestones.

## 1.2.0

New
- Many more Minecraft versions. Forge: 1.12.2, 1.14.4, 1.15.2, 1.16.5, 1.17.1, 1.18.2, 1.19.2, 1.19.3, 1.19.4, 1.20.2, 1.20.4, 1.20.6, 1.21.1, 1.21.3, 1.21.4, 1.21.5, 1.21.8 and 1.21.10. Fabric: 1.14.4, 1.15.2, 1.16.5, 1.17.1, 1.18.2, 1.19.2, 1.19.3, 1.19.4, 1.20.2, 1.20.4, 1.20.6, 1.21.3, 1.21.4, 1.21.5, 1.21.8 and 1.21.10. NeoForge: 1.20.4, 1.20.6, 1.21.3, 1.21.4, 1.21.5, 1.21.8 and 1.21.10.
- Named Banners as destinations on 1.12.2, 1.14.4 and 1.15.2, where Lodestones and Respawn Anchors don't exist yet. Name a Banner on an Anvil, then Shift + right-click it with the Compass. These versions keep up to 8 destinations.
- Last death without a Recovery Compass from 1.12.2 to 1.18.2. The mod records where you died, so the Last Death row, its Go button and its teleport work there too.

## 1.1.1

- Added builds for Minecraft 1.21.11, 26.2, and 26.3 on Forge, Fabric, and NeoForge.
- Added Forge and Fabric builds for Minecraft 1.20.1, Fabric for 1.21.1, and Forge, Fabric and NeoForge for 26.4.
- Adapted the destination menu width and fuel stock placement for compact GUI scales.
- Preserved vanilla compass registration, destination memory, resource storage, navigation, and server-authoritative teleportation across supported loaders.
- Locked the active compass against inventory swaps while its menu is open and validated its identity before writing stored resources.
- Bound teleport channels to their original destination and tightened death-location, cooldown, durability, and offhand handling.
- Added a reproducible 16-target release build with checksums.

## 1.1.0

- Redesigned the Ender Compass interface in a vanilla-style layout.
