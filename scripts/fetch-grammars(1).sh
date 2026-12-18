#!/usr/bin/env bash
# Downloads the TextMate grammars listed in scripts/grammars.txt from the pinned tm-grammars package.
# CI runs this before every build. Languages whose grammar is missing open as plain text.
set -euo pipefail
cd "$(dirname "$0")/.."

VERSION=1.32.17
ASSETS=feature/editor/src/main/assets/textmate
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT

curl -fsSL --retry 5 "https://registry.npmjs.org/tm-grammars/-/tm-grammars-$VERSION.tgz" | tar xz -C "$tmp"
rm -rf "$ASSETS/vendor"
mkdir -p "$ASSETS/vendor"
cp "$tmp"/package/{LICENSE,NOTICE} "$ASSETS/vendor/" 2>/dev/null || true

python3 - "$tmp/package/grammars" "$ASSETS" <<'PY'
import json, os, shutil, sys

source, assets = sys.argv[1], sys.argv[2]
found = 0
for name in open("scripts/grammars.txt").read().split():
    path = f"{source}/{name}.json"
    if not os.path.exists(path):
        print(f"::warning::No grammar for {name}")
        continue
    with open(path, encoding="utf-8") as file:
        scope = json.load(file)["scopeName"]
    shutil.copy(path, f"{assets}/vendor/{name}.json")
    entry = {"name": name, "scopeName": scope, "grammar": f"textmate/vendor/{name}.json"}
    if os.path.exists(f"{assets}/config/{name}.json"):
        entry["languageConfiguration"] = f"textmate/config/{name}.json"
    with open(f"{assets}/vendor/{name}.registry.json", "w") as file:
        json.dump({"languages": [entry]}, file)
    found += 1
print(f"{found} grammars ready")
PY
