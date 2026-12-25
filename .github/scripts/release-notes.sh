#!/usr/bin/env bash
# Usage: release-notes.sh v1.0.7
# Prints that version's CHANGELOG.md section. Fails if the tag doesn't match
# versionName in app/build.gradle.kts, or if the changelog has no notes for it.
set -euo pipefail

root="$(cd "$(dirname "$0")/../.." && pwd)"
tag="${1:?Usage: release-notes.sh v1.0.7}"
version="${tag#v}"

app_version="$(sed -n 's/^ *versionName = "\(.*\)"$/\1/p' "$root/app/build.gradle.kts")"
if [ "$tag" != "v$app_version" ]; then
  echo "Tag $tag does not match versionName \"$app_version\". Expected v$app_version." >&2
  exit 1
fi

notes="$(awk -v heading="## [$version]" '
  index($0, "## [") == 1 { inside = (index($0, heading) == 1); next }
  inside
' "$root/CHANGELOG.md")"
if [ -z "${notes//[[:space:]]/}" ]; then
  echo "CHANGELOG.md has no notes under \"## [$version]\"." >&2
  exit 1
fi

printf '%s\n' "$notes"
