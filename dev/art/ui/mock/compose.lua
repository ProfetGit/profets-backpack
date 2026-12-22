-- Layout mockups: vanilla textures, the user's screenshots and the finished icons put together in Aseprite.
local R="/home/emppu/.cache/mcsrc/26.4/res/assets/minecraft/textures/"
local M="/home/emppu/Projects/Minecraft Datapacks/mods/ProfetsBackpack/"
local G,T,OUT=M.."dev/art/ui/ghosts/",M.."src/main/resources/assets/profets_backpack/textures/item/",M.."dev/art/ui/mock/"
local function open(p)
  local s=app.open(p) assert(s,p)
  if s.colorMode~=ColorMode.RGB then app.command.ChangePixelFormat{format="rgb"} end
  local i=Image(s.width,s.height,ColorMode.RGB) i:drawSprite(s,1) s:close() return i
end
local function new(w,h,c) local i=Image(w,h,ColorMode.RGB) if c then i:clear(c) end return i end
local function crop(i,x,y,w,h) return Image(i,Rectangle(x,y,w,h)) end
local function put(d,s,x,y) d:drawImage(s,Point(x,y)) end
local function set(d,s,x,y) d:drawImage(s,Point(x,y),255,BlendMode.SRC) end
local GREY,BLACK=Color(198,198,198),Color(0,0,0)
local inv,chest,slot,beacon=open(R.."gui/container/inventory.png"),open(R.."gui/container/generic_54.png"),open(R.."gui/sprites/container/slot.png"),open(R.."gui/sprites/container/beacon/button.png")
local cache={}
local function item(n)
  if not cache[n] then
    local p=T..n..".png" if not app.fs.isFile(p) then p=R.."item/"..n..".png" end
    cache[n]=crop(open(p),0,0,16,16)
  end return cache[n]
end
local function ghost(n) cache["g"..n]=cache["g"..n] or open(G..n..".png") return cache["g"..n] end
-- a 3x screenshot back to one pixel per gui pixel
local function native(p,ox,oy)
  local i=open(p) local o=new((i.width-ox)//3,(i.height-oy)//3)
  for y=0,o.height-1 do for x=0,o.width-1 do o:drawPixel(x,y,i:getPixel(ox+3*x+1,oy+3*y+1)) end end return o
end
local function corner(i)
  for y=0,19 do for x=0,19 do local ok=true
    for k=0,19 do local c=Color(i:getPixel(x+2+k,y)) if c.red+c.green+c.blue>0 then ok=false break end end
    if ok then return x,y end end end
  error("no panel")
end
local function panel(w,h)
  local o,c,W,H=new(w,h,GREY),4,176,166
  for x=c,w-c-1 do set(o,crop(inv,80,0,1,c),x,0) set(o,crop(inv,80,H-c,1,c),x,h-c) end
  for y=c,h-c-1 do set(o,crop(inv,0,82,c,1),0,y) set(o,crop(inv,W-c,82,c,1),w-c,y) end
  set(o,crop(inv,0,0,c,c),0,0) set(o,crop(inv,W-c,0,c,c),w-c,0) set(o,crop(inv,0,H-c,c,c),0,h-c) set(o,crop(inv,W-c,H-c,c,c),w-c,h-c)
  return o
end
local function canvas(w,h) return new(w,h,Color(38,42,34)) end
local function cell(d,x,y,img) put(d,slot,x-1,y-1) if img then put(d,img,x,y) end end
local function big(i) local b=i:clone() b:resize(i.width*4,i.height*4) return b end
local function save(i,n) i:saveAs(OUT..n..".png") print(n,i.width,i.height) end
local STUFF={iron_ingot=0,bread=1,coal=3,string=10,stick=12,iron_pickaxe=27,iron_sword=28,apple=35}

local shot=native(M.."dev/art/ui/before/inventory.png",2,2)
local px,py=corner(shot)
local base=crop(shot,px,py,176,166)
for y=0,165 do for x=0,175 do if app.pixelColor.rgbaA(inv:getPixel(x,y))==0 then base:drawPixel(x,y,0) end end end
set(base,new(18,18,GREY),144,61)
for n,s in pairs(STUFF) do put(base,item(n),8+s%9*18,s<27 and 84+s//9*18 or 142) end

local function pair(n,x,y)
  local c=canvas(396,190)
  put(c,base,14,12) put(c,base,206,12)
  cell(c,14+x,12+y,ghost("backpack")) cell(c,206+x,12+y,item("leather_backpack"))
  save(big(c),n)
end
pair("slot-a-above-shield",77,44)
pair("slot-c-level-with-chest",77,26)
do
  local c=canvas(570,190) local a,b=34,373
  put(c,panel(34,32),a-28,30) put(c,base,a,12) cell(c,a-21,38,ghost("backpack"))
  put(c,crop(open(R.."gui/recipe_book.png"),1,1,147,166),b-149,12)
  put(c,panel(34,32),b-28,30) put(c,base,b,12) cell(c,b-21,38,item("leather_backpack"))
  save(big(c),"slot-b-left-tab")
end

local bs=native(M.."dev/art/ui/before/bag-screen.png",2,1)
local bx,by=corner(bs)
local bag=new(176,222)
set(bag,crop(chest,0,0,176,125),0,0) set(bag,crop(chest,0,126,176,96),0,125)
set(bag,crop(bs,bx+8,by+5,122,10),8,5) set(bag,crop(bs,bx+8,by+125,92,12),8,125)
for n,s in pairs{bread=0,iron_ingot=1,gold_ingot=2,diamond=4,coal=9,string=11,ender_pearl=13,bone=20,arrow=21,paper=30,leather=45,emerald=53} do put(bag,item(n),8+s%9*18,18+s//9*18) end
for n,s in pairs(STUFF) do put(bag,item(n),8+s%9*18,s<27 and 140+s//9*18 or 198) end
local function button()
  local o=new(18,18,Color(139,139,139))
  set(o,crop(beacon,0,0,16,16),0,0) set(o,crop(beacon,20,0,2,16),16,0) set(o,crop(beacon,0,20,16,2),0,16) set(o,crop(beacon,20,20,2,2),16,16)
  put(o,ghost("switch_on"),1,1) return o
end
local GH={"magnet","refill","bedroll","refill"}
local function gadget(i,full) if full and i<3 then return item(GH[i]) end return ghost(GH[i]) end
local function lamp(full) return full and item("lantern") or ghost("lantern") end
local function tab(c,x,y,full)
  put(c,panel(33,full and 130 or 108),x+172,y+10) put(c,bag,x,y)
  local sx,sy=x+180,y+18
  cell(c,sx,sy,lamp(full))
  for i=1,4 do cell(c,sx,sy+4+i*18,gadget(i,full)) end
  if full then put(c,button(),sx-1,sy+97) end
end
local function belt(c,x,y,full)
  local n=panel(176,234) set(n,crop(bag,0,0,176,125),0,0) set(n,crop(bag,0,138,176,84),0,150)
  put(c,n,x,y) local sx,sy=x+8,y+130
  cell(c,sx,sy,lamp(full))
  for i=1,4 do cell(c,sx+4+i*18,sy,gadget(i,full)) end
  if full then put(c,button(),x+151,sy-1) end
end
local windows={}
local function portrait(c,x,y,full)
  put(c,panel(69,116),x+172,y+10) put(c,bag,x,y)
  local wx,wy=x+179,y+17
  set(c,new(54,60,Color(55,55,55)),wx,wy) set(c,new(53,59,Color(255,255,255)),wx+1,wy+1) set(c,new(52,58,BLACK),wx+1,wy+1)
  windows[#windows+1]={wx+1,wy+1}
  local sy=wy+64
  cell(c,wx+1,sy,lamp(full))
  for i,p in ipairs{{1,0},{2,0},{0,1},{1,1}} do cell(c,wx+1+p[1]*18,sy+p[2]*18,gadget(i,full)) end
  if full then put(c,button(),wx+36,sy+17) end
end
local function two(n,f,w,step,h) local c=canvas(w,h) f(c,14,12,true) f(c,14+step,12,false) return c,n end
save(big((two("",tab,460,226,246))),"bag-1-side-tab")
save(big((two("",belt,396,192,258))),"bag-2-belt")
local p=big((two("",portrait,528,260,246)))
local sheet=open(M.."dev/art/polish2/contact.png")
for n,b in ipairs{{1400,1374,222,188},{296,1344,250,246}} do
  local i=crop(sheet,b[1],b[2],b[3],b[4]) local k=Color(sheet:getPixel(1380,1340))
  for it in i:pixels() do local q=Color(it()) if math.abs(q.red-k.red)+math.abs(q.green-k.green)+math.abs(q.blue-k.blue)<=24 then it(app.pixelColor.rgba(0,0,0,255)) end end
  local f=math.min(196/i.width,220/i.height)
  i:resize{width=math.floor(i.width*f),height=math.floor(i.height*f),method="bilinear"}
  local w=windows[n] put(p,i,w[1]*4+(208-i.width)//2,w[2]*4+(232-i.height)//2)
end
save(p,"bag-3-portrait")
