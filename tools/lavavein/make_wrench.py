#!/usr/bin/env python3
"""
Lava-Infused Wrench item texture for Lava Infused Redux.

The wrench is the only tool with no vanilla silhouette to vein over, so this script draws
the base sprite itself: an open-ended wrench shaped like the letter Y — two forked jaws at
the top, one shaft below — matching its crafting shape (Lava-Infused Iron Ingots in a Y).
The drawn mask is then put through the exact family vein pipeline used for the tools
(generate_lavavein.py, item mode): thin flowing magma veins masked by the wrench's own
alpha, animated on the standard 48-frame / 12-tick strip so it lives like every other
icon in the mod.

Run from the repository root:

    python -I tools/lavavein/make_wrench.py [--verify]
"""

import argparse
import os
import random
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))  # -I implies -P (no script dir)

from generate_lavavein import (
    FRAMES,
    SIZE,
    frames_to_image,
    make_branches,
    make_master,
    render_frame,
    write_mcmeta,
    write_png_strip,
)

OUT = "src/main/resources/assets/lava_infused_redux/textures/item/lava_wrench.png"

# The wrench silhouette, 16x16, row-major: '#' = iron, '.' = transparent. Two open jaws
# on top (the gaps in row 0 are the jaw openings), forking arms, one shaft down the middle
# to a footed end — a Y you can read at 16 px.
WRENCH = [
    ".#.#........#.#.",
    ".####......####.",
    ".####......####.",
    "..##........##..",
    "..##........##..",
    "...##......##...",
    "....##....##....",
    ".....######.....",
    ".......##.......",
    ".......##.......",
    ".......##.......",
    ".......##.......",
    ".......##.......",
    ".......##.......",
    ".......##.......",
    "......####......",
]

# iron tool body tones (the wrench is built from Lava-Infused Iron Ingots): dark outline,
# mid body with a slight top-to-bottom depth, bright top-facing edges
IRON_EDGE = (92, 94, 100)
IRON_BODY = (150, 152, 160)
IRON_LIT = (196, 198, 206)


def draw_base():
    drawn = {(x, y) for y, row in enumerate(WRENCH) for x, c in enumerate(row) if c == "#"}
    px = []
    for y in range(SIZE):
        for x in range(SIZE):
            if (x, y) not in drawn:
                px.append([0, 0, 0, 0])
                continue
            neighbours = {(x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)}
            if neighbours - drawn:
                c = IRON_EDGE  # outline every pixel exposed to air
            elif (x, y - 1) not in drawn:
                c = IRON_LIT  # top-facing edge catches the light
            else:
                depth = 0.82 + 0.18 * (y / (SIZE - 1))
                c = tuple(round(v * depth) for v in IRON_BODY)
            px.append([*c, 255])
    return px


def main(argv=None):
    ap = argparse.ArgumentParser(description="Lava-Infused Wrench texture generator")
    ap.add_argument("--verify", action="store_true")
    args = ap.parse_args(argv)

    base = draw_base()
    rng = random.Random(505)
    # tool-style veining: fewer, thinner veins than blocks (the wrench is only a few px
    # wide at the arms), master pinned vertical so it threads the shaft (h_prob=0)
    pts = [(i % SIZE, i // SIZE) for i, p in enumerate(base) if p[3] > 0]
    center = (sum(x for x, _ in pts) / len(pts), sum(y for _, y in pts) / len(pts))
    master = make_master(rng, horizontal=False, center=center)
    branches = make_branches(rng, master, rng.randint(3, 4))
    veins = [(master[0], master[1], master[2], 1.0)] + branches
    preset = dict(
        width=1.15,
        ramp=((52, 14, 7), (140, 46, 14), (208, 90, 26), (245, 165, 78)),
    )
    frames = [render_frame(veins, base, preset, f, base) for f in range(FRAMES)]

    if args.verify:
        stray = sum(1 for b, f in zip(base, frames[0]) if b[3] == 0 and f[:3] != b[:3])
        if stray:
            raise SystemExit(f"FAIL: {stray} vein pixels drawn outside the wrench alpha")
        if frames[1] == frames[0]:
            raise SystemExit("FAIL: no vein motion between frames")
        base_alpha = [p[3] for p in base]
        for fr in frames:
            if [p[3] for p in fr] != base_alpha:
                raise SystemExit("FAIL: alpha changed between frames")
        moved = sum(1 for a, b in zip(frames[0], frames[1]) if a[:3] != b[:3])
        print(f"   verify: alpha_ok=True veins_moved={moved} drawn_px={len(pts)} "
              f"centroid=({center[0]:.1f},{center[1]:.1f})")

    write_png_strip(frames_to_image(frames, alpha_opaque=False), OUT)
    write_mcmeta(OUT)
    print(f"generated {OUT} ({SIZE}x{SIZE * FRAMES}, {FRAMES} frames)")


if __name__ == "__main__":
    main()
