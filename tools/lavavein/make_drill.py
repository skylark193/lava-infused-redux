#!/usr/bin/env python3
"""
Item textures for the Lava-Infused Drill (Lava Infused Redux).

The drill's 3D item model (models/item/lava_infused_drill{,_active}.json) composes four
sprites:

  lava_infused_drill_housing   the rear housing panel — full-coverage steel plate with
                               rivets, put through the family vein pipeline (masked by
                               its own alpha, standard 48-frame / 12-tick strip) so the
                               lava veins flow across it like every other mod texture;
  lava_infused_drill_bit       static steel drill bit (a 6 px central band — the bit
                               cubes uv-crop to it): diagonal flutes;
  lava_infused_drill_bit_spin  the same band as an 8-frame strip whose flutes travel
                               across the barrel (frametime 2), played while the holder
                               is mid-swing (the "mining" item-model condition);
  lava_infused_drill_tip       static diamond tip: cyan facets, no veins (the business
                               end is diamond, not Lava-Infused iron).

Run from the repository root:

    py -3 -I tools/lavavein/make_drill.py [--verify]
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

DIR = "src/main/resources/assets/lava_infused_redux/textures/item"
HOUSING_OUT = f"{DIR}/lava_infused_drill_housing.png"
BIT_OUT = f"{DIR}/lava_infused_drill_bit.png"
SPIN_OUT = f"{DIR}/lava_infused_drill_bit_spin.png"
TIP_OUT = f"{DIR}/lava_infused_drill_tip.png"

SPIN_FRAMES = 8
SPIN_FRAME_TIME = 2  # ticks: a full revolution every 16 game ticks

# housing: darker engineered-steel plate (the wrench's bright tool iron would read too
# soft for a machine body); edges, body, rivets
HOUSING_EDGE = (58, 60, 68)
HOUSING_BODY = (102, 104, 112)
HOUSING_RIVET = (178, 180, 188)

# bit steel: the wrench iron family, with barrel-rounding depth across the 6 px band
STEEL_EDGE = (86, 88, 96)
STEEL_BODY = (150, 152, 160)
STEEL_LIT = (198, 200, 208)

# the bit band: bit/chunk cube faces uv-crop to this window (same trick as the cable's
# 5..11 jacket window), so the pattern lives at full resolution on the thin cubes
BAND = range(5, 11)

TIP_CORE = (170, 235, 244)
TIP_MID = (72, 178, 196)
TIP_EDGE = (34, 106, 132)


def draw_housing_base():
    """Full-coverage rear-housing plate: border ring, 4 rivets, one split seam."""
    rivets = [(3, 3), (12, 3), (3, 12), (12, 12)]

    def is_rivet(x, y):
        return any(abs(x - rx) + abs(y - ry) <= 1 for rx, ry in rivets)

    px = []
    for y in range(SIZE):
        for x in range(SIZE):
            if x == 0 or y == 0 or x == SIZE - 1 or y == SIZE - 1:
                c = HOUSING_EDGE
            elif is_rivet(x, y):
                # lit domed rivet with a shadowed lower-right edge
                above = any(abs(x - rx) + abs(y - 1 - ry) <= 1 for rx, ry in rivets)
                c = HOUSING_RIVET if above else HOUSING_EDGE
            elif y == 7 and x not in (0, 1, SIZE - 2, SIZE - 1):
                c = HOUSING_EDGE  # horizontal case seam
            else:
                depth = 0.85 + 0.15 * (1 - y / (SIZE - 1))
                c = tuple(round(v * depth) for v in HOUSING_BODY)
            px.append([*c, 255])
    return px


def draw_bit_frame(phase):
    """Steel bit band: flutes = diagonal grooves travelling across the barrel with phase."""
    px = []
    for y in range(SIZE):
        for x in range(SIZE):
            if x not in BAND:
                px.append([0, 0, 0, 0])
                continue
            # one diagonal groove per 12 px of travel across the band (x-weight 2 keeps
            # the flutes steep); increasing phase slides them toward -x, i.e. the
            # helix appears to turn and feed forward
            t = (x * 2 + y + phase * 3) % 12
            if t < 3:
                c = STEEL_EDGE
            elif t < 4:
                c = STEEL_LIT
            else:
                # barrel rounding: bright centre column, shaded band edges
                roundness = 0.72 + 0.28 * (1 - abs(x - 7.5) / 3.0)
                c = tuple(round(v * roundness) for v in STEEL_BODY)
            px.append([*c, 255])
    return px


def draw_tip():
    """Diamond tip: concentric facets from a bright core to a deep cyan edge."""
    px = []
    for y in range(SIZE):
        for x in range(SIZE):
            d = max(abs(x - 7.5), abs(y - 7.5))  # square-ish facet falloff
            if d < 2.5:
                c = TIP_CORE
            elif d < 5.5:
                c = TIP_MID
            else:
                c = TIP_EDGE
            # facet step lines every ~3 px for a cut-stone read
            if 0.4 <= (d % 3) < 0.7:
                c = tuple(max(0, v - 18) for v in c)
            px.append([*c, 255])
    return px


def vein_housing():
    """Housing plate through the family vein pipeline, exactly like the wrench icon."""
    base = draw_housing_base()
    rng = random.Random(707)
    pts = [(i % SIZE, i // SIZE) for i, p in enumerate(base) if p[3] > 0]
    center = (sum(x for x, _ in pts) / len(pts), sum(y for _, y in pts) / len(pts))
    master = make_master(rng, horizontal=False, center=center)
    branches = make_branches(rng, master, rng.randint(3, 4))
    veins = [(master[0], master[1], master[2], 1.0)] + branches
    preset = dict(
        width=1.15,
        ramp=((52, 14, 7), (140, 46, 14), (208, 90, 26), (245, 165, 78)),
    )
    return [render_frame(veins, base, preset, f, base) for f in range(FRAMES)]


def main(argv=None):
    ap = argparse.ArgumentParser(description="Lava-Infused Drill texture generator")
    ap.add_argument("--verify", action="store_true")
    args = ap.parse_args(argv)

    housing = vein_housing()
    bit_frames = [draw_bit_frame(f) for f in range(SPIN_FRAMES)]
    tip = draw_tip()

    if args.verify:
        h_alpha = [p[3] for p in draw_housing_base()]
        for fr in housing:
            if [p[3] for p in fr] != h_alpha:
                raise SystemExit("FAIL: housing alpha changed between frames")
        if housing[1] == housing[0]:
            raise SystemExit("FAIL: no vein motion in the housing strip")
        if any(p[3] > 0 and (i % SIZE) not in BAND for i, p in enumerate(bit_frames[0])):
            raise SystemExit("FAIL: bit pixels drawn outside the uv-crop band")
        if bit_frames[1] == bit_frames[0]:
            raise SystemExit("FAIL: bit flutes do not move between spin frames")
        if all(p[3] == 0 for p in tip):
            raise SystemExit("FAIL: tip sprite is empty")
        moved = sum(1 for a, b in zip(bit_frames[0], bit_frames[1]) if a[:3] != b[:3])
        print(f"   verify: housing_frames={len(housing)} spin_frames={len(bit_frames)} "
              f"bit_moved={moved} tip_px={sum(1 for p in tip if p[3] > 0)}")

    write_png_strip(frames_to_image(housing, alpha_opaque=False), HOUSING_OUT)
    write_mcmeta(HOUSING_OUT)
    write_png_strip(frames_to_image([bit_frames[0]], alpha_opaque=False), BIT_OUT)
    write_png_strip(frames_to_image(bit_frames, alpha_opaque=False), SPIN_OUT)
    write_mcmeta(SPIN_OUT, frame_time=SPIN_FRAME_TIME)
    write_png_strip(frames_to_image([tip], alpha_opaque=True), TIP_OUT)

    print(f"generated {HOUSING_OUT} ({SIZE}x{SIZE * FRAMES}, {FRAMES} frames)")
    print(f"generated {BIT_OUT} (static)")
    print(f"generated {SPIN_OUT} ({SIZE}x{SIZE * SPIN_FRAMES}, {SPIN_FRAMES} frames, "
          f"frametime {SPIN_FRAME_TIME}t)")
    print(f"generated {TIP_OUT} (static)")


if __name__ == "__main__":
    main()
