#!/usr/bin/env bash
# Builds jars/convergence.jar.
#
#   STARSECTOR_CORE=/path/to/starsector-core ./build.sh
#
# STARSECTOR_CORE is the folder that contains starfarer.api.jar:
#   Windows: <install>/starsector-core     Linux: <install>
#   macOS:   Starsector.app/Contents/Resources/Java
#
# Debug commands are compiled only if Console Commands is found
# (CONSOLE_JAR, or <install>/mods/Console Commands/jars/lw_Console.jar).
set -euo pipefail
cd "$(dirname "$0")"

: "${STARSECTOR_CORE:?Set STARSECTOR_CORE to the folder containing starfarer.api.jar}"
CP="$STARSECTOR_CORE/starfarer.api.jar:$STARSECTOR_CORE/json.jar:$STARSECTOR_CORE/log4j-1.2.9.jar:$STARSECTOR_CORE/lwjgl.jar:$STARSECTOR_CORE/lwjgl_util.jar"

CONSOLE_JAR="${CONSOLE_JAR:-$STARSECTOR_CORE/../mods/Console Commands/jars/lw_Console.jar}"
SOURCES=$(find src -name '*.java' -not -path 'src/kete/convergence/debug/*')
if [ -f "$CONSOLE_JAR" ]; then
  CP="$CP:$CONSOLE_JAR"
  SOURCES="$SOURCES $(find src/kete/convergence/debug -name '*.java')"
  echo "Console Commands found: debug commands included"
else
  echo "Console Commands not found: building without debug commands"
fi

rm -rf build && mkdir -p build/classes jars
# Starsector runs on Java 17; targeting 8 bytecode keeps the jar loadable on any supported runtime.
javac --release 8 -nowarn -encoding UTF-8 -cp "$CP" -d build/classes $SOURCES
jar cf jars/convergence.jar -C build/classes .
echo "Built jars/convergence.jar"
