# Blocks, Ores & Tools

## The Lava-Infused stone family

The stone-family blocks are exact copies of their vanilla counterparts (same hardness,
tool, and drop family) with one addition: they **emit light level 4** from their lava
veins. Lava-Infused Smooth Stone is the smelted form of Lava-Infused Stone and doubles
as the crafting body of the [Lava-Infuser](machines.md#lava-infusers). (The
[Lava-Infused material ores and storage blocks](#lava-infused-materials) work the same
way.)

| Block | Behavior |
|---|---|
| Lava-Infused Stone | Drops Lava-Infused Cobblestone; drops itself with Silk Touch |
| Lava-Infused Cobblestone | Drops itself |
| Lava-Infused Deepslate | Drops Lava-Infused Cobbled Deepslate; drops itself with Silk Touch |
| Lava-Infused Cobbled Deepslate | Drops itself |
| Lava-Infused Smooth Stone | Drops itself (like vanilla smooth stone) |

- **Mining:** a pickaxe, and at least **stone tier** (wooden picks are too slow, via the
  `incorrect_for_wooden_tool` convention).
- **Recipes:** smelting Lava-Infused Cobblestone → Lava-Infused Stone, Lava-Infused
  Cobbled Deepslate → Lava-Infused Deepslate, and Lava-Infused Stone → Lava-Infused
  Smooth Stone (all mirror vanilla's stone-smelt values).
- **Creative tab:** a dedicated **Lava Infused Redux** tab holds every item the mod adds —
  positioned after the vanilla content tabs, as is customary for mods.
- **Textures:** each block has one master magma vein threading right through the rock (the
  orientation and path differ per block type) with thinner branches off it — short
  offshoots plus long runners that cross the whole block and continue into the next one —
  all in dark magma tones. The flow is very long, slow, and smooth: one ~14-second
  seamless loop with a glow current creeping along the channels, visibly flowing into
  adjacent blocks. Every texture tiles seamlessly with its own copies; the whole look is
  produced by the [procedural texture pipeline](../dev/texture-tools.md#lava-vein-texture-tool).

## Lava-Infused materials

Six materials — **Coal, Redstone, Lapis Lazuli, Diamond, Iron and Gold** — get the full
Lava-Infused treatment: an ore block, a material item, and a storage block, each an
exact copy of its vanilla counterpart (same hardness, tool tier and drop behaviour) that
glows with light level 4 and carries the animated magma veins. Iron and Gold run the
full ore → raw → dust → **ingot** chain (like vanilla) — the ingots are the crafting
material for the [tools](#lava-infused-tools).

| Material | Ore → item | Storage block |
|---|---|---|
| Coal | Lava-Infused Coal Ore → Lava-Infused Coal | Lava-Infused Block of Coal |
| Redstone | Lava-Infused Redstone Ore → Lava-Infused Redstone | Lava-Infused Block of Redstone |
| Lapis Lazuli | Lava-Infused Lapis Lazuli Ore → Lava-Infused Lapis Lazuli | Lava-Infused Block of Lapis |
| Diamond | Lava-Infused Diamond Ore → Lava-Infused Diamond | Lava-Infused Block of Diamond |
| Iron | Lava-Infused Iron Ore → Raw Lava-Infused Iron → Lava-Infused Iron Dust → Ingot | Lava-Infused Block of Iron |
| Gold | Lava-Infused Gold Ore → Raw Lava-Infused Gold → Lava-Infused Gold Dust → Ingot | Lava-Infused Block of Gold |

- **Worldgen:** these ores do **not** add new veins — instead **25% of the vanilla veins**
  of each material in the overworld are replaced with the Lava-Infused version (see
  [world generation](worldgen-and-retrogen.md#ore-vein-replacement-materials)). Mining a
  Lava-Infused ore drops its Lava-Infused counterpart item — the raw ore for iron/gold —
  with exactly the vanilla drop counts/bonuses (silk keeps the ore; Fortune applies;
  lapis drops 4–9, redstone 4–5, iron/gold use vanilla's ore_drops bonus), and the tool
  tier matches vanilla (lapis needs stone, redstone and diamond need iron, iron ore needs
  stone, gold ore needs iron — vanilla 26.1 raised gold mining to iron tier).
- **Recipes:** condense 9 items → storage block (shaped 3×3), unpack block → 9 items
  (shapeless), smelt ore → 1 item (vanilla XP values), and **crush ore block → 3 items**
  in a [Crusher](machines.md#crushers) — more total yield per vein than smelting, at the
  cost of the furnace XP (iron/gold ores crush into **3 of their dust** instead,
  re-smelting to 3 ingots).
- **Raw + dust chain (Iron/Gold):** Raw Lava-Infused Iron/Gold are veined copies of the
  vanilla raw items, dropped by the ores like vanilla and smeltable/blastable straight to
  the ingot (vanilla values). Crushers turn **1 raw → 2 dust** like every other raw ore
  in the pack (they ride the [dust census](compatibility.md#dusts-and-crushing):
  `raw_lava_infused_iron` → `dust_lava_infused_iron`), and the Lava-Infused dusts
  smelt/blast to the ingot too. The two dusts draw dedicated veined powder icons (tint
  baked in) instead of the generic tinted powder.
- **Fuel:** Lava-Infused Coal burns 12 items in vanilla furnaces (2400 ticks, via the
  NeoForge fuel data map) and gets a bonus inside this mod's machines — see
  [bonus fuel](machines.md#bonus-fuel).

## Lava-Infused tools

Each of the four material tiers — **Stone, Iron, Gold and Diamond** — is crafted as a
full tool set: pickaxe, shovel, axe, sword and hoe (20 tools total, all in the creative
tab).

| Lava-Infused tier | Crafted from | Mining level | Durability | Mining speed | Enchantability |
|---|---|---|---|---|---|
| Stone | Lava-Infused Cobblestone / Cobbled Deepslate | stone | 197 (131 → **+50%**) | 5.0 (**+25%**) | 22 |
| Iron | Lava-Infused Iron Ingot | iron | 375 (250 → **+50%**) | 7.5 (**+25%**) | 22 |
| Gold | Lava-Infused Gold Ingot | gold | 48 (32 → **+50%**) | 15.0 (**+25%**) | 22 |
| Diamond | Lava-Infused Diamond | diamond | 2342 (1561 → **+50%**) | 10.0 (**+25%**) | 22 |

- **Stats:** exactly vanilla's mining level (the same blocks do or don't drop), **+50%
  durability**, **+25% mining speed**, and **gold-tool enchantability (22) for every
  tier**; attack damage matches the vanilla counterpart tier.
- **Enchanting & interop:** every Lava-Infused tool is registered in vanilla's tool-type
  tags (`#minecraft:pickaxes`, `#minecraft:swords`, `#minecraft:axes`,
  `#minecraft:shovels`, `#minecraft:hoes`) — the tags enchantment applicability is driven
  from — so enchanting tables, anvils and `/enchant` accept exactly the enchantments the
  vanilla counterpart accepts (Efficiency, Sharpness, Unbreaking, Mending, Fortune,
  Looting…), JEI lists the same compatibility, and other mods' tool/enchantment addons
  see our tools as the tool they are (the matching `#c:` tags are registered too).
- **Recipes:** vanilla 26.1's exact patterns with sticks — the Lava-Infused material
  simply replaces vanilla's material tag. Stone tools accept either Lava-Infused cobble
  variant.
- **Repair:** each tier has its own `#lava_infused_redux:lava_infused_<tier>_tool_materials`
  tag — repairable with (and only with) the mod's own materials, so Lava-Infused ingots
  never repair vanilla tools and vanilla materials never craft Lava-Infused ones.
- **Textures:** the vanilla tool silhouette with a magma vein threaded along the blade
  (the [texture pipeline](../dev/texture-tools.md#lava-vein-texture-tool) keeps veins
  strictly inside each icon's alpha).

### The Lava-Infused Drill (test content)

Beyond the tiered sets sits one special tool: the **Lava-Infused Drill**, a 3D
mining-drill model with animated lava veins on its housing, a diamond tip and a bit
that spins while you mine. It mines everything a diamond pickaxe, shovel **and** axe
may mine at our diamond speed, hits for exactly 1 damage — and runs on Forge Energy
instead of durability: it drains FE per block broken and recharges in a battery's
charge slot. It's deliberately in testing: **no crafting recipe yet** (creative tab
only). See [Forge Energy — the Lava-Infused Drill](forge-energy.md#the-lava-infused-drill-test-content)
for the FE costs and enchantment interaction.
