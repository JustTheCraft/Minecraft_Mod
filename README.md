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
- Place above a **water source** to activate; records placer UUID
- Tills a **9×9** of dirt/grass to farmland
- Craft with wheat seeds / carrot / potato / beetroot seeds to **attune**; craft attuned alone to **unattune**
- Bound worker plants, harvests mature crops, replants, deposits into sealed 27-slot inventory
- Inventory **not** accessible by hoppers or right-click — only via Hexcore: Storage

### Hexcore: Storage
- Place above a chest/barrel/hopper/other item capability inventory
- Pulls from same-player Farming Hexcores in the **same dimension**
- **1 stack/s** total, split evenly across that player’s Storage Hexcores
- Lightning-arc particles while transferring

## Crafting

- **Farming:** amethyst blocks + diamonds + ender pearls + water bucket
- **Storage:** amethyst blocks + chests + hopper + ender pearls
- **Attune:** Farming Hexcore + seed (shapeless special)
- **Unattune:** attuned Farming Hexcore alone

## Development

```bash
./gradlew build
./gradlew runClient
```

Requires JDK 25.

## Visuals

In-world Hexcores use a **block-entity renderer** (floating crystalline core + shifting rune rings; crop-tint when attuned). Bound workers use the **vanilla Allay model** with a magical tint and particle trail. Sounds remapped via `hexcore` events.

Remaining gaps: hand-painted Arcane textures, unique .ogg files, custom inventory icons.
