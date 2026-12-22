(()=>{
 const p=window.ProfetsBackpackPolish2,fs=require('fs'),k=p.name,dir=p.base;
 if(Project.uuid!==p.uuid||Format.id!=='modded_entity')throw Error('wrong tab');
 const old=JSON.parse(fs.readFileSync(dir+'../designs/final/'+k+'_lantern.bbmodel'));
 const tier=['leather','iron','netherite'].indexOf(k),N=tier===2,I=tier===1,L=!tier;
 const B=N?8:6,F=[3,4,6][tier],H=N?16:15,P=N?9:8,R=L?7:9,S=N?5:4;
 const group=n=>Group.all.find(g=>g.name===n),bag=group('bag'),flap=group('flap'),worn=group('straps');
 for(const a of [...Animation.all])if(a.name==='open')a.remove(false);
 for(const c of [...Cube.all])if([bag,flap,worn].includes(c.parent))c.remove();
 flap.origin=[0,H+.75,-3.9];worn.origin=[0,H,-4];
 const tongue=new Group({name:'tongue',origin:[0,H,F+2]}).addTo(flap).init();
 const rest=new Group({name:'straps_rest',origin:[0,H,-4]}).addTo(bag).init();
 const hookUV=group('lantern').children.find(e=>e.name==='chainA').uv_offset[1],offset=113-hookUV;
 const tex=Texture.all[0],parts=[];
 for(const c of Cube.all)c.uv_offset[1]+=offset;
 function box(n,x,y,z,w,h,d,parent=bag,i=0){
  if([w,h,d].some(v=>!Number.isInteger(v)||v<1))throw Error(n);
  parts.push({n,x,y,z,w,h,d,parent,i});
 }
 function pair(n,x,y,z,w,h,d,parent=bag,i=0){
  box(n+'L',-x-w,y,z,w,h,d,parent,i);box(n+'R',x,y,z,w,h,d,parent,i)
 }
 // Four structural walls and a leather boot. A raised floor keeps the contents in sight.
 box('sole',1-B,0,-3,2*B-2,1,F+2);
 box('boot',-B,1,-3,2*B,1,F+3);
 box('backboard',-B,0,-4,2*B,H-1,1);
 box('rearRim',-B,H-1,-4,2*B,1,1);
 box('belly',-B,2,-3,2*B,H-6,F+3);
 box('lining',1-B,H-4,-3,2*B-2,1,F+2);
 box('wallL',-B,H-4,-3,1,3,F+2);box('wallR',B-1,H-4,-3,1,3,F+2);
 pair('sideRim',B-1,H-1,-3,1,1,F+2);
 box('frontWall',-B,H-4,F-1,2*B,3,1);
 box('frontRim',-B,H-1,F-1,2*B,1,1);
 box('folded',2-B,H-3,-2,L?7:5,1,3);
 box('tuck',2-B,H-2,-2,L?6:4,1,2);
 if(!L)box('scroll',B-4,H-3,-2,2,2,F);
 if(N)box('parcel',-1,H-3,-1,3,1,4);
 // The tongue unrolls about the lower forward edge. Two fixed sockets catch the bands.
 // The fixed hinge hides inside the shut lid and fills the space under the pivot at every open angle.
 box('hinge',1-B,H-1,-4,2*B-2,2,1,bag,-.05);
 box('lid',-B,H,-4,2*B,1,F+6,flap);
 box('bib',1-B,P+2,F,2*B-2,H-P-2,2,tongue);
 pair('keeper',S-2,P,F,2,2,1);
 pair('lug',2,H+1,-2,1,2,2,flap);
 box('grip',-3,H+3,-2,6,1,2,flap);
 const z=N?2:0,D=F+2-z;
 box('rollLow',1-R,H+1,z+1,2*R-2,1,D-2,flap);
 box('rollCore',-R,H+2,z,2*R,N?4:3,D,flap);
 box('rollHigh',1-R,H+(N?6:5),z+1,2*R-2,1,D-2,flap);
 // Front pocket and tier-specific kit
 box('pocketFoot',-4,2,F,8,1,1);
 box('pocket',-5,3,F,10,P-3,1);
 box('puff',-4,3,F+1,8,P-3,1);
 box('pocketLid',-4,P-2,F+2,8,2,1);
 box('belt',-1,3,F+2,2,P-5,1);
 box('stud',-.5,P-4,F+2.5,1,1,1,bag,-.1);
 if(L)pair('pad',6,3,-2,1,6,3);
 else {
   pair('rail',B,1,-3,2,11,2);pair('cap',B,12,-3,2,1,2);
   pair('pouch',B,3,-1,4,6,F);
   pair('sideFoot',B,2,-1,3,1,F);
   pair('sideBow',B,4,F-1,3,4,1);
   pair('apron',B,8,F-1,4,1,1);
   pair('sideLid',B,9,-1,3,1,F+1);
   if(I)pair('corner',4,1,F-2,3,2,3,bag,-.05);
   if(N){
    pair('plate',5,1,F,2,8,1);
    box('tube',8,10,-1,3,4,4);box('brim',8,14,-1,3,1,4);
    box('map',8.5,15,-.5,2,2,3);box('curl',8.5,17,.5,2,1,1);
   }
 }
 // Slack webbing, top and bottom anchored to the padded board.
 pair('loopTop',3,H-4,-5,2,3,1,rest);
 pair('loopBend',3,5,-5.5,3,H-9,1,rest);
 pair('loopFoot',4,2,-5,2,3,1,rest);
 // Keep every segment on the jacket front in the same plane.
 const strap=(n,x,y,z,w,h,d)=>pair(n,x,y,z,w,h,d,worn,-.25);
 strap('anchor',4,H-2,-5,3,25-H,1);
 strap('attach',4,H-3.5,-5,3,2,2);
 strap('yoke',4,22.5,-13.5,3,1,9);
 strap('shoulder',4,22.5,-5,3,1,1);
 strap('web',4,11,-13.5,3,12,1);
 // the webbing slants out to the ribs and goes round under the arm
 strap('neck',5,9.5,-13.5,2,2,1);
 strap('slant',6,8,-13.5,2,2,1);
 strap('elbow',6.5,6.5,-13.5,2,2,1);
 strap('sideWeb',7.5,6.5,-13,1,2,9);
 strap('return',4.5,6.5,-4.5,4,2,1);
 const skyline=Array(128).fill(0);
 let layout='return '+hookUV+', {\n';
 const cache=new Map();
 for(const {n,x,y,z,w,h,d,parent,i} of parts.sort((a,b)=>b.d+b.h-a.d-a.h)){
  const W=2*(w+d),Y=h+d;
  let u=0,v=Infinity;
  const key=n.startsWith('wall')?n:n.replace(/[LR]$/,'');
  if(cache.has(key)){[u,v]=cache.get(key)}
  else {
   for(let j=0;j<=128-W;j++){let t=Math.max(...skyline.slice(j,j+W));if(t<v){v=t;u=j}}
   if(v+Y>113)throw Error('atlas full '+n+' '+(v+Y));
   skyline.fill(v+Y,u,u+W);cache.set(key,[u,v]);
   layout+='  ["'+key+'"]={'+[u,v,w,h,d,x,y,z]+'},\n';
  }
  const c=new Cube({name:n,from:[x,y,z],to:[x+w,y+h,z+d],origin:parent.origin.slice(),box_uv:true,autouv:0,inflate:i,uv_offset:[u,v]}).addTo(parent).init();
  for(const f of Object.values(c.faces))f.texture=tex.uuid;
 }
 fs.writeFileSync(dir+'src/'+k+'.lua',layout+'}\n');
 function clip(name,len){return new Animation({name,loop:name==='open'?'hold':'once',length:len,snapping:60}).add(false)}
 function key(anim,g,t,ch,x,y=0,z=0){
  anim.getBoneAnimator(g).addKeyframe({channel:ch,time:t/60,interpolation:'linear',data_points:[{x,y,z}]})
 }
 function motion(a,pts){
  for(const [t,f,b] of pts){key(a,flap,t,'rotation',-f);key(a,tongue,t,'rotation',-b)}
 }
 motion(clip('open',.75),[[0,0,0],[3,3,10],[6,9,32],[9,24,46],[12,48,42],[16,88,31],[20,132,34],[24,171,58],[27,191,94],[30,203,136],[32,205,158],[35,200,170],[38,198,166],[42,200,158],[45,200,160]]);
 motion(clip('close',.6),[[0,200,160],[3,202,156],[6,197,135],[10,175,96],[14,137,63],[18,90,44],[22,45,33],[26,14,24],[29,3,10],[31,0,0],[33,1,3],[36,0,0]]);
 const down=clip('set_down',.6);
 for(const [t,y,s] of [[0,6,1],[5,4.7,1],[9,2,1],[11,0,1],[14,0,.931],[18,0,.992],[21,0,1.024],[27,0,.992],[32,0,1.003],[36,0,1]]){
  key(down,bag,t,'position',0,y);key(down,bag,t,'scale',1+(1-s)*.4,s,1+(1-s)*.4)
 }
 Canvas.updateAll();unselectAll();Project.saved=true;
 if(p.round==='sil')return [Cube.all.length,Math.max(...skyline)];
 const doc=Codecs.project.compile({raw:true,bitmaps:true});
 // Keep the approved lamp planes, hooks and lantern tracks byte-for-byte apart from the atlas move.
 for(const e of doc.elements){
  const src=old.elements.find(q=>q.uuid===e.uuid);
  if(!src)continue;
  Object.assign(e,src);e.uv_offset[1]+=offset;
  for(const f of Object.values(e.faces))if(f.texture!=null){f.uv[1]+=offset;f.uv[3]+=offset}
 }
 doc.animations=[...doc.animations.filter(a=>['open','close','set_down'].includes(a.name)),...old.animations.filter(a=>a.name!=='open')];
 doc.name=k;doc.textures[0]={...old.textures[0],name:k+'.png',source:'data:image/png;base64,'+fs.readFileSync(dir+k+'.png').toString('base64')};
 doc.groups.find(g=>g.name==='straps').visibility=false;
 const harness=new Set(worn.children.map(c=>c.uuid));
 for(const e of doc.elements)if(harness.has(e.uuid))e.visibility=false;
 fs.writeFileSync(dir+k+'.bbmodel',JSON.stringify(doc));
 return [k,doc.elements.length,doc.animations.length,Math.max(...skyline)]
})()
