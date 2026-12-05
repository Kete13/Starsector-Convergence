"""
Shared Convergence loadout rules for the generators.

Bound and Converged hulls have every weapon built in: one Convergence weapon
(conv_<id>) per weapon slot, chosen per vanilla hull, the same for both stages.
generate_stage_hulls.py writes these into the stage skins ("builtInWeapons") and
generate_test_variants.py lists them in the variants' weapon groups.
"""
import csv
import glob
import os
import sys
import zlib

sys.path.insert(0, os.path.dirname(__file__))
import loosejson  # noqa: E402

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


# mixed slots take the first listed family
MIXED = {"HYBRID": "BALLISTIC", "COMPOSITE": "BALLISTIC", "SYNERGY": "ENERGY", "UNIVERSAL": "BALLISTIC"}
SKIP_TYPES = {"BUILT_IN", "DECORATIVE", "SYSTEM", "LAUNCH_BAY", "STATION_MODULE"}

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



def convergence_weapons(vanilla_id, spec):
    """slot id -> Convergence weapon for every fittable slot (vanilla built-ins left alone)."""
    order = {"LARGE": 0, "MEDIUM": 1, "SMALL": 2}
    out = {}
    for sid, s in sorted(spec["slots"].items(), key=lambda kv: (order.get(kv[1].get("size"), 3), kv[0])):
        t = s.get("type")
        if t in SKIP_TYPES or sid in spec["builtin"] or s.get("mount") == "HIDDEN":
            continue
        fam = MIXED.get(t, t)
        opts = WEAPONS.get((fam, s.get("size")))
        if not opts:
            continue
        out[sid] = "conv_" + pick(opts, f"{vanilla_id}/{fam}/{s.get('size')}")
    return out
