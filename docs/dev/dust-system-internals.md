# Dust System Internals

The player-facing description is in
[Dusts and crushing](../user/compatibility.md#dusts-and-crushing). Internally the
automatic raw-ore dust system spans two classes and only works as a pair.

## The census (`dust/DustItems`)

Scans the live item registry for `raw_<material>` items during the **creative-mode-tab**
`RegisterEvent` (every mod's `DeferredRegister<Item>` has completed by then, while the
item registry is still unfrozen). Our `dust_<material>` item is registered directly via
`Registry.register` for **every** detected material — even when another mod already has
a dust named `<material>_dust`/`dust_<material>`; that external dust stays *canonical*
(crushing/smelt recipes use it) while ours coexists, so our ids never appear or vanish
with the mod list. Never mutate the registry while iterating its key set. Datagen
models/tints/tags/lang all read `DustItems.ourDustIds()`.

Materials registered by a previous run that this run stopped detecting entirely are
remembered in `config/lava_infused_redux/dust_history.txt` and re-registered as
history-only legacy dusts; each line is validated against `Identifier.isValidPath`
before use (a hand-corrupted file must degrade with a warning, never crash registry
load).

## Recipe injection (`dust/DustRecipeJsons`)

Listens for `ModifyRecipeJsonsEvent` (game bus, fired from `RecipeManager#prepare` on
every datapack recipe reload) and injects JSON into `getRecipeJsons()`: a
`lava_infused_redux:crushing` recipe per detected raw-ore item, and a vanilla smelting
dust → ingot recipe when none smelts that dust yet.

!!! warning "26.1 lazy-tag trap"
    At this hook the item-registry lookup hands out `HolderSet.Named` proxies that are
    *present but unbound* — `get(TagKey)` returns a present `Optional` for **any** tag
    key, and touching its contents (`stream()`, `size()`, …) throws
    `IllegalStateException: Trying to access unbound tag …` and fails the whole resource
    reload. Never resolve tag contents here; guard every read with
    `HolderSet.Named#isBound()` and fall back to concrete item ids (`<material>_ingot`
    searches go through `BuiltInRegistries.ITEM`, whose *elements* are always bound).
    Injecting a `#tag` **string** into recipe JSON is still fine — vanilla resolves those
    lazily, after tags bind.

The crusher only ever queries `LavaInfusedRedux.CRUSHING`, so it accepts crushing
recipes by construction — no filtering of other recipe types needed. Tint colours for
the generic dust icon live in `LavaReduxModels.DUST_TINTS`; a material missing from the
table falls back to light gray until datagen is re-run with a curated entry.

## Save survival across mod churn

There is no save-side remap hook in modern NeoForge (the old `MissingMappingsEvent` is
gone): when a registry id disappears, saved stacks referencing it decode to air. The
defence is **id stability**: `DustItems` registers our dust for every detected material
and **never unregisters it**, whether or not another mod also has a dust — so saved
stacks always resolve. Where an external dust is canonical, `DustRecipeJsons` injects
1:1 dust *reprocessing* recipes (`lava_infused_redux:crushing`) in both directions, plus
a concrete-id smelting recipe for our dust when nothing already smelts it. Conversions
are deliberately **not** crafting-grid recipes: mods like FTB Materials own single-item
shapeless recipes for their dusts (dust → tiny piles), and a single-ingredient
conversion would compete with those in the recipe book — one of the two would become
unreachable.

`config/lava_infused_redux/dust_history.txt` is belt-and-braces only: it remembers
materials whose raw ores themselves disappeared with a removed mod, so those dust ids
stay registered for old saves. Nothing this mod can do about *other* mods' dust ids
vanishing when that mod is removed — users should convert away before uninstalling.
