#!/usr/bin/env bash
# 一键修改写死的服务地址（客户端路径按接入文档固定为 /api/v1/brief）
# 用法: bash tools/set_endpoint.sh https://your-host
set -euo pipefail
URL="${1:?用法: bash tools/set_endpoint.sh <服务地址>}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
FILE="$ROOT/app/src/main/java/com/dsh/notifykeeper/core/ApiConfig.kt"
sed -i "s|const val BASE_URL = \".*\"|const val BASE_URL = \"$URL\"|" "$FILE"
grep -n "BASE_URL" "$FILE"
echo "已更新服务地址：$URL"
echo "重新构建：cd $ROOT && ./gradlew :app:assembleRelease"
