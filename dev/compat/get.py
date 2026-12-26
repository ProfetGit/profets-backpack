#!/usr/bin/env python3
"""Fetches the other mods the compat scenes run with (back slots, recipe viewers) into dev/compat/<mc>-<loader>/. Not shipped, not tracked."""
import json, pathlib, urllib.request
HERE = pathlib.Path(__file__).parent
# Curios for 26.3 and 1.21.1 is not the newest: that one wants a newer NeoForge than the test games have
WANT = {
    "26.4-fabric": ["vL6jFN3i", "91ezNmj9", "KqcEYBc0", "i3VUuG4o"], "26.3-fabric": ["lVR1OKgV", "E9rh5OqA", "MzGKWwYI", "psn1Sf1S"],
    "26.4-neoforge": ["vL6jFN3i", "kSx3HRFK", "dxwMsmOi", "kfdIZlNI"], "26.3-neoforge": ["lVR1OKgV", "LeVAnMq4", "h0ChCCm1", "3aAMrfKx"],
    "1.21.1-fabric": ["JagCscwi", "VCxABAyw", "PX8ilsBA", "bOIG2u1l"], "1.21.1-neoforge": ["yohfFbgD", "Eynzc0hl", "SRjy4ICI"], "1.21.1-forge": ["K0i4bPez", "tA95CO6H"],
    "1.20.1-fabric": ["AHxQGtuC", "XgC44Ayp", "u7YbT4Xy", "AQfTnYyJ"], "1.20.1-forge": ["IPQlZkz1", "8v3RFqan", "Jwr2EwNV"], "1.20.1-neoforge": ["IPQlZkz1", "8v3RFqan", "Jwr2EwNV"],
}
def get(url):
    return urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": "mod-build-script/1.0"}), timeout=60).read()
for target, ids in WANT.items():
    (HERE / target).mkdir(exist_ok=True)
    for i in ids:
        v = json.loads(get(f"https://api.modrinth.com/v2/version/{i}"))
        f = next((f for f in v["files"] if f["primary"]), v["files"][0])
        to = HERE / target / f["filename"]
        if not to.exists():
            to.write_bytes(get(f["url"]))
        print(target, f["filename"])
