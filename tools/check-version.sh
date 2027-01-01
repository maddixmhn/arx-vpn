#!/usr/bin/env bash
# One version everywhere, and it only goes up. Run: tools/check-version.sh [newest released version]
set -euo pipefail
cd "$(dirname "$0")/.."
V=$(sed -n 's/^msx.versionName=//p' gradle.properties); IOS=$(sed -n "s/.*MARKETING_VERSION: '\(.*\)'/\1/p" ios/base.yml); bad=0
say() { echo "::error::$1"; bad=1; }
[[ "$V" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || say "$V is not a version like 0.0.1"
[ "$IOS" = "$V" ] || say "iPhone says $IOS, the other apps say $V"
for f in README.md README.fa.md; do
  n=$(grep -oE 'releases/download/v[0-9.]+/ARX-VPN-[0-9.]+-' "$f" | grep -vFxc "releases/download/v$V/ARX-VPN-$V-" || true); [ "$n" = 0 ] || say "$f has $n download links to another version"
done
OLD=${1:-}; OLD=${OLD#v}
if [ -n "$OLD" ] && [ "$OLD" != "$V" ] && [ "$(printf '%s\n%s\n' "$OLD" "$V" | sort -V | tail -1)" != "$V" ]; then say "$V is older than the released $OLD"; fi
[ "$bad" = 0 ] && echo "version $V is the same everywhere"
