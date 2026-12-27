#!/usr/bin/env python3
"""Carries an APK signature apart from the APK.

The signing key stays on the owner's machine. There, `take` compares the signed file with the unsigned one from the
build and keeps only what signing added (a few hundred kilobytes). On the build machine, `put` joins the two again and checks
the result, byte for byte, against the hash of the file the owner signed.

  signature.py take UNSIGNED SIGNED OUT.sig
  signature.py put  UNSIGNED OUT.sig SIGNED
"""
import base64
import hashlib
import json
import sys
import zlib


def sha(data):
    return hashlib.sha256(data).hexdigest()


def same_start(a, b):
    low, high = 0, min(len(a), len(b))
    while low < high:
        middle = (low + high + 1) // 2
        if a[:middle] == b[:middle]:
            low = middle
        else:
            high = middle - 1
    return low


def take(unsigned, signed, out):
    a, b = open(unsigned, "rb").read(), open(signed, "rb").read()
    # Signing leaves every packed file where it was and rewrites only what follows: the signature and the directory.
    start = same_start(a, b)
    if len(b) - start > 4_000_000:
        sys.exit("signing moved files inside the APK; align it first and sign with --alignment-preserved true")
    end = base64.b64encode(zlib.compress(b[start:], 9)).decode()
    json.dump({"unsigned": sha(a), "signed": sha(b), "at": start, "end": end}, open(out, "w"), indent=1)
    print(f"{out}: {len(end)} bytes")


def put(unsigned, signature, out):
    a, s = open(unsigned, "rb").read(), json.load(open(signature))
    if sha(a) != s["unsigned"]:
        sys.exit(f"{unsigned} is not the file that was signed")
    b = a[: s["at"]] + zlib.decompress(base64.b64decode(s["end"]))
    if sha(b) != s["signed"]:
        sys.exit("the joined file does not match the signed one")
    open(out, "wb").write(b)
    print(f"{out}: {s['signed']}")


if len(sys.argv) != 5 or sys.argv[1] not in ("take", "put"):
    sys.exit(__doc__)
{"take": take, "put": put}[sys.argv[1]](*sys.argv[2:])
