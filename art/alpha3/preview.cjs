const sharp=require('sharp'),gun=require('../alpha1/gun-view.cjs'),{render}=require('../alpha1/render.cjs');
let svg='<svg xmlns="http://www.w3.org/2000/svg" width="1520" height="1350"><rect width="1520" height="1350" fill="#111b24"/>';
const layers=[];
function label(x,y,t,size=28,c='#f5f3ef'){svg+='<text x="'+x+'" y="'+y+'" font-family="DejaVu Sans" font-weight="bold" font-size="'+size+'" fill="'+c+'">'+t+'</text>'}
label(39,65,'WORKSHOP ARMS    /    4.0.0-alpha.3',33,'#ffbd67');
label(1035,63,'МОДУЛЬНОЕ ОРУЖИЕ',29);
const titles=['Спектр  /  лазер','Феникс  /  плазма','Резонанс  /  звуковая волна','Пробой  /  рельсотрон','Энергетический пулемёт','Плазменный дробовик','Электромагнитный пускатель','Спектр  /  длинный излучатель и 3×'];
for(const [i,id] of ['spectrum','phoenix','resonance','railgun','energy_mg','plasma_shotgun','emp','spectrum'].entries()){
 let x=38+i%2*735,y=103+Math.floor(i/2)*296;
 svg+='<rect x="'+x+'" y="'+y+'" width="708" height="278" rx="9" fill="#293947"/>';
 label(x+18,y+38,titles[i],24);
 const keys=['tech/'+id,'stock'+(i%2)+'0','tech/cell'+(i===4||i===7?1:0),'tech/'+id+(i===7||i===3?1:0),'sight'+[0,1,0,2,1,0,3,2][i],'grip'+(i%3),'rail0'+i%3+'0'];
 layers.push({input:render(gun({modules:keys,trim:0}),644,211,-.21,.12),left:x+30,top:y+52});
}
label(41,1320,'Рендер модулей вне игры    /    Варианты сборки в мастерской',21,'#b4c6d0');
sharp(Buffer.from(svg+'</svg>')).composite(layers).png().toFile(process.argv[2]);
