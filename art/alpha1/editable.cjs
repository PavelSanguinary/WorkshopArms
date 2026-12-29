// Optional glTF 2.0 snapshots. Each rigid cuboid is individually editable.
const {fs}=require('./materials.cjs');
const {PNG}=require('pngjs');
const {armor}=require('./render.cjs');
const gun=require('./gun-view.cjs');
const [mesh,out]=process.argv.slice(2);
function exportModel(name,parts){
 const doc={asset:{version:'2.0',generator:'Workshop Arms alpha.1'},scene:0,scenes:[{nodes:[]}],nodes:[],meshes:[],materials:[],textures:[],images:[],samplers:[{magFilter:9728,minFilter:9728}],accessors:[],bufferViews:[],buffers:[]};
 const buffers=[],textures=new Map();
 let offset=0;
 function append(bytes){
  const id=doc.bufferViews.push({buffer:0,byteOffset:offset,byteLength:bytes.length})-1;
  const pad=(4-bytes.length%4)%4;
  buffers.push(bytes,Buffer.alloc(pad));offset+=bytes.length+pad;
  return id;
 }
 function attribute(data,n){
  const a={bufferView:append(Buffer.from(new Float32Array(data).buffer)),componentType:5126,count:data.length/n,type:'VEC'+n};
  if(n===3){
   const axis=[0,1,2].map(k=>data.filter((_,i)=>i%3===k));
   a.min=axis.map(row=>Math.min(...row));a.max=axis.map(row=>Math.max(...row));
  }
  return doc.accessors.push(a)-1;
 }
 const indices=doc.accessors.push({bufferView:append(Buffer.from(Array.from({length:6},(_,j)=>[0,1,2,0,2,3].map(k=>k+4*j)).flat())),componentType:5121,count:36,type:'SCALAR'})-1;
 for(const [group,quads] of Object.entries(parts)){
  const children=[];
  doc.scenes[0].nodes.push(doc.nodes.push({name:group,children})-1);
  for(let q=0;q<quads.length;q+=6){
   const tex=quads[q].tex;
   if(!textures.has(tex)){
    const id=doc.images.push({mimeType:'image/png',bufferView:append(PNG.sync.write(tex))})-1;
    doc.textures.push({source:id,sampler:0});
    doc.materials.push({name:name+'_'+id,pbrMetallicRoughness:{baseColorTexture:{index:id},metallicFactor:0,roughnessFactor:.8},doubleSided:true});
    textures.set(tex,id);
   }
   const pos=[],uv=[];
   const box=quads.slice(q,q+6).map(e=>e.face.map(([x,y,z,u,v])=>[x/16,-y/16,-z/16,u/tex.width,v/tex.height]));
   const centre=[0,1,2].map(i=>box.flat().reduce((v,p)=>v+p[i]/24,0));
   for(const face of box){
    const d=[0,1,2].map(i=>face[0][i]-centre[i]),a=d.map((_,i)=>face[1][i]-face[0][i]),b=d.map((_,i)=>face[2][i]-face[0][i]);
    const dot=d.reduce((sum,v,i)=>sum+v*(a[(i+1)%3]*b[(i+2)%3]-a[(i+2)%3]*b[(i+1)%3]),0);
    if(dot<0)face.reverse();
    for(const [x,y,z,u,v] of face){pos.push(x-centre[0],y-centre[1],z-centre[2]);uv.push(u,v)}
   }
   const attributes={POSITION:attribute(pos,3),TEXCOORD_0:attribute(uv,2)};
   const id=doc.meshes.push({primitives:[{attributes,indices,material:textures.get(tex)}]})-1;
   children.push(doc.nodes.push({name:group+'_'+(q/6),mesh:id,translation:centre})-1);
  }
 }
 doc.buffers.push({byteLength:offset});
 const json=Buffer.from(JSON.stringify(doc)),pad=Buffer.alloc((4-json.length%4)%4,32);
 const word=n=>{let b=Buffer.alloc(4);b.writeUInt32LE(n);return b};
 const len=json.length+pad.length;
 fs.writeFileSync(out+'/'+name+'.glb',Buffer.concat([Buffer.from('glTF'),word(2),word(28+len+offset),word(len),Buffer.from('JSON'),json,pad,word(offset),Buffer.from('BIN\0'),...buffers]));
}
module.exports=exportModel;
if(require.main===module){
for(const [i,set] of armor(mesh).entries())exportModel(i?'Heavy':'Plate',Object.fromEntries(set.map((p,j)=>[['Helmet','Chest','Leggings','Boots'][j],p])));
for(const [name,config] of Object.entries({AK_Walnut:{},AK_Optic:{paint:2,trim:0,rail:2,grip:1,feed:1,sight:2,b:2,tip:2},AK_Drum:{paint:1,trim:3,rail:1,aux:3,feed:3,sight:1,stock:0,b:0}})){
 const groups={};
 for(const q of gun(config))(groups[q.group]??=[]).push(q);
 exportModel(name,groups);
}
}
