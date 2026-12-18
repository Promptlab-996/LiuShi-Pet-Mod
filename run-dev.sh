#!/bin/sh
set -eu
cd "$(dirname "$0")"
. ./env.sh
if [ ! -f build/classes/liu/Pet.class ]; then
  mkdir -p build/classes
  "$JAVAC" --release 17 -encoding UTF-8 -d build/classes $(find src/main/java -name '*.java')
fi
exec "$JAVA" -Xmx192m -cp build/classes liu.Pet --assets="$PWD/assets" "$@"
