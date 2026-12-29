// Static vanilla item meshes, +X is the bore axis.
const {assets,fs,pixelMap}=require('../alpha1/materials.cjs');
const tiles=['black','iron','ivory','teal','ice','basalt','copper','glass','black/mesh','iron/rib','black/vent','steel'];
const tex=pixelMap(256,256);
tiles.forEach((m,i)=>tex.face(i%4*64,(i>>2)*64,64,64,m));
tex.save('block/energy');
for(const plasma of [false,true]){
 const id=plasma?'phoenix':'spectrum',elements=[];
 const shell=plasma?'basalt':'ivory',edge=plasma?'copper':'teal',cell=plasma?'glass':'ice';
 function box(m,x,y,w,h,d,z=8){
  const i=tiles.indexOf(m),u=(i%4)*4,v=(i>>2)*4,faces={};
  for(const side of ['north','south','east','west','up','down']){
   const W=['east','west'].includes(side)?d:w,H=['up','down'].includes(side)?d:h;
   const size=n=>Math.min(4,Math.max(.25,Math.round(8*n)/16));
   faces[side]={texture:'#atlas',uv:[u,v,u+size(W),v+size(H)]};
  }
  const round=a=>a.map(v=>+v.toFixed(3));
  elements.push({from:round([x,y,z-d/2]),to:round([x+w,y+h,z+d/2]),faces});
 }
 box('black',-6.2,5.08,1,5.91,2.41);
 box(shell,-5.6,8.03,6.31,2.53,2.17);
 box(edge,-5.15,7.56,4.61,.67,1.96);
 box('iron',-.78,7.34,11.46,3.58,2.86);
 box(shell,.05,7.61,7.61,3.59,3.13);
 box('black',1.14,2.48,2.12,5.39,1.87);
 box('iron/rib',.92,2.18,2.56,1.29,2.11);
 box('black',3,5.57,3.52,.4,.8);
 box('black',6.18,5.57,.48,2.27,.87);
 box('steel',4.51,6.42,.4,1.28,.32);
 box('black',1.54,11.14,5.98,.56,2.12);
 for(const s of [-1,1]){
  box('black/mesh',.61,8.18,3.14,2.09,.29,8+1.57*s);
  box(edge,4.19,8.26,2.91,1.92,.36,8+1.56*s);
  for(let i=0;i<3;i++)box(cell,4.53+i*.79,8.71,.42,.98,.18,8+1.78*s);
 }
 if(plasma){
  box('iron',-4.74,5.12,3.09,2.64,1.66);
  box('basalt',-5.31,5.29,5.34,1.21,2.14);
  box('black',7,5.99,5.99,6.63,4.79);
  box('copper',7.33,5.76,1.18,7.12,5.15);
  box('basalt',8.51,6.37,4.88,5.94,5.47);
  box('black/vent',8.97,6.99,3.79,4.51,5.62);
  box('glass',12.81,7.12,6.07,4.31,4.35);
  for(let i=0;i<4;i++)box('iron',13.06+1.61*i,6.61,.79,5.33,5.23);
  box('basalt',18.69,6.16,3.21,6.33,5.91);
  box('copper',20.56,6.03,.85,6.61,6.22);
  box('iron',21.8,7.18,1.44,4.33,4.37);
  box('black',23.19,7.69,.18,3.29,3.57);
  box('glass',23.34,8.11,.18,2.49,2.57);
  box('iron/rib',11.84,4.84,5.41,1.56,3.04);
  box('black',13.67,5.84,2.04,1.32,2.47);
  for(const s of [-1,1]){
   box('basalt',8.56,8.49,10.57,1.49,1.14,8+s*2.62);
   box('copper',9.42,8.98,8.87,.5,.37,8+s*3.17);
   box('black',2.64,11.53,1.18,2.43,.51,8+s*1.51);
  }
  box('iron',2.56,13.83,1.39,.49,3.67);
 }else{
  box('black',7.44,4.67,2.89,3.21,2.52);
  box('teal',7.25,4.03,3.21,1.31,2.85);
  box('ice',7.96,5.24,1.71,1.81,2.58);
  box('teal',7.63,7.15,2.58,4.17,3.24);
  box('black',10,7.43,8.21,3.52,2.61);
  box('ivory',10.32,7.28,7.78,3.86,2.79);
  box('teal',10.94,6.59,5.47,.97,2.26);
  box('iron',17.94,8.51,6.17,1.44,1.51);
  box('black',22.21,7.81,1.42,2.79,2.64);
  box('teal',23.42,7.92,1.36,2.61,2.48);
  box('ice',24.61,8.52,.28,1.39,1.47);
  for(const s of [-1,1]){
   box('black',10.76,8.4,6.94,1.59,.22,8+s*1.43);
   box('ice',11.14,8.87,6.22,.59,.13,8+s*1.56);
   for(let i=0;i<3;i++)box('teal',11.87+i*1.99,8.13,.37,2.17,.37,8+s*1.59);
  }
  box('iron',2.36,11.36,3.74,.91,1.72);
  box('teal',1.59,12.07,6.18,1.95,2.02);
  for(const x of [.93,6.82])box('black',x,11.75,1.67,2.57,2.63);
  for(const x of [.84,8.44])box('ice',x,12.38,.14,1.41,1.54);
 }
 const display=JSON.parse(fs.readFileSync(assets+'models/item/rpg.json')).display;
 display.gui.scale=[.465,.465,.465];
 const textures={atlas:'workshoparms:block/energy',particle:'workshoparms:block/energy'};
 fs.writeFileSync(assets+'models/item/'+id+'.json',JSON.stringify({textures,display,elements})+'\n');
}
