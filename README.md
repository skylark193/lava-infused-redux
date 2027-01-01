# Lava Infused Redux

[![Build](https://github.com/skylark193/lava-infused-redux/actions/workflows/build.yml/badge.svg)](https://github.com/skylark193/lava-infused-redux/actions/workflows/build.yml)
[![Release](https://img.shields.io/github/v/release/skylark193/lava-infused-redux?label=release)](https://github.com/skylark193/lava-infused-redux/releases/latest)
[![Docs](https://github.com/skylark193/lava-infused-redux/actions/workflows/docs.yml/badge.svg)](https://skylark193.github.io/lava-infused-redux/)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

**A Minecraft mod all about lava: hot, molten, and everywhere it shouldn't be.**

Lava-veined stone and ore families with animated textures, tiered furnaces/crushers/infusers,
a full Forge Energy network (generators, batteries, cables), Lava-Infused materials and
tools, an automatic cross-mod dust system, and overworld worldgen with opt-in retrogen.

| | |
|---|---|
| Minecraft | 26.1.2 |
| Mod loader | NeoForge 26.1.2.130 |
| Java | 25 |
| Mod ID | `lava_infused_redux` |
| License | [MIT](LICENSE) |

## For players

Grab the latest JAR from [GitHub Releases](https://github.com/skylark193/lava-infused-redux/releases/latest),
drop it in your `mods` folder alongside a NeoForge 26.1.2 loader (JEI and Jade are optional
companions, never requirements).

📖 **User Guide:** <https://skylark193.github.io/lava-infused-redux/user/getting-started/> —
installation, worldgen & retrogen, machines, Forge Energy, the full configuration reference,
compatibility notes and an FAQ.

## For developers

```bash
git clone https://github.com/skylark193/lava-infused-redux.git
cd lava-infused-redux
./gradlew build          # JDK 25; first run downloads MC/NeoForge artifacts
```

🛠 **Developer Guide:** <https://skylark193.github.io/lava-infused-redux/dev/architecture/> —
architecture, building & gametests, the procedural texture pipeline, adding content,
FE network internals, and the contributing/release process.

## Repository model

Trunk-based development on `main` with Conventional Commits; PRs are squash-merged with
auto-merge, and **releases publish themselves on merge** (the commit type picks the next
SemVer — see the [Contributing & Releases guide](https://skylark193.github.io/lava-infused-redux/dev/contributing-and-releases/)).
Docs deploy automatically from `docs/`.

## AI disclosure

This project is developed with substantial AI assistance — see [AI_DISCLOSURE.md](AI_DISCLOSURE.md)
and [the docs page](https://skylark193.github.io/lava-infused-redux/ai-disclosure/).
