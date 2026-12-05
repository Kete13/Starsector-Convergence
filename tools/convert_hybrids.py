#!/usr/bin/env python3
"""
Convert the approved hybrid (Academy-rebuilt) concept art into game sprites.

    python3 tools/convert_hybrids.py

For each row of tools/hybrid_sprites.csv: cut the ship out of the concept by its
alpha channel, fit it onto the vanilla sprite's frame (scale, slight stretch,
offset) and write graphics/ships/convergence/<sprite>/hybrid.png with the
vanilla alpha unchanged, so collision, weapon and engine positions match the
original hull. Re-run tools/generate_stage_hulls.py afterwards so the hybrid
skins point at the new sprites.
"""
import csv
import os
import shutil
import sys

import numpy as np
from PIL import Image
from scipy import ndimage

sys.path.insert(0, os.path.dirname(__file__))
from sheetlib import fit, load_sprite, render  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CONCEPTS = os.path.join(ROOT, "assets/concepts/rehabilitated-ships")
SOURCES = os.path.join(ROOT, "assets/source/ships")
OUT = os.path.join(ROOT, "graphics/ships/convergence")
MAP = os.path.join(ROOT, "tools/hybrid_sprites.csv")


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


def main():
    with open(MAP) as f:
        rows = list(csv.DictReader(f))
    for r in rows:
        crop, fg = cutout(os.path.join(CONCEPTS, r["concept"]))
        sprite = load_sprite(os.path.join(SOURCES, r["source_sprite"]))
        params = fit(fg, sprite[..., 3] > 127)
        out, stats = render(crop, fg, sprite, params)
        assert np.array_equal(out[..., 3], sprite[..., 3])
        key = os.path.splitext(os.path.basename(r["source_sprite"]))[0]
        os.makedirs(os.path.join(OUT, key), exist_ok=True)
        Image.fromarray(out, "RGBA").save(os.path.join(OUT, key, "hybrid.png"), optimize=True)
        base = os.path.splitext(os.path.join(SOURCES, r["source_sprite"]))[0]
        for sfx in ("_glow1", "_glow2"):  # phase hulls
            if os.path.exists(base + sfx + ".png"):
                shutil.copyfile(base + sfx + ".png", os.path.join(OUT, key, f"hybrid{sfx}.png"))
        print(f"{key:22s} iou={stats['iou']:.3f} fill={stats['fill_pct']}% clipped={stats['clipped_pct']}%")


if __name__ == "__main__":
    main()
