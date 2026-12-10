#!/usr/bin/env python3
"""
Generate data/config/LunaSettings.csv (the LunaLib mod settings menu) from the
mod's own config files, so the menu's defaults always match them.

    python3 tools/generate_luna_settings.py

Every field here must have a matching entry in src/kete/convergence/LunaOverrides.java.
"""
import csv
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
import loosejson  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SP = loosejson.load(os.path.join(ROOT, "data/config/convergence/spawning.json"))
RE = loosejson.load(os.path.join(ROOT, "data/config/convergence/research.json"))
LA = loosejson.load(os.path.join(ROOT, "data/config/convergence/lattice.json"))

FIELDS = ["fieldID", "fieldName", "fieldType", "defaultValue", "secondaryValue", "fieldDescription", "minValue", "maxValue", "tab"]
rows = []


def header(fid, title, tab):
    rows.append(dict(fieldID=fid, fieldName=title, fieldType="Header", defaultValue=title, tab=tab))


def text(fid, body, tab):
    rows.append(dict(fieldID=fid, fieldName="", fieldType="Text", defaultValue=body, tab=tab))


def field(fid, name, kind, default, desc, tab, lo="", hi=""):
    if kind == "Boolean":
        default = "true" if default else "false"
    elif kind == "Int":
        default = str(int(default))
    elif kind == "Double":
        default = repr(float(default))
    rows.append(dict(fieldID=fid, fieldName=name, fieldType=kind, defaultValue=default, fieldDescription=desc,
                     minValue=str(lo), maxValue=str(hi), tab=tab))


def csv_list(values):
    return ", ".join(values)


def markers(d):
    return "; ".join(f"{k}: {' '.join(v)}" for k, v in d.items())


# ------------------------------------------------------------------ Encounters
T = "Encounters"
header("conv_h_general", "General", T)
# Test mode is in the menu for playtesting; take it out again before a release (spawning.json also sets it).
field("conv_testMode", "Test mode", "Boolean", SP["testMode"],
      "For playtesting. Every chance becomes certain, cooldowns are skipped, any unsettled system counts as fully remote, "
      "every unclaimed system becomes a Convergence system, the captain discovery is certain and every Academy wait is 1 day. "
      "Every Academy job costs 1 Dormant Lattice Node and credits drop to 1, and broken experimental weapons always drop. "
      "Takes effect on the next load.", T)
field("conv_minDistanceLY", "Minimum distance from settled space (LY)", "Double", SP["minDistanceLY"],
      "No Convergence encounters closer than this to the nearest system with a market of size 3 or more.", T, 0, 50)
field("conv_fullDistanceLY", "Full-strength distance (LY)", "Double", SP["fullDistanceLY"],
      "Chances and fleet strength rise from the minimum distance up to full at this distance.", T, 1, 80)
field("conv_maxActiveFleets", "Maximum Convergence fleets at once", "Int", SP["maxActiveFleets"],
      "Strays and ambushes stop spawning at this many. Convergence-system residents don't count against it.", T, 1, 50)

header("conv_h_systems", "Convergence systems", T)
s = SP["systems"]
field("conv_systems_remnantMultiplier", "Systems per active Remnant system", "Double", s["remnantMultiplier"],
      "Each save gets this many Convergence systems for every active Remnant system. "
      "Chosen once per save, on the first frame; changing it later doesn't re-choose.", T, 0, 5)
field("conv_systems_minCount", "Minimum number of Convergence systems", "Int", s["minCount"], "", T, 0, 20)
field("conv_systems_minSpacingLY", "Minimum spacing between them (LY)", "Double", s["minSpacingLY"], "", T, 0, 20)
field("conv_systems_salvageSiteBonus", "Preference for salvage sites", "Double", s["salvageSiteBonus"],
      "Extra weight per derelict or salvage site in a candidate system (up to 6 sites).", T, 0, 2)
field("conv_systems_derelictThemeBonus", "Preference for derelict or ruins systems", "Double", s["derelictThemeBonus"],
      "Weight multiplier for systems generated with a derelict or ruins theme.", T, 1, 5)
c = SP["convergenceSystem"]
field("conv_cs_sleepersMin", "Resident impostors per system (min)", "Int", c["sleepers"][0], "", T, 0, 6)
field("conv_cs_sleepersMax", "Resident impostors per system (max)", "Int", c["sleepers"][1], "", T, 0, 6)
field("conv_cs_impostorChance", "Chance of an impostor in the system", "Double", c["impostorChance"],
      "On entering a Convergence system that is being populated.", T, 0, 1)
field("conv_cs_regrowDays", "Days before a cleared system regrows", "Double", c["regrowDays"], "", T, 0, 720)

header("conv_h_strays", "Strays in other remote systems", T)
e = SP["systemEntry"]
field("conv_entry_chance", "Chance on entering a remote system", "Double", e["chance"],
      "Multiplied by remoteness (0.25 at the minimum distance, 1 at full distance).", T, 0, 1)
field("conv_entry_cooldownDays", "Cooldown (days)", "Double", e["cooldownDays"], "", T, 0, 365)
field("conv_entry_sleeperWeight", "Weight: dormant fleet at a derelict", "Double", e["sleeperWeight"], "", T, 0, 10)
field("conv_entry_impostorWeight", "Weight: impostor", "Double", e["impostorWeight"], "", T, 0, 10)

header("conv_h_salvage", "Salvage ambushes", T)
v = SP["salvage"]
field("conv_salvage_convergenceSystemChance", "Chance in a Convergence system", "Double", v["convergenceSystemChance"],
      "After salvaging a derelict ship, station, probe or similar site.", T, 0, 1)
field("conv_salvage_unclaimedChance", "Chance in other unclaimed space", "Double", v["unclaimedChance"],
      "Any system without a market, or hyperspace; doubled at full remoteness. Never in Remnant or core systems.", T, 0, 1)
field("conv_salvage_cooldownDays", "Cooldown outside Convergence systems (days)", "Double", v["cooldownDays"], "", T, 0, 365)
field("conv_salvage_mist", "Ambushes emerge from a nebula", "Boolean", v["mist"],
      "A nebula forms around your fleet as a salvage ambush appears (not in hyperspace), then clears after some days.", T)
field("conv_salvage_mistRadius", "Ambush nebula radius (map units)", "Double", v["mistRadius"], "", T, 400, 4000)
field("conv_salvage_mistDays", "Ambush nebula lasts (days)", "Double", v["mistDays"], "", T, 1, 120)

# ------------------------------------------------------------------ Fleets
T = "Fleets"
header("conv_h_sizes", "Fleet sizes (fleet points, near to far)", T)
field("conv_salvage_fpMin", "Ambush: minimum FP", "Double", v["fleetPoints"][0], "", T, 1, 500)
field("conv_salvage_fpMax", "Ambush: maximum FP", "Double", v["fleetPoints"][1], "", T, 1, 500)
sl = SP["sleeper"]
field("conv_sleeper_fpMin", "Dormant fleet: minimum FP", "Double", sl["fleetPoints"][0], "", T, 1, 500)
field("conv_sleeper_fpMax", "Dormant fleet: maximum FP", "Double", sl["fleetPoints"][1], "", T, 1, 500)
field("conv_sleeper_lifetimeDays", "Dormant fleet: lifetime (days)", "Double", sl["lifetimeDays"], "", T, 1, 3650)
im = SP["impostor"]
field("conv_impostor_fpMin", "Impostor: minimum FP", "Double", im["fleetPoints"][0], "", T, 1, 500)
field("conv_impostor_fpMax", "Impostor: maximum FP", "Double", im["fleetPoints"][1], "", T, 1, 500)
field("conv_maxShipsPerFleet", "Maximum ships per fleet", "Int", SP["maxShipsPerFleet"], "", T, 1, 30)
field("conv_civilianWeight", "Weight of civilian hulls", "Double", SP["civilianWeight"],
      "Relative chance of a freighter, tanker or other civilian hull instead of a warship.", T, 0, 2)

header("conv_h_mix", "Stage mix", T)
text("conv_t_mix", "Share of Taken, Bound and Converged ships when filling each kind of fleet.", T)
for kind, label in (("ambush", "Ambush"), ("sleeper", "Dormant fleet"), ("impostor", "Impostor")):
    for st in ("taken", "bound", "converged"):
        field(f"conv_mix_{kind}_{st}", f"{label}: {st.title()}", "Double", SP["stageMix"][kind][st], "", T, 0, 1)

# ------------------------------------------------------------------ Impostors
T = "Impostors"
header("conv_h_impostor", "Impostors", T)
field("conv_impostor_lifetimeDays", "Lifetime (days)", "Double", im["lifetimeDays"], "", T, 1, 365)
field("conv_impostor_detectChance", "Chance sensors see through the disguise", "Double", im["detectChance"],
      "Rolled once, when the impostor's ships first become visible.", T, 0, 1)
field("conv_impostor_revealRange", "Reveal range (map units)", "Double", im["revealRange"],
      "The disguise drops when the impostor gets this close to your fleet.", T, 0, 3000)
header("conv_h_disguise", "Disguises", T)
for fac, w in im["disguiseFactions"].items():
    field(f"conv_disguise_{fac}", f"Weight: poses as {fac}", "Double", w,
          "Skipped if the faction isn't in the game.", T, 0, 10)
field("conv_impostor_names", "Names when posing as independents", "String", csv_list(im["names"]),
      "Comma-separated.", T)
field("conv_impostor_factionNames", "Names when posing as a faction", "String", csv_list(im["factionDisguiseNames"]),
      "Comma-separated; shown after the faction's name.", T)
field("conv_impostor_liveryWeight", "Preference for the faction's own liveries", "Double", im["liveryWeight"], "", T, 0, 10)
field("conv_impostor_hullMarkers", "Faction livery markers", "String", markers(im["factionHullMarkers"]),
      "faction: suffix suffix; faction: suffix ... A hull id ending in a suffix carries that faction's livery.", T)

# ------------------------------------------------------------------ Academy
T = "Academy"
header("conv_h_academy", "Galatia Academy", T)
field("conv_captainChance", "Chance of finding the catatonic captain", "Double", RE["captainChance"],
      "After each battle won against a Convergence fleet, until the first captain is found.", T, 0, 1)
field("conv_researchDays", "Research time (days)", "Double", RE["researchDays"], "", T, 1, 365)
field("conv_rehabDays", "Rehabilitation time (days)", "Double", RE["rehabDays"], "", T, 1, 365)
field("conv_rehabCostPerCaptain", "Rehabilitation cost per captain (credits)", "Int", RE["rehabCostPerCaptain"], "", T, 0, 1000000)
field("conv_freedLevel", "Freed captain level", "Int", RE["freedLevel"], "", T, 1, 10)
field("conv_freedSkills", "Freed captain skills", "String", csv_list(RE["freedSkills"]),
      "Comma-separated vanilla skill ids. Unknown ids are skipped.", T)
field("conv_rehabFitChance", "Chance a captain comes back fit for duty", "Double", RE["rehabFitChance"],
      "The rest are lost to death, madness or despair. Decided when they're handed over.", T, 0, 1)
field("conv_lossWeightDeath", "Lost captains: weight of death", "Double", RE["lossWeightDeath"], "", T, 0, 10)
field("conv_lossWeightMadness", "Lost captains: weight of madness", "Double", RE["lossWeightMadness"], "", T, 0, 10)
field("conv_lossWeightDespair", "Lost captains: weight of despair", "Double", RE["lossWeightDespair"], "", T, 0, 10)
field("conv_crewChancePerCaptain", "Severed crew chance per captain (CCC)", "Double", RE["crewChancePerCaptain"],
      "With Captains, Crews & Consciousness: chance per captain handed over of also recovering a Severed command crew member.", T, 0, 1)
field("conv_crewChancePerSpareSlot", "Severed crew chance per spare node place (CCC)", "Double", RE["crewChancePerSpareSlot"],
      "Chance per unused captain place in the Dormant Lattice Nodes used (4 captains in one 7-captain node: 3 places).", T, 0, 1)
field("conv_captainsPerNode", "Captains per Dormant Lattice Node", "Int", RE["captainsPerNode"],
      "Rehabilitation uses one node for every this many captains, rounded up.", T, 1, 20)
field("conv_hybridDays", "Severing time (days)", "Double", RE["hybridDays"], "", T, 1, 365)
field("conv_hybridCostPerFP", "Severing cost per fleet point (credits)", "Int", RE["hybridCostPerFP"], "", T, 0, 100000)
for size in ("Frigate", "Destroyer", "Cruiser", "Capital"):
    field(f"conv_costMult{size}", f"Severing cost multiplier for a {size.lower()}", "Double", RE[f"costMult{size}"], "", T, 0, 100)
for size in ("Frigate", "Destroyer", "Cruiser", "Capital"):
    field(f"conv_nodes{size}", f"Dormant Lattice Nodes needed per {size.lower()}", "Int", RE[f"nodes{size}"], "", T, 0, 20)
for st in ("Converged", "Bound", "Taken"):
    field(f"conv_nodeDrop{st}", f"Node drop chance per {st} ship lost", "Double", RE[f"nodeDrop{st}"],
          "Chance of a Dormant Lattice Node in the loot for each Convergence ship of this stage destroyed or disabled.", T, 0, 1)

# ------------------------------------------------------------------ Lattice
T = "Lattice"
STAGE_FIELDS = [
    ("hullRegenPerSecond", "Hull regeneration per second (percent of max)", 0, 10),
    ("reserve", "Regeneration reserve (fraction of max hull)", 0, 5),
    ("armorRegenPerSecond", "Armour regeneration per second (percent of cell max)", 0, 20),
    ("repairRatePercent", "Campaign repair rate bonus (percent)", 0, 500),
    ("explosionDamageMult", "Death explosion damage multiplier", 1, 20),
    ("explosionRadiusMult", "Death explosion radius multiplier", 1, 5),
    ("maxCRPenalty", "Untended: maximum CR reduction (fraction)", 0, 1),
    ("suppliesPercent", "Untended: supply use increase (percent)", 0, 1000),
    ("peakTimePercent", "Untended: peak performance time change (percent)", -100, 100),
    ("crDecayPercent", "Untended: CR loss after peak increase (percent)", 0, 1000),
    ("crewLossPercent", "Untended: crew casualties increase (percent)", 0, 1000),
    ("weaponMalfunctionChance", "Untended: weapon malfunction chance (fraction)", 0, 1),
]
text("conv_t_lattice", "Bonuses always apply. Untended penalties apply unless the captain tends the lattice: "
     "every Convergence captain does, and so does a captain freed at the Galatia Academy. "
     "Changes apply to ships the next time their stats are recalculated.", T)
for st, label in (("taken", "Taken (Lattice I)"), ("bound", "Bound (Lattice II)"), ("converged", "Converged (Lattice III)")):
    header(f"conv_h_lattice_{st}", label, T)
    for key, name, lo, hi in STAGE_FIELDS:
        field(f"conv_lat_{st}_{key}", name, "Double", LA["stages"][st][key], "", T, lo, hi)
hy = LA["hybrid"]
header("conv_h_lattice_hybrid", "Academy-rebuilt ships (Symbiotic Lattice)", T)
field("conv_hyb_hullRegenPerSecond", "Hull regeneration per second (percent of max)", "Double", hy["hullRegenPerSecond"], "", T, 0, 10)
field("conv_hyb_reserve", "Regeneration reserve (fraction of max hull)", "Double", hy["reserve"], "", T, 0, 5)
rv = LA["reserve"]
header("conv_h_reserve", "Lattice reserve", T)
field("conv_reserve_recoveryMult", "Reserve recovery (multiple of CR recovery rate)", "Double", rv["recoveryMult"],
      "Between battles the reserve refills at the ship's combat readiness recovery rate times this.", T, 0, 10)
field("conv_reserve_armorCost", "Cost of a full armour repair (fraction of max hull)", "Double", rv["armorCost"], "", T, 0, 5)
field("conv_reserve_starvedBonusMult", "Starving: combat bonus multiplier", "Double", rv["starvedBonusMult"],
      "Once the reserve is empty, the lattice's combat bonuses are multiplied by this.", T, 0, 1)
field("conv_hyb_armorRegenPerSecond", "Armour regeneration per second (percent of cell max)", "Double", hy["armorRegenPerSecond"], "", T, 0, 20)
field("conv_hyb_armorPercent", "Armour rating bonus (percent)", "Double", hy["armorPercent"], "", T, 0, 100)
field("conv_hyb_fluxDissipationPercent", "Flux dissipation bonus (percent)", "Double", hy["fluxDissipationPercent"], "", T, 0, 200)
sc = LA["severedCrew"]
header("conv_h_severed_crew", "Severed crew fleet benefits (needs Captains, Crews & Consciousness)", T)
for dept, what in (("command", "weapon damage"), ("engineering", "hull and armour regeneration"),
                   ("science", "untended penalty reduction"), ("navigation", "speed and manoeuvrability"),
                   ("operations", "supply use reduction"), ("personnel", "crew casualty reduction")):
    field(f"conv_sc_{dept}", f"{dept.capitalize()}: {what} (percent)", "Double", sc[dept],
          "At base strength; scaled by the crew member's CCC fleet-benefit strength.", T, 0, 100)
ca = LA["captains"]
header("conv_h_captains", "Convergence captains", T)
field("conv_cap_personality", "Personality", "String", ca["personality"],
      "Vanilla personality id: timid, cautious, steady, aggressive or reckless (shown as Fearless on AI cores).", T)
field("conv_cap_levelTaken", "Officer level on Taken ships", "Int", ca["levelTaken"], "", T, 1, 10)
field("conv_cap_levelBound", "Officer level on Bound ships", "Int", ca["levelBound"], "", T, 1, 10)
field("conv_cap_levelConverged", "Officer level on Converged ships", "Int", ca["levelConverged"], "", T, 1, 10)
field("conv_cap_neverRetreat", "Convergence ships never retreat", "Boolean", ca["neverRetreat"],
      "Ships under a Convergence captain ignore retreat orders, and their side can't order a full retreat.", T)

# LunaLib passes names and descriptions through String.format, so a bare percent
# sign crashes its settings panel. Keep them out entirely.
for r in rows:
    for k in ("fieldName", "fieldDescription", "defaultValue", "secondaryValue"):
        if "%" in str(r.get(k, "")):
            raise SystemExit(f"{r.get('fieldID')}: '%' in {k} crashes LunaLib; reword it")

with open(os.path.join(ROOT, "data/config/LunaSettings.csv"), "w", newline="", encoding="utf-8") as f:
    w = csv.DictWriter(f, fieldnames=FIELDS)
    w.writeheader()
    for r in rows:
        w.writerow({k: r.get(k, "") for k in FIELDS})
print(f"{sum(1 for r in rows if r['fieldType'] not in ('Header', 'Text'))} settings in {len(set(r['tab'] for r in rows))} tabs")
