from PIL import Image,ImageDraw,ImageFont
from pathlib import Path
src=Path('rounds/11')
K=['leather','iron','netherite']
bg='#18232b'
w,h=270,264
out=Image.new('RGB',(6*w+48,3*(2*h+80)+101),bg)
d=ImageDraw.Draw(out)
def label(x,y,t,z=16,c='#ebf0eb',bold=False):
 font=ImageFont.truetype('/usr/share/fonts/TTF/DejaVuSans'+('-Bold' if bold else '')+'.ttf',z)
 d.text((x,y),t,font=font,fill=c)
label(24,16,'Profet’s Backpack',31,bold=True)
label(1236,27,'Blockbench    /    32 units per block    /    26.4',17,'#b5c6cb')
for row,k in enumerate(K):
 y=116+row*(2*h+80)
 for i,name in enumerate([k.upper()+'   /   Front','Three-quarter','Back','Side','Top','Lantern']):
  label(24+w*i,y-30,name,16,'#e6c594' if i==0 else '#cddadd',True)
 for j,(n,title) in enumerate(zip(['front','angle','back','side','top','lamp','open','openRear','openSide','wear','wearSide','small'],['','','','','','','Open','Open from behind','Hinge','Chest','Side return','32 px   /   4×'])):
  x=24+(j%6)*w;yy=y+(h+28)*(j//6)
  v=Image.open(src/(k+'_'+n+'.png')).convert('RGB')
  if j==11:
   cell=Image.new('RGB',(w-5,h),v.getpixel((0,0)))
   cell.paste(v,(34,116));cell.paste(v.resize((128,128),0),(96,68))
  else:
   cell=v.resize((w-5,w-5),Image.Resampling.LANCZOS)
   cell=cell.crop((0,0,w-5,h))
  out.paste(cell,(x,yy))
  if j>=6:label(x,yy-24,title,15,'#bdcdd2')

out.save('contact.png')
