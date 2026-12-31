#!/bin/bash
set -euo pipefail
runtime=$(xcrun simctl list runtimes -j | python3 -c '
import json,sys
print(next(r["identifier"] for r in reversed(json.load(sys.stdin)["runtimes"]) if r["isAvailable"] and ".iOS-" in r["identifier"]))')
mkdir -p shots
# Share the exact tested app product with the CI artifact packager.
derived="${ARX_SIM_DERIVED_DATA:-$(mktemp -d "${TMPDIR:-/tmp}/arx-simulator.XXXXXXXX")}"
for model in "iPhone SE (3rd generation)" "iPhone 16 Pro Max"; do
  id=$(xcrun simctl create "ARX $model" "$model" "$runtime")
  xcrun simctl boot "$id"
  xcrun simctl bootstatus "$id" -b
  xcodebuild test -project ios/Arx.xcodeproj -scheme Arx -destination "id=$id"     -derivedDataPath "$derived" -parallel-testing-enabled NO -resultBundlePath "$id.xcresult" CODE_SIGNING_ALLOWED=NO
  xcrun xcresulttool export attachments --path "$id.xcresult" --output-path "shots/$model"
  test "$(find "shots/$model" -iname '*.png' | wc -l)" -ge 8
  xcrun simctl shutdown "$id"
done
