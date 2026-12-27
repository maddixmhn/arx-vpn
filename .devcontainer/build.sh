#!/usr/bin/env bash
# Builds the Android app inside a Codespace, for when Actions cannot run. Usage: .devcontainer/build.sh [gradle task]
set -euo pipefail
cd "$(dirname "$0")/.."
export ANDROID_HOME="$HOME/android" GRADLE_OPTS="-Dorg.gradle.daemon=false"
tools="$ANDROID_HOME/cmdline-tools/latest"
if [ ! -x "$tools/bin/sdkmanager" ]; then
  mkdir -p "$ANDROID_HOME/cmdline-tools"
  zip=$(curl -fsSL https://dl.google.com/android/repository/repository2-3.xml | grep -oE 'commandlinetools-linux-[0-9]+_latest\.zip' | sort -t- -k3 -n | tail -1)
  curl -fsSL -o /tmp/tools.zip "https://dl.google.com/android/repository/$zip"
  unzip -q /tmp/tools.zip -d "$ANDROID_HOME/cmdline-tools" && mv "$ANDROID_HOME/cmdline-tools/cmdline-tools" "$tools"
fi
(yes || true) | "$tools/bin/sdkmanager" "platforms;android-37.0" "build-tools;36.0.0" platform-tools >/dev/null
git diff --quiet HEAD -- app && python3 brand/apply.py
cd app
./tools/get-cores.sh android
./gradlew --console=plain "${1:-:app:assembleDebug}"
find app/build/outputs -name '*.apk' -exec ls -lh {} +
