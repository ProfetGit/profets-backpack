#!/bin/sh
# film the look and moves scenes in the real game: shoot.sh <name> [look] [moves]  -> dev/art/polish2/shots/<name>/
HERE="$(cd "$(dirname "$0")" && pwd)"; WS="$(cd "$HERE/../../../../.." && pwd)"; N="$1"; shift
O="$HERE/shots/$N"; F="$WS/tools/ModTest/.work/ProfetsBackpack/26.4-fabric/out/frames"; cd "$WS"
for x in "$@"; do
  mkdir -p "$O/$x"
  XDG_RUNTIME_DIR=/run/user/1000 python3 tools/ModTest/mt.py ProfetsBackpack run 26.4 fabric --scenes film-$x --no-retry 2>&1 | grep -v "^ *$" | tail -6
  if [ "$x" = look ]; then for d in "$F"/look-*; do cp "$d/f000.png" "$O/$(basename "$d").png"; done; "$HERE/sheet.sh" "$O" "$O/sheet"
  else for d in "$F"/"$x"*; do [ -d "$d" ] && mkdir -p "$O/$(basename "$d")" && cp "$d"/f*.png "$O/$(basename "$d")/" && ffmpeg -v error -y -framerate 60 -i "$d/f%03d.png" -pix_fmt yuv420p -crf 14 "$O/$(basename "$d").mp4"; done; fi
  if false; then cp "$F/$x"/f*.png "$O/$x/"; ffmpeg -v error -y -framerate 60 -i "$O/$x/f%03d.png" -pix_fmt yuv420p -crf 14 "$O/$x.mp4"; fi
done
