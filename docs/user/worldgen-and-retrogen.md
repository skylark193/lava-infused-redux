# World Generation & Retrogen

Lava-Infused ore veins generate in the **overworld** like granite/diorite/andesite/tuff —
they only ever replace their own base block:

| Vein | Replaces | Count / chunk | Y range | Vein size |
|---|---|---|---|---|
| Lava-Infused Stone | Stone only | 4 | −60 … 72 | 24 |
| Lava-Infused Deepslate | Deepslate only | 3 | −59 … 8 | 22 |

They look like glowing rock with dark magma veins running through them (light level 4),
so they are easy to spot once you know the pattern. Implementation details (data-driven
`minecraft:ore` features injected via a biome modifier) live in the
[developer docs](../dev/adding-content.md).

## Ore vein replacement (materials)

The six Lava-Infused [material ores](blocks-and-materials.md#lava-infused-materials)
generate **inside the vanilla vein distribution**: every vanilla
coal/redstone/lapis/diamond/iron/gold vein attempt has a **25% chance** to place the
Lava-Infused ore instead — same positions, sizes and random stream, so overall ore
density is unchanged; only the block swaps for a quarter of veins (this includes the
badlands-only `ore_gold_extra`).

Nothing needs to be enabled: this is the default behaviour in new chunks. Mining a
Lava-Infused ore drops its Lava-Infused counterpart with exactly the vanilla drop
counts and Fortune/silk behaviour.

## Retroactive generation

Worlds created **before** the mod was installed do not contain the veins. Retrogen fills
the gaps: when an already-existing overworld chunk loads, the veins are placed into it
**once** and the chunk position is recorded in level save data, so it never runs twice.
Fresh chunks are skipped entirely — normal worldgen already covers them.

All controls live in the common config (`config/lava_infused_redux-common.toml`) and are
**disabled by default**. Retrogen for a vein type runs only when *both* the master switch
and that vein type's switch are enabled:

| Option | Default | Effect |
|---|---|---|
| `retroactiveGeneration` | `false` | Master switch for all retrogen |
| `retroactiveStoneGeneration` | `false` | Retrogen of Lava-Infused Stone veins |
| `retroactiveDeepslateGeneration` | `false` | Retrogen of Lava-Infused Deepslate veins |

!!! note
    Retrogen mutates old chunks; it is opt-in for exactly that reason. Toggling a vein
    type back on after it was already applied does not re-process chunks — each chunk is
    processed at most once per vein type.

!!! tip
    Ore-vein *replacement* (the 25% material swap) is part of normal worldgen and has no
    retrogen toggle — enabling retrogen does not convert old vanilla veins, only the
    stone/deepslate vein types listed above are back-filled.
