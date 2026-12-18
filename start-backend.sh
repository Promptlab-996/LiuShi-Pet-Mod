#!/bin/sh
set -eu
cd "$(dirname "$0")"
if [ ! -x build/liushi-backend ]; then
  ./build-backend.sh
fi
# 可选环境变量：AI_BASE_URL / AI_API_KEY / AI_MODEL / AI_SYSTEM_PROMPT
# 也可在 backend/config.json 中配置（见 backend/config.example.json）
exec ./build/liushi-backend "$@"
