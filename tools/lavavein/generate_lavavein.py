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
FRAMES = 48
# Exactly one tile-width of flow per full loop keeps the animation loop seamless;
# 48 frames put each step at 1/3 of a pixel, so the continuous vein distance-field
# shifts gradually instead of jumping a whole pixel per step.
FLOW_PER_FRAME = SIZE / FRAMES
# 48 frames @ 12 ticks -> 576 ticks (~28.8 s) loop: half the old crawl speed, with
# hard-cut frames (mcmeta interpolate=false — no cross-fade blur) but steps small
# and frequent enough to read as one continuous flow.
FRAME_TIME = 12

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
    # name: vanilla base texture, seed, branch count range, master width, wander,
    # h_prob = chance the master vein runs horizontally, colour ramp (dark magma tones)
    "lava-infused-stone": dict(
        base="stone", seed=1337, branches=(3, 5), width=1.1, wander=0.5, h_prob=0.35,
        ramp=((48, 12, 5), (125, 38, 11), (195, 75, 20), (232, 140, 55)),
    ),
    "lava-infused-cobblestone": dict(
        base="cobblestone", seed=71, branches=(3, 5), width=1.0, wander=0.55, h_prob=0.35,
        ramp=((50, 13, 5), (128, 40, 12), (198, 78, 22), (235, 145, 58)),
    ),
    "lava-infused-deepslate": dict(
        base="deepslate", seed=424, branches=(2, 4), width=1.2, wander=0.45, h_prob=0.3,
        ramp=((42, 10, 4), (115, 32, 9), (185, 66, 17), (225, 128, 48)),
    ),
    "lava-infused-cobbled-deepslate": dict(
        base="cobbled_deepslate", seed=1102, branches=(3, 5), width=1.05, wander=0.5, h_prob=0.35,
        ramp=((45, 11, 4), (120, 35, 10), (190, 70, 19), (230, 135, 52)),
    ),
    # smelted Lava-Infused Stone; the ramp and vein parameters are shared with the base
    # Lava-Infuser's sides/top (tools/lavavein/make_infusers.py), which re-runs this exact
    # seed/width/branches/h_prob so base-infuser faces tile seamlessly with this block
    "lava-infused-smooth-stone": dict(
        base="smooth_stone", seed=1717, branches=(3, 5), width=1.05, wander=0.5, h_prob=0.35,
        ramp=((48, 12, 5), (125, 38, 11), (195, 75, 20), (232, 140, 55)),
    ),
    # ---- Lava-Infused ores: veins flow through the vanilla ore texture (the ore blobs
    # themselves are kept, the veins just flow over/around them; torus keeps tiling).
    "lava-infused-coal-ore": dict(
        base="coal_ore", seed=2026, branches=(2, 4), width=1.0, wander=0.5, h_prob=0.35,
        ramp=((46, 11, 5), (122, 37, 11), (192, 73, 20), (230, 138, 55)),
    ),
    "lava-infused-redstone-ore": dict(
        base="redstone_ore", seed=411, branches=(3, 5), width=1.0, wander=0.5, h_prob=0.35,
        ramp=((52, 10, 5), (130, 36, 11), (198, 74, 20), (234, 140, 56)),
    ),
    "lava-infused-lapis-ore": dict(
        base="lapis_ore", seed=918, branches=(3, 5), width=1.0, wander=0.5, h_prob=0.35,
        ramp=((44, 12, 6), (120, 38, 12), (190, 76, 21), (228, 138, 55)),
    ),
    "lava-infused-diamond-ore": dict(
        base="diamond_ore", seed=1727, branches=(2, 4), width=1.05, wander=0.5, h_prob=0.3,
        ramp=((42, 11, 5), (118, 36, 10), (190, 72, 19), (230, 136, 54)),
    ),
    # ---- Lava-Infused storage blocks: veins over the solid block-of-<material> texture.
    "lava-infused-block-of-coal": dict(
        base="coal_block", seed=555, branches=(3, 5), width=1.15, wander=0.45, h_prob=0.35,
        ramp=((50, 12, 5), (126, 38, 11), (196, 75, 20), (232, 140, 55)),
    ),
    "lava-infused-block-of-redstone": dict(
        base="redstone_block", seed=3001, branches=(3, 6), width=1.05, wander=0.5, h_prob=0.4,
        ramp=((58, 10, 5), (132, 36, 11), (199, 74, 20), (235, 140, 56)),
    ),
    "lava-infused-block-of-lapis": dict(
        base="lapis_block", seed=6161, branches=(3, 6), width=1.05, wander=0.5, h_prob=0.4,
        ramp=((43, 12, 7), (118, 38, 13), (188, 76, 22), (227, 138, 56)),
    ),
    "lava-infused-block-of-diamond": dict(
        base="diamond_block", seed=8080, branches=(3, 5), width=1.1, wander=0.45, h_prob=0.35,
        ramp=((41, 12, 6), (116, 37, 11), (188, 73, 20), (229, 137, 55)),
    ),
    # ---- Lava-Infused items (item mode: veins masked by the item's own alpha).
    "lava-infused-coal-item": dict(
        base="coal", dir="item", seed=3307, branches=(2, 3), width=1.0, wander=0.5, h_prob=0.4,
        ramp=((52, 13, 5), (128, 39, 11), (197, 76, 20), (233, 141, 55)),
    ),
    "lava-infused-redstone-item": dict(
        base="redstone", dir="item", seed=4121, branches=(2, 3), width=1.0, wander=0.5, h_prob=0.4,
        ramp=((58, 12, 5), (133, 38, 11), (199, 76, 20), (235, 141, 56)),
    ),
    "lava-infused-lapis-item": dict(
        base="lapis_lazuli", dir="item", seed=2468, branches=(2, 3), width=1.0, wander=0.5, h_prob=0.4,
        ramp=((44, 13, 7), (119, 39, 13), (189, 77, 22), (228, 139, 56)),
    ),
    "lava-infused-diamond-item": dict(
        base="diamond", dir="item", seed=5791, branches=(2, 3), width=1.0, wander=0.5, h_prob=0.4,
        ramp=((42, 12, 6), (117, 38, 11), (189, 74, 20), (230, 138, 55)),
    ),
    # ---- Lava-Infused iron/gold materials (added in the ingot-content update).
    "lava-infused-iron-ore": dict(
        base="iron_ore", seed=1123, branches=(3, 5), width=1.0, wander=0.5, h_prob=0.35,
        ramp=((45, 12, 6), (121, 37, 12), (191, 74, 21), (229, 137, 56)),
    ),
    "lava-infused-gold-ore": dict(
        base="gold_ore", seed=6607, branches=(3, 5), width=1.0, wander=0.5, h_prob=0.35,
        ramp=((49, 11, 5), (127, 37, 11), (196, 74, 20), (233, 139, 55)),
    ),
    "lava-infused-block-of-iron": dict(
        base="iron_block", seed=2244, branches=(3, 5), width=1.1, wander=0.45, h_prob=0.35,
        ramp=((47, 12, 6), (123, 38, 12), (193, 75, 21), (231, 138, 56)),
    ),
    "lava-infused-block-of-gold": dict(
        base="gold_block", seed=8811, branches=(3, 6), width=1.05, wander=0.5, h_prob=0.4,
        ramp=((51, 11, 5), (129, 37, 11), (197, 74, 20), (234, 140, 55)),
    ),
    # ingots are small silhouettes: more (still slim) veins so the item reliably reads as
    # veined instead of the veins mostly missing it in the transparent margin
    "lava-infused-iron-ingot-item": dict(
        base="iron_ingot", dir="item", seed=3312, branches=(3, 4), width=1.05, wander=0.5, h_prob=0.4,
        ramp=((48, 12, 6), (124, 38, 12), (194, 75, 21), (232, 139, 56)),
    ),
    "lava-infused-gold-ingot-item": dict(
        base="gold_ingot", dir="item", seed=7734, branches=(3, 4), width=1.05, wander=0.5, h_prob=0.4,
        ramp=((50, 11, 5), (128, 37, 11), (197, 74, 20), (234, 140, 55)),
    ),
    # ---- Lava-Infused raw ores: veined vanilla raw-item silhouettes.
    "lava-infused-raw-iron-item": dict(
        base="raw_iron", dir="item", seed=5150, branches=(3, 4), width=1.05, wander=0.5, h_prob=0.4,
        ramp=((48, 12, 6), (124, 38, 12), (194, 75, 21), (232, 139, 56)),
    ),
    "lava-infused-raw-gold-item": dict(
        base="raw_gold", dir="item", seed=6069, branches=(3, 4), width=1.05, wander=0.5, h_prob=0.4,
        ramp=((50, 11, 5), (128, 37, 11), (197, 74, 20), (234, 140, 55)),
    ),
    # ---- Lava-Infused dusts: the mod's own generic powder icon pre-tinted to the
    # material's DUST_TINTS colour (tint baked into the texture so the item model needs
    # no tint override — the veins would otherwise multiply along with the tint). Hotter
    # ramp like the tools: the tinted powder base is mid-bright and the dark magma tones
    # barely read against it at glow-wave troughs.
    # the powder pile is a wide low band (rows 8-14): a horizontal master pinned to its
    # centroid crosses every drawn row, vertical masters would only graze it (h_prob=1.0)
    "lava-infused-iron-dust-item": dict(
        base_file="src/main/resources/assets/lava_infused_redux/textures/item/dust.png",
        dir="item", seed=3141, branches=(3, 4), width=1.05, wander=0.5, h_prob=1.0,
        tint=(190, 167, 120),
        ramp=((52, 14, 7), (140, 46, 14), (208, 90, 26), (245, 165, 78)),
    ),
    "lava-infused-gold-dust-item": dict(
        base_file="src/main/resources/assets/lava_infused_redux/textures/item/dust.png",
        dir="item", seed=9533, branches=(3, 4), width=1.05, wander=0.5, h_prob=1.0,
        tint=(232, 197, 90),
        ramp=((52, 14, 7), (140, 46, 14), (208, 90, 26), (245, 165, 78)),
    ),
}

# ---- Lava-Infused tools: veined vanilla tool silhouettes (item mode). Thin tools can't
# carry the full vein load the blocks do, so fewer, slimmer veins; seeds are spread so no
# two tools in a hotbar share a vein layout.
_TOOL_TIERS = (("stone", "stone"), ("iron", "iron"), ("gold", "golden"), ("diamond", "diamond"))
_TOOL_KINDS = ("pickaxe", "shovel", "axe", "sword", "hoe")
_TOOL_SEEDS = {
    "stone": 101, "iron": 202, "gold": 303, "diamond": 404,
}

for _tier, _base_prefix in _TOOL_TIERS:
    for _i, _kind in enumerate(_TOOL_KINDS):
        _name = f"lava-infused-{_tier}-{_kind}"
        # vanilla tools are drawn roughly vertically: the master vein is pinned to that
        # axis so it reliably threads the blade through the centroid (h_prob=0). The ramp
        # core runs a touch hotter than the blocks' — tool bases are mid-gray and the
        # darker magma tones barely read against the dark handles at glow-wave troughs.
        PRESETS[_name] = dict(
            base=f"{_base_prefix}_{_kind}", dir="item",
            seed=_TOOL_SEEDS[_tier] + 1000 * _i,
            branches=(3, 4), width=1.15, wander=0.5, h_prob=0.0,
            ramp=((52, 14, 7), (140, 46, 14), (208, 90, 26), (245, 165, 78)),
        )

# explicit output paths where the id-based default does not match the registry id
OUT_PATHS = {
    "lava-infused-coal-ore": "textures/block/lava_infused_coal_ore.png",
    "lava-infused-redstone-ore": "textures/block/lava_infused_redstone_ore.png",
    "lava-infused-lapis-ore": "textures/block/lava_infused_lapis_ore.png",
    "lava-infused-diamond-ore": "textures/block/lava_infused_diamond_ore.png",
    "lava-infused-block-of-coal": "textures/block/lava_infused_block_of_coal.png",
    "lava-infused-block-of-redstone": "textures/block/lava_infused_block_of_redstone.png",
    "lava-infused-block-of-lapis": "textures/block/lava_infused_block_of_lapis.png",
    "lava-infused-block-of-diamond": "textures/block/lava_infused_block_of_diamond.png",
    "lava-infused-coal-item": "textures/item/lava_infused_coal.png",
    "lava-infused-redstone-item": "textures/item/lava_infused_redstone.png",
    "lava-infused-lapis-item": "textures/item/lava_infused_lapis_lazuli.png",
    "lava-infused-diamond-item": "textures/item/lava_infused_diamond.png",
    "lava-infused-iron-ore": "textures/block/lava_infused_iron_ore.png",
    "lava-infused-gold-ore": "textures/block/lava_infused_gold_ore.png",
    "lava-infused-block-of-iron": "textures/block/lava_infused_block_of_iron.png",
    "lava-infused-block-of-gold": "textures/block/lava_infused_block_of_gold.png",
    "lava-infused-iron-ingot-item": "textures/item/lava_infused_iron_ingot.png",
    "lava-infused-gold-ingot-item": "textures/item/lava_infused_gold_ingot.png",
    "lava-infused-raw-iron-item": "textures/item/raw_lava_infused_iron.png",
    "lava-infused-raw-gold-item": "textures/item/raw_lava_infused_gold.png",
    "lava-infused-iron-dust-item": "textures/item/dust_lava_infused_iron.png",
    "lava-infused-gold-dust-item": "textures/item/dust_lava_infused_gold.png",
}

for _tier, _ in _TOOL_TIERS:
    for _kind in _TOOL_KINDS:
        OUT_PATHS[f"lava-infused-{_tier}-{_kind}"] = \
            f"textures/item/lava_infused_{_tier}_{_kind}.png"

# ---------------------------------------------------------------- geometry (torus)

def torus_dist(x1, y1, x2, y2):
    dx = abs(x1 - x2)
    dy = abs(y1 - y2)
    dx = min(dx, SIZE - dx)
    dy = min(dy, SIZE - dy)
    return math.hypot(dx, dy)

def drawn_centroid(base_px):
    """Centroid of the drawn (alpha > 0) pixels — the visual centre of an item icon."""
    pts = [(i % SIZE, i // SIZE) for i, p in enumerate(base_px) if p[3] > 0]
    if not pts:
        return None
    n = len(pts)
    return (sum(x for x, _ in pts) / n, sum(y for _, y in pts) / n)

def make_master(rng, horizontal=False, center=None):
    """The master vein: one long crack that crosses the tile (vertically or horizontally).

    The path samples the whole tile along its axis (-3 to SIZE + 3) with a lateral sine
    meander, so it enters one edge and exits the other: on the torus it reads as one
    continuous magma channel threading through entire neighbouring blocks. Only
    integer-cycle harmonics of the tile length are used, so the pattern wraps seamlessly.

    `center`: for item-mode textures, the vein's cross-axis origin is pinned to this
    point, so the master reliably threads the item's drawn region instead of passing
    through the transparent margin beside it (thin tools would otherwise end up barely
    or never veined). Branches off the master then inherit that coverage.

    Returns (pts, lengths, axis) where axis is "v" (flows down) or "h" (flows right).
    """
    if center is not None:
        # pin on the vein's cross axis: a vertical master's cross axis is x, a
        # horizontal master's is y
        base = center[0] if not horizontal else center[1]
    else:
        base = rng.uniform(0.0, SIZE)
    phase = rng.uniform(0.0, math.tau)
    phase2 = rng.uniform(0.0, math.tau)
    amp = 0.5 * rng.uniform(1.4, 2.4)         # lateral sway in px
    if center is not None:
        # pinned to the item: keep the master nearly straight so every row of a thin
        # silhouette stays crossed for the whole animation, not just at one bend
        amp *= 0.4
    amp2 = amp * rng.uniform(0.3, 0.6)
    cycles = rng.choice((1, 1, 2))            # 1-2 bends across the tile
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
    return pts, lengths, ("h" if horizontal else "v")

def make_branches(rng, master, count):
    """Short branches that grow off random points of the master vein.

    Each branch starts exactly on the master path (so the glow masks merge at the junction)
    and walks away at 40-85 degrees from the master direction with a gentle meander. All
    points live on the torus, so junctions and tips that cross a tile edge continue on the
    neighbouring block — the block still tiles, while different block types stay distinct.
    """
    m_pts, _, axis = master
    out = []
    for _ in range(count):
        ax, ay = m_pts[rng.randrange(len(m_pts))]
        master_dir = math.pi / 2 if axis == "v" else 0.0
        angle0 = master_dir + rng.uniform(0.7, 1.5) * rng.choice((1.0, -1.0))
        ph = rng.uniform(0.0, math.tau)
        freq = rng.uniform(0.8, 1.4)
        # ~60% of branches are long runners (12-19 px): they cross tile edges and keep
        # going into the neighbouring blocks, just like the master vein. The rest are
        # short offshoots for texture. Long branches meander gently so they read as
        # continuous cracks.
        long_branch = rng.random() < 0.6
        steps = rng.randint(22, 34) if long_branch else rng.randint(7, 14)
        amp = rng.uniform(0.06, 0.16) if long_branch else rng.uniform(0.12, 0.28)
        x, y = ax, ay
        arc = 0.0
        prev = None
        pts = []
        lengths = []
        for i in range(steps):
            p = (x % SIZE, y % SIZE)
            pts.append(p)
            lengths.append(arc)
            if prev is not None:
                arc += torus_dist(prev[0], prev[1], p[0], p[1])
            prev = p
            ang = angle0 + amp * math.sin(i * freq + ph) * 3.0
            x += math.cos(ang) * 0.55
            y += math.sin(ang) * 0.55
        ws = rng.uniform(0.55, 0.8) if long_branch else rng.uniform(0.5, 0.7)
        out.append((pts, lengths, axis, ws))
    return out

# ---------------------------------------------------------------- rendering

def render_frame(veins, base_px, preset, frame, item_mask):
    width = preset["width"]
    ramp = preset["ramp"]

    out = [list(p) for p in base_px]
    for py in range(SIZE):
        for px in range(SIZE):
            # Each vein flows along its own axis, one tile-width per loop (seamless wrap):
            # vertical veins drift down, horizontal veins drift right.
            y_eff = (py - frame * FLOW_PER_FRAME) % SIZE
            x_eff = (px + frame * FLOW_PER_FRAME) % SIZE
            best = 0.0
            best_arc = 0.0
            for (pts, lengths, axis, ws) in veins:
                core_v = width * ws / 2.0
                edge_v = core_v + 0.8
                sx, sy = (x_eff, py) if axis == "h" else (px, y_eff)
                d = min(torus_dist(sx, sy, vx, vy) for (vx, vy) in pts)
                m = clamp01((edge_v - d) / (edge_v - core_v))
                if m > best:
                    best = m
                    if pts:
                        best_arc = min(zip(lengths, pts), key=lambda lp: torus_dist(sx, sy, lp[1][0], lp[1][1]))[0]
            if best <= 0.0:
                continue

            r, g, b, a = base_px[py * SIZE + px]
            if item_mask is not None and a == 0:
                continue  # never draw lava outside the item's own bounds
            if best > 0.0:
                # A single slow glow wave travels along the vein (period = one tile of arc,
                # matching the loop drift, so the loop is seamless): reads as molten magma
                # current creeping through the channel rather than flickering.
                glow = 0.84 + 0.16 * math.sin((best_arc - frame * FLOW_PER_FRAME) * math.tau / SIZE)
                intensity = clamp01(best) * glow
                t = clamp01(best)
                if t < 0.4:
                    col = lerp3(ramp[0], ramp[1], t / 0.4)
                elif t < 0.8:
                    col = lerp3(ramp[1], ramp[2], (t - 0.4) / 0.4)
                else:
                    col = lerp3(ramp[2], ramp[3], (t - 0.8) / 0.2)
                # dark crust tones throughout; only the vein core warms toward magma orange
                col = tuple(min(255, int(c * (0.72 + 0.40 * intensity))) for c in col)
                alpha_eff = clamp01(0.18 + best * 1.1)
                if item_mask is not None:
                    alpha_eff *= a / 255.0
                r = int(lerp(r, col[0], alpha_eff))
                g = int(lerp(g, col[1], alpha_eff))
                b = int(lerp(b, col[2], alpha_eff))
            out[py * SIZE + px] = [r, g, b, a]
    return out

def frames_to_image(frames, alpha_opaque):
    # sized off the frame list itself (the crusher blender strip runs at its own frame count)
    img = Image.new("RGBA", (SIZE, SIZE * len(frames)))
    for f, px in enumerate(frames):
        for py in range(SIZE):
            for px_ in range(SIZE):
                p = list(px[py * SIZE + px_])
                if alpha_opaque:
                    p[3] = 255
                img.putpixel((px_, f * SIZE + py), tuple(p))
    return img

# ---------------------------------------------------------------- I/O

def load_base_texture(jar_path, name, directory="block"):
    with zipfile.ZipFile(jar_path) as z:
        data = z.read(f"assets/minecraft/textures/{directory}/{name}.png")
    return Image.open(BytesIO(data)).convert("RGBA")

def image_to_px(img):
    return [list(img.getpixel((x, y))) for y in range(SIZE) for x in range(SIZE)]

def write_png_strip(img, path):
    import os
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)

def write_mcmeta(path, frame_time=FRAME_TIME):
    import json
    # interpolate=false: consecutive frames are hard-cut. Cross-fading (interpolate=true)
    # smeared each step into the next and read as blur — the veins are distance-field
    # renders, so stepping straight to the next frame flows cleanly.
    with open(path + ".mcmeta", "w", encoding="utf-8") as f:
        json.dump({"animation": {"interpolate": False, "frametime": frame_time}}, f, indent=2)
        f.write("\n")

# ---------------------------------------------------------------- verify

def verify(preset, base, frames):
    def luma(px):
        return 0.299 * px[0] + 0.587 * px[1] + 0.114 * px[2]

    report = {}
    base_luma = [luma(p) for p in base]
    # item mode: the base has transparent pixels, and veins only ever cover drawn pixels —
    # contrast and coverage are measured over the drawn set, not the whole tile (a thin
    # tool silhouette can never hit block-scale coverage honestly)
    drawn = [i for i, p in enumerate(base) if p[3] > 0]
    n = len(drawn) if len(drawn) < SIZE * SIZE else SIZE * SIZE

    for f, px in enumerate(frames):
        delta = sum(abs(luma(px[i]) - base_luma[i]) for i in (drawn or range(SIZE * SIZE)))
        report[f"frame{f}_mean_delta"] = round(delta / n, 1)

    # coverage (vein body pixels)
    idx = drawn or range(SIZE * SIZE)
    diff_px = sum(1 for i in idx
                  if abs(base[i][0] - frames[0][i][0]) + abs(base[i][1] - frames[0][i][1])
                  + abs(base[i][2] - frames[0][i][2]) > 140)
    report["coverage_pct"] = round(100.0 * diff_px / n, 1)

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

    # animation-loop continuity: the 47->0 step must not exceed a normal consecutive
    # step. Compared against the MAX consecutive step, not the mean: straight-veined
    # item textures have tiny per-frame steps, and a ratio to that small mean flags
    # perfectly continuous loops (the max-based check is the actual seamlessness test).
    def frame_delta(a, b):
        return sum(abs(luma(pa) - luma(pb)) for pa, pb in zip(a, b)) / (SIZE * SIZE)
    consec = [frame_delta(frames[f], frames[f + 1]) for f in range(FRAMES - 1)]
    consec_mean = sum(consec) / len(consec)
    consec_max = max(consec)
    loop = frame_delta(frames[FRAMES - 1], frames[0])
    report["loop_vs_consecutive_delta"] = round(loop / max(0.1, consec_mean), 2)

    # stray pixels: alpha must stay exactly base alpha in item mode; opaque in block mode
    report["checks"] = {
        # wrap continuity is exact by construction (torus distance); this ratio only
        # flags statistical noise from veins that happen to cross the wrap edge
        "seam_x_ok": report["seam_x_vs_interior"] <= 2.5,
        "seam_y_ok": report["seam_y_vs_interior"] <= 2.5,
        # dark magma tones: a lower mean delta than the bright ramps is intentional,
        # but the veins must still read clearly against the base texture
        "contrast_ok": all(report[f"frame{f}_mean_delta"] >= 10 for f in range(FRAMES)),
        # veins run the full tile height, so several thin veins inherently cover a large
        # share of a 16px tile; the design intent is thin lines, not a low coverage ratio
        "coverage_ok": 15.0 <= report["coverage_pct"] <= 65.0,
        "loop_ok": loop <= 1.2 * max(0.1, consec_max),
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
        base_name = args.base or preset.get("base")

        if args.base_file:
            base_img = Image.open(args.base_file).convert("RGBA")
        elif preset.get("base_file"):
            base_img = Image.open(preset["base_file"]).convert("RGBA")
        else:
            base_img = load_base_texture(args.jar, base_name, preset.get("dir", "block"))
        if base_img.size != (SIZE, SIZE):
            base_img = base_img.resize((SIZE, SIZE), Image.NEAREST)
        base = image_to_px(base_img)
        # baked-in tint (material-coloured dust icons): the same multiply the item model's
        # tint applies, done before veining so the veins keep their own magma colours
        if preset.get("tint"):
            tr, tg, tb = preset["tint"]
            base = [[r * tr // 255, g * tg // 255, b * tb // 255, a] for r, g, b, a in base]

        rng = random.Random(preset["seed"])
        # One master vein crosses the tile; branches grow off it at random points.
        # Layout, branch count and orientation are randomized per block; the torus keeps
        # the result tileable regardless (different block types need not align).
        item_mode = args.item or preset.get("dir") == "item"
        center = drawn_centroid(base) if item_mode else None
        master = make_master(rng, horizontal=rng.random() < preset["h_prob"], center=center)
        branches = make_branches(rng, master, rng.randint(*preset["branches"]))
        veins = [(master[0], master[1], master[2], 1.0)] + branches
        frames = [render_frame(veins, base, preset, f, base if item_mode else None)
                  for f in range(FRAMES)]

        img = frames_to_image(frames, alpha_opaque=not item_mode)
        out = args.out or ("src/main/resources/assets/lava_infused_redux/"
                           + OUT_PATHS.get(name, f"textures/block/lava_infused_{base_name}.png"))
        write_png_strip(img, out)
        write_mcmeta(out)
        print(f"generated {out} ({SIZE}x{SIZE * FRAMES}, {FRAMES} frames, frametime {FRAME_TIME}t)")

        if args.verify:
            rep = verify(preset, base, frames)
            if item_mode:
                stray = sum(1 for b, f in zip(base, frames[0]) if b[3] == 0 and f[:3] != b[:3])
                rep["stray_outside_item"] = stray
                rep["checks"]["no_stray_pixels"] = stray == 0
            print("   verify:", rep)
            if not all(rep["checks"].values()):
                print(f"   WARNING: validation issues for {name}", file=sys.stderr)

if __name__ == "__main__":
    main()
