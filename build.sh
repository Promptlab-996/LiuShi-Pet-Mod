#!/bin/sh
set -eu
cd "$(dirname "$0")"
. ./env.sh
rm -rf build/classes
mkdir -p build/classes tools/classes
"$JAVAC" --release 17 -encoding UTF-8 -d build/classes $(find src/main/java -name '*.java')
"$JAVAC" -encoding UTF-8 -d tools/classes tools/src/Crypto.java
"$JAVA" -cp tools/classes Crypto pack assets build/classes build/liu.jar
if [ -x "$ROOT/tools/go/bin/go" ] || command -v go >/dev/null 2>&1; then ./build-backend.sh; fi
echo "构建完成: build/liu.jar"
