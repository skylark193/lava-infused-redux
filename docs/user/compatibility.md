# Mod Compatibility

Lava Infused Redux has **no required dependencies** beyond NeoForge itself — JEI and
Jade are optional companions, and everything below degrades gracefully when they are
absent.

## JEI

Every furnace appears as a smelting catalyst. In the machine GUIs both the progress
arrow and the flame are clickable: the arrow opens what that machine makes (smelting for
furnaces, the mod's **Crushing** category for crushers — raw ore → dust, lava-infused
ore blocks → materials, and the cross-mod dust conversions — and the mod's **Infusing**
category for infusers — vanilla materials → their Lava-Infused copies), and the flame
opens a **per-tier fuel list** showing every fuel with the burn time and items-per-fuel
that exact machine gets — computed from the current speed and fuel-adjustment config (run
`/jei reload` after changing it). Lava-Infused Coal is flagged as a bonus fuel there,
with its machine-only burn time and speed boost. Every furnace, crusher and infuser is a
catalyst for its own categories, so looking up any of them or any dust in JEI shows how
it is processed. The JEI panel is kept clear of the stats fly-out while it is open.

Pressing **i** on mod items opens themed **description pages** — Lava-Infused worldgen
(on the ores), the raw/dust/ingot chain (on those items, including our legacy cross-mod
dusts), the glowing stone family (on its five blocks), furnaces, crushers and infusers
each at their live configured speed, the bonus fuel (on Lava-Infused Coal), the tool
rules (on all 20 tools), the plain material round-trips, and the Forge Energy
**generators, batteries and cables** each at their live configured FE rates — so every
block and item in the mod carries an info page and the mod's core knowledge is readable
inside JEI itself. Run `/jei reload` after config changes to refresh the machine and FE
pages' numbers.

## Jade

Looking at any furnace shows its smelting speed and — while lit — the items its current
fuel can still finish and the remaining burn time; looking at any crusher or
Lava-Infuser does the same for crushing and infusing. All three add a line while
Lava-Infused Coal bonus fuel is active. The Forge Energy blocks have their own tooltips:
generators show stored FE/buffer, live generation and transfer rates, the remaining burn
time, and **the mode of the face you're looking at**; batteries show stored FE/capacity,
the transfer rate, **the looked-at face's mode** and how many faces are In/Out/Off;
cables show their transfer rate, current transfer mode and the run's shared network
buffer.

## Forge Energy interop

All FE content runs on NeoForge 26.1's native energy capability (`EnergyHandler` at
`#neoforge:energy_handler`, the transactional successor to the deprecated
`IEnergyStorage`), with plain FE units — so other mods' FE generators, machines and
conduits plug straight into lava cables and batteries, and other mods' machines can even
drain a generator's Out faces directly.

## Dusts and crushing

Raw-ore dust coverage is **automatic** and cross-mod:

- At startup the mod scans every loaded mod's items for raw ores (`raw_<material>`
  naming, other mods included) and makes sure a dust exists for each material: an
  existing dust from another mod (e.g. FTB Materials' `<material>_dust`) is **reused**,
  otherwise a plain `lava_infused_redux:dust_<material>` item is registered, drawn with
  the mod's single generic dust icon tinted per material.
- The mod's own raw ores are part of the census too: `raw_lava_infused_iron` /
  `raw_lava_infused_gold` give `dust_lava_infused_iron` / `dust_lava_infused_gold`, which
  draw **dedicated veined powder icons** (material colour baked into the texture) instead
  of the tinted generic powder, and whose smelting/blasting recipes ship pre-generated —
  the injection notices they exist and skips its own duplicate.
- A **crushing recipe** (1 raw ore → 2 dust) is injected for **every detected raw-ore
  item** — including other mods' own `raw_<material>` items, each of which gets its own
  recipe.
- For every dust a **dust → ingot smelting** recipe is injected (via `#c:dusts/<material>`
  and `#c:ingots/<material>` when present) — unless the game already smelts that dust, in
  which case nothing is added.
- Dusts this mod registers are tagged `#c:dusts` and `#c:dusts/<material>` and appear in
  the Lava Infused Redux creative tab.
- **Adding/removing mods is safe the Lava-Infused way:** our dust items exist for every
  raw-ore material and never disappear when other mods come or go — if a mod like
  FTB Materials provides its own dust for a material, both dusts sit side by side, both
  smelt, and crushing one in a Crusher gives you the other 1:1, in either direction.
  (The reverse — the *other* mod's dusts — can't be rescued when that mod is removed;
  convert before uninstalling.)
- Every crushing recipe, including those conversions, is listed in JEI's **Crushing**
  category — and the game test server logs every loaded crushing recipe id
  (`lava_infused_redux:crushing/...`) when diagnosing a pack where a recipe seems
  missing.

!!! note
    Tint colors for the generic dust icon are curated for the materials known when this
    mod is built; a dust from a mod installed later still works and shows with the
    default light-gray tint until textures are regenerated.

How the census and recipe injection work internally (and the 26.1 lazy-tag trap the code
guards against) is documented for developers in
[Dust System Internals](../dev/dust-system-internals.md).

## Other content mods

- Ores, stones and veins only ever **replace stone/deepslate or vanilla ore blocks** —
  the mod never overwrites other mods' worldgen blocks, and vein replacement swaps
  vanilla features for identical-placement mirrors rather than editing counts.
- Convention tags (`#c:`) are used throughout, so other packs' recipes find the mod's
  dusts/ingots, and the mod's recipes find theirs.
