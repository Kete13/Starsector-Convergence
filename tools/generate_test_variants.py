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
Talons, and leftover ordnance goes into flux vents. Taken stage hulls and the
player's ships use vanilla weapons; Bound and Converged stage hulls use the
Convergence version (conv_<id>) of the same weapon. Weapon OP costs come from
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

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "data/variants/convergence")

# (slot type, size) -> vanilla weapon ids, each with a Convergence version conv_<id>.
# Each hull picks one option per slot type and size (stable per hull), so every
# Convergence weapon appears somewhere in the test fleets.
WEAPONS = {
    ("BALLISTIC", "SMALL"): ["railgun"],
    ("BALLISTIC", "MEDIUM"): ["heavyac", "arbalest", "chaingun", "heavymortar", "flak", "dualflak"],
    ("BALLISTIC", "LARGE"): ["hellbore", "gauss"],
    ("ENERGY", "SMALL"): ["ioncannon", "amblaster"],
    ("ENERGY", "MEDIUM"): ["pulselaser", "heavyblaster", "gravitonbeam"],
    ("ENERGY", "LARGE"): ["autopulse", "plasma", "tachyonlance"],
    ("MISSILE", "SMALL"): ["annihilator"],
    ("MISSILE", "MEDIUM"): ["pilum", "typhoon"],
    ("MISSILE", "LARGE"): ["hurricane", "squall", "cyclone"],
}
MISSILES = {"annihilator", "pilum", "typhoon", "hurricane", "squall", "cyclone"}


# forced picks, so weapons the rotation misses still appear: (vanilla hull, family, size) -> weapon
OVERRIDES = {("paragon", "ENERGY", "LARGE"): "plasma"}


def pick(options, key):
    hull, fam, size = key.split("/")
    if (hull, fam, size) in OVERRIDES:
        return OVERRIDES[(hull, fam, size)]
    return options[zlib.crc32(key.encode()) % len(options)]


def load_op():
    """OP cost per vanilla weapon id, from the Convergence copies of the vanilla stats."""
    with open(os.path.join(ROOT, "data/weapons/weapon_data.csv"), encoding="utf-8") as f:
        return {r["id"][len("conv_"):]: int(float(r["OPs"])) for r in csv.DictReader(f) if r["id"].startswith("conv_")}


OP = None
# mixed slots take the first listed family
MIXED = {"HYBRID": "BALLISTIC", "COMPOSITE": "BALLISTIC", "SYNERGY": "ENERGY", "UNIVERSAL": "BALLISTIC"}
SKIP_TYPES = {"BUILT_IN", "DECORATIVE", "SYSTEM", "LAUNCH_BAY", "STATION_MODULE"}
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


def load_vanilla(hulls_dir):
    ships, skins = {}, {}
    for p in glob.glob(os.path.join(hulls_dir, "*.ship")):
        d = loosejson.load(p)
        ships[d["hullId"]] = d
    for p in glob.glob(os.path.join(hulls_dir, "skins", "*.skin")):
        d = loosejson.load(p)
        skins[d["skinHullId"]] = d
    data = {}
    with open(os.path.join(hulls_dir, "ship_data.csv"), encoding="utf-8", errors="replace") as f:
        for r in csv.DictReader(f):
            if r.get("id"):
                data[r["id"]] = r
    return ships, skins, data


def num(v, default=0):
    try:
        return int(float(v))
    except (TypeError, ValueError):
        return default


def effective(hull_id, ships, skins, data):
    """Slots, OP, bays and size for a vanilla hull or skin, skin changes applied."""
    skin = skins.get(hull_id)
    base_id = skin["baseHullId"] if skin else hull_id
    ship = ships[base_id]
    row = data.get(base_id, {})
    slots = {s["id"]: dict(s) for s in ship.get("weaponSlots", [])}
    builtin = dict(ship.get("builtInWeapons", {}))
    op = num(row.get("ordnance points"))
    bays = num(row.get("fighter bays"))
    wings_builtin = list(ship.get("builtInWings", []))
    if skin:
        for sid in skin.get("removeWeaponSlots", []):
            slots.pop(sid, None)
        for sid, ch in skin.get("weaponSlotChanges", {}).items():
            if sid in slots:
                slots[sid].update(ch)
        for sid in skin.get("removeBuiltInWeapons", []):
            builtin.pop(sid, None)
        builtin.update(skin.get("builtInWeapons", {}))
        op = num(skin.get("ordnancePoints"), op)
        bays = num(skin.get("fighterBays"), bays)
        wings_builtin = [w for w in wings_builtin if w not in skin.get("removeBuiltInWings", [])] + list(skin.get("builtInWings", []))
    return dict(slots=slots, builtin=builtin, op=op, bays=bays, wings_builtin=wings_builtin,
                size=ship.get("hullSize", "FRIGATE"), has_modules=any(s.get("type") == "STATION_MODULE" for s in slots.values()))


def build_variant(variant_id, hull_id, spec, display, convergence, pick_key):
    budget = int(spec["op"] * OP_MARGIN)
    order = {"LARGE": 0, "MEDIUM": 1, "SMALL": 2}
    fits = {}
    for sid, s in sorted(spec["slots"].items(), key=lambda kv: (order.get(kv[1].get("size"), 3), kv[0])):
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
    weapon_groups = [{"autofire": False, "mode": "ALTERNATING" if w.replace("conv_", "") in MISSILES else "LINKED",
                      "weapons": g} for w, g in groups.items()]
    free_bays = max(0, spec["bays"] - len(spec["wings_builtin"]))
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
