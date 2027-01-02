# FAQ

## Installation & worlds

**Do I need JEI or Jade?**
No. Both are optional; the mod boots and plays without them, and their extra tooltips,
recipe lists and description pages appear only when installed. See
[Mod Compatibility](compatibility.md).

**I installed the mod in an existing world — why is there no Lava-Infused stone?**
Normal worldgen only touches newly generated chunks. Either explore new chunks or enable
[retrogen](worldgen-and-retrogen.md#retroactive-generation) in the common config.

**I turned retrogen on, but old chunks near spawn never changed.**
Each chunk is retrogen'd at most once per vein type — and only chunks that **load while
the toggle is on** get processed. Walk/load more of the world with the config enabled;
already-processed chunks are recorded in level data and skipped.

**Does the mod work on a server?**
Yes — dedicated servers and singleplayer. The JAR goes on server and client; the
server's config values are authoritative (GUIs and tooltips show the live server
values).

## Machines

**Why does my furnace/crusher/infuser not consume fuel when idle?**
By design (it's vanilla's rule): fuel is only consumed when there is a valid recipe
whose result actually fits into the output slots. Nothing is wasted.

**Why are my machines faster than the tier table says?**
If [Lava-Infused Coal](machines.md#bonus-fuel) is burning, machines run +25% faster
for that fuel cycle (the default bonus; configurable per machine family); Jade and the
"i" fly-out show a bonus line while it's active.

**The Crusher won't accept my ore.**
Crushers only run `lava_infused_redux:crushing` recipes: raw ores (→ 2 dust), ore blocks
(→ 3 materials), and dust conversions. Smelting-only items never fit; look the item up in
JEI's Crushing category to see if a recipe exists, and check the game logs
(`lava_infused_redux:crushing/...`) when diagnosing a pack.

**Changing machine speed in config — do I need to restart?**
No; speeds and FE rates are re-read live. Do run `/jei reload` so JEI's fuel lists and
FE pages recompute.

**Can I change config options without opening the config screen?**
Yes — every option is also a chat command. `/lavaconfig list` shows the sections,
`/lavaconfig set batteries.baseBatteryCapacityFe 200000` applies (and saves) the
change for everyone immediately, and `/lavaconfig reset <option>` restores the
default. You need OP-level permissions. Full details in
[Configuration Reference](configuration-reference.md#chat-commands-lavaconfig).

## Forge Energy

**Why can't I push energy into a generator?**
Generators are sources only — every face refuses incoming inserts, whatever its
Out/Off setting. That also means two generators can never feed each other.

**Do batteries and cables create infinite loops?**
No. A battery only actively pushes out of pure **Out** faces; cable runs never route
energy face-to-face inside themselves (one shared pool per run); every hop is capped by
the tier transfer rate. Linked batteries just equalise. See
[Forge Energy](forge-energy.md).

**Does a cable's stored energy survive chunk unloads / breaking a cable?**
Yes — the run's buffer persists across chunk unloads, and splits/merges conserve it
(details in [FE Network Design](../dev/fe-network-design.md) for developers). Broken
cables drop themselves; FE and face configs ride on generator/battery drops too.

**Can other mods' machines use my cables/batteries?**
Yes — everything is standard Forge Energy (`#neoforge:energy_handler`). Other mods'
devices can insert into and extract from cable faces and battery faces directly, and can
even drain generator Out faces.

**Which face do I set where?**
Quick reference: generators — all **Out** by default (only Out/Off exist); batteries —
all **In/Out** by default, set the *facing* side to **Out** to make a relay; cables —
faces don't matter (the whole run shares one pool), but a wrench right-click cycles the
run's transfer mode. Full behaviour: [Forge Energy](forge-energy.md).

## Items & saves

**What happens to a machine's contents when it breaks?**
Slot contents spill onto the ground (no accidental duplication). Generators and
batteries additionally keep their **stored FE and face configuration on the drop** —
place them again and both are restored.

**A mod with raw ores got removed — did I lose my dusts?**
This mod's dust ids stay registered forever, so saved dust items never vanish, and
crushers convert 1:1 between ours and other mods' dusts. Other mods' own dust ids cannot
be rescued after removal — convert to Lava-Infused dusts *before* uninstalling
([Dusts and crushing](compatibility.md#dusts-and-crushing)).

**Silk Touch / Fortune on the new ores?**
Exactly like vanilla: silk keeps the ore block, Fortune applies its usual bonuses, and
drop counts match vanilla counterparts.
