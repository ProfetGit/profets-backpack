"""chain.bbmodel from the numbers in client/LanternDraw.link (for viewing and the z-fight check; the game builds its own)."""
import base64, json, pathlib, uuid
HERE = pathlib.Path(__file__).parent
els = []
def box(name, f, t, uv, size, across_y):
    x, y, z = uv[0], uv[1], 0
    w, h, d = size
    r = lambda a, b, c, e: [a, b, c, e]
    u, v = uv
    faces = {"up": r(u + d + w, v + d, u + d, v), "down": r(u + d + 2 * w, v, u + d + w, v + d), "west": r(u, v + d, u + d, v + d + h),
             "north": r(u + d, v + d, u + d + w, v + d + h), "east": r(u + d + w, v + d, u + 2 * d + w, v + d + h),
             "south": r(u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h)}
    els.append({"name": name, "type": "cube", "uuid": str(uuid.uuid4()), "box_uv": False, "from": [f[0], 8 - t[1], f[2]], "to": [t[0], 8 - f[1], t[2]],
                "origin": [0, 0, 0], "faces": {k: {"uv": q, "texture": 0} for k, q in faces.items()}})
def link(i, y, across):
    a, b, c = 1.375, 0.625, 0.375
    def put(n, x0, x1, y0, y1, uv, size):
        f, t = ([x0, y + y0, -c], [x1, y + y1, c]) if across else ([-c, y + y0, x0], [c, y + y1, x1])
        box(f"link{i}_{n}", f, t, uv, size, y)
    s = (3, 1, 1) if across else (1, 1, 3)
    put("top", -a, a, 0, 0.75, (0, 0) if across else (0, 5), s)
    put("bottom", -a, a, 3.05, 3.8, (8, 0) if across else (8, 5), s)
    put("side_a", -a, -b, 0.75, 3.05, (0, 2) if across else (8, 2), (1, 2, 1))
    put("side_b", b, a, 0.75, 3.05, (4, 2) if across else (12, 2), (1, 2, 1))
link(1, 0, True); link(2, 2.1, False); link(3, 4.2, True)
tex = "data:image/png;base64," + base64.b64encode((HERE / "chain.png").read_bytes()).decode()
json.dump({"meta": {"format_version": "4.10", "model_format": "free", "box_uv": False}, "name": "lantern_chain", "resolution": {"width": 16, "height": 16},
           "elements": els, "outliner": [e["uuid"] for e in els],
           "textures": [{"name": "chain.png", "id": "0", "uuid": str(uuid.uuid4()), "source": tex, "width": 16, "height": 16, "uv_width": 16, "uv_height": 16}]},
          open(HERE / "chain.bbmodel", "w"), indent=1)
