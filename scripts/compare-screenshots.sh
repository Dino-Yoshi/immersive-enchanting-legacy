#!/usr/bin/env bash
# Puts each 6.0.1 reference screenshot beside the port's screenshot of the same state.
#
# Writes build/fidelity/<name>.png (reference left, port right, a label above each) and
# build/fidelity/diff-<name>.png (differing pixels in red), and prints the difference per state.
#
# Usage: scripts/compare-screenshots.sh [name ...]
#   With no names, every reference screenshot that the port also has is compared.
# Environment:
#   IE_REFERENCE_SCREENSHOTS  reference screenshot folder
#                             (default: ../../../ie-reference-runner/build/reference/screenshots)
#   PORT_SCREENSHOTS          port screenshot folder (default: build/game-tests/screenshots)
set -uo pipefail

root=$(cd "$(dirname "$0")/.." && pwd)
reference_dir=${IE_REFERENCE_SCREENSHOTS:-$root/../../../ie-reference-runner/build/reference/screenshots}
port_dir=${PORT_SCREENSHOTS:-$root/build/game-tests/screenshots}
out=$root/build/fidelity
font=$(fc-match -f '%{file}' sans 2>/dev/null)
mkdir -p "$out"

if [ "$#" -gt 0 ]; then
  names=("$@")
else
  names=()
  for file in "$reference_dir"/*.png; do
    [ -e "$file" ] || continue
    names+=("$(basename "$file" .png)")
  done
fi

for name in "${names[@]}"; do
  ref="$reference_dir/$name.png"
  port="$port_dir/$name.png"
  if [ ! -f "$ref" ] || [ ! -f "$port" ]; then
    echo "$name: missing ${ref/#$reference_dir\//reference }${port/#$port_dir\//port}" >&2
    continue
  fi

  magick \
    \( "$ref" -background '#202020' -gravity north -splice 0x36 -font "$font" -fill white \
      -pointsize 22 -annotate +0+7 "6.0.1 reference" \) \
    \( "$port" -background '#202020' -gravity north -splice 0x36 -font "$font" -fill white \
      -pointsize 22 -annotate +0+7 "1.12.2 port" \) \
    +append "$out/$name.png"

  ref_size=$(magick identify -format '%wx%h' "$ref")
  port_size=$(magick identify -format '%wx%h' "$port")
  if [ "$ref_size" != "$port_size" ]; then
    echo "$name: size differs, reference $ref_size, port $port_size"
    continue
  fi

  pixels=$(magick identify -format '%[fx:w*h]' "$ref")
  differing=$(magick compare -metric AE "$ref" "$port" "$out/diff-$name.png" 2>&1)
  rmse=$(magick compare -metric RMSE "$ref" "$port" null: 2>&1)
  percent=$(awk -v d="$differing" -v p="$pixels" 'BEGIN { printf "%.3f", 100 * d / p }')
  echo "$name: differing pixels $differing of $pixels ($percent%), RMSE $rmse"
done
