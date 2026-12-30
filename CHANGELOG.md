# Changelog

All notable changes to this project are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project
adheres to [Semantic Versioning](https://semver.org/). Release entries are created when a
`vX.Y.Z` tag is pushed; the `Unreleased` section collects changes since the last release.

## [Unreleased]

## [1.0.0] - 2026-12-30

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

[Unreleased]: https://github.com/skylark193/lava-infused-redux/compare/v1.0.0...HEAD
[1.0.0]: https://github.com/skylark193/lava-infused-redux/releases/tag/v1.0.0
