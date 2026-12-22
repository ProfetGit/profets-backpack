#!/bin/sh
# contact sheets of a film-look run: sheet.sh <dir with look-*.png> <out prefix>
cd "$1"
magick montage look-front.png look-angle.png look-back.png look-top.png look-open-front.png look-open-angle.png look-open-back.png -gravity center -crop 760x560+0+0 +repage -tile 2x -geometry 900x+4+4 "$2-placed.png"
magick montage look-worn-*-back.png look-worn-*-side.png look-worn-*-front.png -gravity center -crop 420x470+0+0 +repage -tile 3x -geometry 620x+4+4 "$2-worn.png"
