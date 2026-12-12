"""
Shared Convergence loadout rules for the generators.

Bound and Converged hulls have every weapon built in: one Convergence weapon
(conv_<id>) per weapon slot, chosen per vanilla hull, the same for both stages,
with at least half of them swapped for experimental weapons (with_experimental).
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


# Experimental weapons (docs/experimental-weapons.md) by slot size. Bound and Converged hulls swap whole groups of
# matching slots (all the slots that got the same Convergence weapon) for one of these until at least
# EXPERIMENTAL_SHARE of their built-in weapons are experimental: medium groups first, then large, then small, larger
# groups first within a size, so the fewest, biggest mounts change and point-defence smalls are kept where possible.
EXPERIMENTAL = {
    "SMALL": ["conv_exp_echo_s", "conv_exp_predatory_s", "conv_exp_seeder_s", "conv_exp_synaptic_s"],
    "MEDIUM": ["conv_exp_recursion", "conv_exp_bifurcation", "conv_exp_echo", "conv_exp_predatory",
               "conv_exp_synaptic", "conv_exp_entanglement", "conv_exp_consumption", "conv_exp_seeder",
               "conv_exp_implosion", "conv_exp_swarm"],
    "LARGE": ["conv_exp_recursion_l", "conv_exp_bifurcation_l", "conv_exp_implosion_l", "conv_exp_consumption_l"],
}
EXPERIMENTAL_SHARE = 0.5


def with_experimental(hull_key, assigned, sizes):
    """assigned: slot id -> Convergence weapon; sizes: slot id -> SMALL/MEDIUM/LARGE. Returns a copy with whole
    groups of slots swapped for experimental weapons until at least EXPERIMENTAL_SHARE are experimental. Stable per
    hull; different groups of one size get different experimental weapons where there are enough to go round."""
    out = dict(assigned)
    total = len(out)
    if not total:
        return out
    groups = {}
    for sid, w in out.items():
        if w.startswith("conv_exp_"):
            continue
        groups.setdefault((sizes.get(sid, "SMALL"), w), []).append(sid)
    have = sum(1 for w in out.values() if w.startswith("conv_exp_"))
    rank = {"MEDIUM": 0, "LARGE": 1, "SMALL": 2}
    used = {}
    for (size, w), sids in sorted(groups.items(), key=lambda kv: (rank.get(kv[0][0], 3), -len(kv[1]), kv[0][1])):
        if have >= total * EXPERIMENTAL_SHARE:
            break
        opts = EXPERIMENTAL.get(size)
        if not opts:
            continue
        start = zlib.crc32(f"{hull_key}/exp/{size}/{w}".encode()) % len(opts)
        taken = used.setdefault(size, set())
        choice = next((opts[(start + i) % len(opts)] for i in range(len(opts))
                       if opts[(start + i) % len(opts)] not in taken), opts[start])
        taken.add(choice)
        for sid in sids:
            out[sid] = choice
        have += len(sids)
    return out


# Experimental strikecraft (docs/strikecraft.md) by role. Bound and Converged carriers have every bay built in with one
# (builtInWings: no OP, no refit choice), cycling fighter, bomber, interceptor from a per-hull start, so a two-bay
# carrier gets two roles and a three-bay one all three. Wings the vanilla hull builds in (the Tempest's Terminator,
# the Venture's mining drone) are removed (removeBuiltInWings): no vanilla fighters on Bound or Converged ships.
EXPERIMENTAL_WINGS = {
    "fighter": ["conv_exp_synapse_wing", "conv_exp_mandible_wing", "conv_exp_ganglion_wing"],
    "bomber": ["conv_exp_brood_wing", "conv_exp_inoculator_wing", "conv_exp_collapse_wing"],
    "interceptor": ["conv_exp_reflex_wing", "conv_exp_antibody_wing", "conv_exp_phage_wing"],
}
WING_ROLES = ["fighter", "bomber", "interceptor"]


def vanilla_wings(spec):
    """The vanilla wings a hull builds in, which its Bound and Converged stages remove."""
    return [w for w in spec["wings_builtin"] if not w.startswith("conv_exp_")]


def experimental_wings(hull_key, bays):
    """Wings for a Bound or Converged carrier's free bays: roles in turn, a stable pick within each role."""
    out = []
    start = zlib.crc32(f"{hull_key}/wings".encode()) % len(WING_ROLES)
    for i in range(max(0, bays)):
        role = WING_ROLES[(start + i) % len(WING_ROLES)]
        opts = EXPERIMENTAL_WINGS[role]
        out.append(opts[(zlib.crc32(f"{hull_key}/wings/{role}".encode()) + i // len(WING_ROLES)) % len(opts)])
    return out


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
    return with_experimental(vanilla_id, out, {sid: s.get("size") for sid, s in spec["slots"].items()})
