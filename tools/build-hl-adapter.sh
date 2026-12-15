#!/usr/bin/env bash
# Rebuilds the bundled HashLink debug adapter (src/main/resources/adapter/hl-debug-adapter.hl)
# from debuggers/hashlink-debug-adapter. Run it after changing the adapter or the DAP protocol
# sources, and commit the result: the Maven build does not need haxe.
#
# Needs: haxe 4.3+, and the format haxelib (haxelib install format).
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
adapter="$root/debuggers/hashlink-debug-adapter"
out="$root/src/main/resources/adapter/hl-debug-adapter.hl"

mkdir -p "$(dirname "$out")"
cd "$adapter"
# hl-legacy32: one artifact loads on both 32-bit and 64-bit HashLink (see build.hxml)
haxe -D hl-legacy32 \
  -cp src/main/haxe \
  -cp "$root/debuggers/dap-protocol/src/main/haxe" \
  -lib format \
  -main ijhaxe.adapter.Main \
  -hl "$out"
echo "built $out"
