const {PNG}=require('pngjs'),fs=require('fs'),{render}=require('./alpha1/render.cjs');
const root=__dirname+'/../src/main/resources/assets/workshoparms/textures/';
const ids='fur hide bone gambeson mail plate light heavy tactical assault medic engineer'.split(' ');
const schemes=[
'916547 edcd93 443328 63432d b69467','905235 d49b55 382e2a 603d2f b17e4c','c5b692 e9d5a4 483830 674435 a07a52','963e37 dcb275 352736 702e32 ba7143','788897 caa358 26303f 314663 b7cad2','879eb6 e0ac55 2b3742 634355 bbcfde','586944 a9bc5f 253226 374533 90a06a','40574d f89335 18232b 283530 788e72','354e62 45bbcf 16232e 273542 718697','64404a f07243 211f29 382e38 97705b','d6dbcc ce3945 1a3034 275657 8eada9','be7638 ffcc56 28252b 514135 89939c'];
function paint(p,x,y,col,t){
 const rgb=[...Buffer.from(col,'hex')].map(v=>Math.min(255,Math.round(v*[.68,.84,1,1.14][t])));
 p.data.set([...rgb,255],4*(y*256+x));
}
const mesh=fs.readFileSync(process.argv[2]);let offset=0;
for(const [i,key] of ids.entries()){
 const png=new PNG({width:256,height:128}),pal=schemes[i].split(' ').concat('64e6de');
 if(i===5||i===7){
 const java=fs.readFileSync(__dirname+'/../src/main/java/workshop/AlphaArmor.java','utf8').split('if(set=='+i+')')[1].split('if(set==')[0];
 const hues={steel:'8296ad',silver:'b4c8dc',gold:'d4a458',wine:'852a3b',mail:'425569',black:'18232b',green:'40574d',sage:'72896b',cloth:'34473f',amber:'f5a436',glass:'47d9de',iron:'465563',leather:'75482d'};
 for(const line of java.split('\n')){
 const m=line.match(/"([a-z]+)\d+",(\d+),(\d+),/);if(!m)continue;
 const [w,h,d]=[...line.matchAll(/([\d.]+)f/g)].slice(-3).map(x=>Math.ceil(+x[1]));
 for(const [u,v,W,H] of [[d,0,w,d],[d+w,0,w,d],[0,d,d,h],[d,d,w,h],[d+w,d,d,h],[2*d+w,d,w,h]])
 for(let y=0;y<H;y++)for(let x=0;x<W;x++){
 let t=H>=3&&y===0?3:H>=3&&y===H-1?1:2;
 if(m[1]==='mail')t=(x+(y>>1))%3===0?1:2;
 if(m[1]==='black'&&H>3&&y>0&&y<H-1)t=1;
 paint(png,+m[2]+u+x,+m[3]+v+y,hues[m[1]],t);
 }
 }
 }else{
 for(const [mat,col] of pal.entries())for(let y=0;y<54;y++)for(let x=0;x<48;x++){
 let t=2,yy=y%26;
 if(mat===0){
 if(i===0)t=yy%6===(x>>1)%3?1:2;
 if(i===1)t=yy===5||yy===11?1:2;
 if(i===2)t=x%6===0?1:2;
 if(i===3)t=(x+yy)%7===0||(x-yy)%7===0?1:2;
 if(i===4)t=yy%3===1&&(x+Math.floor(yy/3))%3!==0?1:2;
 if(i===6)t=(Math.floor(x/3)+Math.floor(yy/2)*2)%5===1?1:2;
 if(i>=8)t=yy===4?3:yy===10?1:2;
 }else if(mat===3)t=yy===5||yy===9?1:2;
 else if(mat===2||mat===4)t=yy===3?3:yy===6?1:2;
 paint(png,(mat%5)*48+x,Math.floor(mat/5)*64+y,col,t);
 }}
 for(const [u,v,w,h,d] of [[192,110,9,3,5],[220,100,5,13,5]])
 for(let x=0;x<2*w+2*d;x++)for(let y=0;y<d+h;y++)
 paint(png,u+x,v+y,pal[3],y===d+h-1?1:y===d&&w===9?3:2);
 for(let l=1;l<=2;l++)fs.writeFileSync(root+'models/armor/'+key+'_layer_'+l+'.png',PNG.sync.write(png));
 let all=[];
 for(const slot of ['helm','vest','legs','boots']){
 let q=[];
 while(!Number.isNaN(mesh.readFloatBE(offset))){
 const face=Array.from({length:4},()=>Array.from({length:5},()=>{offset+=4;return mesh.readFloatBE(offset-4)}));
 const us=face.map(v=>v[3]),vs=face.map(v=>v[4]);
 for(let y=Math.min(...vs);y<Math.max(...vs);y++)for(let x=Math.min(...us);x<Math.max(...us);x++)
 if(!png.data[(y*256+x)*4+3])throw Error(key+' '+x+' '+y);
 q.push({face,tex:png});
 }
 offset+=4;all.push(...q);fs.writeFileSync(root+'item/'+key+'_'+slot+'.png',render(q,32,32,-.43,.15));
 }
 fs.writeFileSync(process.argv[3]+'/'+String(i).padStart(2,'0')+'.png',render(all,230,330,-.42,.12));
}
if(offset!==mesh.length)throw Error('extra data');
