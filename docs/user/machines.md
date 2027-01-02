# Machines

Four families of fuel-powered machines: [Furnaces](#furnaces),
[Crushers](#crushers) and [Lava-Infusers](#lava-infusers) — all sharing the
[bonus fuel](#bonus-fuel) perk — plus the energy-producing
[Generators](forge-energy.md#generators-forge-energy) in the Forge Energy chapter.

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
  smelts the same total items per fuel item* as a vanilla furnace. With the config toggle
  off, fuel burns at its vanilla rate and faster tiers simply smelt more per fuel. Fuel
  is only ever consumed when there is a valid recipe whose result fits — an idle furnace
  wastes nothing.
- **Textures:** side/top carry animated magma veins over the vanilla furnace side / the
  tier's metal block; the front face (lit and unlit) is vanilla furnace art referenced by
  the model, so no vanilla textures are copied (how that is produced:
  [texture tools](../dev/texture-tools.md#furnace-texture-recipe)).
- **GUI:** an "i" button in the top-right opens a stats fly-out on the right side of the
  GUI: current speed, items still smeltable on the current fuel, remaining fuel time,
  time per item, whether fuel adjustment is on, and the
  [bonus fuel](#bonus-fuel) line while it is active. A fourth slot next to the result
  holds bonus outputs.
- **Mining:** a pickaxe; always drops itself.

## Crushers

Four tiers of Lava-Infused Crusher: automatic raw-ore machines that turn **1 raw ore
into 2 dust** at a configurable speed. Like the furnaces they run on fuel (any furnace
fuel works); each crusher keeps pace with its same-tier furnace — one ore takes as long
as one smelt at the same speed setting (200 ticks per ore at 100%, 4/3 of a second at
the default 150%) — and by default fuel burn scales with speed so every tier crushes the
same number of ores per fuel as its furnace counterpart smelts (12 ores per coal; 16 with
the [bonus fuel](#bonus-fuel)).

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
  from above, fuel from the sides, and pull dust out below (bonus slot first). An "i"
  button in the top-right opens the same stats fly-out as the furnaces: current speed,
  items left on the current fuel, remaining fuel time, time per item, the
  fuel-adjustment state, and the [bonus fuel](#bonus-fuel) line while it is active. The
  GUI title shows the tier (Crusher / Iron Crusher / Golden Crusher / Diamond Crusher).
  Idle progress decays; no fuel is consumed while there is nothing to crush.
- **Accepted inputs:** only the mod's `lava_infused_redux:crushing` recipes — by
  construction a crusher never consumes anything else. Every raw ore detected in the game
  (see [dusts and crushing](compatibility.md#dusts-and-crushing)) has one.
- **Textures:** the base is a veined Lava-Infused Stone body; upgrades are the tier's
  metal block with veins — all capped by a blender pit over glowing magma. The impeller
  spins only while the crusher is actually processing; when idle the top shows a static
  face.
- **Mining:** a pickaxe, at least stone tier; always drops itself (its slots' contents
  spill like the furnaces').

## Lava-Infusers

Four tiers of Lava-Infuser: smooth-stone machines that **infuse** vanilla materials into
their Lava-Infused counterparts. They process *only* the mod's
`lava_infused_redux:infusing` recipes — standard smelting recipes never run in an
infuser, and infusing ingredients never smelt in a furnace.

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
- **Infusing recipes:** vanilla Coal, Redstone, Lapis Lazuli, Diamond, Iron Ingot and
  Gold Ingot each become their glowing Lava-Infused copy (no XP — the ore path already
  pays it). The recipe type is data-driven: packs can add their own JSON recipes of type
  `lava_infused_redux:infusing` (same `ingredient`/`result`/`cookingtime` shape as
  smelting; `cookingtime` defaults to 800).
- **Interface:** the furnace GUI shell (input/fuel/result, flame and arrow), a bonus
  output slot beside the result, and the same "i" stats fly-out. Hoppers feed like the
  other machines (input from above/sides, outputs and unused fuel out the bottom, bonus
  slot first). [Bonus fuel](#bonus-fuel) behaves as in the furnaces and crushers:
  extended burn, +25% speed while burning, 10% bonus-output roll — so one Lava-Infused
  Coal finishes 4 infusions at the base tier.
- **Textures:** every tier is the veined Lava-Infused Smooth Stone body colour-graded
  toward its tier (iron/gold/diamond), with the recognisable furnace face cut into the
  front; the base tier's faces are the smooth-stone texture itself, so a base infuser
  tiles seamlessly into built smooth-stone structures.
- **JEI:** the infuser is a catalyst for an "Infusing" category listing every loaded
  infusing recipe, plus its own speed-adjusted fuel list — clicking the arrow or flame in
  its GUI opens them.
- **Mining:** a pickaxe, at least stone tier; always drops itself (its slots' contents
  spill like the other machines').

## Bonus fuel

**Lava-Infused Coal** is a special fuel inside this mod's machines (furnaces, crushers
and infusers):

- It burns **16 items' worth** (3200 ticks) instead of the standard 12 (2400 ticks) that
  vanilla furnaces — and this mod's own JEI fuel lists — see. With fuel-to-speed
  adjustment on (the default), items-per-fuel stays constant across tiers either way.
- While a fuel cycle burns it, the machine runs **+25% faster** than its configured tier
  speed (e.g. a 150% crusher runs at 175%).
- Each finished recipe has a **10% chance** of producing its output a second time into
  the machine's **bonus output slot** — the fourth slot beside the normal output.
- All three bonus values — burn time, speed bonus and double-output chance — are
  **configurable per machine family** (`furnaceCoalBonus*`, `crusherCoalBonus*`,
  `infuserCoalBonus*` options; see the
  [configuration reference](configuration-reference.md)), and can be changed on the
  fly in chat: `/lavaconfig set furnaces.furnaceCoalBonusOutputChancePercent 25`.
- A recipe (or fuel cycle) only starts when **both** output slots have room, so bonus
  results are never voided. Hoppers pull the bonus slot before the normal one.
- The bonus applies per fuel cycle: it turns on when Lava-Infused Coal ignites and off
  when that fuel burns out. Vanilla furnaces get only the standard 2400-tick burn — the
  bonus is this mod's machines recognizing the fuel. The stats fly-out and Jade show a
  bonus-fuel line while it is active.

In [generators](forge-energy.md#generators-forge-energy), Lava-Infused Coal behaves
differently (and better): **+50% power and +50% burn time**, per-tier configurable.
