# Forge Energy

Three block families carry Forge Energy (FE): [Generators](#generators-forge-energy)
make it from fuel, [Batteries](#batteries-forge-energy) store it, and
[Energy Cables](#energy-cables-forge-energy) move it. Everything runs on NeoForge
26.1's native `EnergyHandler` capability, so any other mod's FE device plugs straight in
(see [compatibility](compatibility.md#forge-energy-interop)).

## Generators (Forge Energy)

Four tiers of Lava-Infused Generator turn **any furnace fuel** into Forge Energy right
out of the block, and push it out through the faces you configure.

| Generator | Generation | Transfer out | Buffer |
|---|---|---|---|
| Lava-Infused Generator | 128 FE/t | 256 FE/t | 2,560 FE |
| Iron Lava-Infused Generator | 256 FE/t | 512 FE/t | 5,120 FE |
| Golden Lava-Infused Generator | 512 FE/t | 1024 FE/t | 10,240 FE |
| Diamond Lava-Infused Generator | 1024 FE/t | 2048 FE/t | 20,480 FE |

- **GUI:** right-click opens the generator GUI — a fuel slot (the burn flame sits above
  it while lit, with the remaining burn time in seconds printed just under the slot), a
  vertical energy bar that fills with the internal buffer, an "i"-style live stats fly-out like the other machines
  (stored FE, generation and transfer rates, burn time, side summary), and an "s" button
  opening the **side configuration fly-out**: all six faces listed with their mode, a
  mode-coloured chip and a preview icon of the block sitting on each face (hover a row to
  read what is connected there; click to cycle the mode).
- **Fuel:** everything that burns in a vanilla furnace burns here at its normal burn
  time. **Lava-Infused Coal** is the best fuel: it generates **+50%** power and burns
  **+50%** longer in generators. Feed it through the GUI's fuel slot (hoppers work too;
  the fuel slot is reachable from any face).
- **Per-face I/O:** a generator is a **source only** — every face starts as **Out** and
  cycling (in the side configuration fly-out, or by right-clicking — or left-clicking —
  the face in world with the [wrench](#the-lava-infused-wrench)) offers just **Out ⇄ Off**. Every face refuses incoming energy no matter how
  it's configured, so a generator can never be back-fed, and two generators can never
  feed each other. The mode persists with the block.
- **Buffer and pause:** the internal buffer holds **10× the tier's transfer rate**; when
  it is full, burning *pauses* (the burn timer freezes) instead of wasting fuel. The
  generator GUI also prints the remaining burn time (in seconds) beside the burn flame,
  so you can watch the fuel state without opening the stats fly-out.
- **Visuals:** a lightning bolt on the top face is hollow while idle and pulses yellow
  while burning; the bolt texture is animated, so a running generator is obvious from
  across a field.
- **Crafting:** a ring of 8 Lava-Infused Smooth Stone around a Lava-Infused Coal;
  upgrades wrap the previous tier in a ring of Iron/Gold/Diamond Blocks.
- **Mining:** a pickaxe, at least stone tier; always drops itself — **stored FE and the
  face configuration ride on the drop** and are restored when you place it again
  (creative pick-block copies them too).

## Batteries (Forge Energy)

Four tiers of Lava-Infused Battery store FE and hand it out to adjacent devices.

| Battery | Capacity | Transfer |
|---|---|---|
| Lava-Infused Battery | 256,000 FE | 256 FE/t |
| Iron Lava-Infused Battery | 512,000 FE | 512 FE/t |
| Golden Lava-Infused Battery | 1,024,000 FE | 1024 FE/t |
| Diamond Lava-Infused Battery | 2,048,000 FE | 2048 FE/t |

- **GUI:** right-click opens the battery GUI — a wide horizontal gauge across the top of
  the panel that fills left → right with the stored charge, with the exact
  **stored / total FE** read-out printed centred beneath it and the **charge slot**
  directly under the read-out (it glows gold while charging). Any energy-bearing item
  placed there tops up at up to the tier's transfer rate (sharing the per-tick budget
  with the battery's output faces). The panel also has the "i"-style live stats fly-out
  like the other machines, and an "s" button opening the **side configuration fly-out**
  (six faces with mode chips and a preview icon of the block on each face).
- **Per-face I/O:** every face starts as **In/Out** — cables deliver energy to batteries
  and a fully configured battery is ready to relay. Click a face row in the side
  configuration fly-out — or hit the face in-world with the
  [wrench](#the-lava-infused-wrench) (right- or left-click) — to cycle
  **In/Out → Off → In → Out → In/Out**. A battery only ever *actively pushes* out of
  pure **Out** faces; In/Out faces receive and answer extraction without pushing.
- **Battery → battery charging:** batteries can charge each other, both **directly**
  (an Out face against a neighbour battery's In/Out face) and **through cables** (Out
  face → network buffer → the next battery). Set a battery's far-side face to **Out**
  and it becomes a relay between two networks: generators → battery A → cables →
  battery B → cables → machines. Every hop is capped by the transfer rate, so linked
  batteries simply equalise instead of circulating energy around a loop.
- **Visuals:** a bolt on every face fills bottom-up as the battery charges (16 stages);
  stored energy also shows in the [Jade](compatibility.md#jade) tooltip.
- **Crafting:** a ring of 8 Lava-Infused Smooth Stone around a Lava-Infused Redstone;
  upgrades wrap the previous tier in a ring of Iron/Gold/Diamond Blocks.
- **Mining:** a pickaxe, at least stone tier; always drops itself — **stored FE and the
  face configuration ride on the drop** and are restored when you place it again
  (creative pick-block copies them too).

## Energy Cables (Forge Energy)

Four tiers of Lava-Infused Energy Cable move FE between machines — glass-pane-style
connection arms reach out to every energy-capable neighbour. Each cable looks like a
real power cable: protective sheathing tinted to its tier, the tier's metal as a wire
running through the centre, and small lava veins flowing through the sheath.

| Cable | Transfer per tick | Buffer per cable |
|---|---|---|
| Lava-Infused Energy Cable | 1024 FE/t | 2,048 FE |
| Iron Lava-Infused Energy Cable | 2048 FE/t | 4,096 FE |
| Golden Lava-Infused Energy Cable | 4096 FE/t | 8,192 FE |
| Diamond Lava-Infused Energy Cable | 8192 FE/t | 16,384 FE |

- **Transfer modes:** right-click a cable with the
  [wrench](#the-lava-infused-wrench) to cycle **First Found** (fill the first accepting
  neighbour first), **Round-Robin** (take turns between neighbours) and **Random Fill**
  (shuffle each tick) — **for the whole connected run at once**, mixed tiers included,
  and a cable placed against an existing run starts with that run's mode. The mode
  persists and shows in Jade tooltips.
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
  makes **6** cables; stacking a tier block over the previous cable makes **4** of the
  next tier.
- **Mining:** a pickaxe (any tier); always drops itself — or break it instantly with a
  sneak right-click from the [wrench](#the-lava-infused-wrench).

## What cables cost (performance)

A connected cable run is **one shared buffer and one scheduled pass** — there is no
per-tick graph search, no signal wave through the run, and **a run with nothing to
deliver costs literally nothing**: the distribution pass exists only while the pool
holds energy and idles out completely when it empties. Thousands of idle cables add
no per-tick work at all.

Measured on a development machine in January 2027 with real generators and batteries
driving real networks (one game tick = 50 ms):

| Setup, actively carrying power every tick | Cost per tick |
|---|---|
| 25-cable run with a battery at the end | ~0.003 ms — **0.01% of a tick** |
| 100-cable run | ~0.2 ms — 0.4% of a tick |
| 400-cable run | ~0.5 ms — 1% of a tick |
| 64 separate 25-cable networks, all active | ~0.2 ms — 0.4% of a tick |

Rules of thumb:

- **Cable count is nearly free; *active runs* are what cost.** Cost scales with how many
  cables are in runs that currently hold energy, at roughly a microsecond per cable per
  tick — a fully-built 400-cable line is about **1% of one tick**, and the same line
  once its consumers have taken everything costs nothing.
- **Building or removing cable runs is a one-off cost**, not a running one: worst case
  (placing an entire 400-cable run within one tick) stalls that tick by ~0.3 s; placing
  cables by hand is unmeasurably cheap, and breaking one cable re-forms the remaining
  runs in about a millisecond.
- Chunk loads just re-check each cable once (microseconds each) — nothing per tick.
- A run whose consumers are all full keeps rescanning once a tick (still ~µs per cable)
  — park generators instead of leaving big lines fully loaded for long stretches.

The measurement method, per-scaling tables and the internals are in
[FE Network Design](../dev/fe-network-design.md#performance-2027-01-audit).

## The Lava-Infused Wrench

The wrench is the service tool for every FE machine and cable — one item, three jobs:

- **Configure:** right-click a generator or battery **face** to cycle that face's energy
  mode (a plain right-click still opens the GUI). Right-click a **cable** to cycle the
  whole run's transfer mode. Left-clicking a machine face with the wrench cycles that
  face too — one hit, and the wrench never mines the block it services.
- **Break:** sneak right-click any FE machine or cable with the wrench to break it
  **instantly** — stored FE and face setups ride the drop as usual, and a broken cable
  re-forms the rest of its run around the gap.
- **Interop:** the wrench is registered in the shared `#c:wrenches` tag (and this mod's
  own `#lava_infused_redux:wrenches`), and the machines accept **any** item from those
  tags as a wrench — so other mods' wrenches configure these machines, and this wrench
  works with mods that read the same tags.

**Crafting:** four Lava-Infused Iron Ingots laid out in a Y — the wrench's own
silhouette. It never wears out: it is a configuration key, not a mining tool.

## The Lava-Infused Drill (test content)

The drill is the first **FE-powered tool**: instead of durability it carries a
**10,000 FE tank on the item itself**, spent per block broken. It's deliberately
still in testing — **no crafting recipe yet**; it's in the creative tab for now.

- **Mining:** a single tool that mines everything a diamond **pickaxe, shovel and axe**
  may mine, at our diamond tier's speed (10.0) and mining level. As a weapon it is
  worthless by design: exactly **1 attack damage**.
- **Energy cost per block:** `100 FE` base, plus enchantment surcharges — **Efficiency
  +50 per level**, **Fortune +100 per level**, **Silk Touch +200 flat** (any level).
  **Unbreaking discounts 10% per level, hard-capped at 40%** — so Efficiency V +
  Fortune III + Silk Touch + Unbreaking V costs `(100+250+300+200) × 60% = 750 FE`.
  The tooltip shows the live charge and the per-block cost for the stack you're
  holding.
- **Uncharged = unusable:** with too little FE for the next block the drill simply
  refuses to mine (blocks read as unbreakable, and the server refuses the break too).
  Creative players mine for free.
- **Charging:** the tank is NeoForge's standard item energy capability, so the drill
  is chargeable in any FE source — most conveniently the **battery GUI's charge slot**
  (any tier, up to its transfer rate). Enchanting works like the tiered tools
  (it's registered as a pickaxe/shovel/axe in vanilla's tool tags).
- **Look:** a hand-built 3D drill model — Lava-Infused animated veins flowing across
  the rear housing, diamond-tipped bit, and the bit **spins while you swing** (a
  conditional item model keyed to the mining swing). Sprites come from
  [`make_drill.py`](../dev/texture-tools.md).

---

All FE values above are defaults — see the
[Configuration Reference](configuration-reference.md) — and every machine re-reads them
live. The FE network uses NeoForge 26.1's native `EnergyHandler` capability
(`#neoforge:energy_handler`), so generators, cables and batteries interoperate with any
Forge Energy device from other mods (generators and machines of other mods, energy
pipes, etc.). Developers: the internal design, including how the buffer persists across
chunk unloads, is in [FE Network Design](../dev/fe-network-design.md).
