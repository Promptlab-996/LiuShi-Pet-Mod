#!/bin/sh
# Shared environment for build scripts: prefers local tools/jdk-*, falls back to JAVA_HOME.
ROOT="$(cd "$(dirname "$0")" && pwd)"
JHOME=""
for d in "$ROOT"/tools/jdk-*/Contents/Home "$ROOT"/tools/jdk-*; do
  if [ -x "$d/bin/java" ]; then JHOME="$d"; break; fi
done
if [ -z "$JHOME" ] && [ -n "$JAVA_HOME" ] && [ -x "$JAVA_HOME/bin/java" ]; then JHOME="$JAVA_HOME"; fi
if [ -z "$JHOME" ]; then
  echo "未找到 JDK：请将 JDK 17+ 放到 tools/ 或设置 JAVA_HOME" >&2
  exit 1
fi
JAVA="$JHOME/bin/java"
JAVAC="$JHOME/bin/javac"
JAR="$JHOME/bin/jar"
