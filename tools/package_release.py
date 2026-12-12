#!/usr/bin/env python3
"""
Builds the release zip: The-Convergence-<version>.zip with a single "The Convergence" folder.

    python3 tools/package_release.py [output folder]     (default build/release)

Takes the version from mod_info.json and checks The-Convergence.version agrees. Packs mod_info.json, the version
file, LICENSE, CHANGELOG.md, icon.png, jars/, data/ and graphics/, leaving out what only development uses:
the test missions (data/missions) and their ship variants (conv_test_*, conv_exp_*), unused source art
(graphics/commodities, graphics/portraits/convergence/candidates and unmatched), and tool caches. Rebuild the jar first.
The test mode switch is only in spawning.json, and the package refuses to build if it is on.
"""
import os
import re
import sys
import zipfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import loosejson  # noqa: E402  (the game's JSON: comments, trailing commas)

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
FOLDER = "The Convergence"
FILES = ["mod_info.json", "The-Convergence.version", "LICENSE", "CHANGELOG.md", "icon.png"]
DIRS = ["jars", "data", "graphics"]
EXCLUDE = [
    r"^data/missions/",
    r"^data/variants/convergence/conv_test_[^/]*\.variant$",
    r"^data/variants/convergence/conv_exp_[^/]*\.variant$",
    r"^graphics/commodities/",
    r"^graphics/portraits/convergence/(candidates|unmatched)/",
    r"(^|/)__pycache__/", r"\.pyc$", r"(^|/)\.DS_Store$",
]


def load(path):
    return loosejson.load(os.path.join(ROOT, path))


def main():
    out_dir = sys.argv[1] if len(sys.argv) > 1 else os.path.join(ROOT, "build/release")
    version = load("mod_info.json")["version"]
    v = load("The-Convergence.version")["modVersion"]
    if f"{v['major']}.{v['minor']}.{v['patch']}" != version:
        sys.exit(f"The-Convergence.version ({v}) doesn't match mod_info.json ({version})")
    if load("data/config/convergence/spawning.json").get("testMode"):
        sys.exit("testMode is on in spawning.json")
    with open(os.path.join(ROOT, "data/config/LunaSettings.csv")) as f:
        if "conv_testMode" in f.read():
            sys.exit("the test mode toggle is still in the mod menu (LunaSettings.csv)")
    os.makedirs(out_dir, exist_ok=True)
    target = os.path.join(out_dir, f"The-Convergence-{version}.zip")
    paths = list(FILES)
    for d in DIRS:
        for dirpath, _, names in os.walk(os.path.join(ROOT, d)):
            for n in names:
                paths.append(os.path.relpath(os.path.join(dirpath, n), ROOT).replace(os.sep, "/"))
    keep = sorted(p for p in paths if not any(re.search(x, p) for x in EXCLUDE))
    with zipfile.ZipFile(target, "w", zipfile.ZIP_DEFLATED) as z:
        for p in keep:
            z.write(os.path.join(ROOT, p), f"{FOLDER}/{p}")
    print(f"{target}: {len(keep)} files, {os.path.getsize(target) / 1e6:.1f} MB")


if __name__ == "__main__":
    main()
