#!/usr/bin/env python3
"""
Crusher-tier texture generator for Lava Infused Redux.

Produces (named after the block ids) for all four crusher tiers:

- side: the lava-vein pipeline over the tier's base texture (stone for the base tier,
  iron/gold/diamond blocks for the upgrades), same vein character as the furnace tiers.
- top (running): an animated vein strip with a rotating blender impeller composited on
  top: a dark circular pit with a metal rim and three metal blades turning 15 degrees
  per frame (24 frames = full loop at 4 ticks/frame), magma glow bleeding out from
  under the rim. Shown only while the crusher is actually processing (blockstate
  running=true).
- top_idle: the same face at rotation 0 as a single static frame (running=false), so
  the blender only spins when the machine is working.
- bottom: a copy of the side strip (plain bottom, like the furnace tiers reuse top).

Also generates the shared, tintable dust item icon (grayscale powder mound; the in-game
tint is a constant multiply applied by the per-dust item model, so keep it light gray).

Run from the repository root:

    python -I tools/lavavein/make_crushers.py [--jar PATH] [--verify]
"""

import argparse
import math
import os
import random
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))  # -I implies -P (no script dir)

from generate_lavavein import (
    FRAMES,
    SIZE,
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
ITEM_OUT_DIR = "src/main/resources/assets/lava_infused_redux/textures/item"

# dark magma tones, matching the block family presets
RAMP = ((48, 12, 5), (125, 38, 11), (195, 75, 20), (232, 140, 55))

TIERS = [
    # tier: (side base texture, seed, master width, branch range)
    # metals keep thinner masters/fewer branches so veins read as accents (same tuning
    # rationale as the furnace tiers)
    dict(tier="base", side="stone", seed=2011, width=1.2, branches=(2, 4)),
    dict(tier="iron", side="iron_block", seed=1133, width=1.0, branches=(1, 3)),
    dict(tier="gold", side="gold_block", seed=1707, width=0.9, branches=(1, 3)),
    dict(tier="diamond", side="diamond_block", seed=1314, width=1.1, branches=(2, 3)),
]

def block_texture_name(tier):
    """Texture stem matching the registered block id."""
    return "lava_crusher" if tier == "base" else f"lava_crusher_{tier}"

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
    return veins, base, preset

# ---------------------------------------------------------------- blender top

def blend(a, b, t):
    return [int(a[i] + (b[i] - a[i]) * t) for i in range(3)]

PIT = (26, 18, 14)          # dark pit floor
RIM_DARK = (30, 28, 30)     # outer metal rim (dark)
RIM_LIT = (96, 92, 98)      # rim highlight
BLADE_DARK = (34, 32, 36)   # blade body
BLADE_LIT = (130, 124, 130) # blade edge catching light
GLOW = (232, 140, 55)       # magma glow under the blades
HUB = (12, 12, 14)          # central hub

# The running top spins on a finer step than the side veins: 24 frames at 15 degrees,
# 4 ticks each (96t ~4.8 s per revolution). The vein phase advances at the side-strip
# rate scaled onto those 24 frames, so veins and blades loop seamlessly together.
BLENDER_FRAMES = 24
BLENDER_FRAME_TIME = 4

def blender_frame(vein_frame, frame_idx):
    """Composite the rotating impeller onto one vein frame of the top texture."""
    rot = math.radians(360.0 * frame_idx / BLENDER_FRAMES)
    cx = cy = (SIZE - 1) / 2.0
    out = []
    for py in range(SIZE):
        for px in range(SIZE):
            dx, dy = px - cx, py - cy
            r = math.hypot(dx, dy)
            theta = math.atan2(dy, dx)
            px_rgb = list(vein_frame[py * SIZE + px][:3])

            if r > 7.6:
                out.append(px_rgb + [255])  # untouched veined margin
                continue

            # pit + metal machinery replace the veins inside the circle
            if r > 6.7:  # metal rim ring
                t = (math.sin(theta * 2 + rot * 2) + 1) * 0.5
                col = blend(RIM_DARK, RIM_LIT, 0.25 + 0.45 * t)
            else:
                # pit floor with magma glow bleeding toward the rim
                glow_t = max(0.0, (r - 3.0) / 4.0)
                col = blend(PIT, GLOW, 0.18 + 0.42 * glow_t * (0.6 + 0.4 * math.sin(r * 2.4 - rot * 3)))

                # three blades at 120 degrees, rotating; thickness widens outward
                a = (theta - rot) % (2 * math.pi / 3)
                half_w = 0.18 + 0.30 * (r / 7.0)
                if r < 6.9 and (a < half_w or a > (2 * math.pi / 3) - half_w) and r > 1.2:
                    edge = min(a, (2 * math.pi / 3) - a) / half_w  # 0 at blade edge
                    col = blend(BLADE_LIT, BLADE_DARK, edge)
                if r < 1.9:
                    col = list(HUB)
                elif r < 2.4:
                    col = blend(HUB, RIM_LIT, 0.6)  # hub highlight ring

            # hard rim boundary keeps stray pixels off the pit edge
            if r > 7.4:
                col = blend(col, RIM_DARK, (r - 7.4) / 0.2)
            out.append([max(0, min(255, v)) for v in col] + [255])
    return out

def overlay_blender(veins, base, preset, out_path):
    """Animated running top: 24 impeller frames over vein phases at the side-strip rate."""
    vein_frames = [render_frame(veins, base, preset, f * FRAMES / BLENDER_FRAMES, None)
                   for f in range(BLENDER_FRAMES)]
    frames = [blender_frame(f, i) for i, f in enumerate(vein_frames)]
    write_png_strip(frames_to_image(frames, alpha_opaque=True), out_path)
    write_mcmeta(out_path, BLENDER_FRAME_TIME)
    print(f"generated {out_path} (blender top, {BLENDER_FRAMES} frames @ {BLENDER_FRAME_TIME}t)")

def write_idle_top(veins, base, preset, out_path):
    """Static idle top: rotation-0 impeller over vein frame 0, single 16x16 frame."""
    frame = blender_frame(render_frame(veins, base, preset, 0, None), 0)
    write_png_strip(frames_to_image([frame], alpha_opaque=True), out_path)
    print(f"generated {out_path} (idle top, static)")

# ---------------------------------------------------------------- dust icon

def make_dust_icon(out_path, seed=42, do_verify=False):
    """Shared tintable dust icon: light-gray powder mound (tint multiplies, so stay bright)."""
    from PIL import Image
    rng = random.Random(seed)
    img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    for x in range(SIZE):
        # mound silhouette: dome from y=7 at center to y=11 at the edges
        for y in range(SIZE):
            if y < 8:
                continue
            span = (x - 7.5) / 8.0
            top = int(8.2 + 3.2 * span * span)
            bottom = 13 if abs(span) < 0.95 else 12
            if y < top or y > bottom:
                continue
            shade = 205 + rng.randint(-22, 30)
            # faint darker rim on the lower edge for readability on dark backgrounds
            if y == bottom:
                shade -= 60
            elif rng.random() < 0.18:
                shade -= 30  # speckle
            img.putpixel((x, y), (shade, shade, shade, 255))
    # a few stray grains
    for _ in range(7):
        x = rng.randint(1, 14)
        y = rng.randint(12, 14)
        img.putpixel((x, y), (190 + rng.randint(-30, 20),) * 3 + (255,))
    img.save(out_path)
    print(f"generated {out_path} (tintable dust icon)")

def main(argv=None):
    ap = argparse.ArgumentParser(description="Crusher tier texture generator")
    ap.add_argument("--jar", default="build/moddev/artifacts/minecraft-patched-26.1.2.130-merged.jar")
    ap.add_argument("--verify", action="store_true")
    args = ap.parse_args(argv)

    for t in TIERS:
        stem = block_texture_name(t["tier"])
        side_path = f"{OUT_DIR}/{stem}_side.png"
        veins, base, preset = generate_veined(args.jar, t["side"], t["seed"], side_path, args.verify,
                                              t["width"], t["branches"])
        overlay_blender(veins, base, preset, f"{OUT_DIR}/{stem}_top.png")
        write_idle_top(veins, base, preset, f"{OUT_DIR}/{stem}_top_idle.png")
        # reuse the side strip for the bottom face
        src = open(side_path, "rb").read()
        with open(f"{OUT_DIR}/{stem}_bottom.png", "wb") as f:
            f.write(src)
        with open(side_path + ".mcmeta") as m:
            meta = m.read()
        with open(f"{OUT_DIR}/{stem}_bottom.png.mcmeta", "w") as m:
            m.write(meta)
        print(f"reused side strip as bottom for {t['tier']}")

    make_dust_icon(f"{ITEM_OUT_DIR}/dust.png", do_verify=args.verify)


if __name__ == "__main__":
    main()
