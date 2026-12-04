#!/usr/bin/env python3
"""
List other mods' reskins of hulls the Convergence has stages for.

    python3 tools/generate_reskins.py <mod folder> [<mod folder> ...]

Writes data/config/convergence/reskins.csv:
  reskin_hull_id  the mod's hull or skin id
  base_hull_id    the vanilla hull it reskins (must have stage hulls)
  faction_id      the faction whose livery it is (impostors posing as that faction use it)
  mod_id          the mod it comes from (for reference)

A reskin is: a .skin whose base is a vanilla stage hull (or another reskin), or a
full .ship whose id is <prefix>_<vanilla hull>_<suffix> and whose weapon slots are
the vanilla hull's. Unique hulls are left out. Rows are only used at runtime when
the reskin's hull actually exists, so the mods stay optional.
"""
import csv
import glob
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
import loosejson  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def main():
    if len(sys.argv) < 2:
        sys.exit(__doc__)
    with open(os.path.join(ROOT, "data/config/convergence/stage_hulls.csv")) as f:
        stage = {r["base_hull_id"] for r in csv.DictReader(f)}
    rows = []
    for mod in sys.argv[1:]:
        info = loosejson.load(os.path.join(mod, "mod_info.json"))
        mod_id = info["id"]
        # which faction fields each hull (knownShips), to attribute the livery
        hull_faction = {}
        for fp in glob.glob(os.path.join(mod, "data/world/factions/*.faction")):
            text = open(fp, encoding="utf-8", errors="replace").read()
            try:
                d = loosejson.loads(text)
            except Exception:
                # fragments merged into a vanilla faction may not parse alone; fall back to the file name
                d = {}
            fid = d.get("id") or {"persean_league": "persean"}.get(os.path.basename(fp)[:-8], os.path.basename(fp)[:-8])
            if fid == "player":
                continue
            for h in (d.get("knownShips", {}) or {}).get("hulls", []):
                hull_faction.setdefault(h, fid)
            if not d:  # crude scan of the hull list in an unparseable fragment
                import re
                m = re.search(r'"knownShips"\s*:\s*\{.*?"hulls"\s*:\s*\[(.*?)\]', text, re.S)
                if m:
                    for h in re.findall(r'"([^"]+)"', m.group(1)):
                        hull_faction.setdefault(h, fid)

        ships = {}
        for p in glob.glob(os.path.join(mod, "data/hulls/*.ship")):
            d = loosejson.load(p)
            ships[d["hullId"]] = d
        skins = {}
        for p in glob.glob(os.path.join(mod, "data/hulls/skins/*.skin")):
            d = loosejson.load(p)
            skins[d["skinHullId"]] = d

        base_of = {}
        for hid in ships:
            parts = hid.split("_")
            # <prefix>_<vanilla>_<suffix>, e.g. hv_eagle_ossuary
            for i in range(1, len(parts)):
                cand = "_".join(parts[1:i + 1]) if len(parts) > 2 else parts[-1]
                if cand in stage:
                    base_of[hid] = cand
                    break
        for sid, d in skins.items():
            b = d["baseHullId"]
            if b in stage:
                base_of[sid] = b
            elif b in base_of:
                base_of[sid] = base_of[b]
        for hid, base in sorted(base_of.items()):
            fac = hull_faction.get(hid)
            mod_factions = set(hull_faction.values())
            if fac is None and len(mod_factions) == 1:
                fac = next(iter(mod_factions))  # the mod's only faction
            if fac is None:
                print(f"  {mod_id}: {hid} -> {base} has no faction fielding it; skipped")
                continue
            rows.append(dict(reskin_hull_id=hid, base_hull_id=base, faction_id=fac, mod_id=mod_id))
        print(f"{mod_id}: {sum(1 for r in rows if r['mod_id'] == mod_id)} reskins")
    with open(os.path.join(ROOT, "data/config/convergence/reskins.csv"), "w", newline="") as f:
        w = csv.DictWriter(f, fieldnames=["reskin_hull_id", "base_hull_id", "faction_id", "mod_id"])
        w.writeheader()
        w.writerows(rows)


if __name__ == "__main__":
    main()
