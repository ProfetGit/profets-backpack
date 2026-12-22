local p=app.fs.filePath(debug.getinfo(1,'S').source:sub(2))..'/'
for _,k in ipairs({'leather','iron','netherite'}) do
 local spr=app.open(p..k..'.aseprite')
 assert(#spr.layers==5)
 local mask=Image(128,128,ColorMode.RGB)
 local cel=spr.layers[1]:cel(1)
 mask:drawImage(cel.image,cel.position)
 mask:saveAs(p..'../rounds/'..k..'_mask.png')
 spr:close()
end
