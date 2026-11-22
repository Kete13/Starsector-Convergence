"""Validates the mod's data files: Starsector-style JSON, CSVs, and referenced graphics.

Usage: python3 dev/check_data.py <mod root>
"""
import csv
import json
import os
import re
import struct
import sys

ROOT = sys.argv[1] if len(sys.argv) > 1 else os.getcwd()
errors = []


def loose_json(path):
    """Starsector JSON allows # comments and trailing commas."""
    out, in_str, esc = [], False, False
    text = open(os.path.join(ROOT, path), encoding="utf-8").read()
    i = 0
    while i < len(text):
        ch = text[i]
        if in_str:
            out.append(ch)
            if esc:
                esc = False
            elif ch == "\\":
                esc = True
            elif ch == '"':
                in_str = False
        elif ch == '"':
            in_str = True
            out.append(ch)
        elif ch == "#":
            while i < len(text) and text[i] != "\n":
                i += 1
            continue
        else:
            out.append(ch)
        i += 1
    cleaned = re.sub(r",(\s*[}\]])", r"\1", "".join(out))
    return json.loads(cleaned)


def png_size(path):
    with open(path, "rb") as f:
        head = f.read(24)
    if head[:8] != b"\x89PNG\r\n\x1a\n":
        return None
    return struct.unpack(">II", head[16:24])


def require_file(rel, why, size=None):
    full = os.path.join(ROOT, rel)
    if not os.path.isfile(full):
        errors.append(f"missing {rel} ({why})")
        return
    if size:
        actual = png_size(full)
        if actual != size:
            errors.append(f"{rel} is {actual}, expected {size} ({why})")


def read_csv(rel):
    with open(os.path.join(ROOT, rel), newline="", encoding="utf-8") as f:
        return list(csv.DictReader(f))


mod = loose_json("mod_info.json")
for key, expected in (("author", "Kete"), ("gameVersion", "0.98.5a-RC8")):
    if mod.get(key) != expected:
        errors.append(f"mod_info.json {key} is {mod.get(key)!r}, expected {expected!r}")
if "dependencies" in mod:
    errors.append("mod_info.json declares dependencies; Milestone 1 must not require other mods")
plugin = mod["modPlugin"].replace(".", "/") + ".java"
require_file(plugin, "modPlugin")

settings = loose_json("data/config/settings.json")
for cat in settings.get("graphics", {}).values():
    for p in cat.values():
        require_file(p, "settings.json graphics", (128, 128) if "portraits" in p else None)

faction = loose_json("data/world/factions/convergence.faction")
if faction["id"] != "convergence":
    errors.append("faction id must be 'convergence' (ConvergenceIds.FACTION_ID)")
require_file(faction["logo"], "faction logo")
require_file(faction["crest"], "faction crest")
for plist in faction["portraits"].values():
    for p in plist:
        require_file(p, "faction portrait", (128, 128))
for row in read_csv("data/world/factions/factions.csv"):
    require_file(row["faction"], "factions.csv")

stages = ("original", "taken", "bound", "converged")
sets = read_csv("data/config/convergence/portrait_sets.csv")
for row in sets:
    if not row["original"]:
        errors.append(f"portrait set {row['id']} has no original portrait")
    for s in stages:
        if row[s]:
            require_file(row[s], f"portrait set {row['id']} {s}", (128, 128))
if "vera_okonkwo" not in {r["id"] for r in sets}:
    errors.append("test captain portrait set 'vera_okonkwo' missing")

for row in read_csv("data/console/commands.csv"):
    require_file(row["class"].replace(".", "/") + ".java", f"console command {row['command']}")

rules = read_csv("data/campaign/rules.csv")
stage_rules = {r["conditions"].split("== ")[-1].strip() for r in rules if "captainStage" in r["conditions"]}
if stage_rules != {s.upper() for s in stages}:
    errors.append(f"rules.csv should greet once per captain stage, found {sorted(stage_rules)}")

if errors:
    print("\n".join("  - " + e for e in errors))
    sys.exit(1)
print(f"  data OK: {len(sets)} portrait set(s), {len(rules)} rule(s), faction '{faction['id']}'")
