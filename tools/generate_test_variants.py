#!/usr/bin/env python3
"""
TEMPORARY test loadouts.

    python3 tools/generate_test_variants.py <path to vanilla data/hulls>

Writes data/variants/convergence/:
  <stage hull>_test.variant   for every stage hull in stage_hulls.csv
  conv_test_<hull>.variant    for each vanilla hull in PLAYER_HULLS (the test mission's player fleet)
  conv_disguise_<hull>.variant the original vanilla hull, loaded like its Taken stage,
                              that impostor fleets show until they are revealed

Every weapon slot gets a weapon of the right type and size, carrier bays get
Talons, and leftover ordnance goes into hullmods and flux vents. Taken stage hulls
and the player's ships use vanilla weapons. Bound and Converged stage hulls have
their Convergence weapons built in (convergence_loadout.py); their variants only
group them, so all their OP goes to hullmods and vents. Weapon OP costs come from
data/weapons/weapon_data.csv (the same as vanilla). Hullmod costs are estimates,
so the fit leaves a margin. Replace with designed variants later.
"""
import csv
import glob
import json
import os
import sys
import zlib

sys.path.insert(0, os.path.dirname(__file__))
import loosejson  # noqa: E402
from convergence_loadout import (MISSILES, MIXED, SKIP_TYPES, WEAPONS, convergence_weapons,  # noqa: E402
                                 effective, load_vanilla, pick)

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "data/variants/convergence")

def load_op():
    """OP cost per vanilla weapon id, from the Convergence copies of the vanilla stats."""
    with open(os.path.join(ROOT, "data/weapons/weapon_data.csv"), encoding="utf-8") as f:
        return {r["id"][len("conv_"):]: int(float(r["OPs"])) for r in csv.DictReader(f) if r["id"].startswith("conv_")}


OP = None
MAX_VENTS = {"FRIGATE": 10, "DESTROYER": 20, "CRUISER": 30, "CAPITAL_SHIP": 50}
WING = "talon_wing"
# vanilla hullmods added while budget allows, with estimated (generous) OP costs per hull size
HULLMODS = [
    ("reinforcedhull", {"FRIGATE": 6, "DESTROYER": 12, "CRUISER": 18, "CAPITAL_SHIP": 30}),
    ("heavyarmor", {"CRUISER": 20, "CAPITAL_SHIP": 35}),
]
OP_MARGIN = 0.9  # use at most 90% of the hull's OP on weapons + vents

PLAYER_HULLS = ["onslaught", "eagle", "aurora", "falcon", "enforcer", "hammerhead", "medusa", "sunder", "wolf", "lasher",
                "conquest", "dominator", "apogee", "champion"]


def build_variant(variant_id, hull_id, spec, display, convergence, pick_key):
    budget = int(spec["op"] * OP_MARGIN)
    order = {"LARGE": 0, "MEDIUM": 1, "SMALL": 2}
    fits = {}
    if convergence:
        # Bound and Converged: every weapon is built into the hull (no OP cost);
        # the variant only lists them in its weapon groups
        fits = convergence_weapons(pick_key, spec)
    for sid, s in [] if convergence else sorted(spec["slots"].items(), key=lambda kv: (order.get(kv[1].get("size"), 3), kv[0])):
        t = s.get("type")
        if t in SKIP_TYPES or sid in spec["builtin"] or s.get("mount") == "HIDDEN":
            continue
        fam = MIXED.get(t, t)
        opts = WEAPONS.get((fam, s.get("size")))
        if not opts:
            continue
        wid = pick(opts, f"{pick_key}/{fam}/{s.get('size')}")
        if OP[wid] > budget:
            wid = min(opts, key=lambda w: OP[w])
        if not wid:
            continue
        # fall back to a cheaper weapon one size down if the big one doesn't fit
        if OP[wid] > budget and s.get("size") != "SMALL":
            down = "MEDIUM" if s.get("size") == "LARGE" else "SMALL"
            wid = min(WEAPONS[(fam, down)], key=lambda w: OP[w])
        if OP[wid] > budget:
            continue
        fits[sid] = ("conv_" + wid) if convergence else wid
        budget -= OP[wid]
    mods = []
    for mod, costs in HULLMODS:
        c = costs.get(spec["size"])
        if c is not None and c <= budget:
            mods.append(mod)
            budget -= c
    vents = min(MAX_VENTS.get(spec["size"], 10), max(0, budget))
    groups = {}
    for sid, w in fits.items():
        groups.setdefault(w, {})[sid] = w
    weapon_groups = [{"autofire": True, "mode": "ALTERNATING" if w.replace("conv_", "") in MISSILES else "LINKED",
                      "weapons": g} for w, g in groups.items()]
    # Bound and Converged carriers have every free bay built in with an experimental wing (stage skins)
    free_bays = 0 if convergence else max(0, spec["bays"] - len(spec["wings_builtin"]))
    return {
        "variantId": variant_id,
        "hullId": hull_id,
        "displayName": display,
        "fluxCapacitors": 0,
        "fluxVents": vents,
        "hullMods": mods,
        "permaMods": [],
        "sMods": [],
        "wings": [WING] * free_bays,
        "weaponGroups": weapon_groups,
        "goalVariant": False,
        "quality": 0,
    }


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    ships, skins, data = load_vanilla(sys.argv[1])
    os.makedirs(OUT, exist_ok=True)
    for old in glob.glob(os.path.join(OUT, "*.variant")):
        os.remove(old)
    n, skipped = 0, []
    with open(os.path.join(ROOT, "data/config/convergence/stage_hulls.csv")) as f:
        rows = list(csv.DictReader(f))
    global OP
    OP = load_op()
    jobs = [(r[st], r["base_hull_id"], f"{r[st]}_test", "Convergence Test", st != "taken")
            for r in rows for st in ("taken", "bound", "converged")]
    jobs += [(h, h, f"conv_test_{h}", "Test", False) for h in PLAYER_HULLS]
    # disguises for impostor fleets: the original vanilla hull with the same
    # (vanilla) loadout as its Taken stage, swapped for the stage hull on reveal
    jobs += [(r["base_hull_id"], r["base_hull_id"], f"conv_disguise_{r['base_hull_id']}", "Unknown", False) for r in rows]
    for hull_id, vanilla_id, vid, display, convergence in jobs:
        spec = effective(vanilla_id, ships, skins, data)
        if spec["has_modules"]:
            skipped.append(hull_id)
            continue
        # same picks for all three stages of a hull, so Taken -> Bound swaps like for like
        v = build_variant(vid, hull_id, spec, display, convergence, vanilla_id)
        with open(os.path.join(OUT, vid + ".variant"), "w") as f:
            json.dump(v, f, indent="\t")
            f.write("\n")
        n += 1
    print(f"wrote {n} variants; skipped (station modules): {skipped}")


if __name__ == "__main__":
    main()
