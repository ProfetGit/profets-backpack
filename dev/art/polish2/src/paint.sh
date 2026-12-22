set -eu
SDL_VIDEODRIVER=dummy "$HOME/.local/share/Steam/steamapps/common/Aseprite/aseprite" --batch --script "$PWD/src/paint.lua"
