#!/bin/sh
set -eu
cd "$(dirname "$0")"
. ./env.sh
[ -f build/liu.jar ] || ./build.sh
echo "== 校验明文资源开发模式 =="
"$JAVA" -Xmx192m -cp build/classes liu.Pet --verify --assets="$PWD/assets"
echo "== 校验加密 jar 发布模式 =="
"$JAVA" -Xmx192m -jar build/liu.jar --verify
