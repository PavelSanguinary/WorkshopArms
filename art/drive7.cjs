const {PNG}=require('pngjs'),fs=require('fs'),a=__dirname+'/../src/main/resources/assets/workshoparms/';
for(const axe of [false,true]){
 const id=axe?'chain_cleaver':'chain_sabre',img=new PNG({width:16,height:16});
 const palette=['19212d','354252','697983','c4d5d4',axe?'b83d2e':'d28e32','f6c25b','583c30','65d3dd'];
 for(let i=0;i<256;i++)img.data.set([...Buffer.from(palette[i%8],'hex'),255],4*i);
 fs.writeFileSync(a+'textures/item/'+id+'.png',PNG.sync.write(img));
 const elements=[];
 function box(x,y,z,w,h,d,c){
 const faces={};for(let f of ['up','down','north','south','east','west'])faces[f]={texture:'#metal',uv:[c+.1,.1,c+.9,.9]};
 elements.push({from:[x,y,z],to:[x+w,y+h,z+d],faces});
 }
 box(7.3,-2,7.3,1.4,axe?17:10,1.4,1);
 for(let y=-2;y<(axe?11:5);y+=1.1)box(7.15,y,7.15,1.7,.75,1.7,6);
 box(6.9,-2.4,6.9,2.2,.7,2.2,2);
 const base=axe?11:4;
 box(6.4,base,5,3.2,4,6,0);
 box(6.25,base+.35,5.3,3.5,3.3,5.35,4);
 for(let i=0;i<3;i++)box(6.12,base+.7+i*.85,7,3.76,.36,2.8,1);
 box(6.05,base+2.4,5.9,3.9,.56,.65,7);
 if(axe){
 box(7,13,1,2,6,12,1);box(6.8,14,2,2.4,4,9,4);
 box(6.65,15,3,2.7,2,6,0);box(6.5,15.45,6,3,1.15,1.15,3);
 box(7,11,.4,2,10,1.6,0);
 for(let i=0;i<8;i++)box(7.2,11+i*1.25,-.55,1.6,.75,1.45,3);
 for(let i=0;i<4;i++)box(7.1,18+i*.45,1+i,1.8,1.5,1,2);
 }else{
 box(7.15,7,6,1.7,15,4,0);box(7,8,6.8,2,13.4,2.8,2);
 box(6.85,8.5,7.3,2.3,12,1.15,4);
 box(7.25,22,6.6,1.5,.8,2.8,3);
 for(let i=0;i<12;i++)box(7.26,7.5+i*1.19,5.25,1.48,.72,1.15,3);
 box(7.4,-.4,10.1,1.2,5,1,1);box(7.4,-.6,8,1.2,1,3,1);
 }
 const hand={rotation:[0,90,-35],translation:[0,3,1],scale:[.85,.85,.85]};
 fs.writeFileSync(a+'models/item/'+id+'.json',JSON.stringify({textures:{metal:'workshoparms:item/'+id,particle:'#metal'},elements,display:{gui:{rotation:[0,90,-38],translation:[0,-1,0],scale:[.73,.73,.73]},thirdperson_righthand:hand,thirdperson_lefthand:hand,firstperson_righthand:{rotation:[0,90,-18],translation:[1,2,0],scale:[.72,.72,.72]},firstperson_lefthand:hand,ground:{scale:[.45,.45,.45]}}}));
}
