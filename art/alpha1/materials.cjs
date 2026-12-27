const {PNG}=require('pngjs');
const fs=require('fs');
const assets=__dirname+'/../../src/main/resources/assets/workshoparms/';
const swatches={
 ivory:'48434a 8e8780 c7c3b3 e6e5d8 fffef2',
 cobalt:'0d192f 1d3455 28517e 477ab1 79baf2',
 teal:'0b2939 145369 268f9a 52caca b2ffed',
 ice:'056585 17b9cf 52f9fa 9affff efffff',
 basalt:'0b0d14 1d1d29 343443 4e5261 71788c',
 copper:'51251c 8a462e bf7143 e59b60 ffd49b',
 steel:'273449 455972 748ca5 a0b8ce d9ecfa',
 silver:'394c64 6b859d 9fb5cb c3d5e1 effaff',
 gold:'65391e a26026 d99b40 f2c76d fff1ad',
 wine:'340f21 621827 962138 cc3d46 f46a5b',
 mail:'161f2b 293643 405267 55687c 8097a4',
 leather:'251b20 472b24 75412c 9c5f3b cd8656',
 black:'0a1019 121923 1e2832 2b3944 475461',
 green:'142225 243935 40574d 607765 8fa28b',
 sage:'25372f 405746 637b5e 899e78 bfcfa0',
 cloth:'171f20 2a3733 354842 465a50 58685b',
 amber:'742f16 b65a16 f39a19 ffd248 fff6a3',
 glass:'642618 b74e15 ee8520 ffc944 fff6b3',
 iron:'11161d 222931 39444f 546272 8a99a8',
 sand:'483a2d 79614b a88d66 cdb68b f9dba6',
 olive:'23281e 3c4931 626940 889264 aeb487',
 frost:'41485a 647085 94a6b2 becfd1 e7f3f0',
 wood:'3f201c 70331c a84e26 d47a38 f9af5f',
 red:'451922 942434 d94a37 ff843f ffe69b'
};
function pixelMap(w,h){
 const png=new PNG({width:w,height:h});
 function face(u,v,W,H,mat){
  const [name,style]=mat.split('/');
  const c=swatches[name].split(' ').map(s=>parseInt(s+'ff',16));
  if(u<0||v<0||u+W>w||v+H>h)throw Error(mat+' overflows');
  for(let y=0;y<H;y++)for(let x=0;x<W;x++){
   const dx=Math.min(x,W-x-1),dy=Math.min(y,H-y-1);
   let a=2;
   if(name==='mail')a=[1,3,2,0][(x+(y%2)*2)%4];
   if(name==='wood')a=(y+Math.floor(x/17))%11===1?1:(x+5*y)%29<3?3:2;
   if(name==='wine'||name==='cloth')a=x%7===0?1:x%7===1?3:2;
   if(name==='steel'||name==='silver'||name==='gold'){
    const stripe=(2*x+y+W)%47;
    a=stripe<6?3:stripe>42?1:2;
    if(stripe===1&&y<H*.32)a=4;
   }
   if(name==='glass'||name==='ice'){
    a=y<H*.28?1:y<H*.52?2:y<H*.85?3:2;
    if([0,1,2,5,20,21].includes(x+y-Math.floor(W*.18)))a=4;
   }
   if(style==='vent'&&dx>1&&dy>1)a=x%3===0?3:0;
   if(style==='mesh'&&dx>0&&dy>0)a=y%3===0?2:0;
   if(style==='rib'&&dx>1&&dy>0)a=[1,3,2,2][x%4];
   if(style==='chevron'&&dx>1&&Math.abs(y-Math.floor(dx*.57)-2)<2)a=4;
   if(style==='stripe'&&dy>0&&dx>0&&(x+y)%9<4)a=0;
   if(style==='badge'&&dx>1&&dy>1&&((y===2||y===3)||Math.abs(x-W/2)<2&&y<7))a=4;
   if(y===H-1)a=0; else if(x===W-1)a=1;
   else if(y===0)a=x<W*.65?4:3;else if(x===0)a=3;
   if(style==='stud'&&W>=8&&H>=6&&dx===2&&dy===2)a=4;
   if(style==='mask')a=0;
   png.data.writeUInt32BE(c[a],((v+y)*w+u+x)*4);
  }
 }
 return {face,save:path=>fs.writeFileSync(assets+'textures/'+path+'.png',PNG.sync.write(png)),png};
}
module.exports={pixelMap,assets,fs};
