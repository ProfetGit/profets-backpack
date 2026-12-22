from pathlib import Path
import base64,io,json
from PIL import Image
import numpy as np
dye=set(bytes.fromhex(c+'ff') for c in '343d24 505c30 738144 8c984e a7b25f'.split())
def index(d):
 gs={g['uuid']:g for g in d['groups']}
 parents={};boxes={e['uuid']:e for e in d['elements']}
 def walk(node,parent):
  name=gs[node['uuid']]['name'];parents[name]=parent
  for c in node['children']:
   if type(c)==str:parents[boxes[c]['name']]=name
   else:walk(c,name)
 assert len(d['outliner'])==1
 walk(d['outliner'][0],None)
 return parents,{e['name']:e for e in d['elements']},{g['name']:g for g in gs.values()}
def face(im,f):
 u,v,U,V=f['uv']
 return im.crop((min(u,U),min(v,V),max(u,U),max(v,V)))
def corners(e):
 i=e.get('inflate',0)
 return np.array(e['from'])-i,np.array(e['to'])+i
def bounds(q,es):
 b=np.array([corners(e) for n,e in es.items() if q[n] in ('bag','flap','tongue')])
 return np.stack((b[:,0].min(axis=0),b[:,1].max(axis=0)))
def decode(d):
 return Image.open(io.BytesIO(base64.b64decode(d['textures'][0]['source'].split(',')[1]))).convert('RGBA')
for k in ['leather','iron','netherite']:
 d=json.loads(Path(k+'.bbmodel').read_text());o=json.loads(Path('../designs/final/'+k+'_lantern.bbmodel').read_text())
 im=decode(d);prev=decode(o)
 assert im.size==(128,128) and im.tobytes()==Image.open(k+'.png').convert('RGBA').tobytes()
 assert d['resolution']=={'width':128,'height':128} and d['meta']['box_uv'] and d['meta']['model_format']=='modded_entity'
 assert d['textures'][0]['uv_width']==d['textures'][0]['uv_height']==128
 q,es,g=index(d);oq,oes,og=index(o)
 parents=dict(bag=None,flap='bag',tongue='flap',straps='bag',straps_rest='bag',hook='bag',lantern='bag',chain_low='lantern',lamp='chain_low')
 assert set(g)==set(parents) and all(q[n]==parent for n,parent in parents.items())
 assert g['bag']['origin']==[0,0,0] and es['backboard']['from'][2]==-4
 assert min(corners(e)[0][2] for n,e in es.items() if q[n]=='straps_rest')>=-5.5
 assert {tuple(corners(e)[i][2] for i in [0,1]) for n,e in es.items() if n[:-1] in ('web','neck','slant','elbow')}=={(-13.25,-12.75)}
 assert np.max(np.abs(bounds(q,es)-bounds(oq,oes)))<=1
 assert len(d['animations'])==6 and d['animations'][3:]==o['animations'][1:]
 assert [(a['name'],a['length'],a['loop']) for a in d['animations'][:3]]==[('open',.75,'hold'),('close',.6,'once'),('set_down',.6,'once')]
 for a in d['animations'][3:]:assert set(a['animators'])<={g[n]['uuid'] for n in ('lantern','chain_low','lamp')}
 for n in ('hook','lantern','chain_low','lamp'):assert g[n]['origin']==og[n]['origin']
 for n,e in es.items():
  assert e['box_uv'] and all(2*x==int(2*x) for x in e['from']+e['to']) and all((a-b)%1==0 for a,b in zip(e['to'],e['from'])),n
  if not n.startswith('chain'):assert not any(e.get('rotation',[]))
  keep=q[n] in ('hook','lantern','chain_low','lamp')
  if keep:
   assert q[n]==oq[n]
   for tag in ('from','to','inflate','origin','rotation','uuid'):assert e.get(tag)==oes[n].get(tag)
  for s,f in e['faces'].items():
   assert all(0<=v<=128 for v in f['uv'])
   if f['texture']==None:continue
   crop=face(im,f)
   if keep:assert crop.tobytes()==face(prev,oes[n]['faces'][s]).tobytes(),(k,n,s)
   else:assert crop.getchannel('A').getextrema()==(255,255),(k,n,s)
 for suffix in 'LR':
  seq=['return','sideWeb','elbow','slant','neck','web','yoke','shoulder','anchor','attach']
  for a,b in zip(seq,seq[1:]):
   u,v=corners(es[a+suffix]);x,y=corners(es[b+suffix])
   common=np.minimum(v,y)-np.maximum(u,x)
   assert min(common)>=0 and (common>0).sum()>=2,(a,b,common)
 cols={bytes(c) for _,c in im.getcolors() if c[3]}
 assert dye<=cols and len(cols)<=36 and set(im.getchannel('A').getdata())=={0,255}
 mask=Image.open('rounds/'+k+'_mask.png').convert('RGBA')
 assert all((bytes(c) in dye)==bool(a) for c,a in zip(im.getdata(),mask.getchannel('A').getdata()))
 print(k,'PASS | 6 clips, lantern tracks and attachment faces unchanged | 128x128 embedded PNG |',len(cols),'colours | 5 dye keys confined to canvas | straps connected | closed bounds',bounds(q,es).tolist())
