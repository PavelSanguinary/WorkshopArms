import json
from pathlib import Path
assets=Path('src/main/resources/assets/workshoparms')
models=assets/'models/item'
base=json.loads((models/'ammo1.json').read_text())
labels={
'ammo_laser':('Лазерная ячейка','Laser Cell'),
'ammo_plasma':('Плазменная капсула','Plasma Capsule'),
'ammo_sonic':('Акустический накопитель','Sonic Accumulator'),
'ammo_emp':('ЭМИ-картридж','EMP Cartridge'),
'ammo_rail':('Рельсовый снаряд','Rail Slug'),
'laser_recoil':('Лазерный модуль «Отдача»','Laser Recoil Module')}
for idx,locale in enumerate(['ru_ru','en_us']):
 p=assets/'lang'/(locale+'.json')
 lang=json.loads(p.read_text())
 for key,names in labels.items():lang['item.workshoparms.'+key]=names[idx]
 p.write_text(json.dumps(lang,ensure_ascii=False,indent=1)+'\n')
for i,key in enumerate(labels):
 elements=[]
 def box(x,y,z,w,h,d,tex):
  elements.append(dict(zip(('from','to'),([x,y,z],[x+w,y+h,z+d])),faces={f:{'texture':'#'+tex} for f in 'north south west east up down'.split()}))
 def band(y,w,h,tex):box(8-w/2,y,8-w/2,w,h,w,tex)
 if i==0:
  band(2,6,11,'graphite')
  for j in range(3):box(6,4+j*2,4.9,4,1.4,6.2,'cyan')
  for y in (2,12):band(y,6.4,1,'steel')
  for x in (6,9):box(x,13,7,1,1.4,2,'gold')
 elif i==1:
  band(3,6,10,'green')
  for y in (2,12):band(y,7,2,'anod')
  for y in (4,11):band(y,6.4,.5,'gold')
  for x in (5,10):box(x,4,4.8,1,8,6.4,'steel')
  box(6.5,6,4.9,.7,4,.2,'light')
 elif i==2:
  band(3,6,10,'teal')
  for j in range(5):band(3+2*j,8,1,'graphite')
  band(12,5,1,'steel');band(13,3,1,'cyan')
 elif i==3:
  box(4,2,6,8,10,4,'anod')
  for x in (5,7,9):box(x,12,7,1,2,2,'brass')
  for y in (3,5,7):box(3.8,y,5.8,8.4,1,4.4,'blue')
  box(6,9,5.8,4,1,4.4,'light')
 elif i==4:
  band(1,4,2,'copper');band(3,3,8,'steel')
  band(4,3.4,1,'ember');band(10,3.3,1,'black')
  band(11,2,2,'graphite');band(13,1,2,'light')
 else:
  box(2,4,5,12,7,6,'graphite')
  for x in (3,11):box(x,3.6,4.7,2,7.8,6.6,'steel')
  for x in (5.5,7.5,9.5):box(x,5,4.6,1,5,6.8,'ember')
  box(4,11,6,8,1,4,'black')
 (models/(key+'.json')).write_text(json.dumps(dict(base,elements=elements),indent=1)+'\n')
