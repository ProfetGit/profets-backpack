-- Run from Aseprite in batch mode. Each row describes the left half, then the
-- right half from rim to centre. Paired values shift the light, not the cut.
local art = app.fs.filePath(debug.getinfo(1,"S").source:sub(2))
local inks = {
  O=0x3d1c10, X=0x542716, s=0x893b25, b=0x9e492a,
  l=0xc65c35, h=0xd76b43, p=0xf18b5c,
  w=0xf2f2f2, i=0xd9dfe7, m=0xa2b0be, d=0x585f68
}
local function paint(name,rows)
  local s = Sprite(16,16,ColorMode.RGB)
  s.layers[1].name = "Leather backpack"
  local img = s.cels[1].image
  assert(#rows==16)
  for y,row in ipairs(rows) do
    local left,right = row:match("^(%S+) (%S+)$")
    assert(#left==8 and #right==8,row)
    local line=left..right:reverse()
    for x=1,16 do
      local k=line:sub(x,x)
      if k~="." then
        local c=assert(inks[k],k)
        img:drawPixel(x-1,y-1,app.pixelColor.rgba(c>>16,(c>>8)&255,c&255,255))
      end
    end
  end
  local base = art.."/candidates/"..name.."/leather_backpack"
  s:saveAs(base..".aseprite")
  s:saveCopyAs(base..".png")
  s:close()
  print(base)
end

paint("trail",{
  "......XX ......XX",
  ".....Xh. .....Ob.",
  "....XXXX ....OOOO",
  "...Xhphh ...Oblll",
  "..Xphlll ..Obllll",
  "..XhllXX ..OsblXX",
  "..XllbXl ..OsbbXb",
  ".XbXXlXb .OsXXbXs",
  ".XhOsXwi .OlOsXim",
  ".XlXlbmX .ObXbsmX",
  ".XXXhlmm .OOXblmd",
  ".XlXllOb .ObXsbOs",
  ".XbXllXX .OsXbbOO",
  "..OXblll ..OOsbbl",
  "...Ossbb ...OXXss",
  "....OOOO ....OOOO"
})
paint("daypack",{
  "......XX ......XX",
  ".....Xh. .....Ob.",
  "....XXXX ....OOOO",
  "...Xhphh ...Oblll",
  "...Xhlll ...Obbll",
  "..XlllbX ..Osbbbs",
  "..Xblbwi ..Ossbim",
  ".XlXXXmX .OsXXXmX",
  "XhsXsbmm ObsXssdd",
  "XlbXhlOX OsXXbbOX",
  "XXOXXbbb OOOXXsss",
  "XhlXhhll ObbXbbll",
  "XbsXllbb OsXXssbb",
  ".OOXbbbb .OOOXXss",
  "....OOOO ....OOOO",
  "........ ........"
})

