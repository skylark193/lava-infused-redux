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
  * a real-power-cable cross-section, drawn from scratch (not from a vanilla base): an
    outer protective sheath (jacket) tinted to the tier — red rubber/copper for Base,
    grey/iron, mustard/gold, teal/diamond — with small lava veins flowing through the
    jacket, and the tier's wire metal exposed as a 2×2 core at the centre. The multipart
    models crop every face to the texture's central 6×6 window, so the jacket rings the
    face and the wire sits in the middle of every facing — from the side it reads as a
    jacketed cable with a wire stripe, from the end as a cross-section. Animated on the
    family's standard 48-frame / 12-tick strip like every other block, with the vein
    dashes (and their edge branches) flowing along the cable at exactly one pattern
    cycle per loop, so the loop is seamless.

Run from the repository root:

    python -I tools/lavavein/make_fe_blocks.py [--jar PATH] [--verify]
"""

import argparse
import os
import random
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))  # -I implies -P (no script dir)

from generate_lavavein import (
    FLOW_PER_FRAME,
    FRAMES,
    image_to_px,
    lerp,
    lerp3,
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

# cable tier palettes — real-power-cable look: a protective rubber sheath tinted to the
# tier, and the tier's wire metal exposed at the core. Base rides the mod's own ladder
# (the recipe's Lava-Infused Redstone reads as red rubber) with a copper wire, the
# classic power-conductor material.
CABLE_PALETTES = {
    # jacket_edge: outermost dark rubber ring; jacket: sheath body;
    # wire_light/wire_dark: round-shaded core (lit side / shaded side)
    "base": dict(jacket_edge=(52, 20, 17), jacket=(92, 34, 28),
                 wire_light=(208, 120, 64), wire_dark=(150, 80, 44)),
    "iron": dict(jacket_edge=(84, 86, 92), jacket=(130, 132, 140),
                 wire_light=(216, 218, 222), wire_dark=(150, 152, 160)),
    "gold": dict(jacket_edge=(126, 88, 26), jacket=(186, 140, 54),
                 wire_light=(252, 222, 96), wire_dark=(198, 156, 48)),
    "diamond": dict(jacket_edge=(30, 92, 96), jacket=(58, 138, 142),
                    wire_light=(160, 244, 240), wire_dark=(100, 196, 198)),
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
    """Real-cable cross-section: tier-tinted jacket with flowing lava veins, wire core."""
    s = stem(tier, "cable")
    pal = CABLE_PALETTES[tier]

    def paint(flow):  # flow enters only via (along + flow) % 8: period 8, loop shift 16
        px = []
        for y in range(16):
            for x in range(16):
                if not (5 <= x <= 10 and 5 <= y <= 10):
                    px.append([0, 0, 0, 0])  # transparent: multipart faces crop to this window
                    continue
                lx, ly = x - 5, y - 5
                ring = max(lx, ly, 5 - lx, 5 - ly)
                if ring == 3:
                    # exposed wire core (2x2): one lit side, one shaded side, tiny specular
                    c = pal["wire_light"] if lx == 2 else pal["wire_dark"]
                    if (lx, ly) == (2, 2):
                        c = tuple(min(255, round(v * 1.2)) for v in c)
                elif ring == 4:
                    # jacket body: a small lava-vein dash flowing along the cable axis
                    along = y if lx in (1, 4) else x
                    g = max(0.0, 1.0 - abs(((along + flow) % 8) - 4) / 2.2)
                    c = pal["jacket"]
                    if g > 0:
                        c = lerp3(c, RAMP[3] if g > 0.72 else RAMP[2], g)
                else:
                    # jacket edge: darker rubber with faint vein branches bleeding out of it
                    along = y if lx in (0, 5) else x
                    g2 = 0.45 * max(0.0, 1.0 - abs(((along + 5 + flow) % 8) - 4) / 1.7)
                    c = lerp3(pal["jacket_edge"], RAMP[1], g2)
                px.append([*c, 255])
        return px

    frames = [paint(f * FLOW_PER_FRAME) for f in range(FRAMES)]

    if do_verify:
        alphas = [[p[3] for p in fr] for fr in frames]
        if any(a != alphas[0] for a in alphas):
            raise SystemExit(f"FAIL: {s} alpha mask changed between frames")
        if frames[1] == frames[0]:
            raise SystemExit(f"FAIL: {s} veins do not move between frames")
        if paint(FRAMES * FLOW_PER_FRAME) != frames[0]:
            raise SystemExit(f"FAIL: {s} loop not seamless (frame at loop end != frame 0)")
        core = {tuple(frames[0][y * 16 + x][:3]) for y in (7, 8) for x in (7, 8)}
        if len(core) < 2:
            raise SystemExit(f"FAIL: {s} wire core is flat")
    write_strip(frames, f"{OUT_DIR}/{s}.png", alpha_opaque=False)
    write_mcmeta(f"{OUT_DIR}/{s}.png")
    print(f"generated cable {tier}: jacketed cross-section, wire core, animated veins "
          f"({FRAMES} frames, alpha cut-out outside the 6px window)")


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
