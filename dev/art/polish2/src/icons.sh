set -eu
export TMPDIR="$PWD/rounds"
SDL_VIDEODRIVER=dummy "$HOME/.local/share/Steam/steamapps/common/Aseprite/aseprite" --batch --script "$PWD/src/icons.lua"
V=$HOME/.cache/mcsrc/26.4/res/assets/minecraft/textures/item
magick icons/leather_backpack.png icons/iron_backpack.png icons/netherite_backpack.png $V/green_bundle.png $V/leather_chestplate.png $V/iron_pickaxe.png -background '#8b8b8b' -alpha remove -bordercolor '#8b8b8b' -border 1 +append -filter point -resize 1200% rounds/icons_big.png
magick rounds/icons_big.png -filter point -resize 25% -background '#8b8b8b' rounds/icons_small.png
magick rounds/icons_big.png rounds/icons_small.png -background '#8b8b8b' -append rounds/icons.png
