#!/usr/bin/env python3
"""
Lava-Infuser tier texture generator for Lava Infused Redux.

The Lava-Infuser is a smooth-stone machine, deliberately distinct from the metal-clad
furnaces and crushers: every tier uses the same veined Lava-Infused Smooth Stone base,
and the tiers are told apart by a colour grade applied to that base before veining plus
the recognisable furnace face cut into the front.

- side/top: the Lava-Infused Smooth Stone vein strip (same pipeline as the stone family).
  The Base tier re-runs the exact smooth-stone preset parameters (seed 1717, width 1.05,
  branches 3-5, h_prob 0.35) so base-infuser faces tile seamlessly with placed Lava-Infused
  Smooth Stone blocks. Iron/Gold/Diamond apply a per-channel gain first (see TINTS): the
  metals' targets are brighter than the smooth-stone base, so this is a gain (>1 allowed),
  not the dust presets' <=1 multiply; gains are clamped at 255.
- front / front_on: the same animated vein strip as the side, with the vanilla furnace face
  composited on top (palette extraction, identical to make_furnaces.py). The kept face
  pixels are run through the tier's gain too, so the whole block reads in one colour.

All vein textures are seamless (torus geometry) and share the block family's flow. Run from
the repository root:

    python -I tools/lavavein/make_infusers.py [--jar PATH] [--verify]
"""

import argparse
import os
import random
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))  # -I implies -P (no script dir)

from generate_lavavein import (
    FRAMES,
    image_to_px,
    load_base_texture,
    make_branches,
    make_master,
    render_frame,
    frames_to_image,
    verify,
    write_mcmeta,
    write_png_strip,
)

OUT_DIR = "src/main/resources/assets/lava_infused_redux/textures/block"

# dark magma tones, matching the block family presets (and the smooth-stone preset)
RAMP = ((48, 12, 5), (125, 38, 11), (195, 75, 20), (232, 140, 55))

# Per-channel colour grades for the smooth-stone base (mean 159,159,159) toward the tier's
# metal mean: iron 220,220,220 / gold 246,208,62 / diamond 98,237,228. Gains exceed 1 where
# the metal is brighter than the base and are clamped at 255 during application.
TINTS = {
    "base": None,
    "iron": (220 / 159, 220 / 159, 220 / 159),
    "gold": (246 / 159, 208 / 159, 62 / 159),
    "diamond": (98 / 159, 237 / 159, 228 / 159),
}

TIERS = [
    # tier: (seed, master width, branch range) — the base row mirrors the smooth-stone
    # preset exactly so its strip is byte-identical to the Lava-Infused Smooth Stone block;
    # the saturated metals get thinner masters and fewer branches so the veins read as
    # accents over the colour grade (same reasoning as the metal furnace tiers)
    dict(tier="base", seed=1717, width=1.05, branches=(3, 5)),
    dict(tier="iron", seed=207, width=1.05, branches=(3, 5)),
    dict(tier="gold", seed=777, width=0.95, branches=(2, 4)),
    dict(tier="diamond", seed=441, width=0.95, branches=(2, 4)),
]

# vein character shared with the smooth-stone preset (h_prob decides master orientation)
H_PROB = 0.35

def block_texture_name(tier):
    """Texture stem matching the registered block id."""
    return "lava_infuser" if tier == "base" else f"lava_infuser_{tier}"

def apply_gain(base, gains):
    """Per-channel gain (float, may exceed 1), clamped to 255."""
    if gains is None:
        return base
    return [[min(255, round(c * g)) for c, g in zip((r, g_, b), gains)] + [a]
            for r, g_, b, a in base]

def generate_veined(jar, seed, tint_key, out_path, do_verify, width=1.05, branches=(3, 5)):
    base = apply_gain(image_to_px(load_base_texture(jar, "smooth_stone")), TINTS[tint_key])

    rng = random.Random(seed)
    master = make_master(rng, horizontal=rng.random() < H_PROB)
    br = make_branches(rng, master, rng.randint(*branches))
    veins = [(master[0], master[1], master[2], 1.0)] + br

    preset = dict(width=width, ramp=RAMP)
    frames = [render_frame(veins, base, preset, f, None) for f in range(FRAMES)]
    img = frames_to_image(frames, alpha_opaque=True)
    write_png_strip(img, out_path)
    write_mcmeta(out_path)
    print(f"generated {out_path} (base: smooth_stone, tint {tint_key}, seed {seed})")
    if do_verify:
        rep = verify(preset, base, frames)
        print("   verify:", rep)
        if not all(rep["checks"].values()):
            print(f"   WARNING: validation issues for {out_path}", file=sys.stderr)
    return frames

def overlay_front(jar, side_frames, front_texture, out_path, tint_key):
    """Composite the vanilla furnace face (mouth + seams + coals) onto the veined strip.

    Pixels of the vanilla front whose colour exists in furnace_side count as stony
    background and are dropped in favour of the vein frames; the rest is kept, run
    through the tier's colour gain so the face matches the graded body.
    """
    face = image_to_px(load_base_texture(jar, front_texture))
    gains = TINTS[tint_key]
    stony = {tuple(p[:3]) for p in image_to_px(load_base_texture(jar, "furnace_side"))}
    kept = 0
    out_frames = []
    for fr in side_frames:
        merged = []
        for i, px in enumerate(fr):
            fc = face[i]
            if tuple(fc[:3]) not in stony:
                r, g, b, a = fc
                if gains is not None:
                    r, g, b = (min(255, round(c * gain))
                               for c, gain in zip((r, g, b), gains))
                merged.append([r, g, b, a])
                kept += 1
            else:
                merged.append(list(px))
        out_frames.append(merged)
    write_png_strip(frames_to_image(out_frames, alpha_opaque=True), out_path)
    write_mcmeta(out_path)
    print(f"generated {out_path} (face: {front_texture}, {kept} face px/frame)")

def main(argv=None):
    ap = argparse.ArgumentParser(description="Lava-Infuser tier texture generator")
    ap.add_argument("--jar", default="build/moddev/artifacts/minecraft-patched-26.1.2.130-merged.jar")
    ap.add_argument("--verify", action="store_true")
    args = ap.parse_args(argv)

    for t in TIERS:
        stem = block_texture_name(t["tier"])
        side_path = f"{OUT_DIR}/{stem}_side.png"
        side_frames = generate_veined(args.jar, t["seed"], t["tier"], side_path, args.verify,
                                      t["width"], t["branches"])
        # side and top share one strip (uniform body, like the base furnace tier)
        src = open(side_path, "rb").read()
        with open(f"{OUT_DIR}/{stem}_top.png", "wb") as f:
            f.write(src)
        with open(side_path + ".mcmeta") as m:
            meta = m.read()
        with open(f"{OUT_DIR}/{stem}_top.png.mcmeta", "w") as m:
            m.write(meta)
        print(f"reused side strip as top for {t['tier']}")

        # fronts animate with the side (same vein frames), only the face layer differs
        overlay_front(args.jar, side_frames, "furnace_front",
                      f"{OUT_DIR}/{stem}_front.png", t["tier"])
        overlay_front(args.jar, side_frames, "furnace_front_on",
                      f"{OUT_DIR}/{stem}_front_on.png", t["tier"])


if __name__ == "__main__":
    main()
