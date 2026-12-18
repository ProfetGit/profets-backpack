(()=>{
 const P=window.ProfetsBackpack_art, fs=require('fs');
 if (!P || Project.uuid!==P.id || Format.id!=='modded_entity') throw Error('Wrong tab');
 P.base='/home/emppu/Projects/Minecraft Datapacks/mods/ProfetsBackpack/dev/art';
 P.build=(variant)=>{
  if(!['trail','field'].includes(variant))throw Error(variant);
  P.dir=P.base+'/candidates/'+variant+'_model/';
  P.variant=variant;
  for(const node of [...Outliner.root])node.remove();
  for(const tex of [...Texture.all])tex.remove();
  Project.texture_width=64; Project.texture_height=32; Project.box_uv=true;
  const bag=new Group({name:'bag',origin:[0,0,0]}).init();
  const flap=new Group({name:'flap',origin:[0,9,-2]}).addTo(bag).init();
  const straps=new Group({name:'straps',origin:[0,9,-2]}).addTo(bag).init();
  const field=variant==='field', shapes=[];
  function box(parent,name,x,y,z,w,h,d){
   shapes.push({name,parent,from:[x,y,z],to:[x+w,y+h,z+d],w,h,d});
  }
  box(bag,'sole',-3,0,-2,6,1,4);
  box(bag,'hide',-4,1,-2,8,5,4);
  box(bag,'back',-4,6,-2,8,3,1);
  box(bag,'lip',-4,6,1,8,3,1);
  for (const k of [-1,1]){
   const tag=k<0?'L':'R', edge=k<0?-4:3;
   box(bag,'gusset'+tag,edge,6,-1,1,3,2);
   box(bag,'pouch'+tag,k<0?(field?-6:-5):4,field?1:2,-1,field?2:1,field?4:5,3);
   box(straps,'anchor'+tag,edge,9,-2,1,2,1);
   box(straps,'yoke'+tag,edge,11,-7,1,1,6);
   box(straps,'web'+tag,edge,3,-7,1,8,1);
  }
  box(bag,'pocket',-3,1,2,6,field?3:5,1);
  box(flap,'crown',-3,9,-2,6,1,5);
  box(flap,'fold',-4,field?8:7,2,8,field?1:2,1);
  box(flap,'hem',-3,field?7:6,2,6,1,1);
  if(field)box(flap,'bib',-2,4,2,4,3,1);
  box(flap,'iron',-2,field?5:4,3,4,3,1);
  box(flap,'tab',-1,field?4:3,3,2,1,1);
  box(flap,'loopL',-2,10,-1,1,1,1);
  box(flap,'loopR',1,10,-1,1,1,1);
  box(flap,'handle',-2,11,-1,4,1,1);
  const heights=Array(64).fill(0);
  let layout='return {\n';
  for(const s of shapes.sort((a,b)=>b.h+b.d-a.h-a.d)){
   const {w,h,d,name,parent,from,to}=s;
   const width=2*(w+d),height=h+d;
   let u=0,v=Infinity;
   for(let x=0;x<=64-width;x++){
    let y=Math.max(...heights.slice(x,x+width));
    if(y<v){u=x;v=y;}
   }
   if(v+height>32)throw Error('Atlas overflow');
   heights.fill(v+height,u,u+width);
   const cube=new Cube({name,from,to,origin:parent.origin.slice(),box_uv:true,autouv:0,uv_offset:[u,v]}).addTo(parent).init();
   layout+='  '+name+'={'+[u,v,w,h,d].join(',')+'},\n';
  }
  fs.writeFileSync(P.dir+'layout.lua',layout+'}\n');
  Canvas.updateAll(); unselectAll();
  return [variant,Cube.all.length,Math.max(...heights),Group.all.map(g=>g.name),Cube.all.find(c=>c.name==='hide').faces.south.uv];
 };
 P.load=()=>{
  const img=fs.readFileSync(P.dir+'leather_backpack.png');
  P.data='data:image/png;base64,'+img.toString('base64');
  P.tex=new Texture({name:'leather_backpack.png',uv_width:64,uv_height:32}).fromDataURL(P.data).add(false);
  return P.tex.uuid;
 };
 P.save=()=>{
  const t=P.tex;
  if(t.width!==64||t.height!==32)throw Error('Texture pending');
  for(const cube of Cube.all) for(const face of Object.values(cube.faces))face.texture=t.uuid;
  Canvas.updateAll();
  let doc=Codecs.project.compile({raw:true,bitmaps:true});
  if(typeof doc==='string')doc=JSON.parse(doc);
  doc.textures[0].source=P.data;
  fs.writeFileSync(P.dir+'leather_backpack.bbmodel',JSON.stringify(doc,null,2));
  Project.saved=true;
  return [doc.meta,doc.resolution,doc.elements.length,doc.textures[0].name,doc.elements.find(e=>e.name==='hide').faces];
 };
 return JSON.stringify(P.build('trail'));
})()
