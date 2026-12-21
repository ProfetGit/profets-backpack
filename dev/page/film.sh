#!/bin/sh
# Films the page clips one after the other and encodes each take: dev/page/film.sh hero dyes down gear
# (one real game client per scene, shaders + the user's skin from the `film` addon; frames go to the ModTest work folder,
# take.sh turns them into dev/page/takes/<name>.mp4)
HERE="$(cd "$(dirname "$0")" && pwd)"
WS="$(cd "$HERE/../../../.." && pwd)"
cd "$WS"
for n in "$@"; do
  XDG_RUNTIME_DIR=/run/user/1000 python3 tools/ModTest/mt.py ProfetsBackpack run 26.4 fabric --scenes "film-$n" --addon film \
    --var width=1920 --var height=1080 --no-retry || echo "film-$n: run failed"
  python3 -c "
import json;d=json.load(open('tools/ModTest/.work/ProfetsBackpack/26.4-fabric-1920-1080-film/out/results.json'))
print('\n'.join(r['name']+': '+r['detail'][:200] for r in d['results'] if r['name'].startswith('film')))"
  "$HERE/take.sh" "$n"
done
