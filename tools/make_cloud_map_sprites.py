#!/usr/bin/env python3
"""Builds the system-map versions of the Convergence cloud sprites: graphics/terrain/convergence/nebula_0N_map.png.

The campaign sprites are bright and crisp, which looks out of place on the dark system map, especially their pale
edges. The map versions are smaller, blurred, darker and desaturated, with the edges darkened most so no light rim
shows. Run after changing a cloud sprite:  python3 tools/make_cloud_map_sprites.py
"""
import os
from PIL import Image, ImageFilter, ImageChops, ImageEnhance

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DIR = os.path.join(ROOT, "graphics", "terrain", "convergence")
MAX_SIDE = 512      # map clouds are small on screen
BLUR = 7            # px at map size (the thin crescent, nebula_07, gets less)
BRIGHTNESS = 0.5    # overall darkening
SATURATION = 0.7
ALPHA = 0.85


def make(src, dst, blur=BLUR):
    im = Image.open(src).convert("RGBA")
    s = MAX_SIDE / max(im.size)
    if s < 1:
        im = im.resize((max(1, round(im.width * s)), max(1, round(im.height * s))), Image.LANCZOS)
    # premultiply so blurring doesn't pull bright colour out into transparent space
    r, g, b, a = im.split()
    rgb = Image.merge("RGB", (r, g, b))
    pre = ImageChops.multiply(rgb, Image.merge("RGB", (a, a, a)))
    pre = pre.filter(ImageFilter.GaussianBlur(blur))
    a = a.filter(ImageFilter.GaussianBlur(blur))
    # un-premultiply
    px_pre, px_a = pre.load(), a.load()
    out = Image.new("RGB", pre.size)
    po = out.load()
    for y in range(pre.height):
        for x in range(pre.width):
            al = px_a[x, y]
            if al == 0:
                continue
            cr, cg, cb = px_pre[x, y]
            po[x, y] = (min(255, cr * 255 // al), min(255, cg * 255 // al), min(255, cb * 255 // al))
    out = ImageEnhance.Color(out).enhance(SATURATION)
    out = ImageEnhance.Brightness(out).enhance(BRIGHTNESS)
    # darken toward the edges: the thinner the gas, the darker, so no pale rim
    edge = a.point(lambda v: int(255 * min(1.0, (v / 255.0) ** 0.6)))
    out = ImageChops.multiply(out, Image.merge("RGB", (edge, edge, edge)))
    alpha = a.point(lambda v: int(v * ALPHA))
    out.putalpha(alpha)
    out.save(dst, optimize=True)


def main():
    for i in range(1, 11):
        src = os.path.join(DIR, "nebula_%02d.png" % i)
        if os.path.exists(src):
            make(src, os.path.join(DIR, "nebula_%02d_map.png" % i), 3 if i >= 7 else BLUR)
            print("built", os.path.basename(src)[:-4] + "_map.png")


if __name__ == "__main__":
    main()
