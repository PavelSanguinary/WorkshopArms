const sharp=require('sharp');
const {render,armor}=require('../alpha1/render.cjs');
const gun=require('../alpha1/gun-view.cjs');
const exportModel=require('../alpha1/editable.cjs');
const out=process.argv[3],names=['guard','advanced','marine','terminator'];
const sets=armor(process.argv[2],names);
const layers=[];
const W=1800,H=1330;
let svg='<svg xmlns="http://www.w3.org/2000/svg" width="'+W+'" height="'+H+'">';
function rect(x,y,w,h,color){svg+='<rect x="'+x+'" y="'+y+'" width="'+w+'" height="'+h+'" fill="'+color+'" rx="9"/>'}
function caption(x,y,str,size,color='#f5f5ef'){
 svg+='<text x="'+x+'" y="'+y+'" font-family="DejaVu Sans" font-weight="bold" font-size="'+size+'" fill="'+color+'">'+str+'</text>';
}
function draw(q,x,y,w,h,r,p){layers.push({input:render(q,w,h,r,p),left:x,top:y})}
rect(0,0,W,H,'#101821');
caption(49,60,'WORKSHOP ARMS     /     4.0.0-alpha.2',28,'#f3ba68');
caption(49,129,'Технологическая броня и вооружение',53);
for(const [i,set] of sets.entries()){
 const x=48+i*430;
 rect(x,174,413,658,'#263441');
 caption(x+21,219,['Имперская гвардия','Высокотехнологичная','Космодесантник','Терминаторская'][i],25);
 draw(set.flat(),x+18,249,376,479,-.44,.115);
 caption(x+21,776,['Лазерная защита','Универсальная защита','Тяжёлый штурм','Максимальная защита'][i],23,'#adc4d4');
 caption(x+21,810,'Скорость  −'+[10,12,22,32][i]+'%',20,'#f3ba68');
 exportModel(names[i],Object.fromEntries(set.map((p,j)=>[['Helmet','Chest','Leggings','Boots'][j],p])));
}
for(const [i,key] of ['spectrum','phoenix'].entries()){
 const q=gun({energy:key}),x=48+i*860;
 rect(x,855,843,389,'#263441');
 caption(x+28,908,i?'Феникс    /    Плазменная винтовка':'Спектр    /    Лазерная винтовка',30,i?'#ffb874':'#82f3ed');
 draw(q,x+57,924,716,240,-.27,.19);
 caption(x+28,1213,i?'12 HP    •    60 блоков    •    8 зарядов':'6 HP    •    100 блоков    •    24 заряда',24,'#adc4d4');
 exportModel(key,{[key]:q});
}
caption(49,1296,'Рендер игровых моделей вне Minecraft. Открытый шлем гвардии показан без скина игрока.',21,'#a8bbc9');
sharp(Buffer.from(svg+'</svg>')).composite(layers).png().toFile(out+'/WA-alpha.2.png');
