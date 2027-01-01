# Lava Infused Redux

**A Minecraft mod all about lava: hot, molten, and everywhere it shouldn't be.**

Lava Infused Redux is a [NeoForge](https://neoforged.net/) mod. It adds lava-veined
stone and ore families with animated textures, tiered machines (furnaces, crushers,
infusers), a full Forge Energy power network (generators, batteries, cables), Lava-Infused
materials and tools, an automatic cross-mod dust system, and overworld worldgen with
opt-in retroactive generation for existing worlds.

| | |
|---|---|
| Minecraft | 26.1.2 |
| Mod loader | NeoForge 26.1.2.130 |
| Java | 25 |
| Mod ID | `lava_infused_redux` |
| License | [MIT](https://github.com/skylark193/lava-infused-redux/blob/main/LICENSE) |

Downloads live on [GitHub Releases](https://github.com/skylark193/lava-infused-redux/releases).

## User Guide — playing with the mod

- [Getting Started](user/getting-started.md) — installing the mod and first steps in a new world
- [World Generation & Retrogen](user/worldgen-and-retrogen.md) — veins, 25% ore replacement, retrogen toggles
- [Blocks, Ores & Tools](user/blocks-and-materials.md) — the stone family, six Lava-Infused materials, 20 tools
- [Machines](user/machines.md) — furnaces, crushers, infusers, and bonus fuel
- [Forge Energy](user/forge-energy.md) — generators, batteries, cables, per-face I/O and transfer modes
- [Configuration Reference](user/configuration-reference.md) — every option, range and default
- [Mod Compatibility](user/compatibility.md) — JEI, Jade, other mods' FE devices, the dust system
- [FAQ](user/faq.md) — quick answers to the questions that come up most

## Developer Guide — building and changing the mod

- [Architecture](dev/architecture.md) — project layout, entry points, naming rules
- [Building & Testing](dev/building-and-testing.md) — Gradle setup, gametests, headless checks
- [Texture Tools](dev/texture-tools.md) — the procedural lava-vein generators behind every texture
- [Adding Content](dev/adding-content.md) — registration, datagen, tags, lang
- [FE Network Design](dev/fe-network-design.md) — how the cable buffer, faces and persistence work
- [Dust System Internals](dev/dust-system-internals.md) — the auto-dust census and recipe injection
- [Contributing & Releases](dev/contributing-and-releases.md) — branches, Conventional Commits, auto-releases

!!! note
    This project is developed with AI assistance — see the [AI Disclosure](ai-disclosure.md).
