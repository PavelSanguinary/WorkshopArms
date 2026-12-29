const fs=require('fs'),{PNG}=require('pngjs'),{render}=require('../alpha1/render.cjs');
const keys='fur hide bone gambeson mail plate light heavy tactical assault medic engineer guard advanced marine terminator'.split(' ');
const [file,source,dest]=process.argv.slice(2);
const buf=fs.readFileSync(file);let pos=0,leaks=0,views=0,max=0;
const skin=new PNG({width:1,height:1});skin.data.set([255,0,255,255]);
function read(tex){
 const result=[];
 while(!Number.isNaN(buf.readFloatBE(pos))){
  const face=[];
  for(let i=0;i<4;i++){
   const v=Array.from({length:5},()=>{const f=buf.readFloatBE(pos);pos+=4;return f;});
   v[3]*=tex===skin?0:tex.width/256;v[4]*=tex===skin?0:tex.height/128;
   face.push(v);
  }
  result.push({face,tex});
 }
 pos+=4;return result;
}
for(const [i,key] of keys.entries()){
 const tex=PNG.sync.read(fs.readFileSync(source+'/src/main/resources/assets/workshoparms/textures/models/armor/'+key+'_layer_2.png'));
 for(let p=0;p<9;p++){
  const faces=read(tex),mock=read(skin);
  for(const [j,angle] of [-.35,2.8,1.57,-1.57].entries()){
   const png=render([...faces,...mock],170,210,angle,.06);
   const img=PNG.sync.read(png);let visible=0;
   for(let k=0;k<img.data.length;k+=4)if(img.data[k]>100&&img.data[k+2]>100&&img.data[k+1]===0&&img.data[k]===img.data[k+2])visible++;
   leaks+=visible;max=Math.max(max,visible);views++;
   if(dest&&[0,3,5,7].includes(p)&&j===0)fs.writeFileSync(dest+'/'+String(i).padStart(2,'0')+'-'+p+'.png',png);
  }
 }
}
if(pos!==buf.length)throw Error('mesh length');
console.log(views+' views; exposed reference-skin pixels '+leaks+'; maximum per image '+max);
