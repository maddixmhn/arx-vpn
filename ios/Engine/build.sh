#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
export GOSUMDB=sum.golang.org GOPROXY=https://proxy.golang.org
unset GOPRIVATE GONOSUMDB
revision=cb0b20ee851d7fd68a903756b0c6ae3cd6486349
test -f go.mod || go mod init arx.local/engine
work=$(mktemp -d)
module=github.com/xtls/xray-core
# Authenticate the exact revision through sumdb before selecting transitive versions.
identity() {
  python3 -c '
import json,sys
m=json.load(sys.stdin)
if not m.get("Sum","").startswith("h1:") or "Replace" in m:
    sys.exit("Missing authenticated Xray source")
print(m["Path"],m["Version"],m["Sum"])'
}
go mod download -json "$module@$revision" | identity > "$work/expected"
go get "$module@$revision"
go get -tool golang.org/x/mobile/cmd/gomobile@v0.0.0-20261210021432-8278c22f72ca golang.org/x/mobile/cmd/gobind@v0.0.0-20261210021432-8278c22f72ca
go mod tidy
go mod download all
go mod verify
go list -m -json "$module" | identity > "$work/resolved"
cmp "$work/expected" "$work/resolved" || { echo 'Xray version or checksum changed'; exit 1; }
go build -o "$PWD/gobind" golang.org/x/mobile/cmd/gobind
export PATH="$PWD:$PATH"
go run golang.org/x/mobile/cmd/gomobile bind -target=ios/arm64,iossimulator/arm64 -iosversion=16.0 -ldflags="-s -w" -o ../Engine.xcframework .
cd ..
ditto -c -k --keepParent Engine.xcframework Engine.zip
shasum -a 256 Engine.zip > Engine.zip.sha256
