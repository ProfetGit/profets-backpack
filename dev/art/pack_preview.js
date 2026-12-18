(()=>{
 const P=window.ProfetsBackpack_art, fs=require('fs');
 if (!P || Project.uuid!==P.id) throw Error('Wrong tab');
 P.preview=(sil=false)=>{
  const scene=new THREE.Scene(), render=Preview.selected.renderer;
  const root=Project.model_3d.clone(true);
  scene.add(root);
  const group=n=>root.getObjectByName(Group.all.find(g=>g.name===n).uuid);
  let map;
  if(!sil){
   map=new THREE.Texture(P.tex.img);map.magFilter=map.minFilter=THREE.NearestFilter;
   if(THREE.SRGBColorSpace)map.colorSpace=THREE.SRGBColorSpace;map.needsUpdate=true;
  }
  const mat=sil?new THREE.MeshBasicMaterial({color:0x151515}):new THREE.MeshLambertMaterial({map});
  root.traverse(obj=>{if(obj.isMesh)obj.material=mat;else if(obj.isLine||obj.isPoints)obj.visible=false;});
  const sun=new THREE.DirectionalLight(0xffffff,0.42);
  sun.position.set(-5,9,6);scene.add(sun,new THREE.AmbientLight(0xffffff,0.71));
  scene.background=new THREE.Color(sil?0xeeeeee:0xabb6bf);
  const out=[];
  function shot(name,x,y,z,open=0,worn=false,size=16,mid=6){
   group('flap').rotation.x=-open*Math.PI/180;
   group('straps').visible=worn;
   const a=render.domElement.width/render.domElement.height;
   const cam=new THREE.OrthographicCamera(-size*a/2,size*a/2,size/2,-size/2,.01,200);
   if(x===0&&z===0)cam.up.set(0,0,-1);
   cam.position.set(x,mid+y,z);cam.lookAt(0,mid,0);
   render.render(scene,cam);
   const cv=document.createElement('canvas');cv.width=512;cv.height=512;
   const h=render.domElement.height;
   cv.getContext('2d').drawImage(render.domElement,(render.domElement.width-h)/2,0,h,h,0,0,512,512);
   fs.writeFileSync(P.dir+name+'.png',Buffer.from(cv.toDataURL().split(',')[1],'base64'));out.push(name);
  }
  try{
   if(sil){shot('sil_front',0,0,30);shot('sil_side',30,0,0);shot('sil_top',0,30,0);}
   else{
    shot('rear',0,0,30);shot('side',30,5,0);shot('placed',17,12,30);shot('worn',-19,9,32,0,true,18);
    shot('inside',6,36,22,130,false,20,7);shot('hinge',30,12,12,130,false,22,9);
    shot('harness',18,12,-30,0,true,19);
   }
  } finally {mat.dispose();if(map)map.dispose();Preview.selected.render();}
  return JSON.stringify(out);
 };
 return P.preview(true);
})()
