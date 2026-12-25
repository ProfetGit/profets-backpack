#!/usr/bin/env python3
"""One sheet per view and direction from the frames of scene moves-look. usage: sheets.py <frames dir> <out dir>"""
import pathlib, re, subprocess, sys, tempfile

SCENES = pathlib.Path(__file__).resolve().parents[2] / "src/main/java/io/github/profetgit/profetsbackpack/selftest/MoveScenes.java"
TIMES = {way: [float(x.rstrip("F")) for x in re.search(rf"float\[\] {way.upper()} = \{{(.*?)\}};", SCENES.read_text()).group(1).split(",")]
         for way in ("down", "up")}

frames, out = pathlib.Path(sys.argv[1]), pathlib.Path(sys.argv[2])
out.mkdir(parents=True, exist_ok=True)
for view in ("fp", "far", "front", "back"):
    for way in ("down", "up"):
        shots = sorted(frames.glob(f"{view}-{way}-??/f000.png"))
        if shots:
            crop = {"front": ["--crop", "440,250,880,650"], "back": ["--crop", "440,250,880,650"]}.get(view, [])
            with tempfile.TemporaryDirectory() as tmp:
                named = []
                for shot, t in zip(shots, TIMES[way]):
                    named.append(pathlib.Path(tmp, f"t{t:.3f}s.png"))
                    named[-1].symlink_to(shot.resolve())
                subprocess.run(["wb", "img", "sheet", *map(str, named), "--cols", "4", "--width", "500", *crop, "--out", str(out / f"{view}-{way}.png")],
                               check=True, stdout=subprocess.DEVNULL)
            print(out / f"{view}-{way}.png")
