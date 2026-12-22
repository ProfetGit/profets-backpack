#!/usr/bin/env python3
"""Compose Profet's Backpack's icon, banner and promo tile into release-art/ from the Blockbench renders in frames/
(2400 px, 48 px per model unit, transparent, 192 frames = one 3.2 s loop at 60 fps; scene.js renders them).
Lettering and plates: draw.lua (aseprite --batch).

  python3 dev/icon/compose.py [icon|banner|tile|stills|all]
"""
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
OUT = ROOT / "release-art"
SPR = HERE / "sprites"
CHIP = ROOT.parents[1] / "tools/Description-Kit/dev/sprites/promo/chip_clientserver.png"
FRAMES = sorted((HERE / "frames").glob("frame_*.png"))
PLATE, INK, BORDER = "#34566B", "#0F1D28", "#2A465A"
CENTRE = (1200, 1255)                    # render px that sits at the middle of the art
PPU = 48                                 # render px per model unit
STILL = 0


def hexc(h):
    return (int(h[1:3], 16), int(h[3:5], 16), int(h[5:7], 16), 255)


def scaled(name, k):
    im = Image.open(SPR / f"{name}.png").convert("RGBA")
    return im.resize((im.width * k, im.height * k), Image.NEAREST)


def outlined(c, factor):
    """c with a round ink outline one model unit wide."""
    size, u = c.size, PPU // factor - 1
    alpha = np.array(c.getchannel("A")) > 127
    grown = np.zeros_like(alpha)
    pad = np.pad(alpha, u)
    h, w = alpha.shape
    for dy in range(-u, u + 1):
        for dx in range(-u, u + 1):
            if dx * dx + dy * dy <= u * u:
                grown |= pad[u + dy:u + dy + h, u + dx:u + dx + w]
    out = Image.new("RGBA", size, (0, 0, 0, 0))
    out.paste(Image.new("RGBA", size, hexc(INK)), (0, 0), Image.fromarray((grown * 255).astype(np.uint8)))
    out.alpha_composite(c)
    return out


def art(i, factor, size, at):
    """The rendered bag of frame i, downsampled by an integer factor onto a canvas of `size` (CENTRE lands on `at`)."""
    im = Image.open(FRAMES[i]).convert("RGBA")
    c = Image.new("RGBA", size, (0, 0, 0, 0))
    c.paste(im.resize((im.width // factor, im.height // factor), Image.NEAREST), (at[0] - CENTRE[0] // factor, at[1] - CENTRE[1] // factor))
    return outlined(c, factor)


def corner_mask(w, h, grid, cut):
    gw, gh = w // grid, h // grid
    m = Image.new("L", (gw, gh), 255)
    for row, n in enumerate(cut):
        for x in range(n):
            for p in ((x, row), (gw - 1 - x, row), (x, gh - 1 - row), (gw - 1 - x, gh - 1 - row)):
                m.putpixel(p, 0)
    return m.resize((w, h), Image.NEAREST)


ICON_AT = (256, 252)
BANNER_AT = (1230, 250)
TILE_AT = (146, 166)


def icon_one(i):
    c = scaled("bg_icon", 8)
    c.alpha_composite(art(i, 4, (512, 512), ICON_AT))
    return c


def banner_back():
    c = scaled("bg_banner", 8)
    c.alpha_composite(scaled("title_profets", 8), (168, 80))
    c.alpha_composite(scaled("title_backpack", 8), (168, 200))
    c.alpha_composite(scaled("tagline", 6), (170, 362))
    return c


def banner_one(back, i):
    c = back.copy()
    c.alpha_composite(art(i, 4, (1536, 512), BANNER_AT))
    c.putalpha(corner_mask(1536, 512, 8, (4, 2, 1, 1)))
    return c


def tile_back():
    c = Image.new("RGBA", (768, 352), hexc(PLATE))
    d = ImageDraw.Draw(c)
    d.rectangle((0, 0, 767, 351), outline=hexc(INK), width=4)
    d.rectangle((4, 4, 763, 347), outline=hexc(BORDER), width=4)
    d.ellipse((34, 268, 282, 322), fill=hexc(BORDER))
    c.alpha_composite(scaled("title_profets", 4), (304, 40))
    c.alpha_composite(scaled("title_backpack", 4), (304, 100))
    c.alpha_composite(scaled("tagline", 3), (304, 180))
    chip = Image.open(CHIP).convert("RGBA")
    chip = chip.resize((chip.width * 3, chip.height * 3), Image.NEAREST)
    d.rectangle((304, 236, 304 + chip.width + 24, 236 + chip.height + 20), fill=hexc("#23425A"), outline=hexc(INK), width=4)
    c.alpha_composite(chip, (316, 246))
    return c


def tile_one(back, i):
    c = back.copy()
    c.alpha_composite(art(i, 6, (296, 336), TILE_AT), (8, 8))
    c.putalpha(corner_mask(768, 352, 4, (3, 2, 1)))
    return c


def webp(frames, path):
    dur = [round((i + 1) * 1000 / 60) - round(i * 1000 / 60) for i in range(len(frames))]
    path.parent.mkdir(parents=True, exist_ok=True)
    frames[0].save(path, save_all=True, append_images=frames[1:], duration=dur, loop=0, lossless=True, quality=100,
                   method=6, exact=True)
    print(f"{path.relative_to(ROOT)}: {path.stat().st_size / 1024:.0f} KiB, {len(frames)} frames")


def sheet(frames, path, cols=8, step=4, width=300):
    ims = frames[::step]
    h = ims[0].height * width // ims[0].width
    s = Image.new("RGBA", (cols * width, -(-len(ims) // cols) * h), (20, 20, 30, 255))
    for k, im in enumerate(ims):
        s.paste(im.resize((width, h), Image.LANCZOS), ((k % cols) * width, (k // cols) * h))
    s.save(path)


def stills():
    for d in ("icon", "banner", "promo-tile"):
        (OUT / d).mkdir(parents=True, exist_ok=True)
    icon = icon_one(STILL)
    icon.save(OUT / "icon/icon-512.png", optimize=True)
    icon.resize((128, 128), Image.LANCZOS).save(OUT / "icon/icon-128.png", optimize=True)
    banner_one(banner_back(), STILL).save(OUT / "banner/banner.png", optimize=True)
    tile_one(tile_back(), STILL).save(OUT / "promo-tile/promo-tile.png", optimize=True)


def main(what):
    n = len(FRAMES)
    assert n == 192, f"{n} frames in dev/icon/frames, expected 192: run scene.js render"
    stills()
    work = HERE / "frames"
    if what in ("icon", "all"):
        fr = [icon_one(i) for i in range(n)]
        webp([f.resize((256, 256), Image.NEAREST) for f in fr], OUT / "icon/icon-animated-60fps.webp")
        sheet(fr, work / "sheet-icon.png")
    if what in ("banner", "all"):
        back = banner_back()
        fr = [banner_one(back, i) for i in range(n)]
        webp(fr, OUT / "banner/banner-animated-60fps.webp")
        sheet(fr, work / "sheet-banner.png", cols=4, step=6, width=500)
    if what in ("tile", "all"):
        back = tile_back()
        webp([tile_one(back, i) for i in range(n)], OUT / "promo-tile/promo-tile-60fps.webp")


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else "all")
