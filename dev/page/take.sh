#!/bin/sh
# frames of the last film run (mt.py ProfetsBackpack run 26.4 fabric --scenes film-<name> --addon film --var width=1920 --var height=1080)
# -> dev/page/takes/<name>.mp4 at 60 fps. The frame rate the game really reached (results.json, "N frames in M ticks") is the
# input rate, so a slow stretch is not played too fast. Usage: dev/page/take.sh hero|dyes|down|gear
set -e
HERE="$(cd "$(dirname "$0")" && pwd)"
WS="$(cd "$HERE/../../../.." && pwd)"
W="$WS/tools/ModTest/.work/ProfetsBackpack/26.4-fabric-1920-1080-film/out"
# a film with a time stamp to every frame is cut to real speed by those
if [ -f "$W/frames/$1/stamps.txt" ]; then
  python3 -I "$HERE/../moves/film.py" "$W/frames/$1" "$HERE/takes/$1.mp4"
  echo "$HERE/takes/$1.mp4"
  exit
fi
FPS="$(python3 -c "
import json,re,sys
d=json.load(open('$W/results.json'))
for r in d['results']:
    m=re.search(r'= ([0-9.]+) fps', r['detail']) if r['name']=='film $1' else None
    if m: print(m.group(1)); break
else: print(60)")"
ffmpeg -v error -y -framerate "$FPS" -i "$W/frames/$1/f%03d.png" -vf fps=60 -c:v libx264 -preset slow -crf 10 -pix_fmt yuv420p "$HERE/takes/$1.mp4"
echo "$HERE/takes/$1.mp4 (input $FPS fps)"
