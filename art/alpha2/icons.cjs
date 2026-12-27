const {render,armor}=require('../alpha1/render.cjs');
const {assets,fs}=require('../alpha1/materials.cjs');
const names=['guard','advanced','marine','terminator'];
const sets=armor(process.argv[2],names);
for(const [i,key] of names.entries()){
 for(const [k,slot] of ['helm','vest','legs','boots'].entries()){
  const item=key+'_'+slot;
  fs.writeFileSync(assets+'textures/item/'+item+'.png',render(sets[i][k],32,32,-.43,.15));
  fs.writeFileSync(assets+'models/item/'+item+'.json',JSON.stringify({parent:'minecraft:item/generated',textures:{layer0:'workshoparms:item/'+item}})+'\n');
 }
 if(process.argv[3])fs.writeFileSync(process.argv[3]+'/suit'+i+'.png',render(sets[i].flat(),307,445,-.42,.13));
}
