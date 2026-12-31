#!/usr/bin/env python3
"""Stops the build when an APK grows past its ceiling.

  apk-budget.py BUDGET_FILE DIST_DIR VERSION

BUDGET_FILE has one line per download: a name (an ABI, "universal" or "play") and its ceiling in MiB.
A download that is missing from DIST_DIR, or bigger than its ceiling, fails the check. Raising a ceiling is a
deliberate edit in review, never a side effect of adding something.
"""
import os
import sys


def read_budget(path):
    budget = {}
    with open(path, encoding="utf-8") as f:
        lines = f.readlines()
    for number, line in enumerate(lines, 1):
        line = line.split("#", 1)[0].strip()
        if not line:
            continue
        parts = line.split()
        if len(parts) != 2:
            sys.exit(f"{path}:{number}: expected 'name ceiling-in-MiB', got {line!r}")
        name, ceiling = parts
        if name in budget:
            sys.exit(f"{path}:{number}: {name} is listed twice")
        try:
            budget[name] = float(ceiling)
        except ValueError:
            sys.exit(f"{path}:{number}: {ceiling!r} is not a number")
    if not budget:
        sys.exit(f"{path} lists no downloads")
    return budget


def file_for(name, dist, version):
    if name == "play":
        return os.path.join(dist, f"ARX-VPN-{version}-play.aab")
    return os.path.join(dist, f"ARX-VPN-{version}-{name}-unsigned.apk")


def check(budget, dist, version):
    rows, failed = [], []
    for name, ceiling in budget.items():
        path = file_for(name, dist, version)
        if not os.path.isfile(path):
            failed.append(f"{name}: {os.path.basename(path)} was not built")
            rows.append((name, None, ceiling))
            continue
        size = os.path.getsize(path) / 1048576
        rows.append((name, size, ceiling))
        if size > ceiling:
            failed.append(f"{name}: {size:.1f} MiB is over its ceiling of {ceiling:.1f} MiB")
    return rows, failed


def main(argv):
    if len(argv) != 4:
        sys.exit(__doc__)
    rows, failed = check(read_budget(argv[1]), argv[2], argv[3])
    print("| Download | Size | Ceiling |\n|---|---:|---:|")
    for name, size, ceiling in rows:
        print(f"| {name} | {'missing' if size is None else f'{size:.1f} MiB'} | {ceiling:.1f} MiB |")
    for line in failed:
        print(f"::error::{line}", file=sys.stderr)
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
