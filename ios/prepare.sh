#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
python3 - <<'PY'
from pathlib import Path
import re, base64
src = next(Path('../shared/src/jvmMain').rglob('SignedFeed.jvm.kt')).read_text()
pin = base64.b64decode(re.search(r'PUBLIC_PIN = "([^"]+)"',src)[1],validate=True)
assert len(pin)==32
Path('Feed.der').write_bytes(pin)
PY
mkdir -p Assets.xcassets/AppIcon.appiconset
echo '{"info":{"version":1,"author":"xcode"}}' > Assets.xcassets/Contents.json
echo '{"images":[{"size":"1024x1024","idiom":"universal","platform":"ios","filename":"Icon.png"}],"info":{"version":1,"author":"xcode"}}' > Assets.xcassets/AppIcon.appiconset/Contents.json
sips -z 1024 1024 ../brand/icons/arx-vpn.png --out Assets.xcassets/AppIcon.appiconset/Icon.png >/dev/null
if command -v xcodegen >/dev/null; then
  xcodegen generate --spec "$1.yml"
else
  git clone --depth 1 --branch 2.49.1 https://github.com/yonaskolb/XcodeGen.git "$RUNNER_TEMP/XcodeGen"
  swift run --package-path "$RUNNER_TEMP/XcodeGen" xcodegen generate --spec "$PWD/$1.yml"
fi
