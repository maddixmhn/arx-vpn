#!/usr/bin/env bash
# newest: writes the newest versions into tools/engines.txt and prints what changed.
# copy:   downloads them into out/, checked, under the names the build expects.
set -euo pipefail
cd "$(dirname "$0")/.."
LIST=tools/engines.txt
rows() { grep -v '^#' "$LIST" | awk 'NF==3'; }

case "${1:-}" in
newest)
  rows > "$LIST.old"
  while read -r name repo have; do
    tags=$(gh api --paginate "repos/$repo/releases?per_page=100" --jq '.[] | select(.draft|not) | .tag_name' </dev/null)
    if [ "$name" = zeptun ]; then now=$(grep -E '^v[0-9]+(\.[0-9]+)*$' <<<"$tags" | sort -V | tail -1)
    else now=$(sed -n "s/^$name-\(r[0-9][0-9]*\)$/\1/p" <<<"$tags" | sort -V | tail -1); fi
    [ -n "$now" ] || { echo "no release of $name in $repo" >&2; exit 1; }
    # only up, never back to an older one
    if [ "$now" != "$have" ] && [ "$(printf '%s\n%s\n' "$have" "$now" | sort -V | tail -1)" = "$now" ]; then
      echo "- $name: $have → $now"
      awk -v n="$name" -v v="$now" '$1==n{sub(/[^ ]+$/,v)}1' "$LIST" > "$LIST.new"; mv "$LIST.new" "$LIST"
    fi
  done < "$LIST.old"
  rm "$LIST.old" ;;
copy)
  rm -rf in out; mkdir -p in out
  while read -r name repo have; do
    tag="$name-$have"; [ "$name" = zeptun ] && tag=$have
    d="in/$name"; mkdir "$d"; gh release download "$tag" -R "$repo" -D "$d" </dev/null
    ( cd "$d"; sha256sum --ignore-missing --quiet -c SHA256SUMS ); echo "$repo $tag: $(ls "$d" | wc -l) files"
    for f in "$d"/*; do
      n=$(basename "$f"); [ "$n" = SHA256SUMS ] && continue
      m=${n//zedcore/msxcore}; m=${m//zedscan/msxscan}; m=${m//zeddns/msxdns}
      [ ! -e "out/$m" ] || { echo "twice: $m"; exit 1; }; cp "$f" "out/$m"
    done
  done < <(rows)
  for z in out/msxscan-android-*.zip; do
    rm -rf w; mkdir w; unzip -q "$z" -d w
    find w -name '*zedscan*' | while read -r f; do mv "$f" "$(dirname "$f")/$(basename "$f" | sed s/zedscan/msxscan/)"; done
    rm "$z"; ( cd w; zip -qr "../$z" . )
  done
  rm -rf w; ( cd out; sha256sum -- * > SHA256SUMS; ls -l ) ;;
*) echo "newest or copy" >&2; exit 2 ;;
esac
