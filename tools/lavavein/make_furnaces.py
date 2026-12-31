#!/usr/bin/env python3
"""
Furnace-tier texture generator for Lava Infused Redux.

Composes the four tiered furnace textures by reusing the lava-vein pipeline in
generate_lavavein.py:

- Base tier: vanilla furnace side/top textures with dark magma veins running through them.
- Iron/Gold/Diamond tiers: the corresponding vanilla block texture as the base, with the
  same vein treatment.
- The furnace face reuses the vanilla furnace front (and lit variant) by model reference
  (`minecraft:block/furnace_front`), so those textures are never copied or redistributed.

All vein textures are seamless (torus geometry) and carry the same long, slow flow as the
block family. Run from the repository root:

    python -I tools/lavavein/make_furnaces.py [--jar PATH] [--verify]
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

# dark magma tones, matching the block family presets
RAMP = ((48, 12, 5), (125, 38, 11), (195, 75, 20), (232, 140, 55))

TIERS = [
    # tier: (side base texture, top base texture, seed, master width, branch range)
    # metals get thinner masters and fewer branches: their saturated surfaces compete
    # with the magma tones, so the veins should read as accents, not a net
    dict(tier="base", side="furnace_side", top="furnace_top", seed=991, width=1.2, branches=(2, 4)),
    dict(tier="iron", side="iron_block", top="iron_block", seed=133, width=1.0, branches=(1, 3)),
    dict(tier="gold", side="gold_block", top="gold_block", seed=707, width=0.9, branches=(1, 3)),
    dict(tier="diamond", side="diamond_block", top="diamond_block", seed=314, width=1.1, branches=(2, 3)),
]

def generate_veined(jar, base_name, seed, out_path, do_verify, width=1.2, branches=(2, 4)):
    base_img = load_base_texture(jar, base_name)
    base = image_to_px(base_img)

    rng = random.Random(seed)
    master = make_master(rng, horizontal=rng.random() < 0.4)
    br = make_branches(rng, master, rng.randint(*branches))
    veins = [(master[0], master[1], master[2], 1.0)] + br

    preset = dict(width=width, ramp=RAMP)
    frames = [render_frame(veins, base, preset, f, None) for f in range(FRAMES)]
    img = frames_to_image(frames, alpha_opaque=True)
    write_png_strip(img, out_path)
    write_mcmeta(out_path)
    print(f"generated {out_path} (base: {base_name}, seed {seed})")
    if do_verify:
        rep = verify(preset, base, frames)
        print("   verify:", rep)
        if not all(rep["checks"].values()):
            print(f"   WARNING: validation issues for {out_path}", file=sys.stderr)


def main(argv=None):
    ap = argparse.ArgumentParser(description="Furnace tier texture generator")
    ap.add_argument("--jar", default="build/moddev/artifacts/minecraft-patched-26.1.2.130.jar")
    ap.add_argument("--verify", action="store_true")
    args = ap.parse_args(argv)

    for t in TIERS:
        side_path = f"{OUT_DIR}/lava_furnace_{t['tier']}_side.png"
        generate_veined(args.jar, t["side"], t["seed"], side_path, args.verify,
                        t["width"], t["branches"])
        if t["top"] != t["side"]:
            generate_veined(args.jar, t["top"], t["seed"] + 1,
                            f"{OUT_DIR}/lava_furnace_{t['tier']}_top.png", args.verify,
                            t["width"], t["branches"])
        else:
            # reuse the same generated strip for top/bottom
            src = open(side_path, "rb").read()
            with open(f"{OUT_DIR}/lava_furnace_{t['tier']}_top.png", "wb") as f:
                f.write(src)
            with open(side_path + ".mcmeta") as m:
                meta = m.read()
            with open(f"{OUT_DIR}/lava_furnace_{t['tier']}_top.png.mcmeta", "w") as m:
                m.write(meta)
            print(f"reused side strip as top for {t['tier']}")


if __name__ == "__main__":
    main()
