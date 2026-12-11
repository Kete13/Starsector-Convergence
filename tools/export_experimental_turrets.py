#!/usr/bin/env python3
"""
Exports the approved experimental turret designs (assets/concepts/experimental-turrets/converged/<weapon>-<size>.png,
full-resolution masters) to game size, and the approved broken-weapon icons (assets/concepts/broken-weapons/) to
cargo icons.

    python3 tools/export_experimental_turrets.py

Turrets, into graphics/weapons/convergence/experimental/ (flat, so tools/make_severed_weapons.py maps them to
their _sev copies):
  turret_<weapon>_<size>.png        the design, trimmed, fitted to SIZES, lightly sharpened
  turret_<weapon>_<size>_glow.png   white where the design's red cores are, alpha by how lit they are: drawn
                                    over the turret as it fires, tinted by the weapon's glowColor
  ... and _sev.png copies of both, the red turned Severed green (glows are white, so the same mask serves)
No hardpoint art is drawn for these: the weapons use the turret sprite for hardpoints too.

Broken icons (assets/concepts/broken-weapons/<weapon>-<size>.png and broken-fighters/<wing>.png), into
graphics/icons/cargo/broken/<experimental weapon or wing id>.png (128 px, transparent), registered in
data/config/settings.json under graphics "conv_broken": every experimental weapon and wing gets an entry, those
without approved art pointing at the generic icon (BrokenWeaponItem then draws that with the weapon over it). The
item's own icon in special_items.csv is a transparent blank, since the game always draws it under the plugin's.

Prints each turret's barrel offset (sprite centre to its tip, in pixels) for the .wpn files.
"""
import colorsys
import os
import re
import sys

from PIL import Image, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TURRETS = os.path.join(ROOT, "assets/concepts/experimental-turrets/converged")
BROKEN = os.path.join(ROOT, "assets/concepts/broken-weapons")
BROKEN_FIGHTERS = os.path.join(ROOT, "assets/concepts/broken-fighters")   # <wing>.png -> conv_exp_<wing>_wing
OUT = os.path.join(ROOT, "graphics/weapons/convergence/experimental")
ICONS = os.path.join(ROOT, "graphics/icons/cargo/broken")
# the largest a turret may be on screen, (width, length) by mount size: about the upper range of vanilla's turrets
# (vanilla median / largest, width x length: small 16x18 / 24x29, medium 24x30 / 33x38, large 36x49 / 48x62)
SIZES = {"small": (20, 24), "medium": (30, 36), "large": (44, 58)}
ICON = 128
SEVERED_HUE = 144   # crimson to the Severed green, as the effect sprites
SUFFIX = {"small": "_s", "medium": "", "large": "_l"}


def trim(im):
    return im.crop(im.getchannel("A").point(lambda a: 255 if a > 8 else 0).getbbox())


def fit(im, box):
    k = min(box[0] / im.width, box[1] / im.height)
    out = im.resize((max(1, round(im.width * k)), max(1, round(im.height * k))), Image.LANCZOS)
    # sharpen only the colour, so the outline doesn't ring
    rgb = out.convert("RGB").filter(ImageFilter.UnsharpMask(radius=0.8, percent=60, threshold=2))
    rgb.putalpha(out.getchannel("A"))
    return rgb


def glow(im):
    """White where the design is lit red, alpha by how lit: red well above green and blue, and bright."""
    px = im.load()
    out = Image.new("RGBA", im.size)
    op = out.load()
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = px[x, y]
            red = max(0, r - max(g, b))            # how much redder than grey
            lit = red * r / 255
            v = max(0, min(255, int((lit - 40) * 255 / 140)))
            op[x, y] = (255, 236, 232, v * a // 255)
    return out


def drained(im):
    """Lifeless cold steel: fully desaturated, slightly cool, the lit red cores turned dark."""
    px = im.load()
    out = Image.new("RGBA", im.size)
    op = out.load()
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = px[x, y]
            red = max(0, r - max(g, b)) / 255          # how lit it was
            lum = 0.3 * r + 0.59 * g + 0.11 * b
            lum = min(255, lum * 1.18) * (1 - 0.75 * red)   # a touch brighter, as the approved icons; cores go dark
            op[x, y] = (int(lum * 0.96), int(lum * 0.98), int(min(255, lum * 1.04)), a)
    return out


def shift_hue(im, degrees):
    im = im.copy()
    px = im.load()
    d = degrees / 360.0
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = px[x, y]
            if a:
                h, l, s = colorsys.rgb_to_hls(r / 255, g / 255, b / 255)
                r2, g2, b2 = colorsys.hls_to_rgb((h + d) % 1.0, l, s)
                px[x, y] = (round(r2 * 255), round(g2 * 255), round(b2 * 255), a)
    return im


def tip_offset(im):
    """Pixels from the sprite's centre forward (up) to the first solid row: where shots leave the barrel."""
    a = im.getchannel("A")
    for y in range(im.height):
        if any(a.getpixel((x, y)) > 128 for x in range(im.width)):
            return round(im.height / 2 - y - 1, 1)
    return 0


GENERIC = "graphics/icons/cargo/conv_broken_weapon.png"
WEAPONS = os.path.join(ROOT, "data/weapons")


def set_barrel(wid, tip):
    """Puts the barrel tip into the weapon's single turret and hardpoint offset (shots leave from there)."""
    path = os.path.join(WEAPONS, wid + ".wpn")
    if not os.path.exists(path):
        return
    t = round(tip)
    s = open(path).read()
    for key in ("turretOffsets", "hardpointOffsets"):
        s = re.sub(r'"%s":\[\s*-?[\d.]+\s*,\s*-?[\d.]+\s*\]' % key, '"%s":[%d, 0]' % (key, t), s)
    open(path, "w").write(s)


def register():
    """settings.json graphics.conv_broken: every experimental weapon and wing, to its icon or the generic one."""
    import csv
    import json
    import re
    ids = []
    with open(os.path.join(ROOT, "data/weapons/weapon_data.csv"), newline="") as f:
        for r in csv.reader(f):
            if len(r) > 1 and r[1].startswith("conv_exp_") and not r[1].startswith("conv_exp_f_") \
                    and r[1] not in ("conv_exp_echo_ghost", "conv_exp_swarm_wake"):
                ids.append(r[1])
    with open(os.path.join(ROOT, "data/hulls/wing_data.csv"), newline="") as f:
        ids += [r[0] for r in csv.reader(f) if r and r[0].startswith("conv_exp_")]
    entries = {"generic": GENERIC}
    for i in sorted(ids):
        icon = f"graphics/icons/cargo/broken/{i}.png"
        entries[i] = icon if os.path.exists(os.path.join(ROOT, icon)) else GENERIC
    path = os.path.join(ROOT, "data/config/settings.json")
    text = open(path).read()
    block = '\t\t"conv_broken": ' + json.dumps(entries, indent=None).replace(", ", ",\n\t\t\t").replace("{", "{\n\t\t\t", 1)[:-1] + "\n\t\t},\n"
    if '"conv_broken"' in text:
        text = re.sub(r'\t\t"conv_broken": \{[^}]*\},\n', lambda m: block, text, count=1)
    else:
        text = text.replace('"graphics": {\n', '"graphics": {\n' + block, 1)
    with open(path, "w") as f:
        f.write(text)
    print(f"registered {len(ids)} broken icons ({sum(1 for v in entries.values() if v != GENERIC)} with their own art)")


def weapon_id(name):
    weapon, size = name.rsplit("-", 1)
    return "conv_exp_" + weapon + SUFFIX[size]


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(ICONS, exist_ok=True)
    offsets = {}
    for f in sorted(os.listdir(TURRETS)):
        if not f.endswith(".png"):
            continue
        name = f[:-4]
        weapon, size = name.rsplit("-", 1)
        im = fit(trim(Image.open(os.path.join(TURRETS, f)).convert("RGBA")), SIZES[size])
        base = os.path.join(OUT, f"turret_{weapon}_{size}")
        g = glow(im)
        im.save(base + ".png")
        g.save(base + "_glow.png")
        shift_hue(im, SEVERED_HUE).save(base + "_sev.png")
        g.save(base + "_glow_sev.png")
        offsets[weapon_id(name)] = (f"turret_{weapon}_{size}", im.size, tip_offset(im))
        set_barrel(weapon_id(name), tip_offset(im))
    masters = [(os.path.join(BROKEN, f), weapon_id(f[:-4])) for f in sorted(os.listdir(BROKEN)) if f.endswith(".png")]
    if os.path.isdir(BROKEN_FIGHTERS):
        masters += [(os.path.join(BROKEN_FIGHTERS, f), f"conv_exp_{f[:-4]}_wing")
                    for f in sorted(os.listdir(BROKEN_FIGHTERS)) if f.endswith(".png")]
    for path, item in masters:
        im = trim(Image.open(path).convert("RGBA"))
        k = ICON * 0.94 / max(im.size)
        im = im.resize((round(im.width * k), round(im.height * k)), Image.LANCZOS)
        sq = Image.new("RGBA", (ICON, ICON))
        sq.alpha_composite(im, ((ICON - im.width) // 2, (ICON - im.height) // 2))
        sq.save(os.path.join(ICONS, item + ".png"))
    # interim broken icons for weapons with a turret design but no approved broken art yet: the turret drained to
    # grey with dark cores, in the approved style's colouring (without its torn machinery); replaced by real art
    # dropped into assets/concepts/broken-weapons/
    have = {weapon_id(f[:-4]) for f in os.listdir(BROKEN) if f.endswith(".png")}
    interim = []
    for f in sorted(os.listdir(TURRETS)):
        if not f.endswith(".png") or weapon_id(f[:-4]) in have:
            continue
        im = trim(Image.open(os.path.join(TURRETS, f)).convert("RGBA"))
        im = drained(im)
        k = ICON * 0.86 / max(im.size)
        im = im.resize((round(im.width * k), round(im.height * k)), Image.LANCZOS)
        sq = Image.new("RGBA", (ICON, ICON))
        sq.alpha_composite(im, ((ICON - im.width) // 2, (ICON - im.height) // 2))
        sq.save(os.path.join(ICONS, weapon_id(f[:-4]) + ".png"))
        interim.append(weapon_id(f[:-4]))
    print("interim broken icons (no approved art yet):", ", ".join(interim) or "none")
    register()
    blank = Image.new("RGBA", (ICON, ICON))
    blank.save(os.path.join(ROOT, "graphics/icons/cargo/conv_broken_blank.png"))
    for wid, (sprite, size, tip) in sorted(offsets.items()):
        print(f"{wid:26} {sprite:30} {size[0]:3}x{size[1]:<3} barrel tip {tip}")
    print(f"{len(offsets)} turrets, {len(masters)} broken icons from approved art")


if __name__ == "__main__":
    sys.exit(main())
