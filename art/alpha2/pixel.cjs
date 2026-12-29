// Paint the integer UV nets used by TechArmor, including mirrored parts.
const {PNG}=require('pngjs'),{assets,fs}=require('../alpha1/materials.cjs');
const root=assets+'textures/',source=fs.readFileSync(assets+'../../../java/workshop/TechArmor.java','utf8');
const colors={
 olive:'34432c 52663f 718352 94a774',sand:'786441 b39a62 d6be81 f1da9e',
 leather:'33261d 523e2d 75583d 967757',cloth:'222a23 343e31 44513c 59654c',
 black:'101620 1b2531 293644 3e4c57',iron:'28323c 435160 627280 85939f',
 ivory:'778c9a a4b6bf d4dfe0 eff5f1',teal:'104255 176579 278b98 58bac0',
 ice:'075580 0bafdc 58edff cdfaff',red:'7c1921 c43325 ff5430 ffac62',
 cobalt:'192e50 24487a 3264a1 5389c4',bone:'796a49 ab976a dcc896 f9ebc5',
 basalt:'1a252e 2b3b44 41545b 62747a',copper:'673c28 995632 c77d45 e7a965',
 glass:'963715 e96a13 ffb629 fff19b'};
const originals=['t2_combat_wood_layer_1','t3_exo_layer_1','powerarmor','powerarmor_mk2_darkgrey'];
for(const [i,key] of ['guard','advanced','marine','terminator'].entries()){
 const atlas=new PNG({width:256,height:128}),used=new Map(), mats=new Set();
 const ref=PNG.sync.read(fs.readFileSync(root+'techguns/armor/'+originals[i]+'.png'));
 // Convert original shell highlights to a small, suit-specific tonal ramp.
 const samples=[];
 for(let j=0;j<ref.data.length;j+=4)if(ref.data[j+3]>200)samples.push([...ref.data.slice(j,j+3)]);
 samples.sort((a,b)=>a[1]-b[1]);
 const shell=['olive','ivory','cobalt','basalt'][i];
 const palette=Object.fromEntries(Object.entries(colors).map(([name,ramp])=>[name,ramp.split(' ').map((hex,k)=>{
 const refTone=samples[Math.floor(samples.length*[.18,.42,.68,.91][k])];
 return [...Buffer.from(hex,'hex')].map((v,c)=>name===shell?Math.round(v*.84+refTone[c]*.16):v);
 })]));
 const section=source.split('if(set=='+(12+i)+')')[1].split('if(set==')[0];
 let count=0;
 for(const line of section.split('\n')){
 const hit=line.match(/box\(root.getChild\("([^"]+)"\),"([a-z]+)(\d+)",(\d+),(\d+),/);if(!hit)continue;
 let [,bone,mat,id,u,v]=hit;u=+u;v=+v;id=+id;
 const [w,h,d]=[...line.matchAll(/([\d.]+)f/g)].slice(-3).map(m=>Math.ceil(+m[1]));
 if(i===2&&mat==='ivory')mat='bone';
 const sig=[mat,w,h,d].join('/'),addr=u+v*256;
 if(used.has(addr)){if(used.get(addr)!==sig)throw Error('shared UV mismatch '+sig);continue}
 used.set(addr,sig);mats.add(mat);
 const faces=[[d,0,w,d],[d+w,0,w,d],[0,d,d,h],[d,d,w,h],[d+w,d,d,h],[2*d+w,d,w,h]];
 for(const [side,[dx,dy,W,H]] of faces.entries()){
 count++;
 const lamp=['ice','glass','red'].includes(mat),soft=['leather','cloth','black'].includes(mat);
 for(let y=0;y<H;y++)for(let x=0;x<W;x++){
 const X=u+dx+x,Y=v+dy+y,j=(Y*256+X)*4;
 if(X>=256||Y>=128||atlas.data[j+3])throw Error('UV overlap or overflow '+[key,X,Y]);
 let t=side===1?1:2;
 const large=W>=4&&H>=4;
 if(side>=2&&H>=3&&y===H-1)t=1;
 if(side>=2&&large&&!soft&&y===0)t=3;
 if(large&&side===1)t=1;
 if(soft&&side>=2)t=y===H-1&&H>2?0:1;
 if(lamp)t=side<2?1:y===0&&H>1?3:2;
 if(lamp&&side===3&&W>3&&(x===0||x===W-1))t=1;
 // Stepped woodland patches wrap the helmet skirt and the larger field plates.
 if(i===0&&mat==='olive'&&large&&side>=2){
 const a=(side===2?0:side===3?d:side===4?d+w:2*d+w)+x;
 if(y>0&&y<H-1&&((a+2*Math.floor(y/2)+id)%10)<3)t=1;
 }
 // Porcelain shell, inset lower corners, solid cyan channels.
 if(i===1&&mat==='ivory'&&large&&side>=2&&y===H-2&&(x===0||x===W-1))t=1;
 // Soft bevels confined to broad plates, leaving existing trim geometry intact.
 if(i>=2&&large&&side>=2&&y>0&&y<H-1&&(x===0||x===W-1)&&W>=6)t=1;
 if(i===3&&mat==='basalt'&&side===3&&W>=7&&H>=5&&y===1&&x>=2&&x<W-2)t=1;
 if(i>=2&&mat==="iron"&&id===7&&side===3)t=y===0?2:(x===0||x===W-1?1:0);
 if(i===3&&mat==="iron"&&[41,51].includes(id)&&side===3)t=y===0?2:y===H-1?1:0;
 atlas.data.set([...palette[mat][t],255],j);
 }
 }
 }
 for(let l of [1,2])fs.writeFileSync(root+'models/armor/'+key+'_layer_'+l+'.png',PNG.sync.write(atlas));
 console.log(key,used.size,count,mats.size);
}
