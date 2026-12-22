#!/usr/bin/env python3
"""bag.bbmodel for the release art: the game's netherite bag (dev/art/polish2/netherite.bbmodel) without its worn straps, with the
game's solid lantern chain (dev/art/chain/chain.bbmodel) in place of the flat sheets. Run it again when either model changes."""
import json
from pathlib import Path

HERE = Path(__file__).resolve().parent
bag = json.loads((HERE / "../art/polish2/netherite.bbmodel").read_text())
chain = json.loads((HERE / "../art/chain/chain.bbmodel").read_text())
bag["meta"].update(model_format="free", box_uv=False)
bag["name"] = "bag"
bag.pop("animations", None)
tex = {**chain["textures"][0], "id": "1"}
bag["textures"].append(tex)
groups = {g["uuid"]: g for g in bag.get("groups", [])}
name = lambda n: groups.get(n["uuid"], n).get("name") if isinstance(n, dict) else None
els = {e["uuid"]: e for e in bag["elements"]}
gone = set()


def prune(nodes):
    keep = []
    for n in nodes:
        if isinstance(n, str):
            if els[n]["name"] in ("chainA", "chainB", "chainC", "chainD"):
                gone.add(n)
                continue
        elif name(n) == "straps":
            gone.update(c for c in n["children"])
            continue
        else:
            n["children"] = prune(n["children"])
            if name(n) == "lantern":
                n["children"] += [e["uuid"] for e in chain["elements"]]
        keep.append(n)
    return keep


bag["outliner"] = prune(bag["outliner"])
bag["elements"] = [e for e in bag["elements"] if e["uuid"] not in gone]
for e in chain["elements"]:                       # chain.bbmodel: top at y 8, centre 0; the hook is at (-16, 17, 1.5)
    for k in ("from", "to"):
        e[k] = [e[k][0] - 16, e[k][1] + 9, e[k][2] + 1.5]
    e["origin"] = [-16, 17, 1.5]
    for f in e["faces"].values():
        f["texture"] = 1
    bag["elements"].append(e)
(HERE / "bag.bbmodel").write_text(json.dumps(bag))
print(len(bag["elements"]), "cubes")
