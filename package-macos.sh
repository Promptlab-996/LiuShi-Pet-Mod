#!/bin/sh
set -eu
cd "$(dirname "$0")"
. ./env.sh
[ -f build/liu.jar ] || ./build.sh
rm -rf dist/macos
mkdir -p dist/macos
ICON="$PWD/tools/LiuShi.icns"
"$JHOME/bin/jpackage" --type app-image \
  --dest dist/macos \
  --name LiuShiPet \
  --input build \
  --main-jar liu.jar \
  --main-class liu.Pet \
  --java-options "-Xmx192m" \
  --app-version "${APP_VERSION:-1.6.6}" \
  --mac-package-identifier "${APP_ID:-com.sovane.liushi}" \
  --icon "$ICON" \
  --description "${APP_NAME:-攒劲阴阳柳师·桌宠版}"
echo "打包完成: dist/macos/LiuShiPet.app"
