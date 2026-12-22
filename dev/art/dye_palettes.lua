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

-- hand-set ramps, dark to light: hues and steps close to the game's own dyed bundles, a little muted so they read as canvas
local dyes = {
  white = {0x677474, 0xa0b1b0, 0xcfd5d4, 0xe0e2e0, 0xf5f5f3},
  light_gray = {0x45463f, 0x62645e, 0x82847d, 0xa5a29a, 0xbeb8ac},
  gray = {0x343e3f, 0x445355, 0x5a6a6b, 0x68767c, 0x778790},
  black = {0x0f0e13, 0x1d1b2c, 0x2a2943, 0x35334b, 0x44425b},
  brown = {0x4b311e, 0x7d5231, 0xaa7348, 0xc1865b, 0xd89b70},
  red = {0x531313, 0x84221f, 0xa8362f, 0xbc3c33, 0xcf443b},
  orange = {0x78390b, 0xa85312, 0xd4721e, 0xe88c2c, 0xf3a751},
  yellow = {0x77461a, 0xb77722, 0xd69e25, 0xe6bc1f, 0xf4d85d},
  lime = {0x355b10, 0x538b20, 0x7bb929, 0x96d141, 0xafe65c},
  green = {0x2d3911, 0x44571a, 0x627e21, 0x739525, 0x87b228},
  cyan = {0x114747, 0x186b6a, 0x1d8a8a, 0x22a4a3, 0x25c2c2},
  light_blue = {0x1f4e6f, 0x2570a1, 0x308bb3, 0x3aa2cf, 0x61bce4},
  blue = {0x273264, 0x38468d, 0x495ab0, 0x4a6cb7, 0x577ec6},
  purple = {0x431764, 0x5d228d, 0x7424b1, 0x862eb7, 0x9c3dc9},
  magenta = {0x5b1b56, 0x822879, 0xa8409e, 0xbb4cab, 0xcb5fba},
  pink = {0x7d384f, 0xc0587f, 0xea82a1, 0xefa0b5, 0xf5bcc9},
}
for name, cols in pairs(dyes) do
  save(out .. 'dye/' .. name .. '.png', cols)
end

-- the bedroll's cream canvas, and the red of the roll on the netherite bag (netherite_backpack.png)
save(out .. 'bedroll.png', {0x815439, 0xb48b5e, 0xd7b47c, 0xecd198, 0xffe6b1, 0xffffd5})
save(out .. 'bedroll_netherite.png', {0x521c20, 0x782826, 0x993932, 0xbb5546, 0xcc6a57, 0xdc836b})
