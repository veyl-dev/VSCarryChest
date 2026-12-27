# VSCarryChest

A lightweight Paper/Purpur plugin that lets players pick up and relocate single chests, trapped chests, and barrels while preserving their contents.

## Requirements
- Paper or Purpur 1.21.11
- Java 21

## Build
```bash
mvn clean package
```
The release artifact is `target/VSCarryChest-1.0.0.jar`.

## Usage
- Sneak + left-click a supported container with an empty hand to pick it up.
- Sneak + right-click a block to place it on the block above.
- `/carrychest` or `/cc` displays help.
- `/cc reset` safely restores a carried container.
- `/cc reload` reloads configuration (admin permission).

## Permissions
- `vscarrychest.use` — use carry mechanics (default: true).
- `vscarrychest.admin` — reload configuration (default: op).

## Compatibility
The plugin uses server-side Bukkit/Paper APIs and has no Java-client-only features. Java and Bedrock players connected through Geyser/Floodgate use the same server-side interaction flow.

## Safety and limitations
- Double chests are rejected.
- Container contents are moved, not copied.
- On disconnect/death, the container is restored nearby; if no safe space is available, its contents and container item are dropped.
- The original Skript's ChestLock variable integration is not portable to a standalone Java plugin. Protection plugins can still cancel the block interaction event to prevent pickup/placement.
- Compilation is configured in GitHub Actions. No in-game test is claimed.

Author: Veyl Studio  
Version: 1.0.0