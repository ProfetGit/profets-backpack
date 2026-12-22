set -eu
export PYTHONDONTWRITEBYTECODE=1 TMPDIR="$PWD/rounds"
python3 src/session.py sil
magick montage rounds/sil/{leather,iron,netherite}_sil_{front,side,top}.png -tile 3x -geometry 200x+1+1 rounds/silhouettes.png
bash src/paint.sh
python3 src/session.py build
python3 src/sweep.py
python3 -I ~/Tools/zfight/zfight.py *.bbmodel rounds/posed/*.bbmodel
bash src/round.sh "$1"
python3 src/compare.py "$1"
