#!/bin/sh
# Films the page clips one after the other and encodes each take: dev/page/film.sh hero dyes down gear
# (one real game client per scene, shaders + the user's skin from the `film` addon; frames go to the ModTest work folder,
# take.sh turns them into dev/page/takes/<name>.mp4)
HERE="$(cd "$(dirname "$0")" && pwd)"
WS="$(cd "$HERE/../../../.." && pwd)"
cd "$WS"
# the set: media/Showcase/sets/backpack_camp.py (scene-craft; `sc.py build`, `export`), newest export
export PB_FILM_SET="$(ls -td "$WS"/media/Showcase/.work/scenecraft/backpack-camp/exports/*/world | head -1)"
W="${FILM_W:-1920}"; H="${FILM_H:-1080}"
# Punchy Moves (third-person player animation) is on for the look; its shoulder camera and its first-run tutorial are off
C="tools/ModTest/.work/ProfetsBackpack/26.4-fabric-$W-$H-film/game/config"
mkdir -p "$C/punchy_moves"; touch "$C/punchy_moves/tutorial_seen_v1"
P="$HOME/.local/share/ModrinthApp/profiles/Fabric 26.3/config"
sed 's/"enabled": true/"enabled": false/' "$P/punchy_moves/camera.json" > "$C/punchy_moves/camera.json"; cp "$P/skinlayers.json" "$C/"
for n in "$@"; do
  XDG_RUNTIME_DIR=/run/user/1000 python3 tools/ModTest/mt.py ProfetsBackpack run 26.4 fabric --scenes "film-$n" --addon film \
    --var width=$W --var height=$H --no-retry || echo "film-$n: run failed"
  python3 -c "
import json;d=json.load(open('tools/ModTest/.work/ProfetsBackpack/26.4-fabric-1920-1080-film/out/results.json'))
print('\n'.join(r['name']+': '+r['detail'][:200] for r in d['results'] if r['name'].startswith('film')))"
  "$HERE/take.sh" "$n"
done
