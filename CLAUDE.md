# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

**Lava Infused Redux** — a NeoForge Minecraft mod (early development, scaffolded clean from the
NeoForge MDK with no example code remaining).

- Minecraft **26.1.2**, NeoForge **26.1.2.130**, Java **25**, ModDevGradle **2.0.152**
  (Gradle wrapper 9.9.4)
- Mod ID / asset namespace / mixin-config base: **`lava_infused_redux`**
- Root Java package: **`com.skylark193.lava_infused_redux`**
- Versioning: SemVer; `mod_version` in `gradle.properties`
- Docs site: MkDocs Material in `docs/`, auto-deployed to GitHub Pages from `main`

## Commands

Build verification (the standard headless check):

```bash
./gradlew build --no-daemon
```

Other tasks:

| Command | Purpose |
|---|---|
| `./gradlew runData` | Data generation into `src/generated/resources/` (committed to git) |
| `./gradlew runGameTestServer` | Headless gametest run (tests must be in the `lava_infused_redux` namespace) |
| `./gradlew test` | JVM unit tests (single test: `./gradlew test --tests "SomeClass.method"`) |
| `./gradlew runClient` / `runServer` | Interactive dev runs — **do not use `runClient` for verification**; stick to headless builds/checks |

First builds may download/patch Minecraft artifacts; that's expected, don't `--refresh-dependencies` reflexively.

## Big-picture architecture

- **`gradle.properties` is the source of truth** for MC/NeoForge versions and mod metadata
  (`mod_id`, `mod_name`, `mod_version`, `mod_group_id`). The versions must stay mutually
  consistent (Neo version must match MC version).
- **`src/main/templates/META-INF/neoforge.mods.toml`** is the mod metadata template. Its
  `${...}` placeholders are expanded by the `generateModMetadata` Gradle task from
  `gradle.properties` into `build/generated/sources/modMetadata`, which is added to the main
  resources. Never hardcode values into the generated copy.
- **Mod ID consistency is load-bearing**: `MODID` in `LavaInfusedRedux.java`, `mod_id` in
  `gradle.properties`, `src/main/resources/assets/lava_infused_redux/`, `lava_infused_redux.mixins.json`,
  and lang-key prefixes `lava_infused_redux.*` must all match. Renaming the mod means changing all of them together.
- **Entry points**:
  - `LavaInfusedRedux` — common entrypoint; constructor gets `IEventBus` + `ModContainer`.
    `DeferredRegister`s `BLOCKS`, `ITEMS`, `CREATIVE_MODE_TABS` are already registered to the mod
    event bus — register new content on them. The common config (`Config.SPEC`) is registered there too.
  - `LavaInfusedReduxClient` — client-only (`@Mod(value = MODID, dist = Dist.CLIENT)`); registers the
    NeoForge config screen. All rendering/screen/client-event code belongs client-side.
  - `Config` — a single `ModConfigSpec`; add typed entries here, and **always also a
    `Config.COMMAND_OPTIONS` entry** — the `/lavaconfig` command tree is generated from that
    registry, and gametest `config_command_roundtrip` fails the build when a spec option
    lacks a command entry. Translations come from datagen
    (`datagen/LavaReduxLanguageProvider`, keys `lava_infused_redux.configuration.*`), not
    from hand-editing the generated `en_us.json`.
  - `command/ModCommands` — `/lavaconfig`, registered on the **game event bus**
    (`RegisterCommandsEvent`); `command/ConfigChangedPayload` syncs live config changes to
    clients. Game-bus listeners are added in the mod constructor via `NeoForge.EVENT_BUS`.
- Mixins go in package `com.skylark193.lava_infused_redux.mixin` (config file already wired, list
  currently empty). Use MixinExtras, not coremods.
- Prefer **datagen** (`runData`) over hand-written JSON for models/recipes/tags/loot; generated
  resources in `src/generated/resources/` are checked in and merged into the JAR.
- Prefer **convention tags** (`#c:...`) for cross-mod compatibility.
- **Gametests** are the primary regression net: all live in ONE class,
  `src/main/java/.../gametest/ModGameTests.java` (main source set — there is no game-test
  source set). Register with `event.registerTest(...)` using the private `testData(batch,
  maxTicks)` helper — its padding is load-bearing (the framework spaces tests only
  template-width + 5 apart and the `empty` template is 1×1×1, so unpadded code-placed
  layouts collide with the neighbouring test). Run headless with `runGameTestServer`.
- **FE/cable invariant:** a cable's capability handler must resolve its `CableNetwork`
  **live, per call** — neighbour machines cache the handler object, and every topology
  rebuild swaps the network under the members without a block change (pinned by
  `fe_power_line_grow`; background in `docs/dev/fe-network-design.md`).

## Git & release workflow (automated — follow it)

- **Commit and ship autonomously — never ask first.** The maintainer's standing instruction is
  full automation with minimal intervention: once changes are verified (headless checks green),
  create the branch, commit, push, open the PR and arm auto-merge directly. Do not stop to ask
  "want me to commit/ship this?" — just do it and report the outcome (branch, PR, merged commit,
  released version).
- **Trunk-based development** on `main`; short-lived branches named `feat/`, `fix/`, `chore/`,
  `docs/`, `release/...`.
- **Conventional Commits are enforced by CI** (`Lint Commits` job on PRs). Types: `feat fix docs
  refactor chore test ci build perf`; breaking changes use `!`. Commit/PR bodies: informative
  descriptions of what the commit contains.
- **Choose the type for its release effect**: `feat` = new player-facing feature (minor bump);
  cosmetic/asset-only tweaks (texture regeneration, model/look adjustments, wording) are `fix`
  or `chore` (patch bump) — do not label pure asset refreshes as `feat`.
- PRs are created and merged from the CLI and **squash-merged with auto-merge** so GitHub needs no
  manual clicking: `gh pr create --fill && gh pr merge --auto --squash <branch>`. The PR title
  (Conventional Commit format) becomes the squash commit; `Build` is a required status check on `main`.
- **Releases are automatic on merge to `main`**: `release.yml` runs on every push to `main`,
  derives the next SemVer from the Conventional Commits merged since the last `vX.Y.Z` tag
  (breaking `!` → major, `feat` → minor, everything else → patch), pushes the tag, builds with
  `-Pmod_version`, and publishes a GitHub Release with the JAR. No manual tagging; `mod_version`
  in `gradle.properties` is only the local/dev build fallback. Keep `CHANGELOG.md`
  `[Unreleased]` current as the human-facing summary (release notes come from commits).
- **Docs stay current**: any change to workflows, structure, or processes should be reflected in
  `docs/` (site deploys automatically when `docs/**` or `mkdocs.yml` change on `main`) and in
  `CHANGELOG.md` (`[Unreleased]`).
- This project is AI-assisted; keep `AI_DISCLOSURE.md` accurate when tooling changes.

## Constraints

- Do not launch the Minecraft client (`runClient`) for testing/verification — headless only
  (`build`, `test`, `runGameTestServer`).
- NeoForge API/mapping questions: use the configured MCP servers (`mcmodding`, `minecraft-dev`,
  `neoforge-devdoc`) rather than guessing, as APIs move between versions.
