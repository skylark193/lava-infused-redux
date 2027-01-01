# Adding Content

## Registering content

Follow NeoForge's standard pattern on the existing `DeferredRegister`s in
`LavaInfusedRedux`:

```java
public static final DeferredBlock<Block> MOLTEN_ORE =
        BLOCKS.registerSimpleBlock("molten_ore", props -> props.mapColor(MapColor.STONE));
public static final DeferredItem<BlockItem> MOLTEN_ORE_ITEM =
        ITEMS.registerSimpleBlockItem("molten_ore", MOLTEN_ORE);
```

`BLOCKS`, `ITEMS`, and `CREATIVE_MODE_TABS` are already wired to the mod event bus. For
items and blocks, also add translations to `en_us.json`
(`block.lava_infused_redux.<name>` / `item.lava_infused_redux.<name>`) and prefer
**convention tags** (`#c:...`) for cross-mod compat. Tiered content (generators,
batteries, cables, machines) follows the EnumMap pattern: a tier enum drives registration
loops and `*BlockFor(tier)` lookups — copy an existing family rather than hand-listing
tiers.

Checklists a new block needs (all datagen-driven — see below):

- blockstate + block model + item model (`LavaReduxModels`)
- loot table (usually drop-itself; FE blocks additionally use `copy_components` to carry
  their data components)
- recipe(s) (`LavaReduxRecipes`), block/item tags, lang entries
- creative tab entry (via the tab's item lookup — content appears automatically once
  registered)
- a Jade/JEI description entry if the block has interesting behaviour
  (`JeiDescriptions` is the single source for description bodies — lang and JEI read the
  same strings, so they cannot drift)

## Data generation

Prefer data generators over hand-written JSON. Run:

```bash
./gradlew runData
```

Output lands in `src/generated/resources/`, which is committed and merged into the JAR
automatically. Data providers live in `com.skylark193.lava_infused_redux.datagen` and
are hooked up in `ModDataGenerators`. The single `runData` task fires
`GatherDataEvent.Client` (a mod-bus event, so it is wired from the mod constructor with
`modEventBus.addListener(...)`), so **all** providers — assets and datapack entries
alike — are registered there. Datapack registry objects (worldgen configured/placed
features) go through `event.createDatapackRegistryObjects(...)` first so later providers
can see them.

!!! warning "Reading vanilla worldgen data during bootstrap"
    Inside a `RegistrySetBuilder` bootstrap, vanilla dynamic-registry entries are
    *unbound holder stubs*: `.value()` throws and foreign holders get rejected at serialization
    ("not valid in current registry set"). Read vanilla vein **values** (placements, ore
    configs) from `event.getLookupProvider().join()` instead (already resolved when
    bootstraps run), and store only holders obtained from `context.lookup` into your own
    feature configs. `OreVeinReplacement` additionally inlines its two vein steps
    directly inside the `random_selector` config: referencing our own placed features
    from a configured feature (and vice versa) in the same build would form a CF⇄PF
    bootstrap cycle that `RegistrySetBuilder` cannot resolve.

## Worldgen: adding a vein

Two layers, both data-driven:

1. **Configured/placed features** — datagen writes the `worldgen/` JSONs; ore features
   use exact `BlockMatchTest`s (replace only stone/deepslate/ore targets, never air or
   other mods' blocks).
2. **Biome modifiers** — hand-written JSONs under
   `src/main/resources/data/lava_infused_redux/neoforge/biome_modifier/`:
   `add_features` (step `underground_ores`, overworld-only) plus the vanilla-feature
   removal/replacement pairs for the 25% material-vein swap. The `random_selector`
   mirror keeps vanilla's exact placement lists so vein density never changes.

Retrogen (see `worldgen/RetrogenHandler`) reacts to `ChunkEvent.Load`, skips new chunks,
and records processed chunks in a `SavedData` set keyed by packed chunk position × vein
type. A new vein type that should be retrogen-able needs a config gate, a vein-type
entry in that set, and its placed-feature id in the handler's lookup.

## Config options

Add a typed entry to `Config` (`IntValue`/`BoolValue` with comment + range), give it a
translation under `lava_infused_redux.configuration.<section>.<key>` in the lang file
(datagen `LavaReduxLang` builds these from the spec — check its section list), and
document it in the user-facing [Configuration Reference](../user/configuration-reference.md).
Tier-driven defaults live on the tier enums so code, config defaults and docs agree by
construction.

## Game tests

Every new machine/FE behaviour should land with a gametest in `ModGameTests` (see
[Building & Testing](building-and-testing.md)). The pattern: place real
blocks in the test area, drive them through real ticks (`succeedWhen`), and assert on
real block entities — compile-only checks miss construction/ticker bugs (the v0.7.0
lesson).
