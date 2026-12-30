# Changelog

All notable changes to this project are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project
adheres to [Semantic Versioning](https://semver.org/). Release entries are created when a
`vX.Y.Z` tag is pushed; the `Unreleased` section collects changes since the last release.

## [Unreleased]

### Added
- Lava-Infused block family: Lava-Infused Stone, Cobblestone, Deepslate, and Cobbled Deepslate —
  vanilla-counterpart copies that emit light level 4, require at least a stone pickaxe, drop like
  the vanilla stone/deepslate family (Silk Touch keeps the stone-tier block), and smelt from their
  cobbled variants. All four appear in a new Lava Infused Redux creative tab.
- Animated flowing lava-vein textures for all four blocks (6-frame strips with `.mcmeta`, seamless
  across block borders and through the animation loop).
- Overworld worldgen: Lava-Infused Stone veins (4/chunk, y −60..72) replace stone only; Lava-Infused
  Deepslate veins (3/chunk, y −59..8) replace deepslate only; injected via a `neoforge:add_features`
  biome modifier.
- Opt-in retroactive generation for existing overworld chunks, each chunk processed at most once
  per vein type, gated by three common-config toggles that all default to `false`:
  `retroactiveGeneration` (master), `retroactiveStoneGeneration`, `retroactiveDeepslateGeneration`.
- Data generation for all mod content: blockstates, models, client item definitions, loot tables,
  smelting recipes (with recipe-unlock advancements), block tags, the language file, and the
  worldgen configured/placed feature datapack JSON.
- Reusable lava-vein texture generator (`tools/lavavein/generate_lavavein.py`) with presets and a
  built-in validation report (coverage, seam continuity, animation contrast, loop continuity).

## [0.1.0] - 2026-12-30

### Added
- Clean NeoForge mod scaffold: Minecraft 26.1.2, NeoForge 26.1.2.130, Java 25, ModDevGradle 2.0.151.
- Mod entry points under `com.skylark193.lava_infused_redux`: `LavaInfusedRedux` (common),
  `LavaInfusedReduxClient` (client), and `Config` (config spec).
- Mod metadata template (`neoforge.mods.toml`), mixin config, and language file for mod ID `lava_infused_redux`.
- MkDocs Material documentation site with automatic light/dark theme and automatic GitHub Pages deployment.
- GitHub Actions automation: CI build, Conventional Commit linting on pull requests, and tag-driven
  releases publishing the mod JAR to GitHub Releases.
- MIT license and AI disclosure statement.

### Removed
- All example code and template assets from the NeoForge MDK (example block/item/creative tab,
  example config entries, template license file, and template README).

[Unreleased]: https://github.com/skylark193/lava-infused-redux/compare/v0.1.0...HEAD
[0.1.0]: https://github.com/skylark193/lava-infused-redux/releases/tag/v0.1.0
