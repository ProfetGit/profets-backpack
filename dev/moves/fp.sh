#!/bin/sh
# One look round: builds 26.4, shoots the moves held still and makes the sheets. usage: dev/moves/fp.sh [views=fp] [extra mt.py args]
set -e
here=$(cd "$(dirname "$0")/../.." && pwd)
views=${1:-fp}
[ $# -gt 0 ] && shift
cd "$here" && ./gradlew -q :26.4-fabric:build
cd "$here/../../.."
python3 tools/ModTest/mt.py "$here" run 26.4 fabric --scenes moves-look --addon skin --var views="$views" --no-build "$@"
dir=$(ls -td tools/ModTest/.work/ProfetsBackpack-moves/26.4-fabric*skin* | head -1)
python3 "$here/dev/moves/sheets.py" "$dir/out/frames" "$here/dev/moves/shots"
