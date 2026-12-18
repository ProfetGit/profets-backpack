-- Aseprite batch painter. Patterns are keyed by cube and by the face seen
-- on the finished bag. Each letter is one model pixel.
local base=app.fs.filePath(debug.getinfo(1,"S").source:sub(2))
local colors={
  N=0x241315,O=0x3d1c10,X=0x542716,t=0x623220,r=0x793823,
  s=0x893b25,b=0x9e492a,c=0xa6572c,l=0xc65c35,h=0xd76b43,
  a=0xcd7b46,p=0xeaa473,g=0xb79963,
  W=0xffffff,I=0xd8d8d8,M=0xa8a8a8,D=0x727272,F=0x5e5e5e
}
local ink={}
for k,n in pairs(colors) do ink[k]=app.pixelColor.rgba(n>>16,(n>>8)&255,n&255,255) end

local function paint(style)
 local field=style=="field"
 local dir=base.."/candidates/"..style.."_model/"
 local layout=dofile(dir.."layout.lua")
 local spr=Sprite(64,32,ColorMode.RGB)
 spr.layers[1].name="Oiled hide, lining and iron"
 local img=spr.cels[1].image
 local occupied={}
 local function box(name,default,faces)
  local u,v,w,h,d=table.unpack((assert(layout[name],name)))
  layout[name]=nil
  local function panel(key,x,y,width,height)
   local pattern=faces[key] or default
   local rows={}
   for r in pattern:gmatch("%S+") do table.insert(rows,r) end
   assert(#rows==1 or #rows==height,name..key.." height")
   for j=0,height-1 do
    local row=rows[j+1] or rows[1]
    assert(#row==1 or #row==width,name..key.." width")
    for i=0,width-1 do
     local k=#row==1 and row or row:sub(i+1,i+1)
     local px,py=u+x+i,v+y+j
     assert(px<64 and py<32 and not occupied[py*64+px],name..key.." overlap")
     occupied[py*64+px]=true
     img:drawPixel(px,py,assert(ink[k],k))
    end
   end
  end
  panel("east",0,d,d,h);panel("north",d,d,w,h)
  panel("west",d+w,d,d,h);panel("south",2*d+w,d,w,h)
  panel("up",d,0,w,d);panel("down",d+w,0,w,d)
 end

 box("sole","X",{up="t",south="trssrt",east="tXrr",west="rsXt",
  north="trrrrt",down="XttttX trsrrt trrrrt XttttX"})
 box("hide","t",{
  up="XXXXXXXX XNNNONOX XONNNNNX XXXXXXXX",down="XttttttX tsbssbst tsssbrst XXttttXX",
  north="XrbbbbtX XtbbssrX XrsbbbrX tstssrrt XttXXttX",
  east="rbct rbbr sbbt rrst tXrt",west="tclb rbbt tbss tssr trXt",
  south="tXXXXXXt bssrrssr brttttsb sclbbbbs trssrrrt"})
 box("back","r",{up="rsbblcst",north="XtssssrX tsbbbbst rscbbbsr",
  south="ttrtttrt XOXOOOXX ONNNONNO",east="c b s",west="b b r"})
 box("lip","t",{up="sblhllcs",south="XtrssrtX sccbbbbs bbsrrsbb",
  north="rtsrtrrt OXXOOXXX NONNNNNO",east="b r s",west="c s r"})
 for _,side in ipairs({"L","R"}) do
  local left=side=="L"
  local inner="tr XO ON"
  local outer=left and "lc cb ss" or "bc sb rs"
  box("gusset"..side,"t",{up=left and "l c" or "c b",east=left and inner or outer,west=left and outer or inner})
  local pouch=field and "clb rXt bls srt" or "chb sbr Xrt cbs srt"
  local front=field and (left and "cl tr bc rs" or "bc rt sb tr") or (left and "h b X l s" or "c s X b r")
  box("pouch"..side,"r",{up=field and "sc bl ba" or "b c l",south=front,
   north=field and "bc tr sb rr" or "b s X s r",
   west=left and pouch or "r",east=left and "t" or (field and "bcc tXr sbc trr" or "bcl rbs trX sbc trr"),down="t"})
  box("anchor"..side,"t",{east="r X",west="s X",south="s t",north="r X",up="b"})
  box("yoke"..side,"X",{up="s r t r s b",east="rsrtrt",west="trsrts",south="s",north="r"})
  box("web"..side,"X",{north="s r t r M X s t",south="r t X t s t r X",east="r t r t D X r X",west="t r t r D t X t",down="O"})
 end
 if field then
  box("pocket","r",{south="clalcb bccbbs rsbbst",east="c b s",west="c b r",up="sbbccs",down="t"})
  box("bib","t",{south="crrb sXXs tbbt",west="b r t",east="s r t"})
 else
  box("pocket","s",{south="tOOOOX csXXrb lbrXrb bhllbs rsbbst",up="trssrt",down="trssrt",
   east="t b s b r",west="t c b c s"})
 end

 -- The crown and rolled edge share a highlight, the reverse is suede.
 box("crown","b",{up="llbrsl clhllb llbblc csttbc sbccbs",down="ttXXtt rbbbsr sccbbs tsrrst tXttXt",
   south="lahhlc",north="rscbbr",east="hlcbc",west="sbllh"})
 box("fold","t",{
   south=field and "chlsrllb" or "chlssllc slbXXcbr",
   north=field and "tsbbbbst" or "rsbccbsr tstrsrst",up="blaahlcb",
   down="trssssrt",east=field and "b" or "c s",west=field and "c" or "l b"})
 box("hem","r",{south="rcXtbr",north="tsssst",up="bllclb",down="tXttXt",west="s",east="r"})
 box("iron","t",{south="WIIM MXtD MMDD",up="MIIW",down="FDDD",east="M D F",west="I M D",north="rtts sXXs trrt"})
 box("tab","X",{south="rX",north="tX",down="XO",west="s",east="r"})
 box("loopL","t",{south="b",north="r",west="s",east="X"})
 box("loopR","X",{south="r",north="s",west="t",east="r"})
 box("handle","X",{up="sccb",south="sbrt",north="trsr",east="t",west="r",down="XttX"})
 assert(not next(layout))
 spr:saveAs(dir.."leather_backpack.aseprite")
 spr:saveCopyAs(dir.."leather_backpack.png")
 print(style.." painted "..spr.width.." x "..spr.height)
 spr:close()
end
paint("trail")
paint("field")
