(async()=>{
 const p=window.ProfetsBackpackPolish2,fs=require('fs');
 if(Project.uuid!==p.uuid)throw Error('tab mismatch');
 const root=Project.model_3d.clone(true),scene=new THREE.Scene(),renderer=Preview.selected.renderer;
 const tex=Texture.all[0],img=new Image();
 const tier=p.name.split('_')[0],src=p.name.endsWith('lantern')?'lantern2':'orn4';
 const file=p.round==='sil'?'../designs/final/'+tier+'_lantern':p.name;
 img.src=JSON.parse(fs.readFileSync(p.base+file+'.bbmodel','utf8')).textures[0].source;await img.decode();
 const map=new THREE.Texture(img);map.magFilter=map.minFilter=THREE.NearestFilter;map.generateMipmaps=false;map.needsUpdate=true;
 const mat=new THREE.MeshLambertMaterial({map,alphaTest:.5}),sil=new THREE.MeshBasicMaterial({color:0x000000});
 const bone=n=>root.getObjectByName(Group.all.find(g=>g.name===n).uuid);
 const straps=bone('straps');
 function show(n,v){bone(n).traverse(c=>{if(c.isMesh||c.isGroup||c===bone(n))c.visible=v})}
 const dummy=new THREE.Mesh(new THREE.BoxGeometry(16,24,8),new THREE.MeshLambertMaterial({color:0x358a8a}));
 dummy.position.set(0,11,-8.6);
 const jacket=new THREE.Group();jacket.add(dummy);
 for(const s of [-1,1]){const arm=new THREE.Mesh(new THREE.BoxGeometry(8,24,8),new THREE.MeshLambertMaterial({color:0xb07a5c}));arm.position.set(12*s,11,-8.6);jacket.add(arm)}scene.add(jacket);jacket.scale.setScalar(.5);
 root.scale.setScalar(.5);scene.add(root);
 const sun=new THREE.DirectionalLight(0xfff9ed,.58);sun.position.set(-5,9,7);scene.add(sun,new THREE.AmbientLight(0xf6faff,.73));
 const sky=new THREE.DirectionalLight(0xf4f8ff,.31);sky.position.set(6,5,-6);scene.add(sky);
 const dst=p.base+'rounds/'+p.round+'/'+p.name+'_';
 function shot(n,x,y,z,black=false){
   root.traverse(o=>{if(o.isMesh)o.material=black?sil:mat;else if(o.isLine||o.isPoints)o.visible=false});
   if(!straps) throw Error('missing straps');
   let worn=n.startsWith('wear'),lamp=n==='lamp',opened=n.startsWith('open');
   show('straps',worn);show('straps_rest',!worn);show('hook',lamp);show('lantern',lamp);jacket.visible=worn;
   const at=/^openAt(\d+)/.exec(n),deg=at?+at[1]:200;
   bone('flap').rotation.x=opened?-deg*Math.PI/180:0;
   bone('tongue').rotation.x=opened?-(at?40:160)*Math.PI/180:0;
   scene.background=new THREE.Color(black?0xeeeeee:0xd9e1e3);
   let h=lamp?20:opened?17.5:worn?17:14.5,cx=lamp?-1.75:0,cy=opened?4.6:5.5,cz=opened?-1.7:worn?-1.3:0.6;
   if(p.round==='motion'){
    h=20.5;cy=7.6;cz=-1;
    const group=n=>Group.all.find(g=>g.name===n);
    for(const n of ['bag','flap','tongue']){
     const src=group(n).mesh,obj=bone(n);
     obj.position.copy(src.position);obj.quaternion.copy(src.quaternion);obj.scale.copy(src.scale);
    }
   }
   let r=renderer.domElement.width/renderer.domElement.height;
   const cam=new THREE.OrthographicCamera(-h*r/2,h*r/2,h/2,-h/2,.01,200);
   if(x===0&&z===0)cam.up.set(0,0,-1);
   cam.position.set(x+cx,y+cy,z+cz);cam.lookAt(cx,cy,cz);
   renderer.render(scene,cam);
   const cv=document.createElement('canvas'),len=n==='small'?32:480;cv.width=cv.height=len;
   const d=renderer.domElement,H=Math.min(d.width,d.height),ctx=cv.getContext('2d');ctx.imageSmoothingEnabled=false;
   ctx.drawImage(d,(d.width-H)/2,(d.height-H)/2,H,H,0,0,len,len);
   fs.writeFileSync(dst+(black?'sil_':'')+n+'.png',Buffer.from(cv.toDataURL().split(',')[1],'base64'));
 }
 try{
  if(p.round==='motion'){
    let report=[];
    for(const [clip,frames] of Object.entries({open:[0,6,12,16,20,24,27,30,32,35,45],close:[0,10,18,26,36],set_down:[0,11,14,21,36]})){
     Animation.all.find(a=>a.name===clip).select();
     for(const frame of frames){
      Timeline.setTime(frame/60);Animator.preview();
      const mesh=n=>Group.all.find(g=>g.name===n).mesh;
      const angles=['flap','tongue'].map(n=>Math.round(mesh(n).rotation.x*180/Math.PI*100)/100);
      report.push([clip,frame,...angles,mesh('bag').position.y,mesh('bag').scale.y]);
      shot(clip+frame,40,0,0);
     }
    }
    fs.writeFileSync(dst+'keys.json',JSON.stringify(report));return report;
  } else if(p.round==='sil'){shot('front',0,0,40,true);shot('side',40,0,0,true);shot('top',0,40,0,true)}
  else {
   shot('front',0,0,40);shot('side',40,0,0);shot('back',0,0,-40);shot('angle',23,16,40);shot('top',0,40,0);
   shot('open',22,34,32);shot('openRear',-20,28,-35);shot('openSide',40,0,0);
   for(const a of [60,90,120,150]){shot('openAt'+a,22,20,32);shot('openAt'+a+'b',-20,20,-35)}
   shot('wearFront',0,0,-40);shot('wear',-19,9,-38);shot('wearSide',40,0,0);shot('lamp',-20,11,40);shot('small',0,0,40)
  }
  
 } finally {map.dispose();mat.dispose();sil.dispose();Preview.selected.render()}
 return p.name
})()
