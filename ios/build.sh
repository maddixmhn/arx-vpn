#!/bin/bash
set -euo pipefail
case "$1" in
  simulator) target=IosSimulatorArm64; variant=Debug; folder=debug; spec=simulator ;;
  device) target=IosArm64; variant=Release; folder=release; spec=project
    (cd ios && shasum -a 256 -c Engine.zip.sha256 && ditto -x -k Engine.zip .) ;;
  *) exit 2 ;;
esac
./gradlew -PappleOnly ":shared:link${variant}Framework${target}"
ditto "shared/build/bin/i${target:1}/${folder}Framework/ArxUI.framework" ios/ArxUI.framework
bash ios/prepare.sh "$spec"
