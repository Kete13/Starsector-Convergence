#!/usr/bin/env bash
# Offline checks for the mod. Does NOT replace in-game testing
# (see docs/testing-milestone-1.md).
#
#   dev/verify.sh
#
# Optional environment variables:
#   CONSOLE_JAR  path to Console Commands' jars/lw_Console.jar
#                (compile-checks data/console/commands)
#   JANINO_CP    classpath of a Janino 2.5.x build
#                (compiles data/scripts with the same compiler family Starsector uses)
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
BUILD="$(mktemp -d)"
trap 'rm -rf "$BUILD"' EXIT
cd "$ROOT"

echo "== 1. API stubs"
find dev/api-stubs -name '*.java' > "$BUILD/stubs.txt"
javac -nowarn --release 8 -d "$BUILD/stubs" @"$BUILD/stubs.txt"

echo "== 2. javac: mod scripts against stubs"
find data/scripts -name '*.java' > "$BUILD/scripts.txt"
javac -Xlint:-rawtypes,-unchecked,-options -Werror --release 8 -cp "$BUILD/stubs" -d "$BUILD/scripts" @"$BUILD/scripts.txt"

if [ -n "${CONSOLE_JAR:-}" ]; then
  echo "== 3. javac: console commands against lw_Console.jar"
  find data/console -name '*.java' > "$BUILD/console.txt"
  javac -Xlint:-rawtypes,-unchecked,-options --release 8 \
    -cp "$BUILD/stubs:$BUILD/scripts:$CONSOLE_JAR" -d "$BUILD/console" @"$BUILD/console.txt"
else
  echo "== 3. skipped (set CONSOLE_JAR to compile-check console commands)"
fi

if [ -n "${JANINO_CP:-}" ]; then
  echo "== 4. Janino: loose sources compiled on demand, as Starsector does"
  javac -nowarn -cp "$JANINO_CP" -d "$BUILD/janino-check" dev/janino/JaninoCheck.java
  # Console commands are resolved against dev/console-stubs (signatures copied from lw_Console.jar,
  # which step 3 checks): the real jar needs LazyLib and the game to load by reflection.
  javac -nowarn --release 8 -d "$BUILD/console-stubs" $(find dev/console-stubs -name '*.java')
  DIRS="data/scripts data/console"
  PARENT="$BUILD/stubs:$BUILD/console-stubs"
  java -cp "$JANINO_CP:$BUILD/janino-check" JaninoCheck "$PARENT" "$ROOT" $DIRS
else
  echo "== 4. skipped (set JANINO_CP to compile with Janino 2.5.x)"
fi

echo "== 5. Janino-compatibility lint (no generics/enums/annotations/lambdas in shipped sources)"
python3 -I dev/janino_lint.py data/scripts data/console

echo "== 6. Unit tests (core model)"
javac -Xlint:-rawtypes,-unchecked,-options --release 8 -cp "$BUILD/scripts" -d "$BUILD/tests" dev/tests/ConvergenceCoreTest.java
java -cp "$BUILD/scripts:$BUILD/tests" ConvergenceCoreTest

echo "== 7. Data files"
python3 -I dev/check_data.py "$ROOT"

echo "All offline checks passed."
