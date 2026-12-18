# Hexcore

Minecraft NeoForge mod adding **Hexcore: Farming** and **Hexcore: Storage** — Arcane-inspired automated crop farming and linked item extraction.

## Stack

| | |
|---|---|
| Minecraft | **26.1.2** |
| Loader | **NeoForge** `26.1.2.130` |
| Java | **25** |
| Mod id | `hexcore` |
| Package | `com.justthecraft.hexcore` |
| License | MIT |

## Features

### Hexcore: Farming
- Click a **water source** to place the Hexcore **above** the water (water is not removed)
- Right-click the placed Hexcore with a seed (wheat / carrot / potato / beetroot) to **attune and turn on**
- Bound worker **sequentially** tills a **9×9**, then plants and harvests the attuned crop
- Sealed 27-slot inventory — extract only via Hexcore: Storage
- Craft an attuned Farming Hexcore alone to **unattune**

### Hexcore: Storage
- Place anywhere; **right-click an inventory** with the item (or sneak-right-click the placed Hexcore, then right-click a container) to **bind remote transfer**
- Magic particle arcs while transferring
- Pulls from same-player Farming Hexcores in the **same dimension**
- **1 stack/s** total, split evenly across that player’s Storage Hexcores

## Crafting

- **Farming:** amethyst blocks + diamonds + ender pearls + water bucket
- **Storage:** amethyst blocks + chests + hopper + ender pearls
- **Unattune:** attuned Farming Hexcore alone (shapeless special)

## Development

```bash
./gradlew build
./gradlew runClient
```

Requires JDK 25.

## Visuals

Shared block-entity renderer (floating crystalline sphere + shifting rune rings). Bound workers use the vanilla Allay model with a magical tint. Sounds are quiet crystalline remaps (no Allay chatter).
