#!/usr/bin/env python3
"""
Forge Energy block texture generator for Lava Infused Redux (generators, batteries, cables).

All tiers follow the machine family's look: a veined body from the same lava-vein pipeline
(generate_lavavein.py), with a recognisable lightning-bolt motif for the FE blocks:

- Generators (`lava_generator[_tier]`):
  * side / bottom: animated vein strip over the tier's body base (Base tier on plain
    Stone; Iron/Gold/Diamond tiers on the vanilla Block of <metal>, already the tier's
    colour, so no gain is applied — the veins are just worked into it, thinner masters
    and fewer branches like the metal furnace tiers).
  * top: the same body with a lightning bolt cut in. Idle shows the bolt as a dark
    hollow outline; while running, the blockstate swaps to `_top_active`: the bolt
    filled yellow and pulsing (short 8-frame brightness loop via mcmeta).
- Batteries (`lava_battery[_tier]`):
  * top / bottom: static veined body (no bolt).
  * side: 16 charge-stage textures (`_side_00`.. `_side_15`, no animation — the stage IS
    the animation): the bolt outline in dark charcoal with its lower (stage+1)/16 filled
    bright yellow, so the bolt fills bottom-up as the FE buffer fills.
- Cables (`lava_cable[_tier]`):
  * a small-cable sleeve texture (6px metal sleeve with a static lava vein running down
    its centre), drawn from scratch (not from a vanilla base). Iron/Gold/Diamond share
    the same shape, with only the metal pixels tinted toward their tier's colour.
    Static (single frame): the cable's vein reads through the arms and core without a
    48-frame strip on every facing.

Run from the repository root:

    python -I tools/lavavein/make_fe_blocks.py [--jar PATH] [--verify]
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

# dark magma tones, matching every other block-family preset
RAMP = ((48, 12, 5), (125, 38, 11), (195, 75, 20), (232, 140, 55))

# Bolt colours: dark charcoal for the hollow outline / unfilled part, yellow for the
# charged part. The pulse loops brightness over these.
BOLT_DARK = (46, 42, 40)
BOLT_DARK_EDGE = (96, 90, 84)
BOLT_YELLOW = (250, 214, 60)
BOLT_YELLOW_EDGE = (255, 244, 150)

# Classic 16x16 zigzag lightning bolt: a steep stroke falling to the left, a wide flash
# step across the middle, then a second stroke ending in a point at the bottom-left —
# the ⚡ glyph topology, not a straight diagonal. '#' = bolt pixel.
BOLT = [
    ".....#####......",
    "....#####.......",
    "...#####........",
    "..#####.........",
    "..#####.........",
    ".#####..........",
    "##############..",
    ".###########....",
    ".......#####....",
    "......#####.....",
    ".....#####......",
    "....#####.......",
    "...#####........",
    "..#####.........",
    ".#####..........",
    "####............",
]

TIERS = ["base", "iron", "gold", "diamond"]

# vanilla body base per tier; "stone" for the Base tier of both machine families
BODY_BASE = {"base": "stone", "iron": "iron_block", "gold": "gold_block", "diamond": "diamond_block"}

# vein character per tier: metals get thinner masters and fewer branches so the veins
# read as accents on the metal (same reasoning as the metal furnace/infuser tiers)
VEIN_PARAMS = {
    "base": dict(width=1.05, branches=(3, 5)),
    "iron": dict(width=1.0, branches=(3, 5)),
    "gold": dict(width=0.95, branches=(2, 4)),
    "diamond": dict(width=0.95, branches=(2, 4)),
}
H_PROB = 0.35

# cable tier tints: gains applied to the sleeve metal only (vein pixels are left alone),
# steering the gray sleeve toward each tier's metal
CABLE_TINTS = {
    "base": None,
    "iron": (1.9, 1.9, 1.95),
    "gold": (1.9, 1.55, 0.55),
    "diamond": (0.6, 1.75, 1.7),
}


def stem(tier, family):
    """Texture stem matching the registered block id."""
    base_name = f"lava_{family}"
    return base_name if tier == "base" else f"{base_name}_{tier}"


def veins_for(jar, tier, seed, do_verify):
    """Static single-frame veined body (mid animation frame) for overlays."""
    vp = VEIN_PARAMS[tier]
    base = image_to_px(load_base_texture(jar, BODY_BASE[tier]))
    rng = random.Random(seed)
    master = make_master(rng, horizontal=rng.random() < H_PROB)
    br = make_branches(rng, master, rng.randint(*vp["branches"]))
    veins = [(master[0], master[1], master[2], 1.0)] + br
    preset = dict(width=vp["width"], ramp=RAMP)
    frame = render_frame(veins, base, preset, 0, None)
    if do_verify:
        # verify() wants the full frame set for seam/loop analysis even though the
        # battery only ships frame 0 as its static body
        rep = verify(preset, base,
                     [render_frame(veins, base, preset, f, None) for f in range(FRAMES)])
        print("   verify:", rep)
        if not all(rep["checks"].values()):
            print(f"   WARNING: validation issues for tier {tier}", file=sys.stderr)
    return base, frame


def bolt_mask():
    """Set of (x, y) bolt pixels from the BOLT art."""
    return {(x, y) for y, row in enumerate(BOLT) for x, ch in enumerate(row) if ch == "#"}


def bolt_neighbours(mask):
    """Bolt-adjacent-but-not-bolt pixels — the lighter edge around the bolt."""
    edge = set()
    for (x, y) in mask:
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            p = (x + dx, y + dy)
            if 0 <= p[0] < 16 and 0 <= p[1] < 16 and p not in mask:
                edge.add(p)
    return edge


def overlay_bolt(frames, mask, edge, fill_rows):
    """Copy frames (list of 256 px) with the bolt painted on.

    fill_rows: number of the bolt's bottom-most rows filled yellow (0 = hollow outline).
    The filled part is BOLT_YELLOW with BOLT_YELLOW_EDGE pixels just inside its top
    border; everything else of the bolt reads dark (BOLT_DARK with BOLT_DARK_EDGE rim).
    """
    filled = {(x, y) for (x, y) in mask if y >= 16 - fill_rows}
    top_edge = set()
    for (x, y) in filled:
        if (x, y - 1) in mask and (x, y - 1) not in filled:
            top_edge.add((x, y))
    out = []
    for fr in frames:
        merged = [list(p) for p in fr]
        for i, p in enumerate(merged):
            xy = (i % 16, i // 16)
            if xy in filled:
                merged[i] = [*(BOLT_YELLOW_EDGE if xy in top_edge else BOLT_YELLOW), 255]
            elif xy in mask:
                merged[i] = [*(BOLT_DARK_EDGE if xy in edge else BOLT_DARK), 255]
            elif xy in edge:
                merged[i] = [*BOLT_DARK_EDGE, 255]
        out.append(merged)
    return out


def write_strip(frames, path, alpha_opaque=True):
    img = frames_to_image(frames, alpha_opaque=alpha_opaque)
    write_png_strip(img, path)


def gen_generator(jar, tier, do_verify):
    """Animated side/bottom + idle/active bolt tops for one generator tier."""
    s = stem(tier, "generator")
    seed = {"base": 3010, "iron": 3020, "gold": 3030, "diamond": 3040}[tier]
    vp = VEIN_PARAMS[tier]

    # animated body strip (side), same pipeline as the other machine tiers
    base = image_to_px(load_base_texture(jar, BODY_BASE[tier]))
    rng = random.Random(seed)
    master = make_master(rng, horizontal=rng.random() < H_PROB)
    br = make_branches(rng, master, rng.randint(*vp["branches"]))
    veins = [(master[0], master[1], master[2], 1.0)] + br
    preset = dict(width=vp["width"], ramp=RAMP)
    frames = [render_frame(veins, base, preset, f, None) for f in range(FRAMES)]
    if do_verify:
        rep = verify(preset, base, frames)
        print("   verify:", rep)
        if not all(rep["checks"].values()):
            print(f"   WARNING: validation issues for {s}", file=sys.stderr)
    write_strip(frames, f"{OUT_DIR}/{s}_side.png")
    write_mcmeta(f"{OUT_DIR}/{s}_side.png")
    with open(f"{OUT_DIR}/{s}_side.png", "rb") as src:
        body = src.read()
    for name in ("bottom",):
        with open(f"{OUT_DIR}/{s}_{name}.png", "wb") as f:
            f.write(body)
        with open(f"{OUT_DIR}/{s}_side.png.mcmeta") as m:
            meta = m.read()
        with open(f"{OUT_DIR}/{s}_{name}.png.mcmeta", "w") as m:
            m.write(meta)

    mask, edge = bolt_mask(), bolt_neighbours(bolt_mask())
    # idle top: dark hollow bolt, static
    idle = overlay_bolt([frames[0]], mask, edge, fill_rows=0)
    write_strip(idle, f"{OUT_DIR}/{s}_top.png")

    # active top: yellow bolt, 8-frame brightness pulse (body from frame 0 — the bolt
    # dominates the top face, its own flicker would read as noise)
    pulse = [1.00, 1.12, 1.25, 1.38, 1.25, 1.12, 1.00, 0.92]
    active_frames = []
    for factor in pulse:
        painted = overlay_bolt([frames[0]], mask, edge, fill_rows=16)[0]
        if factor != 1.0:
            for i, p in enumerate(painted):
                if (i % 16, i // 16) in mask:
                    painted[i] = [min(255, round(c * factor)) for c in p[:3]] + [255]
        active_frames.append(painted)
    write_strip(active_frames, f"{OUT_DIR}/{s}_top_active.png")
    write_mcmeta(f"{OUT_DIR}/{s}_top_active.png", frame_time=5)
    print(f"generated generator {tier}: side/bottom strip, idle top, 8-frame pulse top_active "
          f"(bolt {len(mask)} px)")
    return len(mask)


def gen_battery(jar, tier, do_verify):
    """Static veined body + 16 bottom-up bolt-fill charge stages per battery tier."""
    s = stem(tier, "battery")
    seed = {"base": 4010, "iron": 4020, "gold": 4030, "diamond": 4040}[tier]
    base, body = veins_for(jar, tier, seed, do_verify)
    write_strip([body], f"{OUT_DIR}/{s}_top.png")
    write_strip([body], f"{OUT_DIR}/{s}_bottom.png")
    mask, edge = bolt_mask(), bolt_neighbours(bolt_mask())
    counts = []
    for stage in range(16):
        painted = overlay_bolt([body], mask, edge, fill_rows=stage + 1)[0]
        write_strip([painted], f"{OUT_DIR}/{s}_side_{stage:02d}.png")
        counts.append(sum(1 for i, p in enumerate(painted)
                          if (i % 16, i // 16) in mask
                          and tuple(p[:3]) in (BOLT_YELLOW, BOLT_YELLOW_EDGE)))
    if any(b <= a for a, b in zip(counts, counts[1:])):
        print(f"WARNING: charge stages for {s} are not strictly increasing: {counts}",
              file=sys.stderr)
    print(f"generated battery {tier}: 16 charge stages, yellow bolt px {counts[0]} -> {counts[-1]}")


def gen_cable(jar, tier, do_verify):
    """Small cable sleeve: 6px metal body with a static centre vein, tinted per tier."""
    s = stem(tier, "cable")
    gains = CABLE_TINTS[tier]
    px = []
    for y in range(16):
        for x in range(16):
            inside = 5 <= x <= 10
            vein = 7 <= x <= 8
            if inside and vein:
                # static vein: mid-glow core that alternates along y for a subtle flow read
                c = RAMP[2] if (y % 8) < 4 else RAMP[3]
                p = [*c, 255]
            elif inside:
                # sleeve metal: vertical gradient with bright edges at x=5/x=10
                depth = 0.75 + 0.25 * (y / 16)
                if x in (5, 10):
                    base_c = (120, 116, 118)
                elif x in (6, 9):
                    base_c = (88, 86, 90)
                else:
                    base_c = (66, 64, 68)
                p = [min(255, round(c * depth)) for c in base_c] + [255]
            else:
                p = [0, 0, 0, 0]  # transparent outside the sleeve
            px.append(p)
    if gains is not None:
        for i, p in enumerate(px):
            x, y = i % 16, i // 16
            if p[3] == 255 and not (7 <= x <= 8):  # metal only — the vein keeps its magma colour
                p[0] = min(255, round(p[0] * gains[0]))
                p[1] = min(255, round(p[1] * gains[1]))
                p[2] = min(255, round(p[2] * gains[2]))
    write_strip([px], f"{OUT_DIR}/{s}.png", alpha_opaque=False)
    print(f"generated cable {tier}: sleeve with centre vein (alpha cut-out outside)")


def main(argv=None):
    ap = argparse.ArgumentParser(description="FE block texture generator (generators/batteries/cables)")
    ap.add_argument("--jar", default="build/moddev/artifacts/minecraft-patched-26.1.2.130-merged.jar")
    ap.add_argument("--verify", action="store_true")
    args = ap.parse_args(argv)

    bolt_px = gen_generator(args.jar, "base", args.verify)
    if bolt_px < 40:
        print("WARNING: bolt art suspiciously small", file=sys.stderr)
    for tier in TIERS[1:]:
        gen_generator(args.jar, tier, args.verify)
    for tier in TIERS:
        gen_battery(args.jar, tier, args.verify)
    for tier in TIERS:
        gen_cable(args.jar, tier, args.verify)


if __name__ == "__main__":
    main()
