#!/bin/sh
# Copies the pages in wiki/ to the repository's GitHub wiki.
# The wiki must be switched on (Settings > Features > Wikis) and have at least one page,
# which creates its git repository. Run from the repository root:  sh tools/publish_wiki.sh
set -e
REPO="https://github.com/Kete13/Starsector-Convergence.wiki.git"
TMP=$(mktemp -d)
git clone -q "$REPO" "$TMP"
cp wiki/*.md "$TMP"/
mkdir -p "$TMP/images" && cp wiki/images/* "$TMP/images/"
cd "$TMP"
git add -A
git commit -qm "Update wiki from wiki/ in the main repository" || { echo "Wiki already up to date"; exit 0; }
git push -q
echo "Wiki published: https://github.com/Kete13/Starsector-Convergence/wiki"
