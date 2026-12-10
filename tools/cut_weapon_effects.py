#!/usr/bin/env python3
"""Cuts game sprites for the experimental weapons out of the weapon effects proposal sheet
(assets/concepts/weapon-effects/crimson-convergence-weapon-effects-atlas.png).

The sheet is drawn on black, so alpha comes from brightness: black becomes transparent and the colour is
un-premultiplied. Projectiles are turned to point up, as Starsector expects, and trimmed.
Output: graphics/weapons/convergence/experimental/.   Run: python3 tools/cut_weapon_effects.py
"""
import colorsys
import os
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SHEET = os.path.join(ROOT, "assets/concepts/weapon-effects/crimson-convergence-weapon-effects-atlas.png")
OUT = os.path.join(ROOT, "graphics/weapons/convergence/experimental")

# name: (crop box on the sheet, rotation in degrees to point the tip up, final height in px, hue shift in degrees)
# Each weapon gets its own hue so they read apart in combat: Recursion crimson, Bifurcation magenta,
# Echo violet, Predatory amber.
CUTS = {
    "shard": ((38, 158, 132, 238), 45, 40, 0),       # P1, Recursion Cannon fragments
    "bolt": ((158, 154, 262, 242), 45, 64, 0),       # P2, Recursion Cannon shot
    "spine": ((283, 140, 407, 245), 45, 60, -45),    # P3, Bifurcation Lance (magenta)
    "spore": ((435, 138, 545, 237), -135, 30, 32),   # P4, Predatory Munitions, ball leads (amber)
    "echo_bolt": ((158, 154, 262, 242), 45, 56, -85),  # P2 again, Echo Cannon shot (violet)
    "echo": ((568, 138, 692, 242), 45, 44, -85),     # P5, Echo Cannon's delayed echoes (violet)
}


def shift_hue(im, degrees):
    if not degrees:
        return im
    px = im.load()
    d = degrees / 360.0
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = px[x, y]
            if not a:
                continue
            h, l, sat = colorsys.rgb_to_hls(r / 255, g / 255, b / 255)
            r2, g2, b2 = colorsys.hls_to_rgb((h + d) % 1.0, l, sat)
            px[x, y] = (round(r2 * 255), round(g2 * 255), round(b2 * 255), a)
    return im


def unblack(im, floor=10, gain=1.25):
    im = im.convert("RGB")
    out = Image.new("RGBA", im.size)
    src, dst = im.load(), out.load()
    for y in range(im.height):
        for x in range(im.width):
            r, g, b = src[x, y]
            m = max(r, g, b)
            if m <= floor:
                continue
            a = min(255, int((m - floor) * gain * 255 / (255 - floor)))
            k = 255.0 / max(m, 1)
            dst[x, y] = (min(255, int(r * k)), min(255, int(g * k)), min(255, int(b * k)), a)
    return out


def main():
    sheet = Image.open(SHEET)
    os.makedirs(OUT, exist_ok=True)
    for name, (box, angle, height, hue) in CUTS.items():
        im = unblack(sheet.crop(box)).rotate(angle, resample=Image.BICUBIC, expand=True)
        im = im.crop(im.getchannel("A").point(lambda v: 255 if v > 12 else 0).getbbox())
        w = max(2, round(im.width * height / im.height))
        w += w % 2
        im = shift_hue(im.resize((w, height), Image.LANCZOS), hue)
        im.save(os.path.join(OUT, name + ".png"))
        print(name, im.size)


if __name__ == "__main__":
    main()
