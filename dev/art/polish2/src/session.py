import json,re,sys,subprocess as sp
from pathlib import Path
base=Path.cwd()
assets=base.parents[4]/'tools/Assets'
def bb(*args):
 return sp.check_output(['python3','-B',assets/'bb.py',*args,'--owner','ProfetsBackpackPolish2'],text=True).strip()
for tier in sys.argv[2:] or ['leather','iron','netherite']:
 f=base/('../designs/final/'+tier+'_lantern.bbmodel' if sys.argv[1] in ('build','sil') else tier+'.bbmodel')
 uid=re.search('[0-9a-f]{8}-[0-9a-f-]{27}',bb('open',f))[0]
 try:
  cfg=dict(base=str(base)+'/',name=tier,round=sys.argv[1],uuid=uid)
  bb('eval','window.ProfetsBackpackPolish2='+json.dumps(cfg)+';true','--tab',uid)
  if sys.argv[1]=='probe':
   print(bb('eval',"""(()=>{let g=Group.all.find(g=>g.name==='straps'),c=g.children[0];return JSON.stringify([g.visibility,g.mesh.visible,c.visibility,c.mesh.visible,Texture.all[0].width,Texture.all[0].height])})()""",'--tab',uid))
   continue
  if sys.argv[1] in ('build','sil'): print(bb('run','src/build.js','--tab',uid),flush=True)
  if sys.argv[1]!='build':print(bb('run','src/views.js','--tab',uid),flush=True)
 finally:bb('close','--tab',uid)
