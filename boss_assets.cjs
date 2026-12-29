const fs=require("fs"),{PNG}=require('pngjs'),{execFileSync:run}=require('child_process');
const root=__dirname+'/src/main/resources/assets/waboss', archive=process.argv[2];
const read=p=>run('unzip',['-p',archive,'Techguns2-master/src/main/resources/assets/techguns/'+p]);
const sets=[
['assault','army_soldier','687344 292e27 f15223 cba768','guns/minigun_shot_a npcs/apache_hit_a npcs/apache_explode'],
['robot','cyberdemon','6a7d94 333847 f73e28 dca632','guns/rocket_shot_a npcs/cyberdemon_hurt_a npcs/cyberdemon_death_a'],
['mutant','supermutant_texture_1','6d983e 475b2e f8d631 d9d5aa','npcs/alienbug_bite_c npcs/alienbug_hit-03 npcs/alienbug_death_a'],
['reactor','apache','268490 203243 5fffee b59643','guns/teslagun_shot_b npcs/turret_beep-04 npcs/apache_die'],
['commander','dictator','39485f 212635 ffa132 8b1b28','guns/gaussrifle_shot_a npcs/turret_gunequip-02 npcs/cyberdemon_death_b'],
['signal','alienbug','4e365f 251b37 ef56fa 9f8cc8','guns/sonicshotgun_shot_a npcs/alienbug_hit-02 npcs/alienbug_death_b']];
let sounds={};for(const d of ['textures/entity','sounds'])fs.mkdirSync(root+'/'+d,{recursive:true});
for(const [key,ref,ramp,bank] of sets){
 const source=PNG.sync.read(read('textures/entity/'+ref+'.png')), sheet=new PNG({width:64,height:128});
 const tones=ramp.split(' ').map(s=>Buffer.from(s,'hex'));
 for(let y=0;y<128;y++)for(let x=0;x<64;x++){
  const mat=y>>5,shade=tones[mat],r=((y%source.height)*source.width+x%source.width)*4;
  const edge=(y%8===0||x%12===0)?-.2:y%8===1?.13:0,weight=mat===2?0:source.data[r+3]>.0?.24:0;
  const c=Array.from(shade,(v,j)=>Math.max(0,Math.min(255,Math.round((v*(1-weight)+source.data[r+j]*weight)*(1+edge)))));
  sheet.data.set([...c,255],(y*64+x)*4);
 }
 fs.writeFileSync(root+'/textures/entity/'+key+'.png',PNG.sync.write(sheet));
 bank.split(' ').forEach((src,i)=>{
  const name=key+'_'+['attack','hurt','death'][i],file=root+'/sounds/'+name+'.ogg';
  let data=read('sounds/'+src+'.ogg');
  if(data[data.indexOf('vorbis')+10]!==1)data=run('ffmpeg',['-v','error','-i','pipe:0','-ac','1','-c:a','libvorbis','-f','ogg','pipe:1'],{input:data});
  fs.writeFileSync(file,data);sounds[name]={sounds:['waboss:'+name]};
 });
}
fs.writeFileSync(root+'/sounds.json',JSON.stringify(sounds,null,2));
