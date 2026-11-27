#!/usr/bin/env python3
"""
Convert the approved weapon sheets (Converged column) into weapon sprites.

    python3 tools/convert_weapons.py <vanilla data/weapons> <vanilla graphics root> [filter]

<vanilla graphics root> is the folder that contains graphics/weapons/...

For each row of tools/weapon_sheets.csv, and for both the turret and the hardpoint:
  - the Converged weapon is cut from the sheet (tools/weaponlib.py);
  - it is fitted onto the union of the vanilla base, recoiling barrel ("gun") and
    under layers, then split back into those layers, each keeping its vanilla
    alpha channel, so frame size, pivot, barrel and muzzle positions are unchanged;
  - glow layers are the vanilla glow recoloured to Convergence red;
  - animated weapons (Assault Chaingun) get one frame per vanilla frame, with the
    spinning part shaded from the matching vanilla frame.

Output: graphics/weapons/convergence/<weapon id>/<turret|hardpoint>[_gun|_glow|_under][NN].png
Report: tools/convert_weapons_report.csv
"""
import csv
import json
import os
import sys

import numpy as np
from PIL import Image
from scipy import ndimage

sys.path.insert(0, os.path.dirname(__file__))
import loosejson  # noqa: E402
from sheetlib import fit, load_rgb, place, resize_mask  # noqa: E402
from weaponlib import converged_weapon  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SHEETS = os.path.join(ROOT, "assets/concepts/approved-weapons")
OUT = os.path.join(ROOT, "graphics/weapons/convergence")
GLOW_RED = np.array([255, 72, 56], float)


def rgba(path):
    return np.asarray(Image.open(path).convert("RGBA"))


def frame_paths(path, n):
    """vanilla sprite path ending in 00 -> the n frame paths."""
    stem, ext = os.path.splitext(path)
    if not n or n <= 1:
        return [path]
    assert stem.endswith("00"), path
    return [f"{stem[:-2]}{i:02d}{ext}" for i in range(n)]


def tone(crop, fg, opts):
    """Levels + midtone lift on the weapon's luminance, keeping its colours.

    opts: {"black": percentile mapped to black, "white": percentile mapped to
    near-white, "gamma": <1 brightens midtones, "strength": 0..1 blend}.
    Used to bring out the silver on weapons whose Converged art is very dark.
    """
    rgb = crop.astype(float)
    lum = rgb @ np.array([0.299, 0.587, 0.114])
    vals = lum[fg]
    lo = np.percentile(vals, opts.get("black", 2))
    hi = np.percentile(vals, opts.get("white", 99.5))
    t = np.clip((lum - lo) / max(1.0, hi - lo), 0, 1) ** opts.get("gamma", 0.8)
    new_lum = t * 245.0
    ratio = (new_lum + 1) / (lum + 1)
    out = np.clip(rgb * ratio[..., None], 0, 255)
    # pull colour towards neutral silver (the sheets' ballistic metal is warm-grey)
    desat = opts.get("desaturate", 0.0)
    if desat:
        grey = out.mean(2, keepdims=True)
        out = out * (1 - desat) + grey * desat
    # local contrast: unsharp mask so ribs and sockets separate at sprite size
    amt = opts.get("local_contrast", 0.0)
    if amt:
        blur = ndimage.gaussian_filter(out, sigma=(6, 6, 0))
        out = np.clip(out + amt * (out - blur), 0, 255)
    k = opts.get("strength", 1.0)
    return rgb * (1 - k) + out * k


def recolour_glow(g):
    """Keep the vanilla glow's shape and intensity; make it Convergence red."""
    rgb = g[..., :3].astype(float)
    lum = rgb.max(2, keepdims=True) / 255.0
    core = np.clip((lum - 0.75) / 0.25, 0, 1)  # brightest parts stay near-white red
    out = GLOW_RED * lum * (1 - core) + np.array([255, 205, 195.0]) * core * lum
    return np.dstack([np.clip(out, 0, 255), g[..., 3]]).astype(np.uint8)


def convert_mount(crop, fg, gfx_root, sprites, mount, frames):
    """Fit the concept to one mount (turret or hardpoint); return {suffix: RGBA} and stats."""
    base_paths = frame_paths(os.path.join(gfx_root, sprites[f"{mount}Sprite"]), frames)
    layers = {"": rgba(base_paths[0])}
    for key, suffix in (("GunSprite", "_gun"), ("UnderSprite", "_under")):
        p = sprites.get(mount + key)
        if p:
            layers[suffix] = rgba(os.path.join(gfx_root, p))
    shape = layers[""].shape
    union = np.zeros(shape[:2], bool)
    for a in layers.values():
        union |= a[..., 3] > 127
    iou, s, a, ox, oy, W, H = params = fit(fg, union)
    big = np.asarray(Image.fromarray(crop.astype(np.uint8)).resize((W, H), Image.LANCZOS))
    rgb = place(big, ox, oy, shape[:2] + (3,))
    cov = place(resize_mask(fg, W, H), ox, oy, shape[:2])

    out = {}
    for suffix, van in layers.items():
        o = np.dstack([rgb, van[..., 3]]).astype(np.uint8)
        gap = (van[..., 3] > 0) & ~cov
        o[gap, :3] = van[gap, :3]   # no concept pixels here: keep the vanilla art
        out[suffix] = o

    if len(base_paths) > 1:
        # animated: shade the moving part of each frame from the matching vanilla frame
        van_frames = [rgba(p) for p in base_paths]
        lums = np.stack([f[..., :3].astype(float).mean(2) for f in van_frames])
        moving = (lums.max(0) - lums.min(0)) > 18
        mean = lums.mean(0) + 1.0
        base = out.pop("")
        for i, vf in enumerate(van_frames):
            o = base.copy()
            k = np.clip(lums[i] / mean, 0.55, 1.5)[..., None]
            o[..., :3] = np.where(moving[..., None], np.clip(o[..., :3] * k, 0, 255), o[..., :3]).astype(np.uint8)
            o[..., 3] = vf[..., 3]
            out[f"{i:02d}"] = o

    glow = sprites.get(mount + "GlowSprite")
    if glow:
        out["_glow"] = recolour_glow(rgba(os.path.join(gfx_root, glow)))

    stats = dict(iou=round(float(iou), 4),
                 clipped_pct=round(100.0 * (cov & ~union).sum() / max(1, cov.sum()), 2),
                 fill_pct=round(100.0 * (union & ~cov).sum() / max(1, union.sum()), 2))
    return out, stats


def main():
    if len(sys.argv) < 3:
        sys.exit(__doc__)
    wpn_dir, gfx_root = sys.argv[1], sys.argv[2]
    flt = sys.argv[3] if len(sys.argv) > 3 else ""
    rects_path = os.path.join(ROOT, "tools/weapon_rects.json")
    rects = json.load(open(rects_path)) if os.path.exists(rects_path) else {}
    tones_path = os.path.join(ROOT, "tools/weapon_tone.json")
    tones = json.load(open(tones_path)) if os.path.exists(tones_path) else {}
    with open(os.path.join(ROOT, "tools/weapon_sheets.csv")) as f:
        rows = [r for r in csv.DictReader(f) if flt in r["sheet"]]
    report = []
    for r in rows:
        wid = r["weapon_id"]
        d = loosejson.load(os.path.join(wpn_dir, wid + ".wpn"))
        sprites = {k: v for k, v in d.items() if k.endswith("Sprite") and v}
        img = load_rgb(os.path.join(SHEETS, r["sheet"] + ".png"))
        crop, fg, _ = converged_weapon(img, rects.get(r["sheet"]))
        if wid in tones:
            crop = tone(crop, fg, tones[wid])
        os.makedirs(os.path.join(OUT, wid), exist_ok=True)
        for mount in ("turret", "hardpoint"):
            layers, stats = convert_mount(crop, fg, gfx_root, sprites, mount, d.get("numFrames"))
            for suffix, im in layers.items():
                Image.fromarray(im, "RGBA").save(os.path.join(OUT, wid, f"{mount}{suffix}.png"), optimize=True)
            report.append(dict(sheet=r["sheet"], weapon_id=wid, mount=mount, layers=" ".join(sorted(layers)) or "base", **stats))
            print(f"{wid:13s} {mount:9s} iou={stats['iou']:.3f} clip={stats['clipped_pct']:5.1f}% fill={stats['fill_pct']:5.1f}%  {sorted(layers)}")
    path = os.path.join(ROOT, "tools/convert_weapons_report.csv")
    keep = []
    if flt and os.path.exists(path):
        with open(path) as f:
            keep = [x for x in csv.DictReader(f) if flt not in x["sheet"]]
    with open(path, "w", newline="") as f:
        w = csv.DictWriter(f, fieldnames=["sheet", "weapon_id", "mount", "layers", "iou", "clipped_pct", "fill_pct"])
        w.writeheader()
        w.writerows(sorted(keep + report, key=lambda x: (x["sheet"], x["mount"])))


if __name__ == "__main__":
    main()
