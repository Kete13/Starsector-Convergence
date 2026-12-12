#!/usr/bin/env python3
"""
Generate the stage hulls (skins) for every converted sprite.

    python3 tools/generate_stage_hulls.py <path to vanilla data/hulls>

Reads the vanilla .ship and .skin files to find which hull (or vanilla skin)
uses each converted sprite, then writes:
  data/hulls/skins/conv_<hull>_<stage>.skin   (3 per hull)
  data/config/convergence/stage_hulls.csv
  the knownShips hull list in data/world/factions/convergence.faction
  tools/stage_hulls_report.csv                (sprites with no vanilla hull)

A stage of a vanilla skin (e.g. hound_hegemony) copies that skin's changes
(slots, built-in mods, system...) so the faction variant keeps its identity.
Stage hulls never inherit blueprint tags, so they can't be learned, sold or
picked up by other factions' fleets.
"""
import csv
import glob
import json
import os
import re
import sys

sys.path.insert(0, os.path.dirname(__file__))
import loosejson
from convergence_loadout import convergence_weapons, effective, experimental_wings, load_vanilla, vanilla_wings  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
# What the Galatia Academy's rebuilt ships are called in game: "Dominator (Severed)".
# Provisional; change it here and re-run to rename them everywhere.
HYBRID_NAME = "Severed"
STAGES = [("taken", "Taken", 1), ("bound", "Bound", 2), ("converged", "Converged", 3)]
PREFIX = {
    1: "Cables, implants and red neural conduits have been threaded through this ship's systems. "
       "Most of the original vessel is still there, and so, perhaps, is some of its crew.",
    2: "Ribs of dark chitin and tendon have grown through the frame, binding hull and lattice together. "
       "The silhouette is still recognisable; little else about it is.",
    3: "A dark carapace and a dense neural lattice have subsumed almost all of the original architecture. "
       "Only the ship's outline remembers what it was.",
}
HYBRID_PREFIX = ("Rebuilt at the Galatia Academy around a calmed Convergence lattice. The lattice no longer "
                 "spreads; it holds the ship together, repairs it, and answers to its crew.")
# keys from a vanilla skin that define its faction variant and should carry over
CARRY = ["systemId", "ordnancePoints", "fleetPoints", "baseValueMult", "suppliesToRecover", "suppliesPerMonth",
         "removeWeaponSlots", "removeEngineSlots", "removeBuiltInMods", "removeBuiltInWeapons",
         "builtInWeapons", "weaponSlotChanges", "engineSlotChanges", "builtInWings", "removeBuiltInWings",
         "fighterBays", "addHints", "removeHints", "coversColor"]


def stage_name(parent_name, label):
    """'Hound' -> 'Hound (Bound)'; 'Hound (A)' -> 'Hound (A, Bound)'."""
    m = re.match(r"^(.*) [(](.*)[)]$", parent_name)
    return f"{m.group(1)} ({m.group(2)}, {label})" if m else f"{parent_name} ({label})"


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    hulls_dir = sys.argv[1]
    by_sprite, specs = {}, {}
    for p in glob.glob(os.path.join(hulls_dir, "*.ship")):
        d = loosejson.load(p)
        specs[d["hullId"]] = dict(kind="hull", data=d)
        by_sprite.setdefault(d.get("spriteName"), []).append(d["hullId"])
    for p in glob.glob(os.path.join(hulls_dir, "skins", "*.skin")):
        d = loosejson.load(p)
        specs[d["skinHullId"]] = dict(kind="skin", data=d)
        by_sprite.setdefault(d.get("spriteName"), []).append(d["skinHullId"])
    names = {}
    with open(os.path.join(hulls_dir, "ship_data.csv"), encoding="utf-8", errors="replace") as f:
        for r in csv.DictReader(f):
            if r.get("id"):
                names[r["id"]] = r["name"]

    v_ships, v_skins, v_data = load_vanilla(hulls_dir)

    skins_dir = os.path.join(ROOT, "data/hulls/skins")
    for old in glob.glob(os.path.join(skins_dir, "conv_*.skin")):
        os.remove(old)

    with open(os.path.join(ROOT, "tools/sheet_sprites.csv")) as f:
        sheets = list(csv.DictReader(f))
    rows, report, known = [], [], []
    for s in sheets:
        rel = s["source_sprite"]
        key = os.path.splitext(os.path.basename(rel))[0]
        ids = by_sprite.get("graphics/ships/" + rel, [])
        if not ids:
            report.append(dict(source_sprite=rel, sheet=s["sheet"], note="no vanilla hull uses this sprite"))
            continue
        for hid in ids:
            spec = specs[hid]
            d = spec["data"]
            if spec["kind"] == "hull":
                base_id, parent_name, extra = hid, names.get(hid) or d.get("hullName") or hid, {}
                desc_id, parent_mods = hid, []
            else:
                base_id = d["baseHullId"]
                parent_name = d.get("hullName") or names.get(base_id) or hid
                extra = {k: d[k] for k in CARRY if k in d}
                desc_id, parent_mods = d.get("descriptionId", base_id), list(d.get("builtInMods", []))
            row = {"base_hull_id": hid}
            # Bound and Converged: every weapon slot gets a built-in Convergence weapon
            spec = effective(hid, v_ships, v_skins, v_data)
            conv_builtins = convergence_weapons(hid, spec)
            conv_wings = experimental_wings(hid, spec["bays"])  # every bay, vanilla built-in drones replaced
            for stage, label, level in STAGES:
                sid = f"conv_{hid}_{stage}"
                skin = {
                    "baseHullId": base_id,
                    "skinHullId": sid,
                    "hullName": stage_name(parent_name, label),
                    "incompatibleWithBaseHull": True,
                    "descriptionId": desc_id,
                    "descriptionPrefix": PREFIX[level],
                    "tags": ["conv_stage_hull", f"conv_stage_{level}", "codex_unlockable"],   # locked in the Codex (and off the campaign menu) until met
                    "tech": "Convergence",
                    "spriteName": f"graphics/ships/convergence/{key}/{stage}.png",
                    "restoreToBaseHull": False,
                }
                skin.update(extra)
                skin["builtInMods"] = parent_mods + [f"conv_lattice_{level}"]
                if level >= 2:
                    skin["builtInWeapons"] = dict(extra.get("builtInWeapons", {}), **conv_builtins)
                    # a slot only counts as built in (locked, never stripped by WeaponLock) if its type is BUILT_IN
                    changes = {k: dict(v) for k, v in extra.get("weaponSlotChanges", {}).items()}
                    for slot in conv_builtins:
                        changes.setdefault(slot, {})["type"] = "BUILT_IN"
                    if changes:
                        skin["weaponSlotChanges"] = changes
                    if conv_wings:  # every bay built in with an experimental wing; vanilla built-in wings removed
                        skin["builtInWings"] = conv_wings
                        removed = sorted(set(extra.get("removeBuiltInWings", [])) | set(vanilla_wings(spec)))
                        if removed:
                            skin["removeBuiltInWings"] = removed
                with open(os.path.join(skins_dir, sid + ".skin"), "w") as f:
                    json.dump(skin, f, indent="\t")
                    f.write("\n")
                row[stage] = sid
                known.append(sid)

            # the Galatia Academy's hybrid of this hull (not fielded by the Convergence)
            hid_hybrid = f"conv_{hid}_hybrid"
            sprite_dir = os.path.join(ROOT, "graphics/ships/convergence", key)
            sprite = "hybrid.png" if os.path.exists(os.path.join(sprite_dir, "hybrid.png")) else "bound.png"
            skin = {
                "baseHullId": base_id,
                "skinHullId": hid_hybrid,
                "hullName": stage_name(parent_name, HYBRID_NAME),
                "incompatibleWithBaseHull": True,
                "descriptionId": desc_id,
                "descriptionPrefix": HYBRID_PREFIX,
                "tags": ["conv_hybrid_hull"],
                "tech": f"{HYBRID_NAME} Lattice",
                "spriteName": f"graphics/ships/convergence/{key}/{sprite}",
                "restoreToBaseHull": False,
            }
            skin.update(extra)
            skin["builtInMods"] = parent_mods + ["conv_symbiosis"]
            with open(os.path.join(skins_dir, hid_hybrid + ".skin"), "w") as f:
                json.dump(skin, f, indent="\t")
                f.write("\n")
            row["hybrid"] = hid_hybrid
            rows.append(row)

    rows.sort(key=lambda r: r["base_hull_id"])
    with open(os.path.join(ROOT, "data/config/convergence/stage_hulls.csv"), "w", newline="") as f:
        w = csv.DictWriter(f, fieldnames=["base_hull_id", "taken", "bound", "converged", "hybrid"])
        w.writeheader()
        w.writerows(rows)
    with open(os.path.join(ROOT, "tools/stage_hulls_report.csv"), "w", newline="") as f:
        w = csv.DictWriter(f, fieldnames=["source_sprite", "sheet", "note"])
        w.writeheader()
        w.writerows(report)

    # faction knownShips hull list
    fpath = os.path.join(ROOT, "data/world/factions/convergence.faction")
    text = open(fpath).read()
    hull_list = ",\n".join(f'\t\t\t"{h}"' for h in sorted(known))
    text, n = re.subn(r'("knownShips":\{\s*"tags":\[[^\]]*\],\s*"hulls":\[)[^\]]*(\])',
                      lambda m: m.group(1) + "\n" + hull_list + "\n\t\t" + m.group(2), text)
    assert n == 1, "knownShips block not found"
    open(fpath, "w").write(text)
    print(f"{len(rows)} hulls -> {len(known)} stage hulls and {len(rows)} hybrids; "
          f"{len(report)} sprite(s) without a vanilla hull")


if __name__ == "__main__":
    main()
