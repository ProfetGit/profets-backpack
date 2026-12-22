-- The lantern chain's texture, 16x16, box UV: bars 3x1x1 (0,0) (8,0), side bars 1x2x1 (0,2) (4,2) (8,2) (12,2), bars 1x1x3 (0,5) (8,5)
local dir = app.params["dir"]
local s = Sprite(16, 16, ColorMode.RGB)
local img = s.cels[1].image
local C = {
  h = Color{r=0x8a,g=0x93,b=0xa6}, l = Color{r=0x6b,g=0x74,b=0x88}, m = Color{r=0x55,g=0x5e,b=0x73},
  d = Color{r=0x49,g=0x50,b=0x65}, k = Color{r=0x3e,g=0x44,b=0x53},
}
local px = {
  -- 3x1x1: top strip (1 empty, 3 up, 3 down, 1 empty), then west 1, north 3, east 1, south 3
  ".lhlkkk..mmmkkk.",
  "mmlmmmlmdkdkdkdk",
  -- 1x2x1 x4: (1 empty, up, down, 1 empty), then 4 faces of 2 rows
  ".mk..mk..mk..mk.",
  "mlmlmlmlmlmlmlml",
  "dmdmdmdmdmdmdmdm",
  -- 1x1x3: 3 rows top strip (3 empty, up 1, down 1, 3 empty), then west 3, north 1, east 3, south 1
  "...lk......mk...",
  "...hk......mk...",
  "...lk......mk...",
  "mlmmmlmmdkddkdkd",
}
for y, row in ipairs(px) do
  for x = 1, 16 do
    local c = C[row:sub(x, x)]
    if c then img:drawPixel(x - 1, y - 1, c) end
  end
end
s:saveAs(dir .. "/chain.aseprite")
s:saveCopyAs(dir .. "/chain.png")
