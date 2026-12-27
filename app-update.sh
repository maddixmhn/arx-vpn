#!/usr/bin/env bash
# Brings a newer ZedSecure release into app/ and keeps our own changes. ./app-update.sh [tag]
set -euo pipefail
cd "$(dirname "$0")"
repo=https://github.com/CluvexStudio/ZedSecure.git; old=$(cat app.version)
new=${1:-$(git ls-remote --tags --refs "$repo" 'v*' | sed 's|.*/||' | grep -E '^v[0-9.]+$' | sort -V | tail -1)}
[ "$new" != "$old" ] || { echo "app is up to date ($old)"; exit 0; }
[ -z "$(git status --porcelain -- app app.version)" ] || { echo "Commit or undo your changes in app/ first" >&2; exit 1; }
git fetch -q --depth 1 "$repo" "refs/tags/$old"; a=$(git rev-parse 'FETCH_HEAD^{commit}')
git fetch -q --depth 1 "$repo" "refs/tags/$new"; b=$(git rev-parse 'FETCH_HEAD^{commit}')
patch=$(mktemp); trap 'rm "$patch"' EXIT
git diff --binary --full-index "$a" "$b" > "$patch"
echo "$new" > app.version
if git apply -3 --directory=app "$patch"; then git add app app.version; echo "app moved from $old to $new; build and test before you commit"
else echo "app moved from $old to $new with conflicts in:"; git diff --name-only --diff-filter=U; exit 2; fi
