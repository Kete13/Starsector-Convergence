#!/usr/bin/env python3
"""
A goal variant for every Severed hull, so the refit screen offers it as a quick refit (autofit) option.

    python3 tools/make_severed_variants.py [vanilla data/hulls]   (default ../vanilla_hulls/hulls)

For each row of data/config/convergence/stage_hulls.csv with a hybrid (Severed) hull, writes
data/variants/convergence/<hybrid>_Standard.variant, armed predominantly with Severed experimental weapons (conv_sev_*),
which work at full strength on a Severed hull's lattice:

- slots are grouped by size and type; whole groups get one Severed weapon (ballistic slots a ballistic one, energy
  slots an energy one, mixed slots either), medium groups first, then large, then small, larger groups first, until
  SEVERED_SHARE of the weapon slots are Severed or the ordnance runs out. Different groups of one size get different
  weapons, stable per hull;
- missile slots, and the slots left over, get the base hull's vanilla picks (as the impostor disguises do) while
  ordnance allows; free fighter bays get Severed wings (a fighter, bomber and interceptor in turn), else Talons;
- the rest goes into Reinforced Bulkheads and flux vents.

Hulls whose vanilla data isn't found keep the plain vanilla loadout of their disguise (conv_disguise_<base>.variant).
"""
import csv
import json
import os
import sys
import zlib

sys.path.insert(0, os.path.dirname(__file__))
import loosejson  # noqa: E402
from convergence_loadout import (EXPERIMENTAL_WINGS, MISSILES, MIXED, SKIP_TYPES, WEAPONS, WING_ROLES,  # noqa: E402
                                 effective, load_vanilla, pick)

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
VARIANTS = os.path.join(ROOT, "data/variants/convergence")
SEVERED_SHARE = 0.7
OP_MARGIN = 0.95          # hullmod costs are estimates
MAX_VENTS = {"FRIGATE": 10, "DESTROYER": 20, "CRUISER": 30, "CAPITAL_SHIP": 50}
HULLMODS = [("reinforcedhull", {"FRIGATE": 6, "DESTROYER": 12, "CRUISER": 18, "CAPITAL_SHIP": 30})]

# Severed ship weapons by (type, size): they match their experimental twins' types
SEVERED = {
    ("BALLISTIC", "SMALL"): ["conv_sev_echo_s", "conv_sev_predatory_s"],
    ("BALLISTIC", "MEDIUM"): ["conv_sev_recursion", "conv_sev_echo", "conv_sev_predatory", "conv_sev_implosion", "conv_sev_swarm"],
    ("BALLISTIC", "LARGE"): ["conv_sev_recursion_l", "conv_sev_implosion_l"],
    ("ENERGY", "SMALL"): ["conv_sev_seeder_s", "conv_sev_synaptic_s"],
    ("ENERGY", "MEDIUM"): ["conv_sev_bifurcation", "conv_sev_synaptic", "conv_sev_seeder", "conv_sev_entanglement", "conv_sev_consumption"],
    ("ENERGY", "LARGE"): ["conv_sev_bifurcation_l", "conv_sev_consumption_l"],
}
# what each slot type accepts, of the two
ACCEPTS = {"BALLISTIC": ["BALLISTIC"], "ENERGY": ["ENERGY"], "HYBRID": ["BALLISTIC", "ENERGY"],
           "UNIVERSAL": ["BALLISTIC", "ENERGY"], "COMPOSITE": ["BALLISTIC"], "SYNERGY": ["ENERGY"]}


def costs():
    with open(os.path.join(ROOT, "data/weapons/weapon_data.csv"), encoding="utf-8") as f:
        rows = list(csv.DictReader(f))
    op = {}
    for r in rows:
        try:
            op[r["id"]] = int(float(r["OPs"]))
        except (ValueError, KeyError):
            pass
    for r in rows:   # vanilla weapons: the Convergence copies carry vanilla stats
        if r["id"].startswith("conv_") and not r["id"].startswith(("conv_exp_", "conv_sev_")) and r["id"] in op:
            op.setdefault(r["id"][len("conv_"):], op[r["id"]])
    with open(os.path.join(ROOT, "data/hulls/wing_data.csv"), encoding="utf-8") as f:
        wings = {r["id"]: int(float(r["op cost"])) for r in csv.DictReader(f) if r.get("id") and r.get("op cost")}
    return op, wings


def severed_wings(key, bays):
    out = []
    start = zlib.crc32(f"{key}/sevwings".encode()) % len(WING_ROLES)
    for i in range(bays):
        role = WING_ROLES[(start + i) % len(WING_ROLES)]
        opts = EXPERIMENTAL_WINGS[role]
        w = opts[(zlib.crc32(f"{key}/sevwings/{role}".encode()) + i // len(WING_ROLES)) % len(opts)]
        out.append(w.replace("conv_exp_", "conv_sev_"))
    return out


def build(hybrid, base, spec, op, wing_op):
    budget = int(spec["op"] * OP_MARGIN)
    slots = {sid: s for sid, s in spec["slots"].items()
             if s.get("type") not in SKIP_TYPES and sid not in spec["builtin"] and s.get("mount") != "HIDDEN"}
    weapon_slots = [sid for sid, s in slots.items() if s.get("type") in ACCEPTS]
    fits = {}
    # groups of slots that take a Severed weapon: same size and type
    groups = {}
    for sid in weapon_slots:
        s = slots[sid]
        groups.setdefault((s.get("size"), s.get("type")), []).append(sid)
    rank = {"MEDIUM": 0, "LARGE": 1, "SMALL": 2}
    used = set()
    have = 0
    for (size, typ), sids in sorted(groups.items(), key=lambda kv: (rank.get(kv[0][0], 3), -len(kv[1]), kv[0][1])):
        if have >= len(weapon_slots) * SEVERED_SHARE:
            break
        fams = ACCEPTS[typ]
        fam = fams[zlib.crc32(f"{base}/sevfam/{size}/{typ}".encode()) % len(fams)]
        opts = SEVERED.get((fam, size))
        if not opts:
            continue
        start = zlib.crc32(f"{base}/sev/{size}/{typ}".encode()) % len(opts)
        order = [opts[(start + i) % len(opts)] for i in range(len(opts))]
        choice = next((w for w in order if w not in used), order[0])
        # as many of the group as the ordnance allows (cheapest Severed choice if this one doesn't fit at all)
        if op[choice] > budget:
            choice = min(opts, key=lambda w: op[w])
        for sid in sids:
            if op[choice] > budget:
                break
            fits[sid] = choice
            budget -= op[choice]
            have += 1
        used.add(choice)
    # the rest: vanilla, as the disguise picks them (missiles included)
    for sid, s in sorted(slots.items(), key=lambda kv: (rank.get(kv[1].get("size"), 3), kv[0])):
        if sid in fits:
            continue
        fam = MIXED.get(s.get("type"), s.get("type"))
        opts = WEAPONS.get((fam, s.get("size")))
        if not opts:
            continue
        wid = pick(opts, f"{base}/{fam}/{s.get('size')}")
        if op.get(wid, 99) > budget:
            wid = min(opts, key=lambda w: op.get(w, 99))
        if op.get(wid, 99) > budget:
            continue
        fits[sid] = wid
        budget -= op[wid]
    free_bays = max(0, spec["bays"] - len(spec["wings_builtin"]))
    wings = []
    for w in severed_wings(base, free_bays):
        if wing_op.get(w, 99) <= budget:
            wings.append(w)
            budget -= wing_op[w]
        elif wing_op.get("talon_wing", 99) <= budget:
            wings.append("talon_wing")
            budget -= wing_op["talon_wing"]
    mods = []
    for mod, c in HULLMODS:
        c = c.get(spec["size"])
        if c is not None and c <= budget:
            mods.append(mod)
            budget -= c
    vents = min(MAX_VENTS.get(spec["size"], 10), max(0, budget))
    by_weapon = {}
    for sid, w in sorted(fits.items()):
        by_weapon.setdefault(w, {})[sid] = w
    groups_out = [{"autofire": True, "mode": "ALTERNATING" if w in MISSILES else "LINKED", "weapons": g}
                  for w, g in by_weapon.items()]
    sev = sum(1 for w in fits.values() if w.startswith("conv_sev_"))
    return {
        "variantId": f"{hybrid}_Standard", "hullId": hybrid, "displayName": "Standard",
        "fluxCapacitors": 0, "fluxVents": vents, "hullMods": mods, "permaMods": [], "sMods": [],
        "wings": wings, "weaponGroups": groups_out, "goalVariant": True, "quality": 0,
    }, sev, len(fits)


def from_disguise(hybrid, base):
    v = loosejson.load(os.path.join(VARIANTS, f"conv_disguise_{base}.variant"))
    v.update({"variantId": f"{hybrid}_Standard", "hullId": hybrid, "displayName": "Standard", "goalVariant": True,
              "permaMods": [], "sMods": []})
    return v


def main():
    hulls_dir = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(ROOT), "vanilla_hulls/hulls")
    ships, skins, data = load_vanilla(hulls_dir)
    op, wing_op = costs()
    rows = list(csv.DictReader(open(os.path.join(ROOT, "data/config/convergence/stage_hulls.csv"))))
    made, plain, sev_total, slot_total = 0, [], 0, 0
    for r in rows:
        hybrid, base = r["hybrid"].strip(), r["base_hull_id"].strip()
        if not hybrid:
            continue
        try:
            spec = effective(base, ships, skins, data)
            if spec.get("has_modules"):
                raise KeyError("modules")
            v, sev, n = build(hybrid, base, spec, op, wing_op)
            sev_total += sev
            slot_total += n
        except KeyError:
            v = from_disguise(hybrid, base)
            plain.append(base)
        with open(os.path.join(VARIANTS, v["variantId"] + ".variant"), "w") as f:
            json.dump(v, f, indent="\t")
            f.write("\n")
        made += 1
    print(f"{made} Severed variants; {sev_total} of {slot_total} fitted weapons are Severed"
          + (f"; vanilla loadout (no hull data): {plain}" if plain else ""))


if __name__ == "__main__":
    main()
