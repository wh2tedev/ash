#!/usr/bin/env bash
# Fails when version.properties, CHANGELOG.md and the git tag (optional) disagree.
set -euo pipefail
cd "$(dirname "$0")/.."

version=$(sed -n 's/^VERSION_NAME=//p' version.properties)
[[ $version =~ ^[0-9]+\.[0-9]{1,2}\.[0-9]{1,2}$ ]] || { echo "Invalid version: $version" >&2; exit 1; }
grep -qF "## [$version]" CHANGELOG.md || { echo "CHANGELOG.md has no entry for $version" >&2; exit 1; }
if [[ -n "${1:-}" && "$1" != "v$version" ]]; then
  echo "Tag $1 does not match version $version" >&2
  exit 1
fi
echo "Version $version OK"
