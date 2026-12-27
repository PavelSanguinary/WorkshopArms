const {assets,fs}=require('../alpha1/materials.cjs');
const ids=['spectrum','phoenix','resonance','railgun','energy_mg','plasma_shotgun','emp'];
const path=assets+'models/';
fs.mkdirSync(path+'module/tech',{recursive:true});
let elements=[];
const textures={atlas:'workshoparms:block/energy',particle:'workshoparms:block/energy'};
function box(m,x,y,w,h,d,z=8){
 const u=m%4*4,v=(m>>2)*4,faces={};
 for(const side of ['north','south','east','west','up','down']){
  const W=['east','west'].includes(side)?d:w,H=['up','down'].includes(side)?d:h;
  const size=n=>Math.min(4,Math.max(.25,Math.round(8*n)/16));
  faces[side]={texture:'#atlas',uv:[u,v,u+size(W),v+size(H)]};
 }
 const round=a=>a.map(v=>+v.toFixed(3));
 elements.push({from:round([x,y,z-d/2]),to:round([x+w,y+h,z+d/2]),faces});
}
function save(key,part){
 fs.writeFileSync(path+'module/tech/'+key+'.json',JSON.stringify({textures,elements})+'\n');
 if(part)fs.writeFileSync(path+'item/'+part+'.json',JSON.stringify({parent:'workshoparms:module/tech/'+key,display:{gui:{rotation:[20,-30,20],translation:[key.startsWith('cell')?0:2,1,0],scale:[1,1,1]}}})+'\n');
 elements=[];
}
for(let n=0;n<2;n++){
 box(0,7,3-n*2,3.1,4.9+n*2,2.25);
 box(11,6.85,2.94-n*2,3.4,.62,2.55);
 for(let j=0;j<3+2*n;j++)box(4,7.5,4-n*2+j*.72,2,.39,2.34);
 save('cell'+n,'cell'+n);
}
for(const [i,id] of ids.entries()){
 fs.copyFileSync(path+'item/gun000.json',path+'item/'+id+'.json');
 const shell=[2,5,3,11,1,6,2][i],edge=[3,6,2,5,11,5,1][i],light=[4,7,4,4,7,7,4][i];
 box(0,-.25,7.56,10.51,3.55,2.86);
 box(shell,.16,7.98,9.8,2.96,3.2);
 box(edge,6.78,7.21,3.47,3.84,3.39);
 box(0,1.49,2.35,2.11,5.56,1.91);
 box(9,1.31,2.16,2.45,1.54,2.15);
 box(1,3.48,5.63,3.28,.43,.72);
 box(1,6.26,5.74,.5,2.13,.66);
 box(11,4.61,6.58,.46,1.43,.41);
 for(let s of [-1,1]){
  box(8,.71,8.51,3.13,1.84,.22,8+s*1.65);
  box(edge,4.21,8.31,2.23,2.15,.26,8+s*1.69);
  for(let j=0;j<3;j++)box(light,4.54+.54*j,8.64,.29,1.32,.22,8+s*1.86);
  if(i===4||i===1)box(10,6.99,7.65,3.12,2.91,1.12,8+s*1.83);
  if(i===6||i===2)box(light,7.34,8.44,2.46,.71,.22,8+s*1.73);
 }
 save(id,'core_'+id);
 for(let n=0;n<2;n++){
  const x=15.2+n*3;
  box(1,10,8.49,x-9.57,1.61,1.67);
  box(edge,14.28,8.13,x-13.96,2.39,2.45);
  if(i===0){
   box(0,x,8.57,4.34,1.47,1.51);
   box(shell,x+.41,8.22,2.13,2.16,2.23);
   box(3,x+3.68,8.12,1.21,2.39,2.32);
   box(4,x+4.81,8.75,.23,1.08,1.1);
  }else if(i===1||i===6){
   box(light,x,7.99,5.1,2.63,2.71);
   for(let j=0;j<4;j++)box(i===6?3:5,x+.2+j*1.22,7.38,.6,3.84,3.88);
   box(shell,x+4.55,7.25,1.31,4.08,4.16);
   box(edge,x+5.61,7.53,.62,3.56,3.64);
   box(light,x+6.16,8.32,.18,1.99,2.06);
   if(i===6)for(let s of [-1,1])box(2,x+1,8.74,6.25,1.12,.87,8+s*2.05);
  }else if(i===2){
   for(let j=0;j<4;j++){
    let h=2.22+j*.98;
    box(j%2?3:1,x+.86*j,9.3-h/2,1,h,h);
   }
   box(0,x+3.53,7.19,.27,4.22,4.22);
   box(4,x+3.76,8.13,.24,2.34,2.34);
  }else if(i===3){
   box(4,x,8.98,7.44,.64,.68);
   for(let s of [-1,1]){
    box(5,x,8.12,8.2,2.36,.76,8+s*1.02);
    box(11,x+.41,8.55,7.34,1.5,.34,8+s*1.46);
   }
   for(let j=0;j<3;j++)box(1,x+.58+j*2,7.91,.51,2.78,3.44);
  }else{
   box(edge,x,7.84,1.42,2.92,3.94);
   for(let s of [-1,1])for(let t of i===4?[-1,1]:[0]){
    const y=9.3+t*.85,z=8+s*.94,l=i===4?6.43:3.93;
    box(1,x+.67,y-.7,l,1.4,1.48,z);
    box(0,x+l-.54,y-.79,1.31,1.58,1.59,z);
    box(7,x+l+.75,y-.44,.13,.88,.88,z);
   }
   if(i===4)box(9,x+2.61,7.31,1.28,3.98,4.05);
  }
  save(id+n,i===0?'emitter'+n:null);
 }
}
