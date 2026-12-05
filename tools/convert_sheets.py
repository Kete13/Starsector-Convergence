#!/usr/bin/env python3
"""
Convert the approved progression sheets into stage sprites.

    python3 tools/convert_sheets.py            # all sheets
    python3 tools/convert_sheets.py paragon    # sheets whose name contains "paragon"

For each sheet in assets/concepts/approved-ships/:
  1. find the four ships (clean, taken, bound, converged), left to right;
  2. pair the sheet with its vanilla sprite (tools/sheet_sprites.csv);
  3. fit each stage onto the vanilla sprite's frame (scale, slight stretch, offset);
  4. write graphics/ships/convergence/<sprite>/<stage>.png using the vanilla
     sprite's alpha channel unchanged, so outline, collision, weapon and engine
     positions are identical to the original hull.

Writes tools/convert_report.csv with fit quality per stage.
"""
import csv
import json
import os
import shutil
import sys
from multiprocessing import Pool

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
from sheetlib import redden, cell_mask, find_cells, fit, load_rgb, load_sprite, render  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SHEETS = os.path.join(ROOT, "assets/concepts/approved-ships")
SOURCES = os.path.join(ROOT, "assets/source/ships")
OUT = os.path.join(ROOT, "graphics/ships/convergence")
MAP = os.path.join(ROOT, "tools/sheet_sprites.csv")
REPORT = os.path.join(ROOT, "tools/convert_report.csv")
STAGE_NAMES = ["taken", "bound", "converged"]


def sprite_key(rel):
    """assets/source/ships relative path -> output folder name, e.g. hound/hound_pirates.png -> hound_pirates."""
    return os.path.splitext(os.path.basename(rel))[0]


def convert(row):
    sheet, rel = row["sheet"], row["source_sprite"]
    img = load_rgb(os.path.join(SHEETS, sheet))
    boxes, _ = find_cells(img)
    sprite = load_sprite(os.path.join(SOURCES, rel))
    va = sprite[..., 3] > 127
    key = sprite_key(rel)
    os.makedirs(os.path.join(OUT, key), exist_ok=True)
    results = []
    for i, stage in enumerate(STAGE_NAMES, start=1):
        crop, fg = cell_mask(img, boxes[i])
        params = fit(fg, va)
        out, stats = render(crop, fg, sprite, params)
        assert np.array_equal(out[..., 3], sprite[..., 3])
        if stage == "converged":
            out = redden(out)  # reads orange at game scale otherwise
        path = os.path.join(OUT, key, f"{stage}.png")
        Image.fromarray(out, "RGBA").save(path, optimize=True)
        results.append(dict(sheet=sheet, source_sprite=rel, stage=stage,
                            output=os.path.relpath(path, ROOT), **stats))
    copy_companions(rel, key)
    return results


# Layers the game finds by adding a suffix to the sprite's file name
# (phase cloak glows). They share the sprite's frame, so the vanilla files
# line up with the stage sprites unchanged.
COMPANION_SUFFIXES = ["_glow1", "_glow2"]


def copy_companions(rel, key):
    base = os.path.splitext(os.path.join(SOURCES, rel))[0]
    copied = []
    for suffix in COMPANION_SUFFIXES:
        src = base + suffix + ".png"
        if not os.path.exists(src):
            continue
        for stage in STAGE_NAMES:
            dst = os.path.join(OUT, key, f"{stage}{suffix}.png")
            shutil.copyfile(src, dst)
            copied.append(dst)
    return copied


def main():
    flt = sys.argv[1] if len(sys.argv) > 1 else ""
    with open(MAP) as f:
        rows = [r for r in csv.DictReader(f) if flt in r["sheet"]]
    with Pool() as pool:
        allres = [r for res in pool.map(convert, rows) for r in res]
    fields = ["sheet", "source_sprite", "stage", "output", "iou", "clipped_pct", "fill_pct", "fill_px"]
    write_header = not flt or not os.path.exists(REPORT)
    if flt and os.path.exists(REPORT):  # merge with existing report
        with open(REPORT) as f:
            keep = [r for r in csv.DictReader(f) if flt not in r["sheet"]]
        allres = keep + allres
    allres.sort(key=lambda r: (r["sheet"], STAGE_NAMES.index(r["stage"])))
    with open(REPORT, "w", newline="") as f:
        w = csv.DictWriter(f, fieldnames=fields)
        w.writeheader()
        w.writerows(allres)
    print(f"converted {len(rows)} sheet(s), {len(allres)} sprites in report")


if __name__ == "__main__":
    main()
