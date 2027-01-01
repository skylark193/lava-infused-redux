# Tools

## Lava-vein texture generator (`lavavein/generate_lavavein.py`)

Reusable generator that produces the mod's animated lava-vein textures:

- Reads **vanilla base textures** from a local patched Minecraft jar (default:
  `build/moddev/artifacts/minecraft-patched-*.jar`, produced by the Gradle build). Base textures
  are **never committed** to this repository.
- Renders dark magma veins: one master vein crossing the whole block, with thinner branches
  off it — short offshoots and long runners (12–19 px) that cross tile edges and keep going
  into neighbouring blocks — all flowing slowly along the master's axis (vertical multi-frame
  PNG + `.mcmeta`, 12 frames @ 24 ticks with interpolation ≈ 14.4 s seamless loop, including
  a glow wave that creeps along the channels).
- **Block mode:** veins wrap on both axes (torus geometry) and the flow offset wraps per loop, so
  identical neighbouring blocks line up and the animation flows across the seam.
- **Item mode (`--item`, or `dir: "item"` in a preset):** output is masked by the base texture's
  alpha, so lava never appears outside the item's drawn bounds. The master vein is pinned
  (damped meander) to thread the drawn pixels' centroid on the vein's cross axis, so thin
  icons — tools especially — always read as veined instead of the vein missing the
  silhouette; tool presets also fix the master to the vertical axis (`h_prob: 0`) to match
  how vanilla draws tools, while wide, low silhouettes (the lava-dust powder pile) vein best
  with a horizontal master (`h_prob: 1`).
- **Preset base & tint options:** `base_file` paints from a local PNG instead of the jar
  (the dust presets base on the mod's own generic `dust.png`), and `tint` multiplies the
  base RGB before veining — baking the material colour into powder icons so a model-level
  tint (which would multiply the veins too) stays unnecessary.
- **Variety:** per-block presets (seed, branch count range, master width, master orientation
  probability, colour ramp); master path, branch count/placement, and orientation are
  randomized per block, while the torus geometry keeps every texture tileable. Different
  block types intentionally do not align with each other.

```bash
pip install -r tools/requirements.txt
python -I tools/lavavein/generate_lavavein.py --all --verify
python -I tools/lavavein/generate_lavavein.py --preset lava-infused-stone --verify
```

Outputs land in `src/main/resources/assets/lava_infused_redux/textures/block/` and are committed;
regenerate them whenever a preset changes, then rebuild the mod.

## Companion recipes

- `lavavein/make_furnaces.py` — tiered furnace faces (veined fronts with the vanilla face
  composited by palette). See the
  [furnace texture recipe](../docs/development-guide.md#furnace-texture-recipe).
- `lavavein/make_crushers.py` — crusher tiers with animated blender tops, plus the generic
  dust icon. See the
  [crusher texture recipe](../docs/development-guide.md#crusher-texture-recipe).
- `lavavein/make_fe_blocks.py` — Forge Energy tiers: generator bolt tops (idle + pulsing
  active), 16-stage battery bolt fills, and tinted cable sleeves with transparent corners.
  See the [FE texture recipe](../docs/development-guide.md#forge-energy-texture-recipe).
