#!/bin/sh
# Builds 26.4 and 26.3, shoots the moves held still (scene moves-look) and makes one sheet per view in shots/.
# usage: dev/moves/look.sh [views=fp+far+front+back] [extra mt.py args]
set -e
here=$(cd "$(dirname "$0")/../.." && pwd)
root=$(cd "$here/../../.." && pwd)
views=${1:-fp+far+front+back}
[ $# -gt 0 ] && shift
(cd "$here" && ./gradlew -q :26.4-fabric:build :26.3-fabric:build 2>&1 | grep -E 'error:|FAIL' | grep -v JeiScene || true)
cd "$root"
python3 tools/ModTest/mt.py "$here" run 26.4 fabric --scenes moves-look --addon skin --var views="$views" --no-build "$@"
for dir in $(ls -td tools/ModTest/.work/"$(basename "$here")"/26.4-fabric*skin | head -1); do python3 "$here/dev/moves/sheets.py" "$dir"/out/frames "$here/dev/moves/shots"; done
