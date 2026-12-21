#!/usr/bin/env python3
"""Gallery copies of the page clips: 60 fps animated WebP, 16:9, at most 1.95 MB each (CurseForge's gallery takes 2 MB).
Reads dev/page/takes/<name>.mp4 (take.sh), writes release-art/gallery/<name>.webp. Quality steps down, then the picture size.

  python3 dev/page/gallery.py [name ...]
"""
import subprocess
import sys
import tempfile
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
OUT = ROOT / "release-art/gallery"
LIMIT = 1_950_000
CROP = "crop=1858:1046:31:0"
SPANS = {"hero": (1.0, 4.6), "dyes": (0.3, 3.9), "down": (0.3, 3.9), "gear": (0.5, 4.1)}


def build(name):
    start, end = SPANS[name]
    OUT.mkdir(parents=True, exist_ok=True)
    for width in (640, 560, 480):
        with tempfile.TemporaryDirectory() as t:
            subprocess.run(["ffmpeg", "-v", "error", "-y", "-ss", str(start), "-t", str(end - start), "-i", str(HERE / f"takes/{name}.mp4"),
                            "-vf", f"{CROP},scale={width}:-1:flags=lanczos", f"{t}/%04d.png"], check=True)
            frames = [Image.open(p).convert("RGB") for p in sorted(Path(t).glob("*.png"))]
        dur = [round((i + 1) * 1000 / 60) - round(i * 1000 / 60) for i in range(len(frames))]
        for quality in (46, 38, 32, 26, 20, 14):
            dest = OUT / f"{name}.webp"
            frames[0].save(dest, save_all=True, append_images=frames[1:], duration=dur, loop=0, quality=quality, method=4)
            size = dest.stat().st_size
            print(f"{name}: {width}px q{quality} {len(frames)} frames {size / 1e6:.2f} MB")
            if size <= LIMIT:
                return dest
    raise SystemExit(f"{name}: no setting fits {LIMIT} bytes")


if __name__ == "__main__":
    for n in sys.argv[1:] or SPANS:
        build(n)
