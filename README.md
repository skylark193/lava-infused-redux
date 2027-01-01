# Lava Infused Redux

[![Build](https://github.com/skylark193/lava-infused-redux/actions/workflows/build.yml/badge.svg)](https://github.com/skylark193/lava-infused-redux/actions/workflows/build.yml)
[![Release](https://img.shields.io/github/v/release/skylark193/lava-infused-redux?label=release)](https://github.com/skylark193/lava-infused-redux/releases/latest)
[![Docs](https://github.com/skylark193/lava-infused-redux/actions/workflows/docs.yml/badge.svg)](https://skylark193.github.io/lava-infused-redux/)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

A Minecraft mod all about lava: hot, molten, and everywhere it shouldn't be.

**Status:** early development — built on the clean [NeoForge](https://neoforged.net/) MDK.

## Features (current)

- **Lava-Infused stone family** — Stone, Cobblestone, Deepslate, Cobbled Deepslate, and
  Smooth Stone variants of the vanilla blocks, glowing with light level 4, covered in slowly
  flowing animated lava veins. Stone-tier mining, vanilla-style drops, and smelting recipes
  (cobble → stone, stone → smooth stone); all in their own creative tab.
- **Tiered Lava-Infused Furnaces** — Base (150%), Iron (175%), Golden (200%) and Diamond
  (225%) furnaces with configurable per-tier speeds, constant items-per-fuel (fuel burn
  scales with speed by default), an in-GUI stats fly-out, and optional **JEI** recipe/fuel
  integration and **Jade** tooltips.
- **Tiered Lava-Infused Crushers** — automatic raw-ore → 2× dust machines (150/175/200/225%
  speeds) with a furnace-style fuel GUI and stats fly-out, a blender top that spins only
  while processing, hopper I/O, and optional **Jade** tooltips.
- **Tiered Lava-Infusers** — smooth-stone machines (100/125/150/175% speeds, configurable)
  that **infuse** vanilla Coal, Redstone, Lapis Lazuli, Diamond and Iron/Gold ingots into
  their Lava-Infused copies. They run only the mod's `lava_infused_redux:infusing` recipe
  type (never standard smelting) and are deliberately slow: one coal powers 2 infusions
  where a vanilla furnace smelts 8. Built on a new **Lava-Infused Smooth Stone** block
  (the smelted Lava-Infused Stone); JEI shows an Infusing category and per-tier fuel lists,
  and Jade tooltips report live speed, items left and fuel time.
- **Forge Energy (FE) power network** — four **Generator** tiers (128–1024 FE/t from any
  furnace fuel, Lava-Infused Coal +50%), four **Battery** tiers (256K–2.048M FE storage) and
  four **Energy Cable** tiers (1024–8192 FE/t) with **First Found / Round-Robin / Random
  Fill** transfer modes. Per-face **In/Out/Off** configuration on generators and batteries
  (sneak-right-click), built-in **anti-looping** (batteries never feed cables or other
  batteries; cables are zero-buffer and never backfeed the side they came from), all rates
  per-tier configurable, **Jade** tooltips for stored FE, rates, modes and side config, and
  JEI pages carrying the live numbers. Built on NeoForge 26.1's native `EnergyHandler`
  capability, interoperable with Forge Energy.
- **Lava-Infused materials** — Coal, Redstone, Lapis Lazuli, Diamond, Iron and Gold each as
  ore, item and storage block, glowing and veined copies of the vanilla versions; Iron and
  Gold run the full ore → raw ore → dust → ingot chain (their ores drop veined raw ores, and
  their dusts get dedicated veined powder icons). 25% of the vanilla overworld veins for
  those materials are replaced by the Lava-Infused ores (identical distribution), and all
  condense/crush/smelting recipes mirror vanilla's numbers.
- **Lava-Infused tools** — full pickaxe/shovel/axe/sword/hoe sets for the Stone, Iron, Gold
  and Diamond tiers: vanilla mining levels with **+50% durability**, **+25% mining speed**
  and gold-tier enchantability, crafted and repaired only with the mod's own materials.
- **Bonus fuel** — Lava-Infused Coal burns 16 items (instead of 12) in mod machines, runs
  them +25% faster while burning, and gives each finished recipe a 10% chance of a second
  output into a dedicated bonus slot (both output slots must have room to start).
- **Automatic raw-ore dust system** — raw ores from every loaded mod are detected; existing
  cross-mod dusts are reused, missing ones get tinted generic dust items; crushing and
  dust → ingot smelting recipes are injected using `#c:` convention tags.
- **Overworld worldgen** — granite-like lava-vein ore deposits that only replace stone (or
  deepslate), 25% lava-infusion of the vanilla coal/redstone/lapis/diamond/iron/gold veins, plus
  opt-in **retroactive generation** for existing chunks via config toggles (all off by
  default).
- **In-game documentation** — themed JEI description pages on every mod item: vein
  replacement, drop/processing chains, fuel and bonus-fuel numbers, tool deltas and
  repair rules, machine behaviour — with speeds read live from the config.
- **Procedural texture pipeline** — the animated vein textures (all blocks and machine
  tiers) are generated and validated by reusable tools in [`tools/lavavein/`](tools/README.md).

See the [Content Guide](https://skylark193.github.io/lava-infused-redux/content/) for details.

| | |
|---|---|
| Minecraft | 26.1.2 |
| Mod loader | NeoForge 26.1.2.130 |
| Java | 25 |
| Mod ID | `lava_infused_redux` |
| License | [MIT](LICENSE) |

## Documentation

Full documentation (development setup, project guide, release process) lives in the
[docs site](https://skylark193.github.io/lava-infused-redux/), built from [`docs/`](docs/)
with MkDocs Material and deployed automatically on every change.

## Quick start (developers)

```bash
git clone https://github.com/skylark193/lava-infused-redux.git
cd lava-infused-redux
./gradlew build
```

Requires JDK 25 (the Gradle toolchain provisions it automatically if your IDE/CI supports it).
Import the project into IntelliJ IDEA or Eclipse for run configurations (`runClient`, `runServer`, `runData`, `runGameTestServer`).

## Repository model

- **Trunk-based development** on `main` with standardized [Conventional Commits](https://www.conventionalcommits.org/).
- Releases are **automatic on merge**: every push to `main` derives the next version from the
  Conventional Commits merged since the last tag and publishes a GitHub Release with the downloadable JAR.
- Documentation deploys automatically from `main`.

See [docs/repository-workflow.md](docs/repository-workflow.md) for the full automation guide.

## AI disclosure

This project is developed with substantial AI assistance — see [AI_DISCLOSURE.md](AI_DISCLOSURE.md).

## License

Released under the [MIT License](LICENSE).
