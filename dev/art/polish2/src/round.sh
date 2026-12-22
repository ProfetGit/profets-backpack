set -eu
mkdir -p rounds/"$1"
python3 src/session.py "$1"
magick montage rounds/"$1"/{leather,iron,netherite}_{front,angle,back,side,top,lamp,open,openRear,openSide,wear,wearSide,small}.png -tile 6x -geometry 208x+1+1 rounds/"$1".png
magick montage rounds/"$1"/{leather,iron,netherite}_{openAt60,openAt90,openAt120,openAt150,openAt90b,openAt150b,openRear,wearFront}.png -tile 8x -geometry 230x+1+1 rounds/"$1"_hinge.png
