set -eu
export TMPDIR="$PWD/rounds" PYTHONDONTWRITEBYTECODE=1
A="$PWD/../../../../../tools/Assets"
V="$HOME/.cache/mcsrc/26.4/res/assets/minecraft/textures"
SDL_VIDEODRIVER=dummy "$HOME/.local/share/Steam/steamapps/common/Aseprite/aseprite" --batch --script "$PWD/src/mask.lua"
python3 -W ignore::DeprecationWarning src/verify.py
python3 src/sweep.py
python3 -I ~/Tools/zfight/zfight.py *.bbmodel rounds/posed/*.bbmodel
for k in leather iron netherite; do
 python3 "$A/texel.py" "$k.bbmodel"
 python3 "$A/palette.py" check "$k.png" --ref "$V/item/"{green_bundle,leather,iron_ingot,netherite_ingot,paper}.png "$V/block/"{lantern,iron_chain,red_wool}.png
done
