# Getting Started (Players)

## Installing

1. Install the [NeoForge](https://neoforged.net/) mod loader for **Minecraft 26.1.2**.
2. Download the latest `lava_infused_redux-x.y.z.jar` from
   [GitHub Releases](https://github.com/skylark193/lava-infused-redux/releases/latest).
3. Drop it into your `mods` folder (`.minecraft/mods`, or the modpack's overrides folder).
4. Launch Minecraft with the NeoForge profile.

**Java 25** is required (the version Minecraft 26.1.2 already runs on).

### Optional companions

The mod runs fine alone, but two optional mods make life easier — put them in the same
folder if you want them:

- **[JEI](https://www.curseforge.com/minecraft/mc-mods/just-enough-items-jei)** — every
  item carries a themed description page, and machine GUIs get clickable recipe/fuel
  lists with your live config numbers.
- **[Jade](https://www.curseforge.com/minecraft/mc-mods/jade)** — looking at any machine
  or FE block shows its live stats: speed, fuel left, stored FE, face modes, cable
  network buffers.

Neither is a dependency; the mod boots without them.

## First steps in a new world

- The ore veins start generating immediately — look for glowing, magma-veined stone and
  deepslate deposits near the surface and deep down, and about **a quarter of the vanilla
  coal/redstone/lapis/iron/gold/diamond veins** appear as their Lava-Infused copies
  (details in [World Generation & Retrogen](worldgen-and-retrogen.md)).
- Everything the mod adds sits in its own **Lava Infused Redux** creative tab.
- A typical early progression: mine Lava-Infused stone → smelt it → build a
  [Lava-Infused Furnace](machines.md#furnaces) → craft [tools](blocks-and-materials.md#lava-infused-tools)
  from Lava-Infused materials → upgrade into
  [Crushers](machines.md#crushers)/[Infusers](machines.md#lava-infusers) → wire up the
  [Forge Energy network](forge-energy.md).
- Playing an **existing world**? The mod's worldgen only touches newly generated chunks;
  see [retrogen](worldgen-and-retrogen.md#retroactive-generation) to fill in old ones.

!!! tip
    Most settings — machine speeds, FE rates, worldgen toggles — live in the common
    config and apply live. Change them from in-game chat with `/lavaconfig` (OP-level)
    without leaving the world, or edit the file; the full list is in the
    [Configuration Reference](configuration-reference.md).

## Playing on servers

The mod works in singleplayer and on dedicated servers. Like any content mod, the JAR
goes on the **server and on each connecting client** (players need it to render the
blocks and open the machine GUIs). JEI and Jade stay optional on both sides. The
server's config values are authoritative and reach client GUIs/tooltips automatically.

Ready for more detail? Continue with
[Blocks, Ores & Tools](blocks-and-materials.md) or jump straight to
[Forge Energy](forge-energy.md).
