#!/usr/bin/env python3
"""
Convert the approved hybrid (Academy-rebuilt) concept art into game sprites.

    python3 tools/convert_hybrids.py

For every Severed hull (data/hulls/skins/conv_*_hybrid.skin) whose base hull, or
the skin itself, has approved art in assets/concepts/rehabilitated-ships: cut the ship out of the concept by its
alpha channel, fit it onto the vanilla sprite's frame (scale, slight stretch,
offset) and write graphics/ships/convergence/<sprite>/hybrid.png with the
vanilla alpha unchanged, so collision, weapon and engine positions match the
original hull. Re-run tools/generate_stage_hulls.py afterwards so the hybrid
skins point at the new sprites.
"""
import csv
import glob
import os
import shutil
import sys

import numpy as np
from PIL import Image
from scipy import ndimage

sys.path.insert(0, os.path.dirname(__file__))
from sheetlib import fit, load_sprite, render  # noqa: E402
import loosejson  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CONCEPTS = os.path.join(ROOT, "assets/concepts/rehabilitated-ships")
SOURCES = os.path.join(ROOT, "assets/source/ships")
OUT = os.path.join(ROOT, "graphics/ships/convergence")
REPORT = os.path.join(ROOT, "tools/hybrid_report.csv")
SUFFIX = "-dark-steel-green-A.png"
# concept name -> hull id where they differ
ALIASES = {}
# below this outline match the design doesn't fit the variant's frame (a structurally different skin)
MIN_IOU = 0.83


def cutout(path):
    a = np.asarray(Image.open(path).convert("RGBA"))
    fg = a[..., 3] > 127
    lab, k = ndimage.label(fg)
    if k > 1:  # keep the ship, drop stray specks
        sizes = ndimage.sum(fg, lab, range(1, k + 1))
        fg = np.isin(lab, 1 + np.nonzero(sizes > 0.01 * sizes.max())[0])
    ys, xs = np.nonzero(fg)
    y0, y1, x0, x1 = ys.min(), ys.max() + 1, xs.min(), xs.max() + 1
    return a[y0:y1, x0:x1, :3], fg[y0:y1, x0:x1]


def source_sprites():
    """sprite key (file name without .png) -> path under assets/source/ships"""
    out = {}
    for path in glob.glob(os.path.join(SOURCES, "**", "*.png"), recursive=True):
        key = os.path.splitext(os.path.basename(path))[0]
        out.setdefault(key, os.path.relpath(path, SOURCES))
    return out


def jobs():
    """
    (concept file, sprite key) for every Severed hull with art. One design per base
    hull (your scope note): faction variants of a hull get the base design fitted
    onto their own frame. A skin with its own concept (e.g. executor) uses that.
    """
    concepts = {}
    for f in glob.glob(os.path.join(CONCEPTS, "*" + SUFFIX)):
        name = os.path.basename(f)[:-len(SUFFIX)]
        hull = ALIASES.get(name, name)
        if hull.endswith("-mk2"):  # atlas-mk2 -> atlas2, mudskipper-mk2 -> mudskipper2
            hull = hull[:-len("-mk2")] + "2"
        concepts[hull] = os.path.basename(f)
    out = []
    for f in sorted(glob.glob(os.path.join(ROOT, "data/hulls/skins/conv_*_hybrid.skin"))):
        skin = loosejson.load(f)
        key = skin["spriteName"].split("/")[-2]
        hull = os.path.basename(f)[len("conv_"):-len("_hybrid.skin")]
        base = skin["baseHullId"]
        concept = concepts.get(hull) or concepts.get(key) or concepts.get(base)
        if not concept:
            # faction "Mk" versions without their own design (buffalo2, colossus3): the family's design
            concept = concepts.get(base.rstrip("0123456789"))
        if concept:
            out.append((concept, key, hull))
    return out


def main():
    sources = source_sprites()
    report = []
    for concept, key, hull in jobs():
        if key not in sources:
            print(f"{hull:24s} no source sprite for {key}; skipped")
            continue
        crop, fg = cutout(os.path.join(CONCEPTS, concept))
        sprite = load_sprite(os.path.join(SOURCES, sources[key]))
        params = fit(fg, sprite[..., 3] > 127)
        out, stats = render(crop, fg, sprite, params)
        assert np.array_equal(out[..., 3], sprite[..., 3])
        ok = stats["iou"] >= MIN_IOU
        if ok:
            os.makedirs(os.path.join(OUT, key), exist_ok=True)
            Image.fromarray(out, "RGBA").save(os.path.join(OUT, key, "hybrid.png"), optimize=True)
            base = os.path.splitext(os.path.join(SOURCES, sources[key]))[0]
            for sfx in ("_glow1", "_glow2"):  # phase hulls
                if os.path.exists(base + sfx + ".png"):
                    shutil.copyfile(base + sfx + ".png", os.path.join(OUT, key, f"hybrid{sfx}.png"))
        report.append(dict(hull=hull, sprite=key, concept=concept, used=ok, **stats))
        print(f"{hull:24s} {key:22s} iou={stats['iou']:.3f} fill={stats['fill_pct']}%" + ("" if ok else "  REJECTED (shape differs)"))
    with open(REPORT, "w", newline="") as f:
        w = csv.DictWriter(f, fieldnames=["hull", "sprite", "concept", "used", "iou", "clipped_pct", "fill_pct", "fill_px"])
        w.writeheader()
        w.writerows(report)
    print(f"{sum(r['used'] for r in report)} Severed sprites written, {sum(not r['used'] for r in report)} rejected")


if __name__ == "__main__":
    main()
