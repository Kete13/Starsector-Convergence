#!/usr/bin/env python3
"""Builds the EXPERIMENTAL Converged strikecraft (docs/strikecraft.md): one fighter hull, variant and wing per
sprite in graphics/ships/convergence/fighters/. Test missions only (tag conv_experimental).

Writes:
  data/hulls/conv_exp_<wing>.ship        bounds traced from the sprite's alpha, centre, engine, weapon slots
  data/hulls/ship_data.csv               one row per fighter hull (created if missing; rows replaced by id)
  data/hulls/wing_data.csv               one row per wing (likewise)
  data/variants/fighters/conv_exp_<wing>_wing.variant  (fighter variants only load from this folder)

Sprites point up. In .ship coordinates +x is forward (up the sprite) and +y is to the left.
Run: python3 tools/make_experimental_wings.py
"""
import csv
import json
import os
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SPRITES = "graphics/ships/convergence/fighters"
FLAGS = "conv_experimental, no_sell, no_dealer, no_drop, no_drop_salvage"

# wing: role, role desc, count, OP, refit s, formation, attackRun, attackPositionOffset, wing tags,
#       hull: hp, armour, flux, dissipation, speed, accel, decel, turn, turnAcc, mass, weapons [(type, id, arc)]
WINGS = {
    "synapse": dict(role="FIGHTER", desc="Heavy Fighter", num=3, op=12, refit=10, form="V", run=500, offset="",
                    tags="fighter", hp=800, armor=150, flux=300, diss=30, speed=240, acc=380, dec=320, turn=100,
                    tacc=200, mass=30, weapons=[("ENERGY", "conv_exp_f_synapse", 20)]),
    "mandible": dict(role="FIGHTER", desc="Assault", num=4, op=9, refit=8, form="CLAW", run=300, offset=400,
                     tags="fighter", hp=500, armor=75, flux=200, diss=30, speed=300, acc=450, dec=400, turn=140,
                     tacc=280, mass=20, weapons=[("ENERGY", "conv_exp_f_mandible", 20)]),
    "ganglion": dict(role="FIGHTER", desc="Support", num=3, op=12, refit=12, form="V", run=500, offset="",
                     tags="fighter", hp=500, armor=75, flux=200, diss=30, speed=220, acc=350, dec=300, turn=110,
                     tacc=220, mass=20, weapons=[("ENERGY", "conv_exp_f_ganglion", 30)]),
    "brood": dict(role="BOMBER", desc="Bomber", num=2, op=16, refit=15, form="V", run=2000, offset=600,
                  tags="bomber", hp=550, armor=75, flux=100, diss=20, speed=200, acc=320, dec=270, turn=90,
                  tacc=180, mass=30, weapons=[("MISSILE", "conv_exp_f_brood_torp", 5)]),
    "inoculator": dict(role="BOMBER", desc="Bomber", num=2, op=14, refit=15, form="V", run=2000, offset=600,
                       tags="bomber", hp=500, armor=75, flux=100, diss=20, speed=210, acc=320, dec=270, turn=90,
                       tacc=180, mass=30, weapons=[("MISSILE", "conv_exp_f_inoculator_torp", 5)]),
    "collapse": dict(role="BOMBER", desc="Siege Bomber", num=1, op=18, refit=20, form="V", run=2000, offset=600,
                     tags="bomber", hp=1200, armor=200, flux=100, diss=20, speed=170, acc=270, dec=220, turn=70,
                     tacc=140, mass=50, weapons=[("MISSILE", "conv_exp_f_collapse_torp", 5)]),
    "reflex": dict(role="INTERCEPTOR", desc="Interceptor", num=6, op=5, refit=4, form="CLAW", run=200, offset=700,
                   tags="interceptor", hp=180, armor=15, flux=150, diss=50, speed=360, acc=520, dec=470, turn=180,
                   tacc=360, mass=10, weapons=[("ENERGY", "conv_exp_f_reflex", 60)]),
    "antibody": dict(role="INTERCEPTOR", desc="Defensive Interceptor", num=4, op=8, refit=8, form="CLAW", run=200,
                     offset=700, tags="interceptor", hp=300, armor=30, flux=200, diss=50, speed=330, acc=470, dec=420,
                     turn=160, tacc=320, mass=15,
                     weapons=[("ENERGY", "conv_exp_f_antibody_pd", 360), ("MISSILE", "conv_exp_f_antibody_msl", 10)]),
    "phage": dict(role="INTERCEPTOR", desc="Expendable Interceptor", num=5, op=6, refit=4, form="CLAW", run=200,
                  offset=700, tags="interceptor", hp=150, armor=10, flux=150, diss=50, speed=380, acc=570, dec=470,
                  turn=200, tacc=400, mass=8, weapons=[("ENERGY", "conv_exp_f_phage_gun", 60)]),
}


def hull_points(im):
    """Convex hull of the opaque pixels, in ship coordinates around the sprite centre."""
    a = im.getchannel("A")
    w, h = im.size
    pts = [(x, y) for y in range(h) for x in range(w) if a.getpixel((x, y)) > 60]
    pts = sorted(set(pts))

    def cross(o, p, q):
        return (p[0] - o[0]) * (q[1] - o[1]) - (p[1] - o[1]) * (q[0] - o[0])

    lower, upper = [], []
    for p in pts:
        while len(lower) >= 2 and cross(lower[-2], lower[-1], p) <= 0:
            lower.pop()
        lower.append(p)
    for p in reversed(pts):
        while len(upper) >= 2 and cross(upper[-2], upper[-1], p) <= 0:
            upper.pop()
        upper.append(p)
    hull = lower[:-1] + upper[:-1]
    while len(hull) > 14:  # drop the point whose removal changes the shape least
        best, area = 0, None
        for i in range(len(hull)):
            o, p, q = hull[i - 1], hull[i], hull[(i + 1) % len(hull)]
            ar = abs(cross(o, p, q))
            if area is None or ar < area:
                best, area = i, ar
        hull.pop(best)
    cx, cy = w / 2, h / 2
    return [(round(cy - y, 1), round(cx - x, 1)) for x, y in hull], pts


def ship_file(wing, spec):
    path = f"{SPRITES}/conv_{wing}.png"
    im = Image.open(os.path.join(ROOT, path)).convert("RGBA")
    w, h = im.size
    bounds, pts = hull_points(im)
    radius = max((bx * bx + by * by) ** 0.5 for bx, by in bounds) + 2
    rear = min(bx for bx, _ in bounds)
    nose = max(bx for bx, _ in bounds)
    slots = []
    for i, (wtype, _, arc) in enumerate(spec["weapons"]):
        slots.append({"angle": 0, "arc": arc, "id": f"WS {i + 1:03d}", "locations": [round(nose * 0.4, 1), 0],
                      "mount": "HIDDEN", "size": "SMALL", "type": wtype})
    data = {
        "bounds": [v for p in bounds for v in p],
        "center": [w / 2, h / 2],
        "collisionRadius": round(radius),
        "coversColor": "",
        "engineSlots": [{"angle": 180, "contrailSize": 48, "length": max(16, h // 3), "location": [round(rear + 3, 1), 0],
                         "style": "HIGH_TECH", "width": max(6, w // 6)}],
        "height": h,
        "hullId": f"conv_exp_{wing}",
        "hullName": wing.capitalize(),
        "hullSize": "FIGHTER",
        "shieldCenter": [0, 0],
        "shieldRadius": round(radius),
        "spriteName": path,
        "style": "HIGH_TECH",
        "viewOffset": 0,
        "weaponSlots": slots,
        "width": w,
    }
    with open(os.path.join(ROOT, f"data/hulls/conv_exp_{wing}.ship"), "w") as f:
        json.dump(data, f, indent=4)


def upsert_csv(path, header, rows):
    """Replaces rows by id (column 1 for ship_data, column 0 for wing_data) or appends them."""
    full = os.path.join(ROOT, path)
    key = header.index("id")
    existing = []
    if os.path.exists(full):
        with open(full, newline="") as f:
            existing = list(csv.reader(f))
    else:
        existing = [header]
    ids = {r[key] for r in rows}
    kept = [r for r in existing if not (len(r) > key and r[key] in ids)]
    with open(full, "w", newline="") as f:
        csv.writer(f, lineterminator="\n").writerows(kept + rows)


def main():
    vanilla = os.path.join(os.path.dirname(ROOT), "vanilla_hulls/hulls")
    with open(os.path.join(vanilla, "ship_data.csv"), newline="") as f:
        ship_header = next(csv.reader(f))
    with open(os.path.join(vanilla, "wing_data.csv"), newline="") as f:
        wing_header = next(csv.reader(f))
    sh = {h: i for i, h in enumerate(ship_header) if h}
    wh = {h: i for i, h in enumerate(wing_header) if h}

    ship_rows, wing_rows = [], []
    os.makedirs(os.path.join(ROOT, "data/variants/fighters"), exist_ok=True)
    for n, (wing, s) in enumerate(WINGS.items()):
        ship_file(wing, s)
        r = [""] * len(ship_header)
        for k, v in {"name": wing.capitalize(), "id": f"conv_exp_{wing}", "tech/manufacturer": "Convergence",
                     "hitpoints": s["hp"], "armor rating": s["armor"], "max flux": s["flux"],
                     "flux dissipation": s["diss"], "ordnance points": 0, "max speed": s["speed"],
                     "acceleration": s["acc"], "deceleration": s["dec"], "max turn rate": s["turn"],
                     "turn acceleration": s["tacc"], "mass": s["mass"], "shield type": "NONE", "shield arc": 0,
                     "shield upkeep": 0, "shield efficiency": 0, "min crew": 0, "max crew": 0, "tags": FLAGS,
                     "number": f"9{n:02d}"}.items():
            r[sh[k]] = str(v)
        ship_rows.append(r)

        wr = [""] * len(wing_header)
        for k, v in {"id": f"conv_exp_{wing}_wing", "variant": f"conv_exp_{wing}_Fighter",
                     "tags": f"{s['tags']}, auto_fighter, {FLAGS}", "tier": 3, "fleet pts": max(3, s["op"] // 3),
                     "op cost": s["op"], "formation": s["form"], "range": 4000, "attackRunRange": s["run"],
                     "attackPositionOffset": s["offset"], "num": s["num"], "role": s["role"], "role desc": s["desc"],
                     "refit": s["refit"], "base value": 0, "number": f"9{n:02d}"}.items():
            wr[wh[k]] = str(v)
        wing_rows.append(wr)

        variant = {"variantId": f"conv_exp_{wing}_Fighter", "hullId": f"conv_exp_{wing}",
                   "displayName": wing.capitalize(), "fluxCapacitors": 0, "fluxVents": 0, "hullMods": [],
                   "goalVariant": False, "quality": 1,
                   "weaponGroups": [{"autofire": True, "mode": "LINKED", "weapons": {f"WS {i + 1:03d}": wid}}
                                    for i, (_, wid, _) in enumerate(s["weapons"])]}
        with open(os.path.join(ROOT, f"data/variants/fighters/conv_exp_{wing}_wing.variant"), "w") as f:
            json.dump(variant, f, indent=4)
    upsert_csv("data/hulls/ship_data.csv", ship_header, ship_rows)
    upsert_csv("data/hulls/wing_data.csv", wing_header, wing_rows)
    print("wings:", ", ".join(WINGS))


if __name__ == "__main__":
    main()
