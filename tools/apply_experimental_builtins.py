#!/usr/bin/env python3
"""
Applies the experimental-weapon rule (convergence_loadout.with_experimental) and the experimental wings
(experimental_wings: every free bay) to the Bound and Converged stage skins and their variants in place, without regenerating them, so hand edits made after generation are kept.

    python3 tools/apply_experimental_builtins.py <path to vanilla data/hulls>

For each conv_<hull>_bound / _converged skin: its Convergence built-ins (conv_*, not vanilla built-ins) are
grouped and swapped as with_experimental decides; every variant on that skin has the same slots updated in its
weapon groups. Taken skins, Severed hulls and the experimental test skins are left alone. Running it again
changes nothing.
"""
import glob
import json
import os
import re
import sys

sys.path.insert(0, os.path.dirname(__file__))
import loosejson  # noqa: E402
from convergence_loadout import effective, experimental_wings, load_vanilla, vanilla_wings, with_experimental  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def save(path, data):
    """Writes data as the generators do, keeping whether the file ended in a newline."""
    with open(path) as f:
        newline = f.read().endswith("\n")
    with open(path, "w") as f:
        json.dump(data, f, indent="\t")
        if newline:
            f.write("\n")


def main():
    v_ships, v_skins, v_data = load_vanilla(sys.argv[1])
    changed_skins, changed_variants = {}, 0
    for path in sorted(glob.glob(os.path.join(ROOT, "data/hulls/skins/conv_*.skin"))):
        skin = loosejson.load(path)
        sid = skin["skinHullId"]
        m = re.match(r"^conv_(.+)_(bound|converged)$", sid)
        if not m or sid.startswith("conv_exp_"):
            continue
        hid = m.group(1)
        if hid not in v_ships and hid not in v_skins:
            print("no vanilla hull for", sid)
            continue
        spec = effective(hid, v_ships, v_skins, v_data)
        sizes = {k: s.get("size") for k, s in spec["slots"].items()}
        built = skin.get("builtInWeapons", {})
        conv = {k: w for k, w in built.items() if w.startswith("conv_")}
        new = with_experimental(hid, conv, sizes)
        # wings: every bay gets an experimental wing; vanilla built-in wings (drones) are removed
        wings = experimental_wings(hid, spec["bays"])
        removed = sorted(set(skin.get("removeBuiltInWings", [])) | set(vanilla_wings(spec))) if wings else \
            skin.get("removeBuiltInWings", [])
        if new == conv and wings == skin.get("builtInWings", []) and removed == skin.get("removeBuiltInWings", []):
            continue
        built.update(new)
        if built:
            skin["builtInWeapons"] = built
        if wings:
            skin["builtInWings"] = wings
        if removed:
            skin["removeBuiltInWings"] = removed
        save(path, skin)
        changed_skins[sid] = {"weapons": {k: w for k, w in new.items() if conv[k] != w}, "wings": bool(wings)}
    for path in sorted(glob.glob(os.path.join(ROOT, "data/variants/**/*.variant"), recursive=True)):
        v = loosejson.load(path)
        if v.get("variantId", "").startswith("conv_exp_"):
            continue  # the experimental test missions' ships are fitted by hand
        change = changed_skins.get(v.get("hullId"))
        if not change:
            continue
        swaps = change["weapons"]
        for g in v.get("weaponGroups", []):
            for slot in list(g.get("weapons", {})):
                if slot in swaps:
                    g["weapons"][slot] = swaps[slot]
        if change["wings"]:
            v["wings"] = []  # the bays are built in now
        save(path, v)
        changed_variants += 1
    print(f"{len(changed_skins)} stage skins and {changed_variants} variants given experimental weapons and wings")


if __name__ == "__main__":
    main()
