"""Oriented box intersection in YZ, for cubes rotating around parallel X hinges."""
import json,sys
from pathlib import Path
import numpy as np
def check(tier):
 d=json.loads(Path(tier+'.bbmodel').read_text())
 groups={g['uuid']:g for g in d['groups']}
 g={v['name']:v for v in groups.values()}
 parts={}
 def walk(node):
  for c in node['children']:
   if type(c)==str:parts[c]=groups[node['uuid']]['name']
   else:walk(c)
 walk(d['outliner'][0])
 def colliders(group):
  out=[]
  for e in d['elements']:
   if parts[e['uuid']] not in group or e['name']=='hinge':continue
   lo=np.array(e['from'])-e.get('inflate',0)
   hi=np.array(e['to'])+e.get('inflate',0)
   if e['name'].startswith('chain'):lo[2]-=1.5;hi[2]+=1.5
   out.append((e['name'],(lo+hi)/2,(hi-lo)/2))
  return out
 TOUCH=.01 # the lid corner brushes the leather rim by .007 of a pixel as it turns about the hinge middle
 def rotate(p,ang):
  c,s=np.cos(ang),np.sin(ang)
  return np.stack((p[...,0]*c+p[...,1]*s,p[...,1]*c-p[...,0]*s),axis=-1)
 hinge=np.array(g['flap']['origin'][1:])
 tip=np.array(g['tongue']['origin'][1:])
 def scan(f,t):
  hit=np.zeros(len(f),bool);culprits=[]
  for pa,pb in [('flap','static'),('tongue','static'),('tongue','flap')]:
   a=colliders([pa]);b=colliders(['bag','hook','straps_rest','lantern','chain_low','lamp'] if pb=='static' else [pb])
   pairs=[(n,m,u[1:],v[1:],r[1:],s[1:]) for n,u,r in a for m,v,s in b if abs(u[0]-v[0])+1e-6<r[0]+s[0]]
   na,nb,u,v,r,s=map(np.asarray,zip(*pairs))
   for j in range(0,len(f),200):
    F,T=[np.deg2rad(i[j:j+200,None]) for i in [f,t]]
    A=F if pa=='flap' else F+T
    if pb=='flap':A=T
    centre=u if pa=='flap' else tip+rotate(u-tip,T)
    delta=centre-v if pb=='flap' else hinge+rotate(centre-hinge,F)-v
    c,y=np.abs(np.cos(A)),np.abs(np.sin(A))
    def half(d):return np.stack([d[0]*c+d[1]*y,d[1]*c+d[0]*y],-1)
    touch=np.minimum(half(r.T)+s-np.abs(delta),half(s.T)+r-np.abs(rotate(delta,-A))).min(axis=2)>TOUCH
    hit[j:j+len(A)]|=touch.any(axis=1)
    if touch.any():
     q,h=np.where(touch)
     culprits.append((round(float(f[j+q[0]]),3),na[h[0]],nb[h[0]]))
  return hit,culprits
 for a in d['animations'][:2]:
  keys=[[ [k['time'], -float(k['data_points'][0]['x'])] for k in a['animators'][g[n]['uuid']]['keyframes']] for n in ('flap','tongue')]
  times=np.linspace(0,a['length'],int(a['length']*2400)+1)
  f,t=[np.interp(times,*zip(*q)) for q in keys]
  extra=[45,90,135]; ix=np.argsort(f)
  b,w=scan(np.r_[f,extra],np.r_[t,np.interp(extra,f[ix],t[ix])])
  print(tier,a['name'],len(b),'samples,',b.sum(),'collisions',w[:3])
  assert not b.any()
 f=np.arange(200,280,.05);bad,w=scan(f,360-f)
 print(tier,'last clear at 0.05° resolution',round(f[np.argmax(bad)-1],2),w[:1])
 for name,angle in [('flap',-200),('tongue',-160)]:g[name]['rotation'][0]=angle
 path=Path('rounds/posed');path.mkdir(exist_ok=True)
 (path/(tier+'.bbmodel')).write_text(json.dumps(d))
for tier in sys.argv[1:] or ['leather','iron','netherite']:check(tier)
