// Run after the icon export. Static reference views, without game lighting or a player skin.
const sharp=require('sharp');
const {fs,assets}=require('./materials.cjs');
const {render,armor}=require('./render.cjs');
const gun=require('./gun-view.cjs');
const sets=armor(process.argv[2]),out=process.argv[3];
const W=1680,H=1110;
const white='#f2f3ed',accent='#ffba56',gray='#a8b9c4';
let labels='',images=[];
function rect(x,y,w,h,color){labels+='<rect x="'+x+'" y="'+y+'" width="'+w+'" height="'+h+'" rx="6" fill="'+color+'"/>'}
function text(x,y,msg,size,color=white,weight=600){
 labels+='<text x="'+x+'" y="'+y+'" font-family="DejaVu Sans" font-size="'+size+'" font-weight="'+weight+'" fill="'+color+'">'+msg+'</text>';
}
function add(input,left,top){images.push({input,left,top})}
function page(no,title){
 labels='';images=[];
 rect(0,0,W,H,'#101922');
 text(52,59,'WORKSHOP ARMS     /     4.0.0-alpha.1',25,accent);
 text(52,125,title,51);
 text(1283,61,'ВИЗУАЛЬНЫЙ ТЕСТ    '+no+' / 02',22,gray);
 text(52,1074,'Рендер игровых моделей вне Minecraft. Освещение, положение камеры и вид в игре могут отличаться.',23,gray,400);
}
async function save(key){
 const bg=Buffer.from('<svg xmlns="http://www.w3.org/2000/svg" width="'+W+'" height="'+H+'">'+labels+'</svg>');
 await sharp(bg).composite(images).png().toFile(out+'/WA-'+key+'-alpha.1.png');
}
async function main(){
 page('01','Латы и тяжёлая штурмовая броня');
 for(const [i,key] of ['plate','heavy'].entries()){
  let x=52+800*i;
  rect(x,164,774,862,'#212e3b');
  text(x+30,211,i?'02   /   Тяжёлый штурмовой':'01   /   Латы',28);
  const q=sets[i].flat();
  add(render(q,355,580,-.46,.13),x+18,252);
  for(const [j,angle] of [0,Math.PI/2,Math.PI].entries()){
   let a=x+384+(j===0?0:179);
   let y=j===2?562:246;
   add(render(q,160,259,angle),a,y);
   text(a+17,y+288,['Спереди','Сбоку','Сзади'][j],21,gray);
  }
  text(x+386,612,'Инвентарь',20,gray);
  for(const [j,slot] of ['helm','vest','legs','boots'].entries()){
   const a=x+383+(j%2)*83,b=632+Math.floor(j/2)*84;
   rect(a,b,79,79,'#13202c');
   add(await sharp(assets+'textures/item/'+key+'_'+slot+'.png').resize(64,64,{kernel:'nearest'}).png().toBuffer(),a+7,b+7);
  }
  text(x+30,919,i?'Олива  /  графит  /  янтарь':'Воронёная сталь  /  латунь  /  бордовая ткань',24,accent);
  text(x+30,970,i?'Фильтры, жёсткие наплечники и спинной модуль':'Забрало, наборные пластины и кольчужные вставки',23,gray,400);
 }
 await save('Armor');
 page('02','АК   /   Модульные сборки');
 const variants=[{}, {paint:2,trim:0,rail:2,grip:1,feed:1,sight:2,b:2,tip:2},{paint:1,trim:3,rail:1,aux:3,feed:3,sight:1,stock:0,b:0}];
 for(const [i,c] of variants.entries()){
  const y=165+i*290;
  rect(52,y,845,278,'#273644');
  text(78,y+37,['01    Орех    /    Механика','02    Олива    /    Оптика 3×','03    Песок    /    Барабан и подствольный модуль'][i],22,white);
  add(render(gun(c),755,214,i?.08:0,.1),94,y+48);
 }
 rect(913,165,712,278,'#273644');
 for(const [i,angle] of [-Math.PI/2,Math.PI/2,-.52].entries()){
  let w=i===2?340:146,x=935+i*159;
  text(x,202,['Спереди','Сзади','Инвентарь'][i],21,gray);
  add(render(gun(),w,207,angle,.0+(i===2?.31:0)),x,218);
 }
 const first=gun({first:true});
 for(const [i,aim] of [false,true].entries()){
  const y=455+i*290;
  rect(913,y,712,278,'#405262');
  const q=first.map(({face,tex})=>({tex,face:face.map(([x,y,z,u,v])=>{
   const r=(aim?0:11)*Math.PI/180;
   return [z*Math.cos(r)-(x-8)*Math.sin(r),y+8,(x-8)*Math.cos(r)+z*Math.sin(r),u,v];
  })}));
  const cam=aim?{x:0,y:-4.5,z:-13.64,f:440}:{x:-5.05,y:-6.1,z:-22,f:400};
  add(render(q,712,278,0,0,cam),913,y);
  text(934,y+36,aim?'Прицеливание   /   имитация':'От первого лица   /   имитация без рук',21);
 }
 await save('AK');
}
main().catch(e=>{console.error(e);process.exitCode=1});
