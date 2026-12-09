#!/usr/bin/env bash
set -euo pipefail

root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$root"

pkg="ws/tilda/sentryprotocol/noyollotl"
main="app/src/main/java/$pkg"
test_pkg="app/src/test/java/$pkg"
res="app/src/main/res"

dirs=(
  "$main"
  "$main/data"
  "$main/lockscreen"
  "$main/ui"
  "$test_pkg/data"
  "$res/values"
  "$res/layout"
  "$res/menu"
  "$res/xml"
  "$res/drawable"
  "gradle/wrapper"
  ".github/workflows"
  "scripts"
  "docs"
)

for d in "${dirs[@]}"; do
  mkdir -p "$d"
done

{
  echo '```'
  find . \
    -path ./.git -prune -o \
    -path ./.gradle -prune -o \
    -path '*/build' -prune -o \
    -name local.properties -prune -o \
    -type f -print \
    | sed 's|^\./||' \
    | LC_ALL=C sort
  echo '```'
} > docs/TREE.md

cat docs/TREE.md
