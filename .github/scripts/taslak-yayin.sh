#!/usr/bin/env bash
# Vedat: creates a DRAFT release only. Making it public is a separate step done by hand.
# usage: taslak-yayin.sh <tag> <title> <notes> <file>...
set -euo pipefail
tag=$1 title=$2 notes=$3
shift 3

# --draft goes to GitHub with the creation itself, so the release is never public, not even briefly
gh release create "$tag" "$@" --draft --target "$GITHUB_SHA" --title "$title" --notes "$notes"

draft=$(gh release view "$tag" --json isDraft --jq .isDraft)
if [ "$draft" != "true" ]; then
  gh release edit "$tag" --draft=true
  echo "::error::$tag taslak degildi; taslaga alindi"
  exit 1
fi
echo "TASLAK olusturuldu: $tag (herkese acik degil)"
