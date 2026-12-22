from PIL import Image,ImageDraw,ImageFont
from pathlib import Path
import sys
k=sys.argv[1]
v=Path.home()/'.cache/mcsrc/26.4/res/assets/minecraft/textures'
ref=lambda x:Image.open(v/(x+'.png')).convert('RGBA')
ch=ref('entity/chest/normal')
# Front UV islands of the vanilla single chest
chest=Image.new('RGBA',(16,16))
for x,y,w,h,t,u in [(14,14,14,5,1,1),(14,33,14,10,1,6),(1,1,2,4,7,5)]:chest.paste(ch.crop((x,y,x+w,y+h)),(t,u))
items=[ref('item/green_bundle'),ref('block/lectern_top'),ref('block/barrel_side'),chest]
s=Image.new('RGB',(960,570),'#d9e1e3')
d=ImageDraw.Draw(s)
def label(x,y,t):
 d.text((x,y),t,font=ImageFont.truetype('/usr/share/fonts/TTF/DejaVuSans.ttf',16),fill='#243643')
for i,name in enumerate(['front','angle','open-angle']):
 a=Image.open('before/look-'+name+'.png')
 s.paste(a.crop((260,128,1020,558)).resize((320,182)),(i*320,0))
for i,tier in enumerate(['leather','iron','netherite']):
 for j,n in enumerate(['angle','open']):
  s.paste(Image.open('rounds/'+k+'/'+tier+'_'+n+'.png').resize((160,160)),(320*i+160*j,184))
for i,(a,n) in enumerate(zip(items,['Green bundle','Lectern top','Barrel side','Chest front UV'])):
 x=240*i+40
 a=a.resize((160,160),0)
 s.paste(a,(x,355),a);label(x,533,n)
s.save('rounds/'+k+'/comparison.png')
