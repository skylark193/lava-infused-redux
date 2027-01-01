# Content Guide

What the mod currently adds, and how it behaves in-world.

## Blocks

The stone-family blocks are exact copies of their vanilla counterparts (same hardness, tool,
and drop family) with one addition: they **emit light level 4** from their lava veins. Lava-Infused
Smooth Stone is the smelted form of Lava-Infused Stone and doubles as the crafting body of the
[Lava-Infuser](#lava-infusers). (The [Lava-Infused material ores and storage
blocks](#lava-infused-materials) work the same way.)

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
  Cobbled Deepslate → Lava-Infused Deepslate, and Lava-Infused Stone → Lava-Infused Smooth
  Stone (all mirror vanilla's stone-smelt values).
- **Creative tab:** a dedicated **Lava Infused Redux** tab holds every item the mod adds —
  positioned after the vanilla content tabs, as is customary for mods.
- **Textures:** each block has one master magma vein threading right through the rock (the
  orientation and path differ per block type) with thinner branches off it — short offshoots
  plus long runners that cross the whole block and continue into the next one — all in dark
  magma tones. The flow is very long, slow, and smooth: one ~14-second seamless loop with a
  glow current creeping along the channels, visibly flowing into adjacent blocks. Every
  texture tiles seamlessly with its own copies; see the
  [texture tool](development-guide.md#lava-vein-texture-tool).

## Lava-Infused materials

Six materials — **Coal, Redstone, Lapis Lazuli, Diamond, Iron and Gold** — get the full
Lava-Infused treatment: an ore block, a material item, and a storage block, each an exact
copy of its vanilla counterpart (same hardness, tool tier and drop behaviour) that glows
with light level 4 and carries the animated magma veins. Iron and Gold run the full ore →
raw → dust → **ingot** chain (like vanilla) — the ingots are the crafting material for the
[tools](#lava-infused-tools).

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
  [world generation](#world-generation)). Mining a Lava-Infused ore drops its Lava-Infused
  counterpart item — the raw ore for iron/gold — with exactly the vanilla drop
  counts/bonuses (silk keeps the ore; Fortune applies; lapis drops 4–9, redstone 4–5,
  iron/gold use vanilla's ore_drops bonus), and the tool
  tier matches vanilla (lapis needs stone, redstone and diamond need iron, iron ore needs
  stone, gold ore needs iron — vanilla 26.1 raised gold mining to iron tier).
- **Recipes:** condense 9 items → storage block (shaped 3×3), unpack block → 9 items
  (shapeless), smelt ore → 1 item (vanilla XP values), and **crush ore block → 3 items**
  in a Crusher — more total yield per vein than smelting, at the cost of the furnace XP
  (iron/gold ores crush into **3 of their dust** instead, re-smelting to 3 ingots).
- **Raw + dust chain (Iron/Gold):** Raw Lava-Infused Iron/Gold are veined copies of the
  vanilla raw items, dropped by the ores like vanilla and smeltable/blastable straight to
  the ingot (vanilla values). Crushers turn **1 raw → 2 dust** like every other raw ore in
  the pack (they ride the [dust census](#dusts-and-crushing): `raw_lava_infused_iron` →
  `dust_lava_infused_iron`), and the Lava-Infused dusts smelt/blast to the ingot too. The
  two dusts draw dedicated veined powder icons (tint baked in) instead of the generic
  tinted powder.
- **Fuel:** Lava-Infused Coal burns 12 items in vanilla furnaces (2400 ticks, via the
  NeoForge fuel data map) and gets a bonus inside this mod's machines — see
  [bonus fuel](#bonus-fuel).

## Lava-Infused tools

Each of the four material tiers — **Stone, Iron, Gold and Diamond** — is crafted as a full
tool set: pickaxe, shovel, axe, sword and hoe (20 tools total, all in the creative tab).

| Lava-Infused tier | Crafted from | Mining level | Durability | Mining speed | Enchantability |
|---|---|---|---|---|---|
| Stone | Lava-Infused Cobblestone / Cobbled Deepslate | stone | 197 (131 → **+50%**) | 5.0 (**+25%**) | 22 |
| Iron | Lava-Infused Iron Ingot | iron | 375 (250 → **+50%**) | 7.5 (**+25%**) | 22 |
| Gold | Lava-Infused Gold Ingot | gold | 48 (32 → **+50%**) | 15.0 (**+25%**) | 22 |
| Diamond | Lava-Infused Diamond | diamond | 2342 (1561 → **+50%**) | 10.0 (**+25%**) | 22 |

- **Stats:** exactly vanilla's mining level (the same blocks do or don't drop), **+50%
  durability**, **+25% mining speed**, and **gold-tool enchantability (22) for every tier**;
  attack damage matches the vanilla counterpart tier.
- **Recipes:** vanilla 26.1's exact patterns with sticks — the Lava-Infused material simply
  replaces vanilla's material tag. Stone tools accept either Lava-Infused cobble variant.
- **Repair:** each tier has its own `#lava_infused_redux:lava_infused_<tier>_tool_materials`
  tag — repairable with (and only with) the mod's own materials, so Lava-Infused ingots
  never repair vanilla tools and vanilla materials never craft Lava-Infused ones.
- **Textures:** the vanilla tool silhouette with a magma vein threaded along the blade
  (see the [texture tool](development-guide.md#lava-vein-texture-tool) — item mode keeps
  veins strictly inside each icon's alpha).

## Furnaces

Four tiers of Lava-Infused Furnace, each a full vanilla furnace in behaviour (hopper I/O,
comparator output, recipe book, light-when-lit, drop-contents) that smelts faster:

| Furnace | Default speed | Crafting |
|---|---|---|
| Lava-Infused Furnace | 150% | Ring of 8 Lava-Infused Cobblestone/Cobbled Deepslate (any mix) |
| Iron Lava-Infused Furnace | 175% | Ring of Iron Blocks around the base furnace |
| Golden Lava-Infused Furnace | 200% | Ring of Gold Blocks around the Iron furnace |
| Diamond Lava-Infused Furnace | 225% | Ring of Diamond Blocks around the Golden furnace |

- **Fuel economy:** by default each tier burns fuel proportionally faster, so *every tier
  smelts the same total items per fuel item* as a vanilla furnace. With the config toggle off,
  fuel burns at its vanilla rate and faster tiers simply smelt more per fuel. Fuel is only ever
  consumed when there is a valid recipe whose result fits — an idle furnace wastes nothing.
- **Textures:** side/top carry animated magma veins over the vanilla furnace side / the tier's
  metal block (generated by [make_furnaces.py](development-guide.md#furnace-texture-recipe));
  the front face (lit and unlit) is vanilla furnace art referenced by the model, so no vanilla
  textures are copied.
- **GUI:** an "i" button in the top-right opens a stats fly-out on the right side of the GUI:
  current speed, items still smeltable on the current fuel, remaining fuel time, time per
  item, whether fuel adjustment is on, and the [bonus fuel](#bonus-fuel) line while it is
  active. A fourth slot next to the result holds bonus outputs.
- **Mining:** a pickaxe; always drops itself.

## Crushers

Four tiers of Lava-Infused Crusher: automatic raw-ore machines that turn **1 raw ore into
2 dust** at a configurable speed. Like the furnaces they run on fuel (any furnace fuel
works); each crusher keeps pace with its same-tier furnace — one ore takes as long as one
smelt at the same speed setting (200 ticks per ore at 100%, 4/3 of a second at the default
150%) — and by default fuel burn scales with speed so every tier crushes the same number
of ores per fuel as its furnace counterpart smelts (12 ores per coal; 16 with the
[bonus fuel](#bonus-fuel)).

| Crusher | Default speed | Crafting |
|---|---|---|
| Lava-Infused Crusher | 150% | Ring of 8 Lava-Infused Stone/Deepslate (any mix) |
| Iron Lava-Infused Crusher | 175% | Ring of Iron Blocks around the base crusher |
| Golden Lava-Infused Crusher | 200% | Ring of Gold Blocks around the Iron crusher |
| Diamond Lava-Infused Crusher | 225% | Ring of Diamond Blocks around the Golden crusher |

- **Interface:** laid out exactly like the furnace GUI (same panel, same flame and
  progress arrows): raw ore top-left, fuel bottom-left, dust out the right slot, and a
  bonus output slot beside it — drawn with its own slot recess and a faint gold "+" while
  empty, so the extra output is visible even on the vanilla panel. Hoppers push ore in
  from above, fuel from the sides, and
  pull dust out below (bonus slot first). An "i" button in
  the top-right opens the same stats fly-out as the furnaces: current speed, items left on
  the current fuel, remaining fuel time, time per item, the fuel-adjustment state, and the
  [bonus fuel](#bonus-fuel) line while it is active.
  The GUI title shows the tier (Crusher / Iron Crusher / Golden Crusher / Diamond
  Crusher). Idle progress decays; no fuel is consumed while there is nothing to crush.
- **Accepted inputs:** only the mod's `lava_infused_redux:crushing` recipes — by construction
  a crusher never consumes anything else. Every raw ore detected in the game (see
  [dusts](#dusts-and-crushing) below) has one.
- **Textures:** the base is a veined Lava-Infused Stone body; upgrades are the tier's metal
  block with veins — all capped by a blender pit over glowing magma. The impeller spins
  only while the crusher is actually processing; when idle the top shows a static face
  (generated by [make_crushers.py](development-guide.md#crusher-texture-recipe)).
- **Mining:** a pickaxe, at least stone tier; always drops itself (its slots' contents spill
  like the furnaces').

## Lava-Infusers

Four tiers of Lava-Infuser: smooth-stone machines that **infuse** vanilla materials into
their Lava-Infused counterparts. They process *only* the mod's
`lava_infused_redux:infusing` recipes — standard smelting recipes never run in an infuser,
and infusing ingredients never smelt in a furnace.

| Infuser | Default speed | Crafting |
|---|---|---|
| Lava-Infuser | 100% | Ring of 8 Lava-Infused Smooth Stone around a Lava-Infused Redstone |
| Iron Lava-Infuser | 125% | 3 Lava-Infused Redstone on top, the base infuser centred, wrapped in Lava-Infused Iron storage blocks |
| Golden Lava-Infuser | 150% | Same shape around the Iron infuser, Lava-Infused Gold storage blocks |
| Diamond Lava-Infuser | 175% | Same shape around the Golden infuser, Lava-Infused Diamond storage blocks |

- **Deliberately slow:** one item takes 800 ticks (40 seconds) at 100% speed, so a single
  coal powers **2 infusions** where a vanilla furnace smelts 8. Speeds are configurable
  from 100% to 400% (like the other machines, read live), and with fuel adjustment on
  (default) *every tier infuses the same 2 items per coal*; with it off, faster tiers do
  more per fuel.
- **Infusing recipes:** vanilla Coal, Redstone, Lapis Lazuli, Diamond, Iron Ingot and Gold
  Ingot each become their glowing Lava-Infused copy (no XP — the ore path already pays it).
  The recipe type is data-driven: packs can add their own JSON recipes of type
  `lava_infused_redux:infusing` (same `ingredient`/`result`/`cookingtime` shape as smelting;
  `cookingtime` defaults to 800).
- **Interface:** the furnace GUI shell (input/fuel/result, flame and arrow), a bonus output
  slot beside the result, and the same "i" stats fly-out. Hoppers feed like the other
  machines (input from above/sides, outputs and unused fuel out the bottom, bonus slot
  first). [Bonus fuel](#bonus-fuel) behaves as in the furnaces and crushers: extended burn,
  +25% speed while burning, 10% bonus-output roll — so one Lava-Infused Coal finishes 4
  infusions at the base tier.
- **Textures:** every tier is the veined Lava-Infused Smooth Stone body colour-graded
  toward its tier (iron/gold/diamond), with the recognisable furnace face cut into the
  front (generated by [make_infusers.py](development-guide.md#lava-vein-texture-tool));
  the base tier's faces are the smooth-stone texture itself, so a base infuser tiles
  seamlessly into built smooth-stone structures.
- **JEI:** the infuser is a catalyst for an "Infusing" category listing every loaded
  infusing recipe, plus its own speed-adjusted fuel list — clicking the arrow or flame in
  its GUI opens them.
- **Mining:** a pickaxe, at least stone tier; always drops itself (its slots' contents
  spill like the other machines').

## Generators (Forge Energy)

Four tiers of Lava-Infused Generator turn **any furnace fuel** into Forge Energy right out
of the block, and push it out through the faces you configure.

| Generator | Generation | Transfer out | Buffer |
|---|---|---|---|
| Lava-Infused Generator | 128 FE/t | 256 FE/t | 2,560 FE |
| Iron Lava-Infused Generator | 256 FE/t | 512 FE/t | 5,120 FE |
| Golden Lava-Infused Generator | 512 FE/t | 1024 FE/t | 10,240 FE |
| Diamond Lava-Infused Generator | 1024 FE/t | 2048 FE/t | 20,480 FE |

- **GUI:** right-click opens the generator GUI — a fuel slot, a vertical energy bar that
  fills with the internal buffer, an "i"-style live stats fly-out like the other machines
  (stored FE, generation and transfer rates, burn time, side summary), and an "s" button
  opening the **side configuration fly-out**: all six faces listed with their mode, a
  mode-coloured chip and a preview icon of the block sitting on each face (hover a row to
  read what is connected there; click to cycle the mode).
- **Fuel:** everything that burns in a vanilla furnace burns here at its normal burn time.
  **Lava-Infused Coal** is the best fuel: it generates **+50%** power and burns **+50%**
  longer in generators. Feed it through the GUI's fuel slot (hoppers work too; the fuel
  slot is reachable from any face).
- **Per-face I/O:** a generator is a **source only** — every face starts as **Out** and
  cycling (in the side configuration fly-out or by sneak-right-clicking the face in
  world) offers just **Out ⇄ Off**. Every face refuses incoming energy no matter how
  it's configured, so a generator can never be back-fed, and two generators can never
  feed each other. The mode persists with the block.
- **Buffer and pause:** the internal buffer holds **10× the tier's transfer rate**; when
  it is full, burning *pauses* (the burn timer freezes) instead of wasting fuel. The
  generator GUI also prints the remaining burn time (in seconds) beside the burn flame,
  so you can watch the fuel state without opening the stats fly-out.
- **Visuals:** a lightning bolt on the top face is hollow while idle and pulses yellow
  while burning; the bolt texture is animated, so a running generator is obvious from
  across a field.
- **Crafting:** a ring of 8 Lava-Infused Smooth Stone around a Lava-Infused Coal; upgrades
  wrap the previous tier in a ring of Iron/Gold/Diamond Blocks.
- **Mining:** a pickaxe, at least stone tier; always drops itself — **stored FE and the face
  configuration ride on the drop** and are restored when you place it again (creative
  pick-block copies them too).

## Batteries (Forge Energy)

Four tiers of Lava-Infused Battery store FE and hand it out to adjacent devices.

| Battery | Capacity | Transfer |
|---|---|---|
| Lava-Infused Battery | 256,000 FE | 256 FE/t |
| Iron Lava-Infused Battery | 512,000 FE | 512 FE/t |
| Golden Lava-Infused Battery | 1,024,000 FE | 1024 FE/t |
| Diamond Lava-Infused Battery | 2,048,000 FE | 2048 FE/t |

- **GUI:** right-click opens the battery GUI — a vertical energy bar that fills with the
  stored charge, a **charge slot** that accepts any energy-bearing item and tops it up at
  up to the tier's transfer rate (sharing the per-tick budget with the battery's output
  faces), the "i"-style live stats fly-out like the other machines, and an "s" button
  opening the **side configuration fly-out** (six faces with mode chips and a preview
  icon of the block on each face).
- **Per-face I/O:** every face starts as **In/Out** — cables deliver energy to batteries
  and a fully configured battery is ready to relay. Click a face row in the side
  configuration fly-out — or sneak-right-click the face in-world — to cycle
  **In/Out → Off → In → Out → In/Out**. A battery only ever *actively pushes* out of
  pure **Out** faces; In/Out faces receive and answer extraction without pushing.
- **Battery → battery charging:** batteries can charge each other, both **directly**
  (an Out face against a neighbour battery's In/Out face) and **through cables** (Out
  face → network buffer → the next battery). Set a battery's far-side face to **Out**
  and it becomes a relay between two networks: generators → battery A → cables →
  battery B → cables → machines. Every hop is capped by the transfer rate, so linked
  batteries simply equalise instead of circulating energy around a loop.
- **Visuals:** a bolt on every face fills bottom-up as the battery charges (16 stages);
  stored energy also shows in the [Jade](#mod-compatibility) tooltip.
- **Crafting:** a ring of 8 Lava-Infused Smooth Stone around a Lava-Infused Redstone;
  upgrades wrap the previous tier in a ring of Iron/Gold/Diamond Blocks.
- **Mining:** a pickaxe, at least stone tier; always drops itself — **stored FE and the face
  configuration ride on the drop** and are restored when you place it again (creative
  pick-block copies them too).

## Energy Cables (Forge Energy)

Four tiers of Lava-Infused Energy Cable move FE between machines — glass-pane-style
connection arms reach out to every energy-capable neighbour, and the sleeve carries a
lava vein tinted per tier.

| Cable | Transfer per tick | Buffer per cable |
|---|---|---|
| Lava-Infused Energy Cable | 1024 FE/t | 2,048 FE |
| Iron Lava-Infused Energy Cable | 2048 FE/t | 4,096 FE |
| Golden Lava-Infused Energy Cable | 4096 FE/t | 8,192 FE |
| Diamond Lava-Infused Energy Cable | 8192 FE/t | 16,384 FE |

- **Transfer modes:** sneak-right-click a cable to cycle **First Found** (fill the first
  accepting neighbour first), **Round-Robin** (take turns between neighbours) and **Random
  Fill** (shuffle each tick) — **for the whole connected run at once**, mixed tiers
  included, and a cable placed against an existing run starts with that run's mode. The
  mode persists and shows in Jade tooltips.
- **Network buffer:** a connected run of cables acts as **one shared FE pool** — each
  cable adds 2× its transfer rate to the run's capacity (the buffer column above; the
  mixed-tier total just sums per cable). Generators and other producers deposit into the
  pool, and while anything is stored the run spends it once per tick toward every
  attached consumer (each cable at up to its own tier rate), so long cable runs ride out
  bursts without needing a battery at every drop-off. A run with nowhere to spend parks
  the energy until a consumer appears; the buffer never overflows its capacity, its
  contents survive chunk unloads, splits and merges conserve it, and other mods can
  extract from it. The pool shows in the cable's Jade tooltip. This costs nothing while
  idle — the distribution pass is only scheduled when the buffer actually holds energy.
- **No loops:** energy inside a run never bounces face-to-face between its own cables
  (the pool is the only path), consumers accept bounded amounts, and generators refuse
  every incoming insert — so rings and meshes are harmless and a network can only drain
  as fast as real consumers take.
- **Crafting:** a row of Lava-Infused Smooth Stone + Lava-Infused Redstone + Smooth Stone
  makes **6** cables; stacking a tier block over the previous cable makes **4** of the next
  tier.
- **Mining:** a pickaxe (any tier); always drops itself.

All FE values above are defaults — see [Configuration](#configuration) — and every machine
re-reads them live. The FE network uses NeoForge 26.1's native `EnergyHandler` capability
(`#neoforge:energy_handler`), so generators, cables and batteries interoperate with any
Forge Energy device from other mods (generators and machines of other mods, energy pipes,
etc.).

## Dusts and crushing

Raw-ore dust coverage is **automatic** and cross-mod:

- At startup the mod scans every loaded mod's items for raw ores (`raw_<material>` naming,
  other mods included) and makes sure a dust exists for each material:
  an existing dust from another mod (e.g. FTB Materials' `<material>_dust`) is **reused**,
  otherwise a plain `lava_infused_redux:dust_<material>` item is registered, drawn with the
  mod's single generic dust icon tinted per material.
- The mod's own raw ores are part of the census too: `raw_lava_infused_iron` /
  `raw_lava_infused_gold` give `dust_lava_infused_iron` / `dust_lava_infused_gold`, which
  draw **dedicated veined powder icons** (material colour baked into the texture) instead
  of the tinted generic powder, and whose smelting/blasting recipes ship pre-generated —
  the injection notices they exist and skips its own duplicate.
- A **crushing recipe** (1 raw ore → 2 dust) is injected for **every detected raw-ore item**
  — including other mods' own `raw_<material>` items, each of which gets its own recipe.
- For every dust a **dust → ingot smelting** recipe is injected (via `#c:dusts/<material>`
  and `#c:ingots/<material>` when present) — unless the game already smelts that dust, in
  which case nothing is added.
- Dusts this mod registers are tagged `#c:dusts` and `#c:dusts/<material>` and appear in the
  Lava Infused Redux creative tab.
- **Adding/removing mods is safe the Lava-Infused way:** our dust items exist for every
  raw-ore material and never disappear when other mods come or go — if a mod like
  FTB Materials provides its own dust for a material, both dusts sit side by side, both
  smelt, and crushing one in a Crusher gives you the other 1:1, in either direction.
  (The reverse — the *other* mod's dusts — can't be rescued when that mod is removed;
  convert before uninstalling.)
- Every crushing recipe, including those conversions, is listed in JEI's **Crushing**
  category (see [mod compatibility](#mod-compatibility)) — and the game test server logs
  every loaded crushing recipe id (`lava_infused_redux:crushing/...`) when diagnosing a
  pack where a recipe seems missing.

!!! note
    Tint colors for the generic dust icon are curated for the materials known when this mod
    is built; a dust from a mod installed later still works and shows with the default
    light-gray tint until textures are regenerated.

## Bonus fuel

**Lava-Infused Coal** is a special fuel inside this mod's machines (furnaces and crushers):

- It burns **16 items' worth** (3200 ticks) instead of the standard 12 (2400 ticks) that
  vanilla furnaces — and this mod's own JEI fuel lists — see. With fuel-to-speed
  adjustment on (the default), items-per-fuel stays constant across tiers either way.
- While a fuel cycle burns it, the machine runs **+25% faster** than its configured tier
  speed (e.g. a 150% crusher runs at 175%).
- Each finished recipe has a **10% chance** of producing its output a second time into the
  machine's **bonus output slot** — the fourth slot beside the normal output.
- A recipe (or fuel cycle) only starts when **both** output slots have room, so bonus
  results are never voided. Hoppers pull the bonus slot before the normal one.
- The bonus applies per fuel cycle: it turns on when Lava-Infused Coal ignites and off
  when that fuel burns out. Vanilla furnaces get only the standard 2400-tick burn — the
  bonus is this mod's machines recognizing the fuel. The stats fly-out and Jade show a
  bonus-fuel line while it is active.

## Configuration

Common config `config/lava_infused_redux-common.toml`. Furnace, crusher, infuser and all
Forge Energy options apply live — no restart needed — and the GUIs, Jade tooltips and JEI
pages always show the server's current values (FE pages refresh with `/jei reload`).

| Option | Range / default | Effect |
|---|---|---|
| `baseFurnaceSpeedPercent` | 100–400 / 150 | Base furnace smelting speed |
| `ironFurnaceSpeedPercent` | 100–400 / 175 | Iron furnace speed |
| `goldFurnaceSpeedPercent` | 100–400 / 200 | Golden furnace speed |
| `diamondFurnaceSpeedPercent` | 100–400 / 225 | Diamond furnace speed |
| `adjustFurnaceFuelToSpeed` | `true` | Divide burn time by the speed factor so items-per-fuel stays constant |
| `baseCrusherSpeedPercent` | 100–400 / 150 | Base crusher crushing speed |
| `ironCrusherSpeedPercent` | 100–400 / 175 | Iron crusher speed |
| `goldCrusherSpeedPercent` | 100–400 / 200 | Golden crusher speed |
| `diamondCrusherSpeedPercent` | 100–400 / 225 | Diamond crusher speed |
| `adjustCrusherFuelToSpeed` | `true` | Divide crusher burn time by the speed factor so items-per-fuel stays constant |
| `baseInfuserSpeedPercent` | 100–400 / 100 | Base infuser infusing speed (100% = 800 ticks per item) |
| `ironInfuserSpeedPercent` | 100–400 / 125 | Iron infuser speed |
| `goldInfuserSpeedPercent` | 100–400 / 150 | Golden infuser speed |
| `diamondInfuserSpeedPercent` | 100–400 / 175 | Diamond infuser speed |
| `adjustInfuserFuelToSpeed` | `true` | Divide infuser burn time by the speed factor so every tier infuses the same 2 items per coal |
| `baseGeneratorFePerTick` | 1–100000 / 128 | Base generator FE produced per tick while burning |
| `ironGeneratorFePerTick` | 1–100000 / 256 | Iron generator FE/t |
| `goldGeneratorFePerTick` | 1–100000 / 512 | Golden generator FE/t |
| `diamondGeneratorFePerTick` | 1–100000 / 1024 | Diamond generator FE/t |
| `baseGeneratorTransferFePerTick` | 1–100000 / 256 | Base generator FE/t across its faces |
| `ironGeneratorTransferFePerTick` | 1–100000 / 512 | Iron generator transfer FE/t |
| `goldGeneratorTransferFePerTick` | 1–100000 / 1024 | Golden generator transfer FE/t |
| `diamondGeneratorTransferFePerTick` | 1–100000 / 2048 | Diamond generator transfer FE/t |
| `baseGeneratorCoalBonusPercent` | 0–1000 / 50 | Lava-Infused Coal output + burn-time bonus in the base generator |
| `ironGeneratorCoalBonusPercent` | 0–1000 / 50 | …in the Iron generator |
| `goldGeneratorCoalBonusPercent` | 0–1000 / 50 | …in the Golden generator |
| `diamondGeneratorCoalBonusPercent` | 0–1000 / 50 | …in the Diamond generator |
| `baseBatteryCapacityFe` | 1000–100000000 / 256000 | Base battery FE capacity (shrinking it keeps any leftover charge) |
| `ironBatteryCapacityFe` | 1000–100000000 / 512000 | Iron battery capacity |
| `goldBatteryCapacityFe` | 1000–100000000 / 1024000 | Golden battery capacity |
| `diamondBatteryCapacityFe` | 1000–100000000 / 2048000 | Diamond battery capacity |
| `baseBatteryTransferFePerTick` | 1–1000000 / 256 | Base battery FE/t accepted and pushed |
| `ironBatteryTransferFePerTick` | 1–1000000 / 512 | Iron battery transfer FE/t |
| `goldBatteryTransferFePerTick` | 1–1000000 / 1024 | Golden battery transfer FE/t |
| `diamondBatteryTransferFePerTick` | 1–1000000 / 2048 | Diamond battery transfer FE/t |
| `baseCableTransferFePerTick` | 1–1000000 / 1024 | Base cable FE/t carried past |
| `ironCableTransferFePerTick` | 1–1000000 / 2048 | Iron cable FE/t |
| `goldCableTransferFePerTick` | 1–1000000 / 4096 | Golden cable FE/t |
| `diamondCableTransferFePerTick` | 1–1000000 / 8192 | Diamond cable FE/t |

!!! note
   JEI's speed-adjusted fuel lists and FE description pages are computed when JEI loads;
   after changing speeds, the adjustment toggle or any FE option, run `/jei reload` to
   refresh them.

## Mod compatibility

- **JEI** (optional): every furnace appears as a smelting catalyst. In the machine GUIs
  both the progress arrow and the flame are clickable: the arrow opens what that machine
  makes (smelting for furnaces, the mod's **Crushing** category for crushers — raw ore →
  dust, lava-infused ore blocks → materials, and the cross-mod dust conversions — and the
  mod's **Infusing** category for infusers — vanilla materials → their Lava-Infused
  copies), and the flame opens a **per-tier fuel list** showing every fuel with the burn
  time and items-per-fuel that exact machine gets — computed from the current speed and
  fuel-adjustment config (run `/jei reload` after changing it). Lava-Infused Coal is
  flagged as a bonus fuel there, with its machine-only burn time and speed boost. Every
  furnace, crusher and infuser is a catalyst for its own categories, so looking up any of
  them or any dust in JEI shows how it is processed. The JEI panel is kept clear of the
  stats fly-out while it is open. Pressing **i** on mod items opens themed **description
  pages** — Lava-Infused worldgen (on the ores), the raw/dust/ingot chain (on those
  items, including our legacy cross-mod dusts), the glowing stone family (on its five
  blocks), furnaces, crushers and infusers each at their live configured speed, the bonus
  fuel (on Lava-Infused Coal), the tool rules (on all 20 tools), the plain material
  round-trips, and the Forge Energy **generators, batteries and cables** each at their
  live configured FE rates — so every block and item in the mod carries an info page and
  the mod's core knowledge is readable inside JEI itself. Run `/jei reload` after config
  changes to refresh the machine and FE pages' numbers.
- **Jade** (optional): looking at any furnace shows its smelting speed and — while lit — the
  items its current fuel can still finish and the remaining burn time; looking at any
  crusher or Lava-Infuser does the same for crushing and infusing. All three add a line
  while Lava-Infused Coal bonus fuel is active. The Forge Energy blocks have their own
  tooltips: generators show stored FE/buffer, live generation and transfer rates, the
  remaining burn time, and **the mode of the face you're looking at**; batteries show
  stored FE/capacity, the transfer rate, **the looked-at face's mode** and how many
  faces are In/Out/Off; cables show their transfer rate, current transfer mode and the
  run's shared network buffer.
- **Forge Energy interop:** all FE content runs on NeoForge 26.1's native energy
  capability (`EnergyHandler` at `#neoforge:energy_handler`, the transactional successor to
  the deprecated `IEnergyStorage`), with plain FE units — so other mods' FE generators,
  machines and conduits plug straight into lava cables and batteries, and other mods'
  machines can even drain a generator's Out faces directly.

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

### Ore vein replacement (materials)

The six Lava-Infused material ores generate **inside the vanilla vein distribution**:
every vanilla coal/redstone/lapis/diamond/iron/gold vein attempt has a **25% chance** to
place the Lava-Infused ore instead — same positions, sizes and random stream, so overall
ore density is unchanged; only the block swaps for a quarter of veins (this includes the
badlands-only `ore_gold_extra`).

Mechanically: the sixteen vanilla overworld placed features for those materials are removed
(`neoforge:remove_features`) and re-added under the mod's namespace with identical
placement lists, sitting on a vanilla `minecraft:random_selector` configured feature that
picks between the vanilla vein (default) and an identical Lava-Infused ore vein (25%). No
custom feature code and no changes to vanilla's ore rates.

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
