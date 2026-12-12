#!/usr/bin/env bash
# Usage: scripts/bump-version.sh <major|minor|patch>
# Bumps version.properties and opens a section for it in CHANGELOG.md.
set -euo pipefail
cd "$(dirname "$0")/.."

current=$(sed -n 's/^VERSION_NAME=//p' version.properties)
IFS=. read -r major minor patch <<< "$current"
case "${1:-}" in
  major) major=$((major + 1)); minor=0; patch=0 ;;
  minor) minor=$((minor + 1)); patch=0 ;;
  patch) patch=$((patch + 1)) ;;
  *) echo "usage: $0 <major|minor|patch>" >&2; exit 1 ;;
esac
next="$major.$minor.$patch"

sed -i "s/^VERSION_NAME=.*/VERSION_NAME=$next/" version.properties
sed -i "s/^## \[Unreleased\]$/## [Unreleased]\n\n## [$next] - $(date +%F)/" CHANGELOG.md
echo "$current -> $next. Review CHANGELOG.md, commit, then: git tag v$next && git push --tags"
