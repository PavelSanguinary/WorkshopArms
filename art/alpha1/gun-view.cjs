const {fs,assets}=require('./materials.cjs');
const {load}=require('./render.cjs');
const textures={ak:load('block/ak'),reticle:load('block/reticle')};
function gun({paint=0,stock=1,feed=0,b=1,tip=0,sight=0,grip=0,rail=0,trim=1,aux=0,length=0,first=false,energy=null,modules=null}={}){
 const finish=trim?3+trim:paint;
 if(energy)textures.atlas=load('block/energy');
 const keys=modules?modules:energy?[energy]:['frame3_'+paint,!first&&'stock'+finish+stock,'mag'+feed,'barrel'+b+tip,'sight'+sight,aux!==3&&'grip'+grip,'rail'+finish+rail,aux&&'aux'+aux,trim&&'handle'+trim,!sight&&'post'+b];
 const quads=[];
 for(const [idx,key] of keys.entries()){
  if(!key)continue;
  const model=JSON.parse(fs.readFileSync(assets+(energy?'models/item/':'models/module/')+(idx&&!modules?'ak/':'')+key+'.json'));
  for(const {from:F,to:T,faces,rotation:r} of model.elements){
   for(const [side,verts] of Object.entries({north:[3,2,0,1],south:[6,7,5,4],west:[2,6,4,0],east:[7,3,1,5],up:[2,3,7,6],down:[4,5,1,0]})){
    const f=faces[side],name=model.textures[f.texture.slice(1)].split(':')[1];
    const tex=textures[name]??=load(name);
    const face=verts.map((n,i)=>{
     const v=[0,1,2].map(j=>n&(1<<j)?T[j]:F[j]);
     if(r){
      const j=('xyz'.indexOf(r.axis)+1)%3,k=(j+1)%3,a=r.angle*Math.PI/180;
      const X=v[j]-r.origin[j],Y=v[k]-r.origin[k];
      v[j]=r.origin[j]+X*Math.cos(a)-Y*Math.sin(a);
      v[k]=r.origin[k]+Y*Math.cos(a)+X*Math.sin(a);
     }
     if([3,5,6,9].includes(idx))v[0]=10+(v[0]-10)*[1,.7,1.29][length];
     if(idx===1&&trim&&!stock)v[0]=1+(v[0]-1)*.82;
     return [v[0],-v[1],v[2]-8,f.uv[i===1||i===2?2:0]*tex.width/16,f.uv[i>=2?3:1]*tex.height/16];
    });
    quads.push({face,tex,group:key});
   }
  }
 }
 return quads;
}
module.exports=gun;
