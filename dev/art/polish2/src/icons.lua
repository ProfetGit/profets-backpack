local p=app.fs.filePath(debug.getinfo(1,'S').source:sub(2))..'/'
local colors={
 o=0x343d24,e=0x505c30,f=0x738144,a=0x8c984e,k=0xa7b25f,
 x=0x402521,b=0x633827,m=0x8b5230,h=0xaf6a3d,t=0xcb8651,y=0x774530,
 d=0x815439,u=0xb48b5e,i=0xd7b47c,c=0xecd198,w=0xffe6b1,
 J=0x5e5e5e,M=0x828282,S=0xb0b0b0,W=0xd8d8d8,
 V=0x30292a,B=0x494142,F=0x605958,T=0x827c78,
 r=0x521c20,s=0x782826,v=0x993932,l=0xbb5546
}
local function rgba(n) return app.pixelColor.rgba(n>>16,(n>>8)&255,n&255,255) end
local ink={}
for code,n in pairs(colors) do ink[code]=rgba(n) end
local function icon(k,rows)
 local s=Sprite(16,16,ColorMode.RGB)
 s.layers[1].name='Canvas - dye'
 local c=s.cels[1].image
 local trim=s:newLayer();trim.name='Roll, leather and hardware'
 local f=s:newCel(trim,1).image
 assert(#rows==16)
 for y,row in ipairs(rows) do
  assert(#row==8,row)
  for x=1,8 do
   local id=row:sub(x,x)
   if id~='.' then
    local dst=('oefak'):find(id,1,true) and c or f
    dst:drawPixel(x-1,y-1,assert(ink[id],id))
    dst:drawPixel(16-x,y-1,ink[id])
   end
  end
 end
 s:saveAs(p..'../icons/'..k..'_backpack.aseprite')
 s:saveCopyAs(p..'../icons/'..k..'_backpack.png')
 s:close()
end
icon('leather',{
 '........',
 '..xxxxxx',
 '.xiwhwww',
 '.xuihiii',
 '..xumuuu',
 '..oxbxxx',
 '..oahakk',
 '..ofmfaa',
 '..ofmfaa',
 '..oobooo',
 '..ofhkkh',
 '..oakaah',
 '..ofoeem',
 '..oeaafS',
 '..xbmmmb',
 '...xxxxx'
})
icon('iron',{
 '........',
 '..xxxxxx',
 '.xiwhwww',
 '.xuihiii',
 '..xumuuu',
 '..Jobxxx',
 '..Sohakk',
 '.ooomfaa',
 'okaomfaa',
 'ofaobooo',
 'ofeoSkkh',
 'oeeokaah',
 'ofaooeem',
 'oeeoaafW',
 '.oSSMmmb',
 '..JJxxxx'
})
icon('netherite',{
 '..rrrrrr',
 '.rvlhlll',
 '.rsvhvvv',
 '..rsmsss',
 '..oxbxxx',
 '..oahakk',
 '..ofmfaa',
 '.ooomfaa',
 'okaobooo',
 'ofaTBkkh',
 'ofeBkaah',
 'oeeBoeem',
 'ofaBaafT',
 'oeeBeeeb',
 '.xxBbmmb',
 '...Vxxxx'
})
