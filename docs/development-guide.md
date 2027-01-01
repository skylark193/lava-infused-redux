# Development Guide

## Project layout

```
lava-infused-redux/
├── build.gradle                      # ModDevGradle 2.0.151 build script
├── gradle.properties                 # MC/NeoForge versions + mod metadata (id, name, version...)
├── mkdocs.yml                        # Documentation site configuration (MkDocs Material)
├── docs/                             # Documentation sources (auto-deployed to GitHub Pages)
├── tools/lavavein/                   # Reusable animated lava-vein texture generator (Python)
├── .github/workflows/                # CI: build, release, docs deployment
└── src/
    ├── main/
    │   ├── java/com/skylark193/lava_infused_redux/
    │   │   ├── LavaInfusedRedux.java          # @Mod entrypoint (common); blocks/items/tab registration
    │   │   ├── LavaInfusedReduxClient.java    # client-only entrypoint (@Mod dist = CLIENT)
    │   │   ├── Config.java                    # ModConfigSpec definition (retrogen toggles)
    │   │   ├── datagen/                       # data providers (models, loot, recipes, tags, lang, worldgen JSON)
    │   │   ├── fe/                            # Forge Energy: generators, batteries, cables, per-face I/O, capability wiring
    │   │   └── worldgen/                      # ore feature constants + retrogen handler/saved data
    │   ├── resources/
    │   │   ├── lava_infused_redux.mixins.json # mixin configuration (currently empty)
    │   │   ├── assets/lava_infused_redux/textures/block/  # generated animated lava-vein textures (+ .mcmeta)
    │   │   └── data/lava_infused_redux/neoforge/biome_modifier/  # ore injection biome modifier
    │   └── templates/META-INF/neoforge.mods.toml  # mod metadata, placeholders filled at build time
    └── generated/resources/          # output of ./gradlew runData (checked in)
```

!!! important "Naming rules"
    The mod ID is `lava_infused_redux` and must stay lowercase with underscores — it must match
    the `MODID` constant in `LavaInfusedRedux.java`, the `mod_id` property in `gradle.properties`,
    the `assets/<modid>/` folder, and `<modid>.mixins.json`. If you ever rename the mod, all of
    these plus the Java package must change together.

## Key entry points

- **`LavaInfusedRedux`** — common entrypoint. Its constructor receives the mod `IEventBus` and
  `ModContainer`. `DeferredRegister`s for blocks, items, and creative tabs are registered there;
  add new content registers alongside them.
- **`LavaInfusedReduxClient`** — client-only entrypoint (`@Mod(value = ..., dist = Dist.CLIENT)`).
  All rendering, screens, and client event handlers belong here (or in `@EventBusSubscriber`
  classes annotated with `value = Dist.CLIENT`). Never reference client classes from common code.
- **`Config`** — a single `ModConfigSpec` registered as `ModConfig.Type.COMMON`. Add typed entries
  here and translate user-visible names in `en_us.json` under `lava_infused_redux.configuration.*`.

## Registering content

Follow NeoForge's standard pattern:

```java
public static final DeferredBlock<Block> MOLTEN_ORE =
        BLOCKS.registerSimpleBlock("molten_ore", props -> props.mapColor(MapColor.STONE));
public static final DeferredItem<BlockItem> MOLTEN_ORE_ITEM =
        ITEMS.registerSimpleBlockItem("molten_ore", MOLTEN_ORE);
```

`BLOCKS`, `ITEMS`, and `CREATIVE_MODE_TABS` are already wired to the mod event bus. For items and
blocks, also add translations to `en_us.json` (`block.lava_infused_redux.<name>` /
`item.lava_infused_redux.<name>`) and prefer **convention tags** (`#c:...`) for cross-mod compat.

## Forge Energy (`fe/`)

All FE blocks expose NeoForge 26.1's **native `EnergyHandler` capability**
(`Capabilities.Energy.BLOCK`, id `neoforge:energy_handler`) via `FeCapabilities.registerOn(modEventBus)`;
the legacy `IEnergyStorage` is deprecated-for-removal since 1.21.9, so do not build on it. Key
conventions:

- Transfers are **transactional**: wrap changes in `Transaction.open(null)` and commit, and pass a
  real `TransactionContext` to `insert`/`extract` — `SimpleEnergyHandler` journals through it and
  throws an NPE on `null`. Moves between handlers use `EnergyHandlerUtil.move(from, to, max, tx)`.
- Neighbour queries use `BlockCapabilityCache.create(Capabilities.Energy.BLOCK, level, pos, face)`
  (self-invalidating) or `level.getCapability(...)`; capabilities are registered per block-entity
  type, and each entity returns a per-face handler that enforces its In/Out/In-Out/Off mode
  (the block's own per-tick push only uses pure OUTPUT faces).
- Tier defaults live in the `GeneratorTier` / `BatteryTier` / `CableTier` enums and double as the
  `Config` defaults; block entities re-read config values every tick (buffer resize included).
- Anti-looping is structural: batteries never push into `EnergyCableBlock`/`BatteryBlock`
  neighbours, cables are zero-buffer and never return energy out of the face it entered
  (re-entrancy guarded per cable), and generators refuse intake on OUTPUT faces. Cable
  transfer modes are per-network: cycling one cable BFS-applies the mode across the whole
  connected run, and placement inherits the adjacent run's mode. Connection properties sync
  through vanilla's neighbour shape-update pass (`getStateForPlacement` + `updateShape`, the
  pane mechanism) — never re-`setBlock` the cable from `onPlace`: with the state already
  changed, `Level#setBlock` skips the neighbour notifications and the run stops connecting. Stored FE and the packed
  six-face config survive break→place via `FeDataComponents` implicit components + the
  loot table's `copy_components`; the generator/battery GUIs (menus with a synced
  `ContainerData` slice and click-menu-button face cycling) ride on the same packing. Six
  gametests (`fe_chain`, `fe_battery_anti_loop`, `fe_menus_persistence`, `fe_in_out_faces`,
  `fe_cable_network`, `fe_cable_connections`) keep that contract honest — extend them when
  touching transfer logic.

## Data generation

Prefer data generators over hand-written JSON. Run:

```bash
./gradlew runData
```

Output lands in `src/generated/resources/`, which is committed and merged into the JAR
automatically. Data providers live in `com.skylark193.lava_infused_redux.datagen` and are
hooked up in `ModDataGenerators`. The single `runData` task fires `GatherDataEvent.Client`
(a mod-bus event, so it is wired from the mod constructor with `modEventBus.addListener(...)`),
so **all** providers — assets and datapack entries alike — are registered there. Datapack
registry objects (worldgen configured/placed features) go through
`event.createDatapackRegistryObjects(...)` first so later providers can see them.

!!! warning "Reading vanilla worldgen data during bootstrap"
    Inside a `RegistrySetBuilder` bootstrap, vanilla dynamic-registry entries are *unbound
    holder stubs*: `.value()` throws and foreign holders get rejected at serialization
    ("not valid in current registry set"). Read vanilla vein **values** (placements, ore
    configs) from `event.getLookupProvider().join()` instead (already resolved when
    bootstraps run), and store only holders obtained from `context.lookup` into your own
    feature configs. `OreVeinReplacement` additionally inlines its two vein steps directly
    inside the `random_selector` config: referencing our own placed features from a
    configured feature (and vice versa) in the same build would form a CF⇄PF bootstrap
    cycle that `RegistrySetBuilder` cannot resolve.

## Lava-vein texture tool

Block textures with flowing lava veins are produced by a reusable Pillow script, not painted
by hand:

```bash
python -m venv .venv-tools
.venv-tools/Scripts/pip install -r tools/requirements.txt   # Windows; bin/pip elsewhere
.venv-tools/Scripts/python -I tools/lavavein/generate_lavavein.py --all --verify
```

It blends procedural animated veins into vanilla base textures (read from the patched
Minecraft jar) and writes 48-frame vertical strip PNGs plus `.mcmeta` into
`src/main/resources/assets/lava_infused_redux/textures/block/`. The `.mcmeta` files run
48 frames at 12 ticks each (576-tick / ~29 s loop) with `interpolate: false`:
hard-cut frames, because cross-fading between steps read as blur. At 48 frames the flow
advances 1/3 of a pixel per step — small and frequent enough that the smooth vein
distance-field reads as continuous flow rather than pixel jumps. Veins are computed on a
torus, so they wrap seamlessly across block borders; the flow offset completes exactly one
tile (48 frames × 1/3 px) per animation loop, so the loop is seamless too. `--verify`
prints a report checking vein coverage, seam continuity, animation contrast, and loop
continuity — keep it clean.
Per-block variety comes from presets (seed, vein count/width/meander, color ramp); see
`tools/README.md` for the full CLI. The same pipeline also paints the animated **item**
icons (the material-item presets use `dir: "item"`, or pass `--item`): veins are masked to
the vanilla base item's alpha, so animation stays strictly inside the item's silhouette.
In item mode the master vein additionally threads the drawn pixels' centroid (pinned on the
vein's cross axis — x for a vertical master, y for a horizontal one) with a damped meander,
so thin icons (the **tool presets** generate all 20 tier×kind icons, pinned to the vertical
axis the way vanilla draws tools) always read as veined instead of the vein missing the
silhouette; the verify report measures contrast/coverage over drawn pixels in
that mode, and checks the loop step against the largest normal frame step.
The **raw-ore presets** extend vanilla `raw_iron`/`raw_gold` the same way as the ingots.
The **lava-dust presets** show the other base options: `base_file` paints from a local
texture instead of the jar (the generic `dust.png` powder pile) and `tint` bakes the
material colour in before veining (so the veins keep their own magma tones — a model tint
would multiply them too); a wide, low silhouette like the powder pile veins best with
`h_prob: 1.0`, a horizontal master crossing every drawn row. Item-model texture ids must
live under `item/` — `LavaReduxModels.flatIcon` keeps model id and texture id in step
(a `Material` without the folder looks for `textures/<id>.png` and renders broken-checker
icons, which is exactly the bug that broke all 20 tool icons once).

### Furnace texture recipe

The four furnace tier textures come from the same pipeline via a companion script:

```bash
.venv-tools/Scripts/python -I tools/lavavein/make_furnaces.py --verify
```

Textures are named after the block ids (`lava_infused_furnace[_tier]_{side,top,front,front_on}`).
The base furnace overlays veins on the vanilla furnace side/top; the iron/gold/diamond
tiers overlay thinner veins (per-tier tuning so the metal stays readable) on their
respective metal block textures. The front/front_on textures reuse the side's animated
vein strip and composite the vanilla furnace face on top by palette: vanilla front pixels
whose colour exists in `furnace_side` count as stony background and are replaced, while
the dark mouth, frame seams and lit coals are kept — so each tier gets its own face with
veins flowing around it.

### Crusher texture recipe

The four crusher tier textures (and the generic dust icon) come from a companion script:

```bash
.venv-tools/Scripts/python -I tools/lavavein/make_crushers.py --verify
```

Textures are named after the block ids (`lava_crusher[_tier]_{side,top,top_idle,bottom}`).
The base seeds veins from Lava-Infused Stone, the iron/gold/diamond tiers from their metal
blocks (thinner veins per tier). Every tier gets **two tops**: a 48-frame animated one
(`_top`, 2 ticks/frame — a dark blender pit with a metal rim and a 3-blade impeller
rotating 7.5° per frame over a magma glow) and a static 16×16 `_top_idle` frame. The
generated blockstate dispatches on the block's `running` boolean property — the block
entity flips it while it is actually crushing, so the blender only spins when the machine
is working. The side strip gets the tier's veins, and the bottom reuses the side. The
script also writes the grayscale `textures/item/dust.png` powder-mound icon used by
auto-registered dusts (see below); visually inspect the PNGs after regenerating.

### Forge Energy texture recipe

The twelve FE block textures come from a third companion script:

```bash
.venv-tools/Scripts/python -I tools/lavavein/make_fe_blocks.py --verify
```

- **Generators** (`lava_generator[_tier]`): animated veined sides/bottom over the tier's
  base block (stone for the base, iron/gold/diamond blocks for the tiers) plus a static
  `_top` bolt and an 8-frame yellow `_top_active` pulse (frame_time 5); the blockstate
  dispatches on the block's `active` boolean.
- **Batteries** (`lava_battery[_tier]`): static veined `_top`/`_bottom` and sixteen side
  textures `_side_00..15` — the bolt on the side fills bottom-up by `(stage+1)/16`, so the
  16-stage `charge` IntProperty in the blockstate maps stored FE straight onto a painted
  bolt level.
- **Cables** (`lava_cable[_tier]`): a single 16×16 sleeve texture (6px metal gradient with
  a thin lava vein; tier tints on the metal only, `alpha_opaque: false` so the corners stay
  transparent). The multipart blockstate composes a `_core` cube plus one `_arm_<dir>` per
  connected face — all raw element models sharing that one texture; the item uses an
  all-connected `_inventory` model.

`--verify` checks vein coverage, bolt fill monotonicity and cable alpha; visually inspect
the PNGs after regenerating.

## Dusts and recipe injection

The automatic raw-ore dust system spans two classes and only works as a pair:

- `dust/DustItems` scans the live item registry for `raw_<material>` items during the
  **creative-mode-tab** `RegisterEvent` (every mod's `DeferredRegister<Item>` has completed
  by then, while the item registry is still unfrozen). Our `dust_<material>` item is
  registered directly via `Registry.register` for **every** detected material — even when
  another mod already has a dust named `<material>_dust`/`dust_<material>`; that external
  dust stays *canonical* (crushing/smelt recipes use it) while ours coexists, so our ids
  never appear or vanish with the mod list. Never mutate the registry while iterating its
  key set. Datagen models/tints/tags/lang all read `DustItems.ourDustIds()`.
- `dust/DustRecipeJsons` listens for `ModifyRecipeJsonsEvent` (game bus, fired from
  `RecipeManager#prepare` on every datapack recipe reload) and injects JSON into
  `getRecipeJsons()`: a `lava_infused_redux:crushing` recipe per detected raw-ore item and
  a vanilla smelting dust → ingot recipe when none smelts that dust yet.

  ⚠ **26.1 lazy-tag trap:** at this hook the item-registry lookup hands out
  `HolderSet.Named` proxies that are *present but unbound* — `get(TagKey)` returns a
  present `Optional` for any tag key, and touching its contents (`stream()`, `size()`, …)
  throws `IllegalStateException: Trying to access unbound tag …` and fails the whole
  resource reload. Never resolve tag contents here; guard every read with
  `HolderSet.Named#isBound()` and fall back to concrete item ids (`<material>_ingot`
  searches go through `BuiltInRegistries.ITEM`, whose *elements* are always bound).
  Injecting a `#tag` **string** into recipe JSON is still fine — vanilla resolves those
  lazily, after tags bind.

The crusher only ever queries `LavaInfusedRedux.CRUSHING`, so it accepts crushing recipes
by construction — no filtering of other recipe types needed. Tint colours for the generic
dust icon live in `LavaReduxModels.DUST_TINTS`; a material missing from the table falls
back to light gray until datagen is re-run with a curated entry.

### Save survival across mod churn

There is no save-side remap hook in modern NeoForge (the old `MissingMappingsEvent` is
gone): when a registry id disappears, saved stacks referencing it decode to air. The defence
is **id stability**: `DustItems` registers our dust for every detected material and
**never unregisters it**, whether or not another mod also has a dust — so saved stacks
always resolve. Where an external dust is canonical, `DustRecipeJsons` injects 1:1 dust
*reprocessing* recipes (`lava_infused_redux:crushing`) in both directions, plus a
concrete-id smelting recipe for our dust when nothing already smelts it. Conversions are
deliberately **not** crafting-grid recipes: mods like FTB Materials own single-item
shapeless recipes for their dusts (dust → tiny piles), and a single-ingredient conversion
would compete with those in the recipe book — one of the two would become unreachable.
`config/lava_infused_redux/dust_history.txt` is belt-and-braces only: it remembers materials
whose raw ores themselves disappeared with a removed mod, so those dust ids stay registered
for old saves. Nothing this mod can do about *other* mods' dust ids vanishing when that mod
is removed — users should convert away before uninstalling.

## Mixins

The mixin config (`lava_infused_redux.mixins.json`) is wired up and empty. Mixin classes go in
`com.skylark193.lava_infused_redux.mixin`. Use MixinExtras (bundled with NeoForge) rather than
coremods.

## Style and conventions

- Java 25 features are available; Mojang mappings are used by default.
- Keep client code out of common code paths.
- Data-driven (datagen) content over hand-edited JSON.
- Commits follow [Conventional Commits](repository-workflow.md#conventional-commits).
- Development on this project is AI-assisted; see the [AI Disclosure](ai-disclosure.md).
