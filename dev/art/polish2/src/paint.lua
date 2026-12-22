local p=app.fs.filePath(debug.getinfo(1,'S').source:sub(2))..'/'
local colors={
 o=0x343d24,e=0x505c30,f=0x738144,a=0x8c984e,k=0xa7b25f,
 x=0x402521,b=0x633827,m=0x8b5230,h=0xaf6a3d,t=0xcb8651,y=0x774530,
 d=0x815439,u=0xb48b5e,i=0xd7b47c,c=0xecd198,w=0xffe6b1,
 J=0x5e5e5e,M=0x828282,S=0xb0b0b0,W=0xd8d8d8,
 V=0x30292a,B=0x494142,F=0x605958,T=0x827c78,
 r=0x521c20,s=0x782826,v=0x993932,l=0xbb5546
}
local ink={}
for code,n in pairs(colors) do ink[code]=app.pixelColor.rgba(n>>16,(n>>8)&255,n&255,255) end
for _,k in ipairs({'leather','iron','netherite'}) do
 local old,uv=dofile(p..k..'.lua')
 local L,I,N=k=='leather',k=='iron',k=='netherite'
 local S=N and 5 or 4
 local dark,mid,bright,rim=table.unpack(N and {'V','B','F','T'} or {'J','M','S','W'})
 local shadow,low,body,lit,shine=table.unpack(N and {'r','s','v','l','l'} or {'d','u','i','c','w'})
 local layers={}
 for a=1,5 do layers[a]=Image(128,128,ColorMode.RGB) end
 local function paint(n,s,i,j,w,h)
  local d=math.min(i,w+1-i)
  local up,down,front,back,side=s=='up',s=='down',s=='south',s=='north',s=='east' or s=='west'
  local function band()
   local x=math.ceil(w/2)-d
   if x==S-1 then return j==h and h>1 and 'b' or 'm' end
   if x==S-2 then return j==h and h>1 and 'm' or 'h' end
  end
  local function edge() return d==1 or j==1 or j==h end
  local function metal()
   if down then return dark end
   if up then return i==1 and bright or mid end
   if j==1 then return i==1 and rim or mid end
   if j==h then return i==1 and mid or dark end
   if n=='rail' and (j==5 or j==6) then return j==5 and 'm' or 'b' end
   return i==1 and mid or dark
  end
  local function lining()
   local x=math.ceil(w/2)-d
   if d==1 or x==S-1 then return 'b' end
   return 'y'
  end
  if n=='hinge' then return up and 'm' or 'b'
  elseif n=='corner' then return down and 'J' or (up or j==1) and 'M' or 'J'
  elseif n=='backboard' then
   if front then return j<=3 and 'b' or 'x' end
   if not back then return j==1 and 'm' or 'b' end
   if d==1 or j>=h-1 then return 'b' end
   if j==1 or j==7 then return 'x' end
   if j==h-2 then return 'b' end
   if j==2 or j==8 then return d>=3 and 'm' or 'b' end
   if j==6 or d==2 then return 'b' end
   if d==3 and j<6 then return 'm' end
   return 'm'
  elseif n:find('Rim') then
   if up then return 'h' end
   return front and n=='frontRim' and 'b' or 'm'
  elseif n=='lining' then return up and not edge() and 'b' or 'x'
  elseif n:find('wall') or n=='frontWall' or n=='belly' then
   if n=='frontWall' and back or n=='wallL' and s=='east' or n=='wallR' and s=='west' then return 'b' end
   if down then return 'e' end
   if n=='belly' and front and j==2 then return 'o' end
   if n=='belly' and front and j<=2 or j==h and n=='belly' then return 'e' end
   if side then return d==1 and 'e' or 'f' end
   return d==1 and 'e' or (d==2 or j<=2) and 'f' or 'a'
  elseif n=='lid' then
   if down then return lining() end
   if front then return band() or (d>1 and 'o' or 'e') end
   if up then return j==1 and 'm' or band() or (d==1 and 'f' or 'a') end
   return back and 'm' or 'f'
  elseif n=='bib' then
   if back then return j==h and 'b' or lining() end
   if down then return 'b' end
   if front then
    if band() then return j==1 and 'b' or band() end
    if j==h and not L and d<=3 then return d==1 and mid or bright end
    if j==1 then return 'f' end
    if j==h or d==1 then return 'f' end
    return j==2 and d<=3 and 'f' or 'a'
   end
   return j==1 and 'e' or 'f'
  elseif n=='keeper' then
   -- a leather loop, open on top; a dark slot in front made two eyes of the pair
   if up then return 'x' end
   if front and j==1 or L then return front and (i==1 and 'h' or 'm') or 'b' end
   return mid
  elseif n:find('^roll') then
   if not side and band() then return n=='rollLow' and 'b' or band() end
   if side then
    if n=='rollHigh' then return lit elseif n=='rollLow' then return low end
    local spirals={
     [5]={'cdddc','cdidc','udddu'},
     [6]={'cddddc','cdiidc','cdiidc','uddddu'} -- rings: the open swirl read as a letter G
    }
    local rows=spirals[w]
    local row=rows[j==h and #rows or j]
    local x=s=='east' and i or w+1-i
    return ({d=shadow,u=low,i=body,c=lit})[row:sub(x,x)]
   end
   if down then return low end
   if n=='rollHigh' then return up and (j==1 and body or lit) or (d<=2 and body or lit) end
   if n=='rollLow' then return d==1 and shadow or low end
   if up then return lit end
   if d==1 then return j==1 and body or low end
   return j==1 and lit or j==h and low or body
  elseif n=='pocket' or n=='puff' or n=='pocketFoot' then
   if n=='pocketFoot' then return 'e' end
   if down or j==h then return 'e' end
   if front and n=='puff' then
    if j<=3 then return 'o' end
    return d==1 and 'f' or 'a'
   end
   return j<3 and 'e' or 'f'
  elseif n=='pocketLid' then
   if front and d==4 then return i==4 and 'h' or 'm' end
   if front then return j==1 and (d>=2 and 'k' or 'a') or d==1 and 'f' or 'a' end
   return down and 'e' or up and 'a' or 'f'
  elseif n=='belt' then return j==h and 'b' or i==1 and 'h' or 'm'
  elseif n=='stud' then return front and bright or up and rim or mid
  elseif n=='sideFoot' then return 'b'
  elseif n=='pad' or n=='pouch' or n=='sideBow' then
   return j==1 and 'e' or j==h and 'e' or d==1 and 'f' or 'a'
  elseif n=='sideLid' or n=='apron' then return down and 'e' or up and 'a' or j==1 and d>1 and 'a' or 'f'
  elseif n=='cap' or n=='rail' or n=='plate' or n=='brim' then return metal()
  elseif n=='curl' or n=='map' or n=='scroll' then
   if n=='scroll' and (j==2 or j==3) and (up or down) then return 'm' end
   return (i==1 and not down) and 'c' or 'i'
  elseif n=='tuck' or n=='folded' then return up and (j==1 and lit or body) or low
  elseif n=='shoulder' or n=='attach' or n=='web' or n=='anchor' or n=='loopBend' or n=='yoke' then
   if n=='web' and j==h-1 then return L and 'h' or i==1 and rim or bright end
   if n=='web' and j==h then return L and 'b' or mid end
   if n=='web' and j>=6 and j<=8 and i==2 then return 'm' end
   if n=='loopBend' and j<h-1 then return i==2 and 't' or 'h' end
   if n=='loopBend' and j==h then return L and 'b' or mid end
   if side or down or i==3 then return 'b' end
   return i==1 and 'm' or 'h'
  elseif n=='loopFoot' or n=='loopTop' then return j==1 and 't' or 'h'
  elseif n=='neck' or n=='slant' or n=='elbow' or n=='sideWeb' or n=='return' then return j==1 and 'm' or 'b'
  elseif n=='sole' or n=='boot' then return down and 'x' or n=='sole' and 'b' or 'm'
  elseif n=='grip' or n=='lug' then return up and 'h' or down and 'b' or 'm'
  elseif n=='tube' or n=='parcel' then return (j==1 or d==1) and 'b' or 'm' end
  error(n)
 end
 for n,q in pairs(uv) do
  local u,v,w,h,d=table.unpack(q)
  local function face(s,x,y,W,H)
   for j=1,H do for i=1,W do
    local c=paint(n,s,i,j,W,H)
    local idx=('oefak'):find(c,1,true) and 1 or ('xbmhty'):find(c,1,true) and 2 or ('duicwrsvl'):find(c,1,true) and 3 or 4
    layers[idx]:drawPixel(u+x+i-1,v+y+j-1,assert(ink[c],n))
   end end
  end
  face('up',d,0,w,d);face('down',d+w,0,w,d)
  face('east',0,d,d,h);face('north',d,d,w,h);face('west',d+w,d,d,h);face('south',2*d+w,d,w,h)
 end
 local extra=Image{fromFile=p..'../../designs/final/'..k..'_lantern.png'}
 layers[5]:drawImage(Image(extra,Rectangle(0,old,128,15)),Point(0,113))
 local spr=Sprite(128,128,ColorMode.RGB)
 for i,title in ipairs({'Canvas • dye mask','Leather and lining','Roll and contents','Hardware','Hook and lantern'}) do
  local lay=i==1 and spr.layers[1] or spr:newLayer()
  lay.name=title
  if i==1 then spr.cels[1].image=layers[i] else spr:newCel(lay,1,layers[i]) end
 end
 spr:saveAs(p..k..'.aseprite')
 spr:saveCopyAs(p..'../'..k..'.png')
 spr:close()
 print(k..' complete')
end
