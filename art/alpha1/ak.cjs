// Model coordinates +X muzzle, +Y up. Preserve stock pivot, magazine well and sight axes.
const {pixelMap,fs,assets}=require('./materials.cjs');
const path=assets+'models/module/';
fs.mkdirSync(path+'ak',{recursive:true});
const atlas=pixelMap(256,256);
const materials=['black','iron','steel','sand','olive','frost','wood','amber','red','black/rib','iron/mesh','iron/stud','black/vent','iron/rib','silver','black/mask'];
for(const [i,m] of materials.entries())atlas.face((i%4)*64,(i>>2)*64,64,64,m);
atlas.save('block/ak');
let elements=[];
const round=x=>Math.round(x*10000)/10000;
function add(m,x,y,w,h,d,z=8,angle=0,axis='z'){
 const el={from:[x,y,z-d/2].map(round),to:[x+w,y+h,z+d/2].map(round),faces:{}};
 if(angle)el.rotation={origin:[x+w/2,y+h/2,z].map(round),axis,angle};
 paint(el,m);elements.push(el);
}
function paint(el,m){
 const i=materials.indexOf(m);
 if(i<0)throw Error(m);
 const [w,h,d]=el.to.map((n,j)=>n-el.from[j]);
 for(const [face,W,H] of [['north',w,h],['south',w,h],['east',d,h],['west',d,h],['up',w,d],['down',w,d]]){
  const u=(i%4)*4,v=(i>>2)*4;
  const end=n=>Math.max(2,Math.min(64,Math.round(n*8)))/16;
  el.faces[face]={texture:'#ak',uv:[u,v,u+end(W),v+end(H)]};
 }
}
function save(key){
 const textures={ak:'workshoparms:block/ak',particle:'workshoparms:block/ak'};
 if(elements.some(e=>e.faces.up.texture==='#reticle'))textures.reticle='workshoparms:block/reticle';
 const file=key.startsWith('frame')?key:'ak/'+key;
 fs.writeFileSync(path+file+'.json','{"textures":'+JSON.stringify(textures)+',"elements":[\n'+elements.map(e=>JSON.stringify(e)).join(',\n')+']}\n');
 elements=[];
}
const finishes=['iron','sand','olive','frost','wood','steel','black'];
for(let n=0;n<4;n++){
 const m=finishes[n];
 add(m,-.51,7.77,10.73,2.61,2.39);
 add('black',-.32,10.29,10.27,.43,2.13);
 add(m,.12,10.69,8.55,.52,1.66);
 add('iron',8.58,10.59,1.64,.87,1.86);
 add('black',-.6,7.68,.84,2.95,2.52);
 add('iron',6.87,6.36,3.13,1.53,2.26);
 add('black',1.48,2.28,2.04,5.85,1.83,8,-22.5);
 add('iron',.56,2.12,2.12,.47,1.95,8,-22.5);
 add('black',3.25,5.64,3.6,.33,.66);
 add('black',6.5,5.7,.39,2.19,.68);
 add('steel',4.49,6.45,.35,1.51,.39,8,22.5);
 for(const s of [-1,1]){
  add('black',3.67,9.44,5.08,.84,.16,8+s*1.2);
  add('iron',5.25,9.59,3.62,.51,.15,8+s*1.27);
  add('black',7.11,8.01,1.98,.56,.14,8+s*1.21);
  for(const [x,y] of [[.52,8.47],[1.27,9.64],[3.06,8.24],[6.23,8.4],[9.47,8.86]]){
   add('black',x,y,.43,.43,.16,8+s*1.23);
   add('steel',x+.09,y+.1,.25,.23,.11,8+s*1.34);
  }
 }
 add('iron',1.86,8.94,3.71,.4,.25,6.58);
 add('amber',2.18,9.5,.43,.22,.16,6.74);
 add('steel',6.45,9.47,.61,.64,1.08,9.67);
 save('frame3_'+n);
}
for(const [i,m] of finishes.entries()){
 for(let s=0;s<2;s++){
  add('black',-.98,8.04,1.36,2.39,2.19);
  add('iron',-7.43,8.47,6.61,1.38,1.55);
  if(!s){
   add(m,-7.54,8.16,4.37,2.24,2.09);
   add(m,-7.84,6.92,7.4,.79,1.61,8,22.5);
   add('black',-7.86,5.11,.76,4.75,1.78);
  }else{
   add(m,-7.96,5.83,4.32,4.38,2.37);
   add(m,-5.11,7.51,4.11,2.66,2.1);
   add(m,-7.78,6.45,6.57,1.29,2.14,8,22.5);
   add('black',-7.86,5.05,.68,3.9,2.08);
  }
  if(i===5)for(let x=-3.26;x<-.99;x+=.65)add('black',x,8.39,.21,1.56,1.79);
  if(i===6)add('iron/rib',-7.24,9.54,3.89,1.13,2.22);
  add('black/rib',-8.45,4.54,.76,5.62,2.49);
  add('iron',-8.15,5.36,.52,4.35,2.54);
  save('stock'+i+s);
 }
 for(let r=0;r<3;r++){
  const L=[4.21,5.39,6.11][r];
  add(m,10.02,7.41,L,1.93,2.48);
  add('black',10.17,9.31,L-.28,.38,1.88);
  add(m,10.19,9.63,L-.32,1.1,2.08);
  add('iron',10,7.3,.38,3.66,2.57);
  add('iron',9.81+L,7.29,.47,3.52,2.55);
  add('black',10.28,7.05,L-.46,.41,1.83);
  if(r===2)add('iron',10.43,10.71,L-.9,.38,1.45);
  for(const sign of [-1,1]){
   for(let j=0;j<r+3;j++)add('black/mask',10.71+j,9.85,.59,.49,.14,8+sign*1.05);
   if(r===0)add('black',10.82,8.15,2.64,.39,.09,8+sign*1.25);
   if(r===1)for(let j=0;j<6;j++)add('iron',10.76+j*.68,7.73,.25,1.3,.24,8+sign*1.23);
   if(r===2)add('black/rib',10.73,7.84,4.65,1.08,.32,8+sign*1.24);
  }
  save('rail'+i+r);
 }
}
for(let f=0;f<4;f++){
 add('black',6.91,4.94,2.92,1.61,1.96);
 if(f===3){
  for(let [size,depth,m] of [[5.2,4.12,'iron'],[4.43,4.29,'black'],[3.71,4.43,'iron/rib'],[1.61,4.57,'steel'],[1,4.67,'black']]){
   for(let j=-1;j<=1;j++){
    const w=j===0?size:size*.68,h=j===0?size*.62:size*.215;
    add(m,8.49-w/2,2.5-h/2+j*size*.39,w,h,depth+j*.012);
   }
  }
 }else{
  const steps=[3,4,2][f];
  for(let i=0;i<steps;i++){
   const x=6.86+(i>0?.26+.69*(i-1):0),y=4.58-1.49*i,angle=i===0?0:22.5;
   add('iron',x,y,3,2.01,2.01+i*.018,8,angle);
   for(let j=-1;j<=1;j++){
    const dx=j*.8;
    add('black',x+1.34+dx,y+.1+dx*(i===0?0:.414),.32,1.81,2.19+i*.014+j*.004,8,angle);
   }
   if(i===steps-1)add('black',x+.28,y-.07,3.27,.47,2.34,8,angle);
  }
 }
 save('mag'+f);
}
for(let b=0;b<3;b++)for(let t=0;t<3;t++){
 const end=17+3*b;
 add('black',10,8.73,end-10,1.14,1.14);
 // Keep a support surface above Rig.frontX even on the short handguard.
 if(b>0)add('black/rib',13.86,7.62,b*1.14,1.26,1.73);
 add('iron',10,10.19,end-12.12,.61,.76);
 add('iron',end-2.9,9.62,2.21,.66,.92,8,-22.5);
 add('iron',end-1.48,8.42,1.48,1.92,1.5);
 add('steel',end-.73,8.47,.42,1.63,1.7);
 const L=[1.37,2.66,5.31][t],D=[1.32,1.77,2.17][t];
 add(t===2?'black':'iron',end,9.3-D/2,L-.07,D,D);
 add('black/mask',end-.09,8.86,.09,.88,.88);
 add('black/mask',end+L-.08,8.85,.08,.9,.9);
 if(t===1)for(let i=0;i<3;i++)add('black/mask',end+.46+i*.64,8.91,.39,.78,1.83);
 if(t===2)for(const x of [.23,.71,4.53])add('iron',end+x,8.16,.27,2.28,2.28);
 save('barrel'+b+t);
}
// Reuse WA mounting points, sight openings, reticle planes and support hand placement.
for(const [prefix,first,last] of [['sight',0,3],['grip',0,2],['aux',1,3]]){
 for(let i=first;i<=last;i++){
  const key=prefix+i;
  elements=JSON.parse(fs.readFileSync(path+key+'.json')).elements;
  for(const e of elements){
   const m=e.faces.up.texture;
   if(m!=='#reticle')paint(e,({'#steel':'steel','#rubber':'black/rib','#anod':'iron'})[m]||'black');
  }
  if(prefix==='sight'&&i){
   add('black',2,11.26,6,.32,2.46);
   for(const sign of [-1,1]){
    add('steel',3.12,11.21,.5,.42,.28,8+sign*1.26);
    add('amber',6.56,11.27,.72,.23,.25,8+sign*1.25);
   }
  }
  if(key==='sight0')elements=elements.slice(0,3);
  if(key==='sight2')add('black',4.19,11.49,1.44,1.64,1.8);
  if(key==='aux1')add('iron/rib',10.32,8.23,2.81,1.41,.45,10.39);
  if(key==='aux3')add('amber',15.1,5.25,.33,2.22,2.32);
  if(key==='grip1')add('iron',11.16,3.05,2.04,.47,1.93);
  save(key);
 }
}
for(let i=1;i<=3;i++){
 add(finishes[i+3],1.49,2.42,2.07,5.14,2.05,8,-22.5);
 if(i!==1)for(let j=0;j<4;j++)add(i===2?'black':'iron',1.01+j*.42,3+j,2.08,.35,2.17,8,-22.5);
 save('handle'+i);
}

for(let b=0;b<3;b++){
 const x=15.76+3*b;
 add('iron',x,10.16,.67,1.48,1.27);
 add('iron',x-.6,10.08,.53,1.69,.72,8,-45);
 add('black',x,11.52,.63,.98,.2);
 add('amber',x-.03,12.25,.31,.25,.21);
 for(const side of [-1,1])add('black',x,11.44,.54,1.43,.18,8+side*.61);
 save('post'+b);
}
