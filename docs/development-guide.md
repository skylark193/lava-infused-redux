# Development Guide

## Project layout

```
lava-infused-redux/
├── build.gradle                      # ModDevGradle 2.0.151 build script
├── gradle.properties                 # MC/NeoForge versions + mod metadata (id, name, version...)
├── mkdocs.yml                        # Documentation site configuration (MkDocs Material)
├── docs/                             # Documentation sources (auto-deployed to GitHub Pages)
├── .github/workflows/                # CI: build, release, docs deployment
└── src/
    ├── main/
    │   ├── java/com/skylark193/lava_infused_redux/
    │   │   ├── LavaInfusedRedux.java          # @Mod entrypoint (common)
    │   │   ├── LavaInfusedReduxClient.java    # client-only entrypoint (@Mod dist = CLIENT)
    │   │   └── Config.java                    # ModConfigSpec definition
    │   ├── resources/
    │   │   ├── lava_infused_redux.mixins.json # mixin configuration (currently empty)
    │   │   └── assets/lava_infused_redux/lang/en_us.json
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

## Data generation

Prefer data generators over hand-written JSON. Run:

```bash
./gradlew runData
```

Output lands in `src/generated/resources/`, which is committed and merged into the JAR
automatically. Data providers are typically placed in `com.skylark193.lava_infused_redux.datagen`
and hooked up via `GatherDataEvent`.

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
