# Tools

## Lava-vein texture generator (`lavavein/generate_lavavein.py`)

Reusable generator that produces the mod's animated lava-vein textures:

- Reads **vanilla base textures** from a local patched Minecraft jar (default:
  `build/moddev/artifacts/minecraft-patched-*.jar`, produced by the Gradle build). Base textures
  are **never committed** to this repository.
- Renders thick, slow-flowing animated lava veins (vertical multi-frame PNG + `.mcmeta`,
  6 frames @ 8 ticks with interpolation) that blend into the base texture.
- **Block mode:** veins wrap on both axes (torus geometry) and the flow offset wraps per loop, so
  identical neighbouring blocks line up and the animation flows across the seam.
- **Item mode (`--item`):** output is masked by the base texture's alpha, so lava never appears
  outside the item's drawn bounds.
- **Variety:** per-block presets (seed, vein count/width, wander, colour ramp); see the
  `PRESETS` dict. Different block types intentionally do not align with each other.

```bash
pip install -r tools/requirements.txt
python -I tools/lavavein/generate_lavavein.py --all --verify
python -I tools/lavavein/generate_lavavein.py --preset lava-infused-stone --verify
```

Outputs land in `src/main/resources/assets/lava_infused_redux/textures/block/` and are committed;
regenerate them whenever a preset changes, then rebuild the mod.
