# Content Guide

What the mod currently adds, and how it behaves in-world.

## Blocks

All four blocks are exact copies of their vanilla counterparts (same hardness, tool, and
drop family) with one addition: they **emit light level 4** from their lava veins.

| Block | Behavior |
|---|---|
| Lava-Infused Stone | Drops Lava-Infused Cobblestone; drops itself with Silk Touch |
| Lava-Infused Cobblestone | Drops itself |
| Lava-Infused Deepslate | Drops Lava-Infused Cobbled Deepslate; drops itself with Silk Touch |
| Lava-Infused Cobbled Deepslate | Drops itself |

- **Mining:** a pickaxe, and at least **stone tier** (wooden picks are too slow, via the
  `incorrect_for_wooden_tool` convention).
- **Recipes:** smelting Lava-Infused Cobblestone → Lava-Infused Stone and Lava-Infused
  Cobbled Deepslate → Lava-Infused Deepslate (mirrors vanilla cobblestone → stone).
- **Creative tab:** a dedicated **Lava Infused Redux** tab (before Building Blocks) holds all
  four items.
- **Textures:** each block has one master magma vein threading right through the rock (the
  orientation and path differ per block type) with thinner branches off it — short offshoots
  plus long runners that cross the whole block and continue into the next one — all in dark
  magma tones. The flow is very long, slow, and smooth: one ~14-second seamless loop with a
  glow current creeping along the channels, visibly flowing into adjacent blocks. Every
  texture tiles seamlessly with its own copies; see the
  [texture tool](development-guide.md#lava-vein-texture-tool).

## World generation

Lava-Infused ore veins generate in the **overworld** like granite/diorite/andesite/tuff —
they only ever replace their own base block:

| Vein | Replaces | Count / chunk | Y range | Vein size |
|---|---|---|---|---|
| Lava-Infused Stone | Stone only | 4 | −60 … 72 | 24 |
| Lava-Infused Deepslate | Deepslate only | 3 | −59 … 8 | 22 |

Implementation: data-driven `minecraft:ore` configured/placed features (datagenned JSON under
`worldgen/`), injected into every overworld biome through a NeoForge biome modifier
(`neoforge:add_features`, step `underground_ores`).

## Retroactive generation

Worlds created **before** the mod was installed do not contain the veins. Retrogen fills the
gaps: when an already-existing overworld chunk loads, the veins are placed into it **once**
and the chunk position is recorded in level save data, so it never runs twice. Fresh chunks
are skipped entirely — normal worldgen already covers them.

All controls live in the common config (`config/lava_infused_redux-common.toml`) and are
**disabled by default**. Retrogen for a vein type runs only when *both* the master switch and
that vein type's switch are enabled:

| Option | Default | Effect |
|---|---|---|
| `retroactiveGeneration` | `false` | Master switch for all retrogen |
| `retroactiveStoneGeneration` | `false` | Retrogen of Lava-Infused Stone veins |
| `retroactiveDeepslateGeneration` | `false` | Retrogen of Lava-Infused Deepslate veins |

!!! note
   Retrogen mutates old chunks; it is opt-in for exactly that reason. Toggling a vein type
   back on after it was already applied does not re-process chunks — each chunk is processed
   at most once per vein type.
