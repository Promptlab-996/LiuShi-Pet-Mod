#!/bin/sh
set -eu
cd "$(dirname "$0")"
GO="$PWD/tools/go/bin/go"
if [ ! -x "$GO" ]; then GO="$(command -v go || true)"; fi
if [ -z "$GO" ] || [ ! -x "$GO" ]; then
  echo "未找到 Go：请把 Go 工具链解压到 tools/go 或安装 go" >&2
  exit 1
fi
(cd backend && "$GO" test ./... && "$GO" build -o ../build/liushi-backend .)
echo "后端构建完成: build/liushi-backend"
