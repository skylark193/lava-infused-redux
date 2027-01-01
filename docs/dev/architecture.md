# Architecture

## Project layout

```
lava-infused-redux/
├── build.gradle                      # ModDevGradle 2.0.151 build script
├── gradle.properties                 # MC/NeoForge versions + mod metadata (id, name, version...)
├── mkdocs.yml                        # Documentation site configuration (MkDocs Material)
├── docs/                             # Documentation sources (user/ + dev/, auto-deployed)
├── tools/lavavein/                   # Reusable animated lava-vein texture generator (Python)
├── .github/workflows/                # CI: build, release, docs deployment
└── src/
    ├── main/
    │   ├── java/com/skylark193/lava_infused_redux/
    │   │   ├── LavaInfusedRedux.java          # @Mod entrypoint (common); blocks/items/tab registration
    │   │   ├── LavaInfusedReduxClient.java    # client-only entrypoint (@Mod dist = CLIENT)
    │   │   ├── Config.java                    # ModConfigSpec definition (all tunables + retrogen toggles)
    │   │   ├── client/                        # screens, fly-out renderers, JEI GUI handlers (client-only)
    │   │   ├── compat/jei|jade/               # optional-mod plugins (annotation-discovered, never touched without the mod)
    │   │   ├── crusher/ furnace/ infuser/     # the three fuel-machine families + menus
    │   │   ├── machine/                       # shared machine plumbing (MachineBonus, SyncedContainerData)
    │   │   ├── datagen/                       # data providers (models, loot, recipes, tags, lang, worldgen JSON)
    │   │   ├── dust/                          # auto dust census + runtime recipe injection
    │   │   ├── fe/                            # Forge Energy: generators, batteries, cables, per-face I/O, CableNetwork
    │   │   ├── gametest/                      # ModGameTests — in-world regression suite
    │   │   ├── material/                      # Lava-Infused materials, tool tiers/kinds
    │   │   └── worldgen/                      # ore features, vein replacement, retrogen handler/saved data
    │   ├── resources/
    │   │   ├── lava_infused_redux.mixins.json # mixin configuration (currently empty)
    │   │   ├── assets/lava_infused_redux/textures/block/  # generated animated lava-vein textures (+ .mcmeta)
    │   │   └── data/lava_infused_redux/neoforge/biome_modifier/  # ore injection biome modifier
    │   └── templates/META-INF/neoforge.mods.toml  # mod metadata, placeholders filled at build time
    └── generated/resources/          # output of ./gradlew runData (checked in)
```

!!! important "Naming rules"
    The mod ID is `lava_infused_redux` and must stay lowercase with underscores — it must
    match the `MODID` constant in `LavaInfusedRedux.java`, the `mod_id` property in
    `gradle.properties`, the `assets/<modid>/` folder, and `<modid>.mixins.json`. If you
    ever rename the mod, all of these plus the Java package must change together.

## Key entry points

- **`LavaInfusedRedux`** — common entrypoint. Its constructor receives the mod
  `IEventBus` and `ModContainer`. `DeferredRegister`s for blocks, items, and creative
  tabs are registered there; add new content registers alongside them. EnumMap registries
  (`generatorBlockFor(tier)` etc.) map tier enums to registered blocks/items and are the
  single source for tier lookups everywhere — GUIs, datagen, gametests.
- **`LavaInfusedReduxClient`** — client-only entrypoint
  (`@Mod(value = ..., dist = Dist.CLIENT)`). All rendering, screens, and client event
  handlers belong here (or in `@EventBusSubscriber` classes annotated with
  `value = Dist.CLIENT`). Never reference client classes from common code.
- **`Config`** — a single `ModConfigSpec` registered as `ModConfig.Type.COMMON`. Add
  typed entries here and translate user-visible names in `en_us.json` under
  `lava_infused_redux.configuration.*`. Tier enums (`GeneratorTier`, `BatteryTier`,
  `CableTier`, ...) hold the defaults; `Config` lookups map `(tier) -> value` so block
  entities re-read live config every tick with no caching drift.

## Dist discipline (what keeps client/server clean)

- Block tickers (`getTicker`) return `null` unless the level is a `ServerLevel` — all
  machine/FE logic is server-side.
- Menus are built server-side from the block entity; the client menu receives synced
  values through `SyncedContainerData` (derived stats like bonus speed or items-left are
  computed once on the server and pushed, never re-derived on the client).
- Optional-compat code is isolated behind `@JeiPlugin` / `@WailaPlugin(MODID)`
  annotation discovery — plugin classes are never touched when JEI/Jade are absent, and
  both libraries are `compileOnly` + `localRuntime` dev deps (no hard dependency in
  `neoforge.mods.toml`).

## Mixins

The mixin config (`lava_infused_redux.mixins.json`) is wired up and empty. Mixin classes
go in `com.skylark193.lava_infused_redux.mixin`. Use MixinExtras (bundled with NeoForge)
rather than coremods.

## Style and conventions

- Java 25 features are available; Mojang mappings are used by default.
- Keep client code out of common code paths.
- Data-driven (datagen) content over hand-edited JSON.
- Block entity fields persist through `ValueInput`/`ValueOutput` (26.1), never raw NBT.
- Commits follow [Conventional Commits](contributing-and-releases.md#conventional-commits).
- Development on this project is AI-assisted; see the [AI Disclosure](../ai-disclosure.md).
