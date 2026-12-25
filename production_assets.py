from pathlib import Path
import json
from PIL import Image,ImageDraw
r=Path('src/main/resources');a=r/'assets/workshoparms';d=r/'data/workshoparms'
def read(f):return json.loads(f.read_text())
def put(f,o):f.write_text(json.dumps(o,ensure_ascii=False,indent=1))
lang=[a/f'lang/{l}.json' for l in ('ru_ru','en_us')]
ru,en=map(read,lang)
def recipe(k,s,count=1):
 put(d/f'recipe/{k}.json',dict(type='minecraft:crafting_shapeless',category='misc',ingredients=[dict(item='minecraft:'+i) for i in s.split()],result=dict(id='workshoparms:'+k,count=count)))
def icon(k,n,e):
 ru['item.workshoparms.'+k]=n;en['item.workshoparms.'+k]=e
 im.save(a/f'textures/item/{k}.png')
 put(a/f'models/item/{k}.json',dict(parent='minecraft:item/generated',textures=dict(layer0='workshoparms:item/'+k)))
def fresh():
 global im,p
 im=Image.new('RGBA',(16,16));p=ImageDraw.Draw(im)
def box(x,y,X,Y,c):p.rectangle((x,y,X,Y),fill=c)
black='#132332';white='#cff4fe'
for i,(k,n) in enumerate(zip(['alloy','blank','chassis','casing'],['Сплав','Заготовка','Каркас','Комплект гильз'])):
 fresh()
 if i<2:
  for y in ([7,3] if i==0 else [5]):
   p.polygon([(0,y+4),(4,y),(15,y),(15,y+4),(11,y+7),(0,y+7)],fill=['#b06a47','#64869b'][i],outline=black)
   box(4,y+1,13,y+2,['#ffd893',white][i]);box(1,y+5,10,y+5,black)
 elif i==2:
  for x in [1,11]:box(x,1,x+3,14,black);box(x+1,2,x+1,13,white)
  for y in [3,10]:box(0,y,15,y+2,'#617681');box(3,y,4,y+1,'#ffbe56')
 else:
  for x in (0,5,10):
   box(x,3,x+5,14,black);box(x+1,5,x+4,12,'#c88d39');box(x+2,5,x+2,11,'#ffdd91')
 icon(k,n,k.title())
recipe('alloy','iron_ingot copper_ingot charcoal',3)
recipe('mill','crafting_table iron_ingot iron_ingot iron_ingot copper_ingot piston')
recipe('press','crafting_table copper_ingot copper_ingot iron_ingot lever redstone')
for k,n,e in [('mill','Станок оружейных деталей','Parts mill'),('press','Станок боеприпасов','Ammo press')]:
 ru['block.workshoparms.'+k]=n;en['block.workshoparms.'+k]=e
 put(a/f'blockstates/{k}.json',{'variants':{'':{'model':'workshoparms:block/'+k}}})
 put(a/f'models/item/{k}.json',dict(parent='workshoparms:block/'+k))
 f=d/'loot_table/blocks/bench.json';f.with_name(k+'.json').write_text(f.read_text().replace('bench',k))
 parts=[]
 def cube(x,y,z,X,Y,Z,c):
  parts.append({'from':[x,y,z],'to':[X,Y,Z],'faces':{side:{'texture':'#'+c} for side in 'north south west east up down'.split()}})
 c='teal' if k=='mill' else 'copper'
 cube(1,0,1,15,6,15,'graphite');cube(0,6,0,16,7,16,'edge')
 for x in [1,13]:cube(x,0,0, x+2,6,16,c)
 for y in [1,3]:cube(4,y,.6,12,y+1,1,'black');cube(6,y,.3,10,y+1,.6,'steel')
 cube(2,7,11,14,15,15,c);cube(3,9,10,8,14,11,'screen')
 for x in range(9,14,2):cube(x,10,10,x+1,11,11,'lamp')
 if k=='mill':
  cube(9,7,6,13,15,11,'steel');cube(8,12,2,14,16,10,c);cube(10,10,4,12,12,6,'black');cube(10.5,9,4.5,11.5,10,5.5,'brass')
  for z in [2,6]:cube(1,7,z,15,8,z+1,'light')
  cube(5,8,1,14,9,8,'iron')
  for x in [5,13]:cube(x,9,3,x+1,10,7,'black')
 else:
  for x in [2,8]:cube(x,7,4,x+1,15,6,'steel')
  cube(1,14,3,10,16,8,c);cube(4,10,4,7,14,7,'black');cube(4,9,4,7,10,7,'brass')
  cube(2,7,3,9,8,8,'iron');cube(11,7,2,15,10,9,'black')
  for z in [3,5,7]:
   for x in [11,13]:cube(x,10,z,x+1,12,x*0+z+1,'gold')
  cube(0,9,4,1,15,5,'red')
 put(a/f'models/block/{k}.json',dict(parent='minecraft:block/block',textures=read(a/'models/block/bench.json')['textures'],elements=parts))
jobs=['m blank 2 50 @alloy','m chassis 1 80 @blank redstone','a casing 1 35 @alloy copper_ingot']
base=Path('base_recipes.json')
if not base.exists():put(base,{f.stem:read(f) for f in sorted((d/'recipe').glob('*.json')) if f.stem.startswith(tuple('barrel mag stock frame grip rail tip tube sight aux trim paint ammo'.split()))})
for k,v in read(base).items():
 (d/f'recipe/{k}.json').unlink(missing_ok=True)
 if k.startswith('ammo'):continue
 ingredients=[i['item'].replace('minecraft:','').replace('workshoparms:','@').replace('iron_ingot','@blank') for i in v['ingredients']]
 if '@blank' not in ingredients:ingredients.insert(0,'@blank')
 if k.startswith('frame'):ingredients.append('@chassis')
 jobs.append('m '+k+' 1 '+str(25*len(ingredients)+(60 if k.startswith('frame') else 0))+' '+' '.join(ingredients))
for b,cal in enumerate(['9','5,56','7,62']):
 for i,n in enumerate('Обычные Усиленные Бронебойные Разрывные Зажигательные Экспансивные Трассирующие'.split()):
  k='ammo'+str(b)+('_'+str(i) if i else '')
  extra=['',' redstone',' quartz',' tnt',' blaze_powder',' gold_nugget',' glowstone_dust'][i]
  jobs.append(f'a {k} {8 if i else 16} {40+b*10+35*bool(i)} @casing gunpowder '+['copper_ingot','iron_ingot','iron_ingot iron_ingot'][b]+extra)
  fresh()
  for x in [0,5,10]:
   y=5-b*2
   box(x,y+2,x+5,14,black);box(x+1,y,x+4,y+5,black);box(x+1,y+5,x+4,12,'#cd9144');box(x+2,y+5,x+2,12,'#ffe59d');box(x+1,y+1,x+4,y+3,['#b67c58','#fe7332','#73cced','#ec3838','#ffbd30','#bc79e0','#67ef6e'][i]);box(x+1,14,x+4,14,'#d99549')
  if i:icon(k,cal+' мм • '+n,cal+' mm '+ 'Standard Enhanced AP Explosive Incendiary Expanding Tracer'.split()[i])
  else:ru['item.workshoparms.'+k]=cal+' мм • '+n
for f,o in zip(lang,[ru,en]):put(f,o)
(r/'production.txt').write_text('\n'.join(jobs)+'\n')
adv=d/'advancement/recipes/workshop.json';book=read(adv);book['rewards']['recipes']=['workshoparms:'+f.stem for f in sorted((d/'recipe').glob('*.json'))];put(adv,book)
