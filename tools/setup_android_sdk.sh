#!/usr/bin/env bash
# 安装 Android SDK 所需组件（cmdline-tools / platform-tools / platform 35 / build-tools 35）
set -euo pipefail

SDK_ROOT="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-/root/android-sdk}}"
JAVA_HOME_DIR="${JAVA_HOME:-/root/.sdkman/candidates/java/current}"
ZIP_URL="https://dl.google.com/android/repository/commandlinetools-linux-17093898_latest.zip"

echo "[1/6] 准备目录: ${SDK_ROOT}"
mkdir -p "${SDK_ROOT}/cmdline-tools"

if [ ! -x "${SDK_ROOT}/cmdline-tools/latest/bin/sdkmanager" ]; then
  echo "[2/6] 下载 cmdline-tools"
  curl -fSL --retry 3 -o /tmp/cmdline-tools.zip "${ZIP_URL}"
  rm -rf /tmp/cmdline-extract && mkdir -p /tmp/cmdline-extract
  unzip -q -o /tmp/cmdline-tools.zip -d /tmp/cmdline-extract
  rm -rf "${SDK_ROOT}/cmdline-tools/latest"
  mv /tmp/cmdline-extract/cmdline-tools "${SDK_ROOT}/cmdline-tools/latest"
else
  echo "[2/6] cmdline-tools 已存在，跳过"
fi

export JAVA_HOME="${JAVA_HOME_DIR}"
export ANDROID_HOME="${SDK_ROOT}"
export ANDROID_SDK_ROOT="${SDK_ROOT}"
export PATH="${JAVA_HOME}/bin:${SDK_ROOT}/cmdline-tools/latest/bin:${PATH}"

echo "[3/6] 接受许可证"
yes | sdkmanager --licenses > /dev/null 2>&1 || true

echo "[4/6] 安装 platform-tools / platforms;android-35 / build-tools;35.0.0"
sdkmanager --install "platform-tools" "platforms;android-35" "build-tools;35.0.0" 2>&1 | tail -20

echo "[5/6] 安装结果"
ls "${SDK_ROOT}"
ls "${SDK_ROOT}/platforms" || true
ls "${SDK_ROOT}/build-tools" || true

echo "[6/6] 写出 local.properties"
cd "${1:-/root/dsh/k/xx}"
printf 'sdk.dir=%s\n' "${SDK_ROOT}" > local.properties
cat local.properties
echo "DONE_SDK_SETUP"
