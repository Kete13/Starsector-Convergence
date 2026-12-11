#!/usr/bin/env python3
"""
A goal variant for every Severed hull, so the refit screen offers it as a quick refit (autofit) option.

    python3 tools/make_severed_variants.py

For each row of data/config/convergence/stage_hulls.csv with a hybrid (Severed) hull, writes
data/variants/convergence/<hybrid>_Standard.variant: the vanilla loadout of the base hull (the ordinary-weapon
loadout that impostors wear, conv_disguise_<base>.variant) on the Severed hull, which has the same mounts. Severed
hulls have no Convergence weapons, so the loadout is all vanilla weapons, wings and hullmods.
"""
import csv
import json
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
import loosejson  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
VARIANTS = os.path.join(ROOT, "data/variants/convergence")


def main():
    rows = list(csv.DictReader(open(os.path.join(ROOT, "data/config/convergence/stage_hulls.csv"))))
    made, missing = 0, []
    for r in rows:
        hybrid, base = r["hybrid"].strip(), r["base_hull_id"].strip()
        if not hybrid:
            continue
        template = os.path.join(VARIANTS, f"conv_disguise_{base}.variant")
        if not os.path.exists(template):
            missing.append(base)
            continue
        v = loosejson.load(template)
        v["variantId"] = f"{hybrid}_Standard"
        v["hullId"] = hybrid
        v["displayName"] = "Standard"
        v["goalVariant"] = True
        v["permaMods"] = []
        v["sMods"] = []
        with open(os.path.join(VARIANTS, v["variantId"] + ".variant"), "w") as f:
            json.dump(v, f, indent="\t")
            f.write("\n")
        made += 1
    print(f"{made} Severed variants" + (f"; no template for {missing}" if missing else ""))


if __name__ == "__main__":
    main()
