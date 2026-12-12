#!/usr/bin/env python3
"""Builds the Converged strikecraft (docs/strikecraft.md): one fighter hull, variant and wing per sprite in
graphics/ships/convergence/fighters/, in two families: experimental (conv_exp_*, built into Bound and Converged
carriers) and Severed (conv_sev_*, green, recovered at the Galatia Academy, for any carrier; conv_sev_<wing>.png
is made here from the approved sprite).

Writes:
  data/hulls/conv_exp_<wing>.ship        bounds traced from the sprite's alpha, centre, engine, weapon slots
  data/hulls/ship_data.csv               one row per fighter hull (created if missing; rows replaced by id)
  data/hulls/wing_data.csv               one row per wing (likewise)
  data/variants/fighters/conv_exp_<wing>_wing.variant  (fighter variants only load from this folder)

The game sprites (graphics/ships/convergence/fighters/conv_<wing>.png) are made here at half the size of the
approved sprites in assets/concepts/strikecraft/. Sprites point up. In .ship coordinates +x is forward (up the sprite) and +y is to the left.
Run: python3 tools/make_experimental_wings.py
"""
import csv
import json
import os
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SPRITES = "graphics/ships/convergence/fighters"
# the approved strikecraft sprites (assets/concepts/strikecraft/<wing>.png) are drawn at twice game size: the game
# sprite conv_<wing>.png is this fraction of them
MASTERS = "assets/concepts/strikecraft"
SCALE = 0.5
FLAGS = "conv_experimental, no_sell, no_dealer, no_drop, no_drop_salvage"
# Severed wings (conv_sev_*): the same craft in the Severed green, recovered at the Galatia Academy, for any carrier
SEV_FLAGS = "conv_severed, no_sell, no_dealer, no_drop, no_drop_salvage"
SEVERED_HUE = 144   # degrees from the crimson to the Severed green (110, 255, 150), as for the weapon sprites
FAMILIES = {"exp": dict(prefix="conv_exp_", flags=FLAGS, suffix="", number="9"),
            "sev": dict(prefix="conv_sev_", flags=SEV_FLAGS, suffix=" (Severed)", number="8")}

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


def game_sprite(wing):
    """conv_<wing>.png: the approved sprite at SCALE, even-sized so its centre falls on a pixel corner."""
    im = Image.open(os.path.join(ROOT, f"{MASTERS}/{wing}.png")).convert("RGBA")
    w, h = (max(2, 2 * round(d * SCALE / 2)) for d in im.size)
    im.resize((w, h), Image.LANCZOS).save(os.path.join(ROOT, f"{SPRITES}/conv_{wing}.png"))


def severed_sprite(wing):
    """conv_sev_<wing>.png: the approved sprite with its red glow turned Severed green (the carapace stays)."""
    import colorsys
    im = Image.open(os.path.join(ROOT, f"{SPRITES}/conv_{wing}.png")).convert("RGBA")
    px = im.load()
    d = SEVERED_HUE / 360.0
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = px[x, y]
            if a:
                h, l, s = colorsys.rgb_to_hls(r / 255, g / 255, b / 255)
                r2, g2, b2 = colorsys.hls_to_rgb((h + d) % 1.0, l, s)
                px[x, y] = (round(r2 * 255), round(g2 * 255), round(b2 * 255), a)
    path = f"{SPRITES}/conv_sev_{wing}.png"
    im.save(os.path.join(ROOT, path))
    return path


def ship_file(wing, spec, fam="exp"):
    f = FAMILIES[fam]
    path = f"{SPRITES}/conv_{wing}.png" if fam == "exp" else severed_sprite(wing)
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
        "engineSlots": [{"angle": 180, "contrailSize": 24, "length": max(8, h // 3), "location": [round(rear + 2, 1), 0],
                         "style": "HIGH_TECH", "width": max(4, w // 6)}],
        "height": h,
        "hullId": f"{f['prefix']}{wing}",
        "hullName": wing.capitalize() + f["suffix"],
        "hullSize": "FIGHTER",
        "shieldCenter": [0, 0],
        "shieldRadius": round(radius),
        "spriteName": path,
        "style": "HIGH_TECH",
        "viewOffset": 0,
        "weaponSlots": slots,
        "width": w,
    }
    with open(os.path.join(ROOT, f"data/hulls/{f['prefix']}{wing}.ship"), "w") as out:
        json.dump(data, out, indent=4)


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
    for fam, f in FAMILIES.items():
        pre = f["prefix"]
        for n, (wing, s) in enumerate(WINGS.items()):
            if fam == "exp":
                game_sprite(wing)
            ship_file(wing, s, fam)
            r = [""] * len(ship_header)
            for k, v in {"name": wing.capitalize() + f["suffix"], "id": f"{pre}{wing}", "tech/manufacturer": "Convergence",
                         "hitpoints": s["hp"], "armor rating": s["armor"], "max flux": s["flux"],
                         "flux dissipation": s["diss"], "ordnance points": 0, "max speed": s["speed"],
                         "acceleration": s["acc"], "deceleration": s["dec"], "max turn rate": s["turn"],
                         "turn acceleration": s["tacc"], "mass": s["mass"], "shield type": "NONE", "shield arc": 0,
                         "shield upkeep": 0, "shield efficiency": 0, "min crew": 0, "max crew": 0, "tags": f["flags"],
                         "number": f"{f['number']}{n:02d}"}.items():
                r[sh[k]] = str(v)
            ship_rows.append(r)

            wr = [""] * len(wing_header)
            for k, v in {"id": f"{pre}{wing}_wing", "variant": f"{pre}{wing}_Fighter",
                         "tags": f"{s['tags']}6, {s['tags']}, auto_fighter, {f['flags']}",   # <role>6: autofit category "tier": 3, "fleet pts": max(3, s["op"] // 3),
                         "op cost": s["op"], "formation": s["form"], "range": 4000, "attackRunRange": s["run"],
                         "attackPositionOffset": s["offset"], "num": s["num"], "role": s["role"], "role desc": s["desc"],
                         "refit": s["refit"], "base value": 0, "number": f"{f['number']}{n:02d}"}.items():
                wr[wh[k]] = str(v)
            wing_rows.append(wr)

            variant = {"variantId": f"{pre}{wing}_Fighter", "hullId": f"{pre}{wing}",
                       "displayName": wing.capitalize() + f["suffix"], "fluxCapacitors": 0, "fluxVents": 0,
                       "hullMods": [], "goalVariant": False, "quality": 1,
                       "weaponGroups": [{"autofire": True, "mode": "LINKED",
                                         "weapons": {f"WS {i + 1:03d}": wid.replace("conv_exp_", pre)}}
                                        for i, (_, wid, _) in enumerate(s["weapons"])]}
            with open(os.path.join(ROOT, f"data/variants/fighters/{pre}{wing}_wing.variant"), "w") as out:
                json.dump(variant, out, indent=4)
    upsert_csv("data/hulls/ship_data.csv", ship_header, ship_rows)
    upsert_csv("data/hulls/wing_data.csv", wing_header, wing_rows)
    print("wings (experimental and Severed):", ", ".join(WINGS))


if __name__ == "__main__":
    main()
