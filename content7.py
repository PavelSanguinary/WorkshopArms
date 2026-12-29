from pathlib import Path
import json,zipfile,sys
a=Path('src/main/resources/assets/workshoparms')
d=Path('src/main/resources/data/workshoparms')
def save(p,obj):
 p.parent.mkdir(exist_ok=True,parents=True);p.write_text(json.dumps(obj,ensure_ascii=False,indent=1)+'\n')
def get(p):return json.loads(p.read_text())
adv=d/'advancement/recipes/workshop.json'
book=get(adv)
def recipe(id,cost,num=1):
 items=[{'item':('workshoparms:'+s[1:] if s.startswith('@') else 'minecraft:'+s)} for s in cost.split()]
 assert 1<=len(items)<=9
 save(d/f'recipe/{id}.json',dict(type='minecraft:crafting_shapeless',category='equipment',ingredients=items,result=dict(id='workshoparms:'+id,count=num)))
 if 'workshoparms:'+id not in book['rewards']['recipes']:book['rewards']['recipes'].append('workshoparms:'+id)
for key,extra in zip('spectrum phoenix resonance railgun energy_mg plasma_shotgun emp'.split(),['amethyst_shard','blaze_rod','echo_shard','@relic_1 netherite_ingot','@relic_0 diamond_block','@relic_2 blaze_powder','@relic_5 ender_eye']):
 recipe('core_'+key,'@tech_scrap @alloy @alloy comparator diamond '+extra)
for k,c in dict(emitter0='tinted_glass copper_ingot quartz',emitter1='@emitter0 spyglass diamond',cell0='redstone_block copper_ingot gold_ingot',cell1='@cell0 diamond redstone_block',laser_recoil='@relic_4 piston netherite_scrap',chain_sabre='iron_sword chain chain redstone @alloy',chain_cleaver='diamond_axe chain chain @relic_0 piston',sun_core='@relic_3 nether_star netherite_scrap obsidian').items():recipe(k,'@tech_scrap '+c)
for key,num,c in [('laser',24,'amethyst_shard redstone'),('plasma',8,'blaze_powder magma_cream'),('sonic',8,'note_block copper_ingot'),('emp',3,'ender_pearl redstone_block'),('rail',4,'iron_block lightning_rod')]:recipe('ammo_'+key,'@alloy '+c,num)
for k,base,c in [('guard','tactical','diamond'),('advanced','guard','@relic_2 quartz'),('marine','heavy','@relic_4 netherite_ingot'),('terminator','marine','@relic_5 @relic_1 netherite_ingot')]:
 for slot in ['helm','vest','legs','boots']:recipe(k+'_'+slot,'@'+base+'_'+slot+' @tech_scrap @alloy '+c)
save(adv,book)
names=['Сервопривод штурмовика','Ядро наведения','Биополимер X-09','Изотопный модуль','Контроллер командира','Фазовая матрица','Технологические детали','Цепная сабля «Зубр»','Цепной тесак «Разлом»','«Закат» • тяжёлый ядерный пускатель','Ядерная капсула']
en=['Assault Servo','Guidance Core','X-09 Biopolymer','Isotope Module','Command Controller','Phase Matrix','Salvaged Electronics','Bison Chainsabre','Rift Chain Cleaver','Sunfall • Nuclear Launcher','Nuclear Capsule']
ids=['relic_'+str(i) for i in range(6)]+['tech_scrap','chain_sabre','chain_cleaver','sunfall','sun_core']
for l,strings in [('en_us',en),('ru_ru',names)]:
 p=a/f'lang/{l}.json';lang=get(p)
 for k,v in zip(ids,strings):lang['item.workshoparms.'+k]=v
 lang['death.attack.sunfall']='%1$s испепелён взрывом %2$s' if l=='ru_ru' else '%1$s was vaporized by %2$s'
 save(p,lang)
z=zipfile.ZipFile(sys.argv[1]);prefix='Techguns2-master/src/main/resources/assets/techguns/'
for key,icon in zip(ids,'mechanicalpartsobsidiansteel cyberneticparts biomass nuclearpowercell circuitboardelite coil circuitboard'.split()):
 (a/f'textures/item/{key}.png').write_bytes(z.read(prefix+'textures/items/'+icon+'.png'))
 save(a/f'models/item/{key}.json',dict(parent='minecraft:item/generated',textures=dict(layer0='workshoparms:item/'+key)))
sounds=get(a/'sounds.json')
for key,stem in [('drive_cut','hit'),('drive_spin','swing')]:
 bank=[]
 for letter in 'abc':
  name='chainsaw_'+stem+'_'+letter
  (a/f'sounds/{name}.ogg').write_bytes(z.read(prefix+'sounds/guns/'+name+'.ogg'))
  bank.append('workshoparms:'+name)
 sounds[key]=dict(sounds=bank)
save(a/'sounds.json',sounds)
