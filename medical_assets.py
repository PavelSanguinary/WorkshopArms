from pathlib import Path
from PIL import Image,ImageDraw,ImageColor
import json
a=Path("src/main/resources/assets/workshoparms");d=Path("src/main/resources/data/workshoparms")
def put(f,obj):f.write_text(json.dumps(obj,ensure_ascii=False,indent=1))
adv=d/'advancement/recipes/workshop.json'
book=json.loads(adv.read_text())
lang={i:json.loads((a/f'lang/{i}.json').read_text()) for i in ['en_us','ru_ru']}
def save(key,name,recipe):
 for l in lang:lang[l]['item.workshoparms.'+key]=name if l=='ru_ru' else key.replace('_',' ').title()
 put(a/f'models/item/{key}.json',dict(parent='minecraft:item/generated',textures={'layer0':'workshoparms:item/'+key}))
 im.save(a/f'textures/item/{key}.png')
 rid='workshoparms:'+key
 ing=[dict(item='workshoparms:'+i[1:] if i[0]=='@' else 'minecraft:'+i) for i in recipe.split()]
 put(d/f'recipe/{key}.json',dict(type='minecraft:crafting_shapeless',category='equipment',ingredients=ing,result=dict(id=rid,count=1)))
 if rid not in book['rewards']['recipes']:book['rewards']['recipes'].append(rid)
def fresh():
 global im,pen
 im=Image.new('RGBA',(16,16));pen=ImageDraw.Draw(im)
def rect(box,c):pen.rectangle(box,fill=c)
def line(points,c,w=1):pen.line(points,fill=c,width=w)
def shade(c,f):return tuple(min(255,int(v*f)) for v in ImageColor.getrgb(c))
ink='#16202a';ivory='#f5efd5';red='#df4754'
ids='plantain herbs woodbrace bandage salve tincture splint firstaid painkiller surgery clot stim regen nano'.split()
names='Подорожник|Травяная повязка|Деревянная шина|Бинт|Мазь|Настойка|Шина|Аптечка|Обезболивающее|Медицинский набор|Гемостатик|Супер-шприц|Регенератор|Нанонабор'.split('|')
recipes=['fern wheat_seeds','@plantain string','stick stick vine','white_wool string string','@plantain honeycomb bowl','@plantain glass_bottle sweet_berries','stick stick @bandage','@bandage @salve @tincture iron_ingot','sugar poppy glass_bottle','@firstaid @splint @clot gold_ingot','@bandage spider_eye redstone','@surgery ender_pearl blaze_rod','ghast_tear amethyst_shard @tincture','@regen @stim nether_star']
recipes[0]='wheat_seeds wheat_seeds dandelion';recipes[2]='stick stick string wheat'
for i,k in enumerate(ids):
 fresh();c=['#6fc654','#83ac60','#aa7856','#e4dcbc','#ebb843','#d99545','#c58e56','#a72e37','#639bde','#365b51','#b11c38','#7af6e2','#9362e7','#216283'][i]
 if i==0:
  for x,y in [(1,6),(7,1),(14,4)]:
   pen.ellipse([max(0,x-3),y,min(x+3,15),y+6],fill=c,outline=ink)
   line([(7,14),(x,y+2)],'#497940',2)
  line([(7,12),(7,3)],'#b7e95d')
 elif i in [2,6]:
  for x in [3,9]:
   rect((x,1,x+3,14),ink);rect((x+1,2,x+2,13),c)
  for y in [4,10]:rect((2,y,13,y+1),ivory if i==6 else '#b6bc6a')
 elif i in [1,3,10]:
  rect((2,5,12,13),ink);rect((3,6,11,12),c);rect((9,10,15,13),shade(c,.82))
  for n,col in [(0,ink),(1,ivory),(3,c),(4,ink)]:pen.ellipse((2+n,1+n,12-n,9-n),fill=col)
  line([(4,10),(4,12),(9,12)],shade(c,1.25))
 elif i in [4,5,8,12]:
  y=7 if i==4 else 4
  rect((2,y+1,13,14),ink);rect((3,y+2,12,13),c);rect((4,y+2,5,12),shade(c,1.4));rect((4,y-2,11,y),ink);rect((5,y-2,10,y-1),ivory)
  if i==8:rect((6,7,11,11),ivory);rect((8,7,9,11),red)
 elif i==11:
  line([(1,14),(13,2)],ivory);line([(4,11),(10,5)],ink,6);line([(4,11),(10,5)],c,3);line([(7,3),(12,8)],ivory,2);line([(11,1),(14,4)],ink,2)
 else:
  rect((5,1,10,6),ink);rect((6,2,9,4),c);rect((0,4,15,14),ink);rect((1,5,14,13),c)
  rect((1,5,14,5),shade(c,1.6));rect((1,12,14,13),shade(c,.7))
  cross=ivory if i!=13 else '#57f7f2';rect((7,6,8,12),cross);rect((5,8,10,9),cross)
 save(k,names[i],recipes[i])
fresh()
rect((4,1,11,6),ink);rect((6,3,9,4),(0,0,0,0));rect((0,4,15,14),ink);rect((1,5,14,12),'#118b87');rect((1,5,14,5),'#58debf');rect((5,8,10,9),ivory);rect((7,6,8,11),ivory)
save('quickkit','Универсальная аптечка','@bandage apple honeycomb')
sets='fur hide bone gambeson mail plate light heavy tactical assault medic engineer'.split()
types=['Мех','Кожа охотника','Кость','Гамбезон','Кольчуга','Латы','Разведчик','Тяжёлый штурмовой','Тактический','Штурмовой','Медик','Инженер']
mats='rabbit_hide leather bone white_wool chain iron_ingot phantom_membrane diamond iron_block obsidian gold_ingot copper_block'.split()
out=a/'textures/models/armor';out.mkdir(exist_ok=True,parents=True)
for i,k in enumerate(sets):
 c=['#936c50','#995130','#d6c9a7','#ab8145','#8896a3','#75859a','#52644b','#354254','#354d57','#483e42','#dbded2','#514535'][i]
 accent=['#e6c18e','#d5954e','#f6eece','#e4bd6e','#bcd2db','#f2bd69','#a1be69','#54c9ca','#71dbed','#ff7645','#e2354d','#f6b340'][i]
 for j,s in enumerate(['helm','vest','legs','boots']):
  fresh()
  def panel(x,y,u,v):
   rect((x,y,u,v),ink);rect((x+1,y+1,u-1,v-1),c);rect((x+1,y+1,u-1,y+1),shade(c,1.32));rect((x+1,v-2,u-1,v-1),shade(c,.65))
  if j==0:
   panel(1,3,14,12);rect((4,9,11,12),(0,0,0,0));rect((3,7,12,8),accent)
  if j==1:
   panel(0,2,15,8);panel(3,3,12,14);rect((6,2,9,4),(0,0,0,0));rect((4,7,11,8),accent);rect((5,10,10,11),ink)
  if j==2:
   panel(2,2,7,14);panel(8,2,13,14);panel(2,1,13,5);rect((6,2,9,3),accent)
  if j==3:
   for x in [1,9]:panel(x,5,x+5,13);rect((x,8,x+5,9),accent)
  if j<2:
   if i==10:rect((6,4,9,5),red);rect((7,3,8,6),red)
   if i in (9,7,5):rect((0,4,2,9),shade(c,.85));rect((13,4,15,9),shade(c,.85))
   if i in (6,8,11):rect((12,0,13,6),ink);rect((12,1,13,2),accent)
   if i==11:rect((2,6,13,7),accent)
  item=['Шлем','Нагрудник' if i<6 else 'Бронежилет','Поножи','Ботинки'][j]
  recipe=' '.join([mats[i]]*[4,6,5,3][j]+['string' if i<3 else 'leather' if i<6 else 'iron_ingot','flint' if i<3 else 'iron_nugget' if i<6 else 'redstone'])
  save(k+'_'+s,types[i]+' • '+item,recipe)
 for layer in [1,2]:
  im=Image.new('RGBA',(64,32));pen=ImageDraw.Draw(im)
  for x,y,w,h in ([(0,0,32,16),(16,16,24,16),(40,16,16,16),(0,16,16,16)] if layer==1 else [(0,16,16,16),(16,16,24,16)]):
   if i>=6 and x==40:continue
   for yy in range(h):
    for xx in range(w):
     f=1+((xx*19+yy*23+i)%9-4)*.019
     if i==4:f+=.23*((xx+yy//2)%2)-.14*(yy%2)
     if i==3:f-=.22*((xx+yy)%5==0 or (xx-yy)%5==0)
     if i==0:f+=.07*((xx*11+yy*3)%5-2)
     if i in (2,5,6,7,8,9,10,11):f-=.22*(xx%4==0 or yy%5==0)
     if yy in [h-1,h-2]:f*=.55
     im.putpixel((x+xx,y+yy),shade(c,f))
  if layer==1:
   rect((8,12,15,15),(0,0,0,0));rect((8,11,15,11),accent)
   if i not in (2,5,7):rect((8,10,15,15),(0,0,0,0))
   rect((20,28,27,29),ink);rect((23,28,24,29),accent)
   if i>=6:
    rect((21,22,26,26),shade(c,.65));rect((22,23,25,23),accent)
    for x in [20,23,26]:rect((x,27,x+1,30),shade(c,1.25))
   rect((0,20,15,26),(0,0,0,0));rect((0,27,15,27),accent)
  else:
   rect((16,23,39,31),(0,0,0,0));rect((0,25,15,25),accent)
  for yy in range(16):
   for xx in range(32,64):im.putpixel((xx,yy),shade([c,accent,ink][min(2,yy//5)],.74+.07*((xx+yy)%4)+.17*(yy%5==0)))
  im.save(out/f'{k}_layer_{layer}.png')
for l,o in lang.items():put(a/f'lang/{l}.json',o)
put(adv,book)
