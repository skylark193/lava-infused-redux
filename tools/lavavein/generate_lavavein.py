#!/usr/bin/env python3
"""
Lava-vein animated texture generator for Lava Infused Redux.

Reusable generator that takes a vanilla block/item texture and overlays thick, slow-flowing
animated lava veins that blend into the base texture:

  * Block mode: veins are computed on a torus (wrap in both axes), so any number of identical
    blocks placed side by side line up perfectly, and the per-frame downward flow offset wraps
    seamlessly — the lava visibly flows into the neighbouring block.
  * Item mode (--item): vein output is masked by the base texture's alpha channel, so lava only
    ever appears where the item itself is drawn — never outside its bounds.
  * Variety: every block gets its own preset (seed, vein count/thickness, wander character,
    colour ramp). Different block types intentionally do NOT need to align with each other.

Base textures are read from a local patched Minecraft jar (never committed) via --jar, or from a
file via --base-file. Output: a vertical multi-frame PNG (16x(16*FRAMES)) + matching .mcmeta with
slow interpolated animation.

Usage:
  python -I tools/lavavein/generate_lavavein.py --all
  python -I tools/lavavein/generate_lavavein.py --preset lava-infused-stone
  python -I tools/lavavein/generate_lavavein.py --item --base-file my_item.png --out out.png
  python -I tools/lavavein/generate_lavavein.py --all --verify
"""

import argparse
import math
import random
import sys
import zipfile
from io import BytesIO

try:
    from PIL import Image
except ImportError:  # pragma: no cover
    sys.exit("Pillow is required: pip install -r tools/requirements.txt")

SIZE = 16
FRAMES = 6
# Exactly one tile-width of flow per full loop keeps the animation loop seamless.
FLOW_PER_FRAME = SIZE / FRAMES
FRAME_TIME = 8  # game ticks per frame -> 48 ticks (~2.4 s) loop: a slow, heavy flow

def fract(x):
    return x - math.floor(x)

def hashf(*vals):
    return fract(math.sin(sum(v * w for v, w in zip(vals, (12.9898, 78.233, 37.719, 12.031)))) * 43758.5453)

def lerp(a, b, t):
    return a + (b - a) * max(0.0, min(1.0, t))

def lerp3(c1, c2, t):
    return tuple(int(round(lerp(a, b, t))) for a, b in zip(c1, c2))

def clamp01(x):
    return max(0.0, min(1.0, x))

# ---------------------------------------------------------------- presets

PRESETS = {
    # name: vanilla base texture, seed, vein count range, core width, wander, colour ramp,
    # h_prob = chance a vein runs horizontally instead of vertically
    "lava-infused-stone": dict(
        base="stone", seed=1337, veins=(3, 5), width=0.8, wander=0.5, h_prob=0.4,
        ramp=((95, 25, 8), (210, 80, 18), (255, 150, 40), (255, 215, 110)),
    ),
    "lava-infused-cobblestone": dict(
        base="cobblestone", seed=71, veins=(3, 5), width=0.7, wander=0.55, h_prob=0.4,
        ramp=((100, 28, 9), (215, 85, 20), (255, 155, 45), (255, 205, 100)),
    ),
    "lava-infused-deepslate": dict(
        base="deepslate", seed=424, veins=(3, 4), width=0.9, wander=0.45, h_prob=0.35,
        ramp=((80, 18, 5), (190, 62, 12), (248, 132, 30), (255, 198, 90)),
    ),
    "lava-infused-cobbled-deepslate": dict(
        base="cobbled_deepslate", seed=1102, veins=(3, 5), width=0.75, wander=0.5, h_prob=0.4,
        ramp=((85, 20, 6), (195, 66, 14), (250, 138, 33), (255, 204, 96)),
    ),
}

# ---------------------------------------------------------------- geometry (torus)

def torus_dist(x1, y1, x2, y2):
    dx = abs(x1 - x2)
    dy = abs(y1 - y2)
    dx = min(dx, SIZE - dx)
    dy = min(dy, SIZE - dy)
    return math.hypot(dx, dy)

def make_vein(rng, wander, horizontal=False):
    """A thin vein spanning the full tile (vertically or horizontally), on the 16px torus.

    The path samples the whole tile along its axis (-3 to SIZE + 3), with a lateral sine
    meander, so it crosses both tile edges: on the torus this makes it one continuous crack
    running through entire neighbouring blocks. Position is fully random; only integer-cycle
    harmonics of the tile length are used, so the pattern wraps without a seam.

    Returns (pts, lengths, phase, axis) where axis is "v" (flows down) or "h" (flows right).
    """
    base = rng.uniform(0.0, SIZE)
    phase = rng.uniform(0.0, math.tau)
    phase2 = rng.uniform(0.0, math.tau)
    amp = wander * rng.uniform(1.4, 2.4)      # lateral sway in px (~0.7-1.3 for thin veins)
    amp2 = amp * rng.uniform(0.3, 0.6)        # secondary detune keeps it organic
    cycles = rng.choice((1, 2, 2))            # 1-2 bends across the tile
    cycles2 = cycles * 2 + 1
    pts = []
    lengths = []
    arc = 0.0
    prev = None
    along = -3.0
    while along <= SIZE + 3.0:
        t = math.tau * along / SIZE
        cross = (base
                 + amp * math.sin(cycles * t + phase)
                 + amp2 * math.sin(cycles2 * t + phase2)) % SIZE
        p = (along % SIZE, cross) if horizontal else (cross, along % SIZE)
        pts.append(p)
        lengths.append(arc)
        if prev is not None:
            arc += torus_dist(prev[0], prev[1], p[0], p[1])
        prev = p
        along += 0.5
    return pts, lengths, phase, ("h" if horizontal else "v")

# ---------------------------------------------------------------- rendering

def render_frame(veins, base_px, preset, frame, item_mask):
    width = preset["width"]
    ramp = preset["ramp"]
    core = width / 2.0
    edge = core + 0.8  # tight feathered blend into the base texture

    out = [list(p) for p in base_px]
    for py in range(SIZE):
        for px in range(SIZE):
            # Each vein flows along its own axis, one tile-width per loop (seamless wrap):
            # vertical veins drift down, horizontal veins drift right.
            y_eff = (py - frame * FLOW_PER_FRAME) % SIZE
            x_eff = (px + frame * FLOW_PER_FRAME) % SIZE
            best = 0.0
            best_arc = 0.0
            for (pts, lengths, phase, axis) in veins:
                sx, sy = (x_eff, py) if axis == "h" else (px, y_eff)
                d = min(torus_dist(sx, sy, vx, vy) for (vx, vy) in pts)
                m = clamp01((edge - d) / (edge - core))
                if m > best:
                    best = m
                    if pts:
                        # find arc position for the glint
                        best_arc = min(zip(lengths, pts), key=lambda lp: torus_dist(sx, sy, lp[1][0], lp[1][1]))[0]
            if best <= 0.0:
                continue

            r, g, b, a = base_px[py * SIZE + px]
            if item_mask is not None and a == 0:
                continue  # never draw lava outside the item's own bounds
            if best > 0.0:
                # constant brightness along the vein — the slow drift itself carries the flow.
                # Only a very subtle moving glint keeps the molten surface alive.
                shimmer = 0.97 + 0.05 * math.sin(px * 0.9 + py * 1.3 + frame * 1.9 + best_arc * 0.5)
                intensity = clamp01(best) * shimmer
                t = clamp01(best)
                if t < 0.4:
                    col = lerp3(ramp[0], ramp[1], t / 0.4)
                elif t < 0.8:
                    col = lerp3(ramp[1], ramp[2], (t - 0.4) / 0.4)
                else:
                    col = lerp3(ramp[2], ramp[3], (t - 0.8) / 0.2)
                # constant along-vein brightness; cross-section dark crust -> hot core only
                col = tuple(min(255, int(c * (0.78 + 0.45 * intensity))) for c in col)
                alpha_eff = clamp01(0.15 + best * 1.15)
                if item_mask is not None:
                    alpha_eff *= a / 255.0
                r = int(lerp(r, col[0], alpha_eff))
                g = int(lerp(g, col[1], alpha_eff))
                b = int(lerp(b, col[2], alpha_eff))
            out[py * SIZE + px] = [r, g, b, a]
    return out

def frames_to_image(frames, alpha_opaque):
    img = Image.new("RGBA", (SIZE, SIZE * FRAMES))
    for f, px in enumerate(frames):
        for py in range(SIZE):
            for px_ in range(SIZE):
                p = list(px[py * SIZE + px_])
                if alpha_opaque:
                    p[3] = 255
                img.putpixel((px_, f * SIZE + py), tuple(p))
    return img

# ---------------------------------------------------------------- I/O

def load_base_texture(jar_path, name):
    with zipfile.ZipFile(jar_path) as z:
        data = z.read(f"assets/minecraft/textures/block/{name}.png")
    return Image.open(BytesIO(data)).convert("RGBA")

def image_to_px(img):
    return [list(img.getpixel((x, y))) for y in range(SIZE) for x in range(SIZE)]

def write_png_strip(img, path):
    import os
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)

def write_mcmeta(path):
    import json
    with open(path + ".mcmeta", "w", encoding="utf-8") as f:
        json.dump({"animation": {"interpolate": True, "frametime": FRAME_TIME}}, f, indent=2)
        f.write("\n")

# ---------------------------------------------------------------- verify

def verify(preset, base, frames):
    def luma(px):
        return 0.299 * px[0] + 0.587 * px[1] + 0.114 * px[2]

    report = {}
    base_luma = [luma(p) for p in base]

    for f, px in enumerate(frames):
        lumas = [luma(p) for p in px]
        report[f"frame{f}_mean_delta"] = round(sum(abs(a - b) for a, b in zip(lumas, base_luma)) / (SIZE * SIZE), 1)

    # coverage (vein body pixels)
    diff_px = sum(1 for a, b in zip(base, frames[0]) if abs(a[0] - b[0]) + abs(a[1] - b[1]) + abs(a[2] - b[2]) > 140)
    report["coverage_pct"] = round(100.0 * diff_px / (SIZE * SIZE), 1)

    # seam continuity (torus): mean |delta| across the wrap edge vs interior columns/rows
    def col_diff(frame, x1, x2):
        return sum(abs(luma(frame[y * SIZE + x1]) - luma(frame[y * SIZE + x2])) for y in range(SIZE)) / SIZE
    fr = frames[0]
    interior_x = sum(col_diff(fr, x, x + 1) for x in range(1, SIZE - 1)) / (SIZE - 2)
    seam_x = col_diff(fr, SIZE - 1, 0)
    interior_y = sum(sum(abs(luma(fr[y * SIZE + x]) - luma(fr[(y + 1) * SIZE + x])) for x in range(SIZE)) for y in range(1, SIZE - 1)) / ((SIZE - 2) * SIZE)
    seam_y = sum(abs(luma(fr[(SIZE - 1) * SIZE + x]) - luma(fr[0 * SIZE + x])) for x in range(SIZE)) / SIZE
    report["seam_x_vs_interior"] = round(seam_x / max(1.0, interior_x), 2)
    report["seam_y_vs_interior"] = round(seam_y / max(1.0, interior_y), 2)

    # animation-loop continuity: last->first frame delta vs consecutive frame deltas
    def frame_delta(a, b):
        return sum(abs(luma(pa) - luma(pb)) for pa, pb in zip(a, b)) / (SIZE * SIZE)
    consec = sum(frame_delta(frames[f], frames[f + 1]) for f in range(FRAMES - 1)) / (FRAMES - 1)
    loop = frame_delta(frames[FRAMES - 1], frames[0])
    report["loop_vs_consecutive_delta"] = round(loop / max(0.1, consec), 2)

    # stray pixels: alpha must stay exactly base alpha in item mode; opaque in block mode
    report["checks"] = {
        # wrap continuity is exact by construction (torus distance); this ratio only
        # flags statistical noise from veins that happen to cross the wrap edge
        "seam_x_ok": report["seam_x_vs_interior"] <= 2.5,
        "seam_y_ok": report["seam_y_vs_interior"] <= 2.5,
        "contrast_ok": all(report[f"frame{f}_mean_delta"] >= 15 for f in range(FRAMES)),
        # veins run the full tile height, so several thin veins inherently cover a large
        # share of a 16px tile; the design intent is thin lines, not a low coverage ratio
        "coverage_ok": 15.0 <= report["coverage_pct"] <= 65.0,
        "loop_ok": report["loop_vs_consecutive_delta"] <= 1.6,
    }
    return report

# ---------------------------------------------------------------- main

def main(argv=None):
    ap = argparse.ArgumentParser(description="Animated lava-vein texture generator")
    ap.add_argument("--jar", default="build/moddev/artifacts/minecraft-patched-26.1.2.130.jar",
                    help="patched Minecraft jar providing the vanilla base textures")
    ap.add_argument("--all", action="store_true", help="generate all mod presets")
    ap.add_argument("--preset", choices=list(PRESETS), help="single preset to generate")
    ap.add_argument("--base", help="vanilla base texture name (overrides the preset's base)")
    ap.add_argument("--base-file", help="use a PNG file as base texture instead of the jar")
    ap.add_argument("--item", action="store_true", help="item mode: mask veins by base alpha")
    ap.add_argument("--out", help="output PNG path")
    ap.add_argument("--verify", action="store_true", help="print a validation report")
    ap.add_argument("--seed", type=int, help="override the preset seed (variety testing)")
    args = ap.parse_args(argv)

    names = list(PRESETS) if args.all else ([args.preset] if args.preset else [])
    if not names:
        ap.error("choose --all or --preset")

    for name in names:
        preset = PRESETS[name]
        if args.seed is not None:
            preset = dict(preset, seed=args.seed)
        base_name = args.base or preset["base"]

        if args.base_file:
            base_img = Image.open(args.base_file).convert("RGBA")
            if base_img.size != (SIZE, SIZE):
                base_img = base_img.resize((SIZE, SIZE), Image.NEAREST)
        else:
            base_img = load_base_texture(args.jar, base_name)
        base = image_to_px(base_img)

        rng = random.Random(preset["seed"])
        # random count and fully random placement/orientation per block; the torus keeps
        # the result tileable regardless of layout
        n = rng.randint(*preset["veins"])
        veins = [make_vein(rng, preset["wander"],
                           horizontal=rng.random() < preset["h_prob"])
                 for _ in range(n)]
        frames = [render_frame(veins, base, preset, f, base if args.item else None)
                  for f in range(FRAMES)]

        img = frames_to_image(frames, alpha_opaque=not args.item)
        out = args.out or f"src/main/resources/assets/lava_infused_redux/textures/block/lava_infused_{base_name}.png"
        write_png_strip(img, out)
        write_mcmeta(out)
        print(f"generated {out} ({SIZE}x{SIZE * FRAMES}, {FRAMES} frames, frametime {FRAME_TIME}t)")

        if args.verify:
            rep = verify(preset, base, frames)
            if args.item:
                stray = sum(1 for b, f in zip(base, frames[0]) if b[3] == 0 and f[:3] != b[:3])
                rep["stray_outside_item"] = stray
                rep["checks"]["no_stray_pixels"] = stray == 0
            print("   verify:", rep)
            if not all(rep["checks"].values()):
                print(f"   WARNING: validation issues for {name}", file=sys.stderr)

if __name__ == "__main__":
    main()
