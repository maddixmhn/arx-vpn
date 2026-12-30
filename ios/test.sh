#!/bin/bash
set -eu
dir=$(mktemp -d /private/tmp/arx.XXXXXXXX)
swiftc -module-cache-path "$dir/cache" ios/App/Profiles.swift ios/Tests/main.swift -o "$dir/check"
"$dir/check"
