// Offline preview and icon rasterizer. Consume baked Minecraft quads from tests/Catalog.
const {PNG}=require('pngjs');
const {assets,fs}=require('./materials.cjs');
const load=path=>PNG.sync.read(fs.readFileSync(assets+'textures/'+path+'.png'));
function armor(file,keys=null){
 const data=fs.readFileSync(file),parts=[];let pos=0;
 for(let n=0;n<(keys?4*keys.length:48);n++){
  let part=[];
  while(!Number.isNaN(data.readFloatBE(pos))){
   let face=[];
   for(let i=0;i<4;i++){
    const v=Array.from({length:5},()=>{pos+=4;return data.readFloatBE(pos-4)});
    v[3]*=4;v[4]*=4;face.push(v);
   }
   part.push(face);
  }
  pos+=4;parts.push(part);
 }
 if(pos!==data.length)throw Error('bad mesh length');
 return (keys?keys.map((_,i)=>i):[5,7]).map((n,i)=>{
  let key=(keys||['plate','heavy'])[i],tex=load('models/armor/'+key+'_layer_1');
  return parts.slice(4*n,4*n+4).map(q=>q.map(face=>({face,tex})));
 });
}
function render(quads,width,height,yaw,pitch=0,cam=null,zoom=1){
 const png=new PNG({width,height});
 const Z=new Float32Array(width*height).fill(Infinity);
 const c=Math.cos(yaw),s=Math.sin(yaw),a=Math.cos(pitch),b=Math.sin(pitch);
 let left=Infinity,right=-Infinity,top=Infinity,bottom=-Infinity;
 const faces=quads.map(({face,tex})=>{
  const pts=face.map(([x,y,z,u,v])=>{
   let X=x*c-z*s,D=x*s+z*c,Y=y*a-D*b,T=y*b+D*a;
   if(cam){
    T-=cam.z;
    X=(X-cam.x)*cam.f/T+width/2;Y=(Y-cam.y)*cam.f/T+height/2;
   }
   left=Math.min(left,X);right=Math.max(right,X);top=Math.min(top,Y);bottom=Math.max(bottom,Y);
   return [X,Y,T,u,v];
  });
  return {pts,tex};
 });
 const scale=Math.min((width-2)/(right-left),(height-2)/(bottom-top))*zoom;
 for(const {pts,tex} of faces){
  if(cam&&pts.some(p=>p[2]<.05))continue;
  for(const v of pts)if(!cam){
   v[0]=(v[0]-(left+right)/2)*scale+width/2;
   v[1]=(v[1]-(top+bottom)/2)*scale+height/2;v[2]*=scale;
  }
  for(const [A,B,C] of [[pts[0],pts[1],pts[2]],[pts[0],pts[2],pts[3]]]){
   const [x,y,z]=A,dx=B[0]-x,dy=B[1]-y,dz=B[2]-z,ex=C[0]-x,ey=C[1]-y,ez=C[2]-z;
   const det=dx*ey-dy*ex;
   if(Math.abs(det)<1e-6)continue;
   const nx=(dy*ez-dz*ey)/det,ny=(dz*ex-dx*ez)/det;
   const light=cam?.98:.64+.48*Math.max(0,(1+nx*.51+ny*.75)/Math.hypot(1,nx,ny));
   const xmax=Math.min(width,Math.ceil(Math.max(x,B[0],C[0]))),ymax=Math.min(height,Math.ceil(Math.max(y,B[1],C[1])));
   for(let j=Math.max(0,Math.floor(Math.min(y,B[1],C[1])));j<ymax;j++)
   for(let i=Math.max(0,Math.floor(Math.min(x,B[0],C[0])));i<xmax;i++){
    let r=((i+.5-x)*ey-(j+.5-y)*ex)/det,t=((j+.5-y)*dx-(i+.5-x)*dy)/det,q=1-r-t;
    if(Math.min(q,r,t)<-1e-7)continue;
    let dep=z+dz*r+ez*t;
    if(cam){dep=1/(q/z+r/B[2]+t/C[2]);q*=dep/z;r*=dep/B[2];t*=dep/C[2]}
    const p=j*width+i;if(dep>=Z[p])continue;
    const sample=(k,max)=>Math.max(0,Math.min(max-1,Math.floor(A[k]*q+B[k]*r+C[k]*t)));
    let at=(sample(3,tex.width)+sample(4,tex.height)*tex.width)*4;
    if(!tex.data[at+3])continue;
    for(let k=0;k<3;k++)png.data[p*4+k]=Math.min(255,Math.round(tex.data[at+k]*light));
    png.data[p*4+3]=255;Z[p]=dep;
   }
  }
 }
 return PNG.sync.write(png);
}
if(require.main===module){
 const sets=armor(process.argv[2]);
 for(const [i,key] of ['plate','heavy'].entries()){
  for(const [k,slot] of ['helm','vest','legs','boots'].entries()){
   fs.writeFileSync(assets+'textures/item/'+key+'_'+slot+'.png',render(sets[i][k],32,32,-.46,-.22));
  }
  if(process.argv[3])fs.writeFileSync(process.argv[3]+'/'+key+'.png',render(sets[i].flat(),360,540,-.44,-.16));
 }
}
module.exports={render,armor,load};
