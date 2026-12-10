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

# name: (crop box on the sheet, rotation in degrees to point the tip up, final height in px, hue shift in degrees
#        [, opacity 0..1, default 1])
# Every sprite keeps the sheet's crimson (hue shift 0); the column is kept for Severed (green) versions.
CUTS = {
    "shard": ((38, 158, 132, 238), 45, 40, 0),       # P1, Recursion Cannon fragments
    "bolt": ((158, 154, 262, 242), 45, 64, 0),       # P2, Recursion Cannon shot
    "spine": ((283, 140, 407, 245), 45, 60, 0),    # P3, Bifurcation Lance
    "spore": ((435, 138, 545, 237), -135, 30, 0),   # P4, Predatory Munitions, ball leads
    "echo_bolt": ((158, 154, 262, 242), 45, 56, 0),  # P2 again, Echo Cannon shot
    "echo": ((568, 138, 692, 242), 45, 44, 0),       # P5, Echo Cannon's echoes
    "synaptic_bolt": ((158, 154, 262, 242), 45, 48, 0),  # Synaptic Discharge
    "seed": ((435, 138, 545, 237), -135, 24, 0),   # Lattice Seeder and Ganglion
    "implosion_shell": ((435, 138, 545, 237), -135, 34, 0),  # Implosion Mortar
    "brood_torp": ((283, 140, 407, 245), 45, 34, 0),  # Brood torpedo (crimson)
    "brood_seeker": ((38, 158, 132, 238), 45, 18, 0),  # Brood seekers
    "inoculator_torp": ((435, 138, 545, 237), -135, 28, 0),  # Inoculator parasite torpedo
    "collapse_torp": ((283, 140, 407, 245), 45, 40, 0),  # Collapse implosion torpedo
    "antibody_missile": ((38, 158, 132, 238), 45, 20, 0),  # Antibody EMP missile
}


# Lattice node growth stages (L1 attached, L2 growing, L3 mature). These have a dark metal body that must stay
# visible on a hull, so they get an alpha matte (not unblack) and are drawn with normal blending, centred on the
# glowing core so they turn about it. All three share one scale, so the node visibly grows.
NODES = {
    "node_1": (925, 140, 1053, 252),
    "node_2": (1100, 128, 1270, 252),
    "node_3": (1300, 116, 1500, 252),
}
NODE_SCALE = 0.36


def matte(im):
    """Black background to transparency, keeping the dark body opaque and the colours as drawn."""
    im = im.convert("RGBA")
    px = im.load()
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, _ = px[x, y]
            m = max(r, g, b)
            a = max(0, min(255, (m - 12) * 255 // 40))
            px[x, y] = (r, g, b, a)
    return im


def centred_on_core(im):
    """Pads the image square around its brightest red point (the node's core)."""
    px = im.load()
    best, sx, sy, n = 0, 0, 0, 0
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = px[x, y]
            v = r + g // 2
            if v > best:
                best = v
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = px[x, y]
            if r + g // 2 >= best * 0.9:
                sx, sy, n = sx + x, sy + y, n + 1
    cx, cy = sx / n, sy / n
    half = int(max(cx, im.width - cx, cy, im.height - cy)) + 1
    out = Image.new("RGBA", (half * 2, half * 2))
    out.alpha_composite(im, (int(half - cx), int(half - cy)))
    return out


# Implosion Mortar / Collapse rings, drawn additively (glow on black, so unblack): R2 the collapsing spiral of the
# fold, R1 the shockwave as it snaps shut. Padded square around their centre.
# name: (box centred on the ring, output size, rows of sheet y to keep: the title and label sit just outside)
RINGS = {
    "implosion_ring": ((400, 687, 660, 947), 160, (722, 912)),   # R2, centre (530, 817)
    "shockwave_ring": ((66, 687, 326, 947), 160, (722, 912)),    # R1, centre (196, 817)
}


def ring_radii(im):
    """Radius of the ring's brightest band across (left/right) and up-down (top/bottom), as medians over the rays
    near each axis, from the glow's centroid. Spikes and spiral arms barely move these, unlike the glow's spread."""
    import math
    import statistics
    a = im.getchannel("A").load()
    w, h = im.size
    tot = sx = sy = 0.0
    for y in range(h):
        for x in range(w):
            v = a[x, y]
            tot += v
            sx += v * x
            sy += v * y
    cx, cy = sx / tot, sy / tot
    across, updown = [], []
    for deg in range(0, 360, 2):
        t = math.radians(deg)
        best, best_r = 0, 0
        for r in range(4, int(max(w, h) / 2)):
            x, y = int(cx + r * math.cos(t)), int(cy + r * math.sin(t))
            if 0 <= x < w and 0 <= y < h and a[x, y] > best:
                best, best_r = a[x, y], r
        if abs(math.cos(t)) > 0.85:
            across.append(best_r)
        elif abs(math.sin(t)) > 0.85:
            updown.append(best_r)
    return statistics.median(across), statistics.median(updown)


def roundify(im):
    """The sheet's rings are drawn a little wider than tall: stretch the short axis until the ring is a circle
    (to within 1%). A few passes, since one stretch moves the measured band less than the ratio suggests."""
    for _ in range(6):
        rx, ry = ring_radii(im)
        if abs(rx - ry) <= 0.01 * max(rx, ry):
            break
        if rx > ry:
            im = im.resize((im.width, round(im.height * rx / ry)), Image.LANCZOS)
        else:
            im = im.resize((round(im.width * ry / rx), im.height), Image.LANCZOS)
    return im


def cut_rings(sheet):
    for name, (box, size, (keep0, keep1)) in RINGS.items():
        im = unblack(sheet.crop(box))
        px = im.load()
        for y in range(im.height):
            if not keep0 <= box[1] + y <= keep1:
                for x in range(im.width):
                    px[x, y] = (0, 0, 0, 0)
        im = roundify(im)
        side = max(im.size)
        sq = Image.new("RGBA", (side, side))
        sq.alpha_composite(im, ((side - im.width) // 2, (side - im.height) // 2))
        sq.resize((size, size), Image.LANCZOS).save(os.path.join(OUT, name + ".png"))
        print(name, (size, size))


# Dormant Swarm (dark bodies, so the alpha matte as for nodes): S1 dormant spore, drawn while it waits and as the
# shot before it goes dormant; S2 woken and pursuing, the hunting shot, turned so its face points up (forward).
# name: (box, rotation in degrees to point forward up, output height)
SWARM = {
    "swarm_dormant": ((60, 442, 180, 560), 0, 40),     # S1
    "swarm_active": ((230, 426, 402, 558), -135, 44),  # S2: face at lower left, claws trailing up-right
}


def cut_swarm(sheet):
    for name, (box, angle, height) in SWARM.items():
        im = matte(sheet.crop(box))
        if angle:
            im = im.rotate(angle, resample=Image.BICUBIC, expand=True)
        im = im.crop(im.getbbox())
        w = max(4, round(im.width * height / im.height))
        im.resize((w, height), Image.LANCZOS).save(os.path.join(OUT, name + ".png"))
        print(name, (w, height))


# Beam textures (B1 Entanglement, B2 Consumption), tileable along their length, as a fringe/core pair for a beam's
# "textureType":[fringe, core]. Starsector tints them with the beam's fringeColor and coreColor, so they're white
# with the strip's brightness as alpha; the core keeps only the brightest parts. Ends are crossfaded so it tiles.
# name: (box on the sheet, output width along the beam, output height across it, core threshold 0..255)
BEAMS = {
    "beam_entanglement": ((700, 428, 980, 490), 256, 64, 170),  # B1: braided, filamented
    "beam_consumption": ((700, 494, 980, 558), 256, 64, 200),   # B2: flowing, directional
}
BEAM_OVERLAP = 0.25   # fraction of the strip crossfaded to make it tile


def tileable(im, overlap):
    """Crossfades the strip's right end into its left so it repeats seamlessly; returns the shorter strip."""
    w, h = im.size
    o = int(w * overlap)
    out = im.crop((0, 0, w - o, h)).convert("RGBA")
    left, right = im.load(), im.load()
    px = out.load()
    for x in range(o):
        k = x / o
        for y in range(h):
            a, b = left[x, y], right[w - o + x, y]
            px[x, y] = tuple(round(a[i] * k + b[i] * (1 - k)) for i in range(4))
    return out


def cut_beams(sheet):
    for name, (box, width, height, threshold) in BEAMS.items():
        strip = sheet.crop(box)
        lum = strip.convert("L")
        fringe = Image.new("RGBA", strip.size)
        core = Image.new("RGBA", strip.size)
        lp, fp, cp = lum.load(), fringe.load(), core.load()
        for y in range(strip.height):
            for x in range(strip.width):
                v = lp[x, y]
                fp[x, y] = (255, 255, 255, max(0, min(255, (v - 8) * 255 // 200)))
                c = max(0, (v - threshold) * 255 // max(1, 255 - threshold))
                cp[x, y] = (255, 255, 255, c)
        for part, im in (("fringe", fringe), ("core", core)):
            im = tileable(im, BEAM_OVERLAP).resize((width, height), Image.LANCZOS)
            im.save(os.path.join(OUT, f"{name}_{part}.png"))
        print(name, (width, height))


def cut_nodes(sheet):
    for name, box in NODES.items():
        im = centred_on_core(matte(sheet.crop(box)))
        size = max(8, round(im.width * NODE_SCALE))
        im = im.resize((size, size), Image.LANCZOS)
        im.save(os.path.join(OUT, name + ".png"))
        print(name, im.size)


def ripple_ring(size=256):
    """A clean wavefront for the Implosion Mortar's ripple: a sharp bright crest at the edge with a soft band
    trailing inside it, like a pressure wave. White, tinted in game; perfectly round."""
    import math
    im = Image.new("RGBA", (size, size))
    px = im.load()
    c = (size - 1) / 2
    for y in range(size):
        for x in range(size):
            r = math.hypot(x - c, y - c) / c
            crest = math.exp(-((r - 0.93) / 0.018) ** 2)
            trail = 0.35 * math.exp(-((r - 0.84) / 0.06) ** 2) if r < 0.93 else 0.0
            a = min(1.0, crest + trail)
            if a > 0.004:
                px[x, y] = (255, 255, 255, int(255 * a))
    return im


# Severed versions: the same sprites in the Severed green (110, 255, 150), the hue about 144 degrees on from the
# sheet's crimson. Saturated (red) pixels turn green; the dark carapace stays as it is. White sprites that are
# tinted in game (beam textures, ripple, node glow) need no copy.
SEVERED_HUE = 144
WHITE = {"node.png", "ripple_ring.png"}


def severed_copies():
    n = 0
    for name in sorted(os.listdir(OUT)):
        if not name.endswith(".png") or name.endswith("_sev.png") or name in WHITE or name.startswith("beam_"):
            continue
        im = shift_hue(Image.open(os.path.join(OUT, name)).convert("RGBA"), SEVERED_HUE)
        im.save(os.path.join(OUT, name[:-4] + "_sev.png"))
        n += 1
    print("severed copies", n)


def broken_icon(size=128):
    """Cargo icon for a broken experimental weapon (conv_broken_weapon): the sheet's bolt snapped into three offset
    pieces over a dark plate with a dim crimson glow. The game draws the actual weapon's turret over it."""
    import math
    bolt = Image.open(os.path.join(OUT, "bolt.png")).convert("RGBA")
    bolt = bolt.resize((round(bolt.width * size * 0.62 / bolt.height), round(size * 0.62)), Image.LANCZOS)
    bolt = bolt.rotate(-35, resample=Image.BICUBIC, expand=True)
    out = Image.new("RGBA", (size, size))
    px = out.load()
    c = (size - 1) / 2
    for y in range(size):          # a dark plate, faintly lit from the centre
        for x in range(size):
            d = math.hypot(x - c, y - c) / c
            if d < 0.92:
                glow = max(0.0, 1 - d) ** 2
                px[x, y] = (int(28 + 60 * glow), int(16 + 6 * glow), int(20 + 8 * glow), int(235 * min(1.0, (0.92 - d) * 12)))
    w, h = bolt.size
    cuts = [0, int(h * 0.38), int(h * 0.64), h]
    shifts = [(-5, -4), (2, 1), (7, 6)]
    for (top, bottom), (dx, dy) in zip(zip(cuts, cuts[1:]), shifts):
        piece = bolt.crop((0, top, w, bottom))
        out.alpha_composite(piece, ((size - w) // 2 + dx, (size - h) // 2 + top + dy))
    return out


def node_glow(size=32):
    """A soft round glow for lattice nodes and dormant spores, tinted in game."""
    im = Image.new("RGBA", (size, size))
    px = im.load()
    c = (size - 1) / 2
    for y in range(size):
        for x in range(size):
            d = ((x - c) ** 2 + (y - c) ** 2) ** 0.5 / c
            if d < 1:
                a = (1 - d) ** 1.8
                core = max(0.0, 1 - d * 3)
                v = int(255 * min(1.0, 0.7 + core))
                px[x, y] = (v, v, v, int(255 * a))
    return im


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
    for name, cut in CUTS.items():
        box, angle, height, hue = cut[:4]
        opacity = cut[4] if len(cut) > 4 else 1.0
        im = unblack(sheet.crop(box)).rotate(angle, resample=Image.BICUBIC, expand=True)
        im = im.crop(im.getchannel("A").point(lambda v: 255 if v > 12 else 0).getbbox())
        w = max(2, round(im.width * height / im.height))
        w += w % 2
        im = shift_hue(im.resize((w, height), Image.LANCZOS), hue)
        if opacity < 1.0:  # translucent, and lightened so it reads as a ghost of the shot rather than a dimmer one
            px = im.load()
            for y in range(im.height):
                for x in range(im.width):
                    r, g, b, a = px[x, y]
                    if a:
                        px[x, y] = (min(255, r + (255 - r) // 3), min(255, g + (255 - g) // 3),
                                    min(255, b + (255 - b) // 3), int(a * opacity))
        im.save(os.path.join(OUT, name + ".png"))
        print(name, im.size)
    node_glow().save(os.path.join(OUT, "node.png"))
    ripple_ring().save(os.path.join(OUT, "ripple_ring.png"))
    cut_nodes(Image.open(SHEET).convert("RGB"))
    cut_rings(Image.open(SHEET).convert("RGB"))
    cut_swarm(Image.open(SHEET).convert("RGB"))
    cut_beams(Image.open(SHEET).convert("RGB"))
    severed_copies()
    broken_icon().save(os.path.join(ROOT, "graphics/icons/cargo/conv_broken_weapon.png"))


if __name__ == "__main__":
    main()
