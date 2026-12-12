#!/usr/bin/env python3
"""Builds the lattice glow masks drawn over Convergence and Severed ships in combat.

For every stage skin (data/hulls/skins/conv_*.skin) this finds the glowing lattice in the ship sprite
(bright saturated red on Taken, Bound and Converged hulls; bright green on Severed hulls) and writes
<sprite>_glow.png next to it (and <sprite>_dead.png, its colour drained): a white mask at half resolution whose alpha is the glow's strength. The
game tints it, draws it additively while the lattice reserve lasts, and draws it dark as the reserve runs out.

    python3 tools/make_lattice_glow.py            # build missing masks
    python3 tools/make_lattice_glow.py --force    # rebuild all
    python3 tools/make_lattice_glow.py --preview out.png conv_onslaught_converged ...
"""
import colorsys
import glob
import json
import os
import re
import sys

from PIL import Image, ImageChops, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SCALE = 0.5


def skins():
    out = {}
    for path in glob.glob(os.path.join(ROOT, "data/hulls/skins/conv_*.skin")):
        with open(path) as f:
            text = re.sub(r"(?m)^\s*#.*$", "", f.read())
        try:
            j = json.loads(text)
        except ValueError:
            continue
        sprite = j.get("spriteName")
        if not sprite:
            continue
        if j["skinHullId"].endswith("_taken"):
            continue  # Taken ships have no regeneration, so no glow
        severed = "conv_hybrid_hull" in j.get("tags", [])
        out[j["skinHullId"]] = (sprite, severed)
    return out


def strength(r, g, b, severed):
    h, s, v = colorsys.rgb_to_hsv(r / 255.0, g / 255.0, b / 255.0)
    h *= 360.0
    if severed:
        if not (75.0 < h < 175.0) or s < 0.45 or v < 0.35:
            return 0.0
    else:
        # bright lattice red, not the rust-brown hull paint of Taken ships
        if not (h < 18.0 or h > 340.0) or s < 0.62 or v < 0.42 or r < 2.1 * max(g, 1):
            return 0.0
    return min(1.0, (s - 0.4) * 1.6) * min(1.0, v * 1.3)


def relaxed(r, g, b, severed):
    """A looser test for art whose lattice is small or dim (frigates, most Severed hulls): darker and less saturated
    lattice still counts. Its strength is scaled up afterwards so the brightest of it glows fully."""
    h, s, v = colorsys.rgb_to_hsv(r / 255.0, g / 255.0, b / 255.0)
    h *= 360.0
    if severed:
        if not (70.0 < h < 180.0) or s < 0.3 or v < 0.2:
            return 0.0
    elif not (h < 22.0 or h > 335.0) or s < 0.4 or v < 0.22 or r < 1.6 * max(g, 1):
        return 0.0
    return s * v


# a mask with fewer lit pixels than this isn't written: the ship gets the outline glow instead
FAINT = 20

# below this share of the hull's pixels, the lattice is too faint to glow: the looser test (and, for Severed hulls,
# the lattice of the same hull's Converged sprite) fills in
MIN_SHARE = 0.01


def raw_mask(im, test):
    w, h = im.size
    px = im.load()
    m = Image.new("L", (w, h), 0)
    mp = m.load()
    peak, lit, solid = 0.0, 0, 0
    vals = {}
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            if a < 96:
                continue
            solid += 1
            k = test(r, g, b)
            if k > 0:
                vals[(x, y)] = k * a / 255.0
                peak = max(peak, k)
                lit += 1
    return m, mp, vals, peak, lit, solid


def mask(sprite_path, severed, dense=False):
    im = Image.open(sprite_path).convert("RGBA")
    w, h = im.size
    m, mp, vals, peak, lit, solid = raw_mask(im, lambda r, g, b: strength(r, g, b, severed))
    for (x, y), k in vals.items():
        mp[x, y] = int(255 * k)
    if lit < MIN_SHARE * solid:
        _, _, loose, lpeak, llit, _ = raw_mask(im, lambda r, g, b: relaxed(r, g, b, severed))
        for (x, y), k in loose.items():
            mp[x, y] = max(mp[x, y], int(255 * min(1.0, k / max(lpeak, 1e-6))))
        lit = max(lit, llit)
        conv = sprite_path.replace("hybrid.png", "converged.png")
        if severed and lit < MIN_SHARE * solid and conv != sprite_path and os.path.exists(conv):
            ci = Image.open(conv).convert("RGBA")
            if ci.size == im.size:
                _, _, cv, cpeak, _, _ = raw_mask(ci, lambda r, g, b: strength(r, g, b, False))
                if not cv:
                    _, _, cv, cpeak, _, _ = raw_mask(ci, lambda r, g, b: relaxed(r, g, b, False))
                a = im.getchannel("A").load()
                for (x, y), k in cv.items():
                    if a[x, y] >= 96:
                        mp[x, y] = max(mp[x, y], int(255 * min(1.0, k / max(cpeak, 1e-6))))
    small = m.resize((max(1, int(w * SCALE)), max(1, int(h * SCALE))), Image.LANCZOS)
    # a bright core, plus a bloom that spills onto the hull around the lattice (light added onto red lattice
    # barely shows; on the grey hull beside it, it does). Severed nodes are small, so their bloom is wider.
    # dense: art with lots of lattice (the Unbroken Vigil) gets a tight, weak halo, or the whole hull washes out
    wide = severed and not dense
    core = small.filter(ImageFilter.GaussianBlur(0.6)).point(lambda v: min(255, int(v * (0.9 if dense else 1.6))))
    near = small.filter(ImageFilter.GaussianBlur(3.5 if wide else 2.0)).point(lambda v: min(255, int(v * (6.0 if wide else 1.2 if dense else 3.0))))
    far = small.filter(ImageFilter.GaussianBlur(8.0 if wide else 6.0)).point(lambda v: min(255, int(v * (5.0 if wide else 0.5 if dense else 2.2))))
    alpha = ImageChops.lighter(ImageChops.lighter(core, near), far)
    # keep the light on the ship: nothing outside the hull's own silhouette (slightly grown)
    sil = im.getchannel("A").resize(small.size, Image.LANCZOS).filter(ImageFilter.MaxFilter(3))
    alpha = ImageChops.multiply(alpha, sil)
    out = Image.new("RGBA", small.size, (255, 255, 255, 0))
    out.putalpha(alpha)
    return out


def drained(sprite_path):
    """The ship with its colour drained: a grey copy of every coloured pixel, opaque where the colour was
    strongest. Drawn over the ship as the reserve runs out; uncoloured metal (and damage decals on it) is left alone."""
    im = Image.open(sprite_path).convert("RGBA")
    w, h = im.size
    px = im.load()
    out = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    op = out.load()
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            _, s, v = colorsys.rgb_to_hsv(r / 255.0, g / 255.0, b / 255.0)
            k = min(1.0, max(0.0, (s - 0.12) * 2.6))
            if k <= 0:
                continue
            lum = int((0.30 * r + 0.59 * g + 0.11 * b) * 0.82)
            op[x, y] = (lum, lum, min(255, lum + 4), int(a * k))
    return out


def dead_path(sprite):
    return sprite[:-4] + "_dead.png"


def glow_path(sprite):
    return sprite[:-4] + "_glow.png"


def main(argv):
    force = "--force" in argv
    refresh_faint = False
    all_skins = skins()
    if "--preview" in argv:
        i = argv.index("--preview")
        target, ids = argv[i + 1], argv[i + 2:]
        tiles = []
        for sid in ids:
            sprite, severed = all_skins[sid]
            base = Image.open(os.path.join(ROOT, sprite)).convert("RGBA")
            g = mask(os.path.join(ROOT, sprite), severed).resize(base.size, Image.BILINEAR)
            colour = (60, 255, 120) if severed else (255, 40, 30)
            tint = Image.new("RGBA", base.size, colour + (0,))
            tint.putalpha(g.getchannel("A"))
            lit = base.copy()
            lit = Image.alpha_composite(lit, tint)
            dark = Image.new("RGBA", base.size, (25, 22, 22, 0))
            dark.putalpha(g.getchannel("A").point(lambda v: int(v * 0.6)))
            dead = Image.alpha_composite(base.copy(), dark)
            row = Image.new("RGBA", (base.width * 3, base.height), (20, 20, 28, 255))
            row.alpha_composite(base, (0, 0))
            row.alpha_composite(lit, (base.width, 0))
            row.alpha_composite(dead, (base.width * 2, 0))
            tiles.append(row)
        W = max(t.width for t in tiles)
        H = sum(t.height for t in tiles)
        sheet = Image.new("RGBA", (W, H), (20, 20, 28, 255))
        y = 0
        for t in tiles:
            sheet.alpha_composite(t, (0, y))
            y += t.height
        sheet.save(target)
        return
    done = set()
    made = 0
    for sid, (sprite, severed) in sorted(all_skins.items()):
        if sprite in done:
            continue
        done.add(sprite)
        src = os.path.join(ROOT, sprite)
        dst = os.path.join(ROOT, glow_path(sprite))
        if not os.path.exists(src):
            print("missing sprite for", sid, sprite)
            continue
        if (os.path.exists(dst) or not refresh_faint) and os.path.exists(os.path.join(ROOT, dead_path(sprite))) and not force:
            continue
        g = mask(src, severed)
        if sum(g.getchannel("A").histogram()[20:]) < FAINT:
            # no lattice to speak of: no mask, so the game draws the faint outline instead (LatticeGlow)
            if os.path.exists(dst):
                os.remove(dst)
        else:
            g.save(dst, optimize=True)
        drained(src).save(os.path.join(ROOT, dead_path(sprite)), optimize=True)
        made += 1
    print("glow masks written:", made, "of", len(done))


if __name__ == "__main__":
    main(sys.argv[1:])
