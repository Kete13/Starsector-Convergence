#!/usr/bin/env bash
# Builds jars/convergence.jar.
#
#   STARSECTOR_CORE=/path/to/starsector-core ./build.sh
#
# STARSECTOR_CORE is the folder that contains starfarer.api.jar:
#   Windows: <install>/starsector-core     Linux: <install>
#   macOS:   Starsector.app/Contents/Resources/Java
#
# Debug commands (Console Commands) are always compiled: against its jar if found (CONSOLE_JAR, or
# <install>/mods/Console Commands/jars/lw_Console.jar), otherwise against stand-ins in tools/compile-stubs.
set -euo pipefail
cd "$(dirname "$0")"

: "${STARSECTOR_CORE:?Set STARSECTOR_CORE to the folder containing starfarer.api.jar}"
CP="$STARSECTOR_CORE/starfarer.api.jar:$STARSECTOR_CORE/json.jar:$STARSECTOR_CORE/log4j-1.2.9.jar:$STARSECTOR_CORE/lwjgl.jar:$STARSECTOR_CORE/lwjgl_util.jar"

CONSOLE_JAR="${CONSOLE_JAR:-$STARSECTOR_CORE/../mods/Console Commands/jars/lw_Console.jar}"
SOURCES=$(find src -name '*.java')
STUB_SOURCES=""
if [ -f "$CONSOLE_JAR" ]; then
  CP="$CP:$CONSOLE_JAR"
  echo "Console Commands found: compiling debug commands against $CONSOLE_JAR"
else
  STUB_SOURCES="$(find tools/compile-stubs/console -name '*.java')"
  echo "Console Commands not found: compiling debug commands against stand-ins"
fi

# LunaLib is optional at runtime. To compile, use its jar if found (LUNALIB_JAR, or
# <install>/mods/LunaLib*/jars/LunaLib.jar), otherwise the compile-only stand-ins in
# tools/compile-stubs. Either way the stand-ins never go into the jar.
LUNALIB_JAR="${LUNALIB_JAR:-$( (ls "$STARSECTOR_CORE"/../mods/LunaLib*/jars/LunaLib.jar 2>/dev/null || true) | head -1)}"
STUB_CP=""
if [ -n "$LUNALIB_JAR" ] && [ -f "$LUNALIB_JAR" ]; then
  CP="$CP:$LUNALIB_JAR"
  echo "LunaLib found: compiling against $LUNALIB_JAR"
else
  STUB_SOURCES="$STUB_SOURCES $(find tools/compile-stubs/lunalib -name '*.java')"
  echo "LunaLib not found: compiling against stand-ins"
fi
if [ -n "${STUB_SOURCES// /}" ]; then
  rm -rf build/stubs && mkdir -p build/stubs
  javac --release 8 -nowarn -d build/stubs $STUB_SOURCES
  STUB_CP=":build/stubs"
fi

rm -rf build/classes && mkdir -p build/classes jars
# Starsector runs on Java 17; targeting 8 bytecode keeps the jar loadable on any supported runtime.
javac --release 8 -nowarn -encoding UTF-8 -cp "$CP$STUB_CP" -d build/classes $SOURCES
# Publish the storm registration only with a jar that contains its plugin.
jar cf build/convergence.jar -C build/classes .
jar tf build/convergence.jar > build/jar-contents.txt
if ! grep -Fxq 'kete/convergence/world/MistStorm.class' build/jar-contents.txt; then
  echo "Build failed: MistStorm.class missing; storm config not activated" >&2
  exit 1
fi
mv build/convergence.jar jars/convergence.jar
cp tools/config/nebula-custom-entities.json data/config/custom_entities.json
echo "Built jars/convergence.jar and activated nebula storm configuration"
