-- Writes the canvas palette key and one 5-colour palette per dye (dark to light) for the bags' green canvas.
-- Run: aseprite --batch --script dev/art/dye_palettes.lua
local out = app.fs.filePath(debug.getinfo(1,'S').source:sub(2)) .. '/../../src/main/resources/assets/profets_backpack/textures/palettes/'
app.fs.makeAllDirectories(out .. 'dye')
local key = {0x343d24, 0x505c30, 0x738144, 0x8c984e, 0xa7b25f}
local function rgba(n) return app.pixelColor.rgba(n >> 16, (n >> 8) & 255, n & 255, 255) end
local function save(path, cols)
  local spr = Sprite(#cols, 1, ColorMode.RGB)
  for i, c in ipairs(cols) do spr.cels[1].image:putPixel(i - 1, 0, rgba(c)) end
  spr:saveAs(path)
  spr:close()
end
save(out .. 'canvas.png', key)

local function hsl(n)
  local r, g, b = (n >> 16) / 255, ((n >> 8) & 255) / 255, (n & 255) / 255
  local mx, mn = math.max(r, g, b), math.min(r, g, b)
  local l, h, s = (mx + mn) / 2, 0, 0
  if mx ~= mn then
    local d = mx - mn
    s = l > 0.5 and d / (2 - mx - mn) or d / (mx + mn)
    if mx == r then h = (g - b) / d + (g < b and 6 or 0) elseif mx == g then h = (b - r) / d + 2 else h = (r - g) / d + 4 end
    h = h * 60
  end
  return h, s, l
end
local function rgb(h, s, l)
  h = (h % 360) / 360
  local function f(p, q, t)
    if t < 0 then t = t + 1 elseif t > 1 then t = t - 1 end
    if t < 1/6 then return p + (q - p) * 6 * t elseif t < 1/2 then return q elseif t < 2/3 then return p + (q - p) * (2/3 - t) * 6 end
    return p
  end
  if s == 0 then local v = math.floor(l * 255 + .5) return (v << 16) | (v << 8) | v end
  local q = l < 0.5 and l * (1 + s) or l + s - l * s
  local p = 2 * l - q
  local R, G, B = f(p, q, h + 1/3), f(p, q, h), f(p, q, h - 1/3)
  return (math.floor(R * 255 + .5) << 16) | (math.floor(G * 255 + .5) << 8) | math.floor(B * 255 + .5)
end

-- the canvas ramp's own lightness steps around its middle shade, and the dyes (vanilla dye colours)
local _, _, lmid = hsl(key[3])
local steps = {}
for i, c in ipairs(key) do local _, _, l = hsl(c); steps[i] = l - lmid end
local dyes = {
  white = 0xF9FFFE, orange = 0xF9801D, magenta = 0xC74EBD, light_blue = 0x3AB3DA, yellow = 0xFED83D, lime = 0x80C71F,
  pink = 0xF38BAA, gray = 0x474F52, light_gray = 0x9D9D97, cyan = 0x169C9C, purple = 0x8932B8, blue = 0x3C44AA,
  brown = 0x835432, green = 0x5E7C16, red = 0xB02E26, black = 0x1D1D21,
}
for name, c in pairs(dyes) do
  local h, s, l = hsl(c)
  -- keep the whole ramp inside the range: dark dyes lift a little, light dyes sit lower
  local mid = math.max(0.20, math.min(0.60, l))
  if name == 'white' then h, s, mid = 48, 0.14, 0.72 end
  if name == 'light_gray' or name == 'gray' then s = math.min(s, 0.04) end
  s = math.min(s, 0.78) * 0.9
  local cols = {}
  for i = 1, 5 do
    local li = math.max(0.035, math.min(0.93, mid + steps[i]))
    -- shadows a touch cooler and richer, highlights a touch warmer and paler (the house ramp style)
    local shift = (i - 3) * 3
    local si = s * (1 + (3 - i) * 0.06)
    if i == 5 then si = si * 0.9 end
    cols[i] = rgb(h + shift, math.min(1, si), li)
  end
  save(out .. 'dye/' .. name .. '.png', cols)
  print(name, string.format('%06x %06x %06x %06x %06x', table.unpack(cols)))
end
