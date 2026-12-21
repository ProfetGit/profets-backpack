-- Lettering and plates for Profet's Backpack's icon, banner and promo tile (aseprite --batch, absolute script path).
-- Output: dev/icon/sprites/*.aseprite + *.png. The bag itself is the approved Blockbench model (scene.js).
local WS = debug.getinfo(1, "S").source:match("^@?(.*)mods/ProfetsBackpack/")
dofile(WS .. ".claude/skills/pack-icon-animation/assets/pixel_art.lua")
local OUT = WS .. "mods/ProfetsBackpack/dev/icon/sprites/"
local key = PA.key

local PLATE, SHADOW = "#34566B", "#2A465A"
local INK = "#0F1D28"

local cream = { "#FFFFFF", "#FFF9E0", "#FFF9E0", "#FFF9E0", "#FFEFC0", "#FFEFC0", "#FFEFC0", "#F2D690", "#F2D690", "#F2D690" }
local ember = { "#FFE7B0", "#FFC46B", "#FFC46B", "#FFC46B", "#F59A3A", "#F59A3A", "#F59A3A", "#DE6A2A", "#DE6A2A", "#DE6A2A" }
PA.title_sprite(OUT .. "title_profets", "PROFET'S", { bands = cream, extrude = { "#B7A27A", "#6E5B3E" }, outline = INK })
PA.title_sprite(OUT .. "title_backpack", "BACKPACK", { bands = ember, extrude = { "#A0421B", "#6B2A12" }, outline = INK })
PA.label_sprite(OUT .. "tagline", "WEAR IT. SET IT DOWN.", function(i) return i > 9 and "#FFD27A" or "#FFFFFF" end, INK)

local function plate(name, w, h, motifs, shadow)
  local px = {}
  for y = 0, h - 1 do for x = 0, w - 1 do px[key(x, y)] = PLATE end end
  if shadow then
    local cx, cy, rx, ry = shadow[1], shadow[2], shadow[3], shadow[4]
    for y = 0, h - 1 do for x = 0, w - 1 do
      if ((x + 0.5 - cx) / rx) ^ 2 + ((y + 0.5 - cy) / ry) ^ 2 <= 1 then px[key(x, y)] = SHADOW end
    end end
  end
  for _, m in ipairs(motifs) do
    local x, y, big = m[1], m[2], m[3]
    local c = big and "#7FA6BE" or "#4E7790"
    px[key(x, y)] = c
    if big then px[key(x - 1, y)] = c; px[key(x + 1, y)] = c; px[key(x, y - 1)] = c; px[key(x, y + 1)] = c end
  end
  PA.save_pixels(OUT .. name, w, h, px)
end
plate("bg_icon", 64, 64, {}, { 35, 50, 24, 7 })
plate("bg_banner", 192, 64, { { 5, 8, true }, { 66, 5, false }, { 92, 55, true }, { 112, 9, false }, { 183, 7, true },
  { 178, 56, false }, { 12, 58, false }, { 104, 33, false } }, { 158, 53, 26, 6 })
