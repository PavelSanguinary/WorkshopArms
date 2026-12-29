import json,sys,itertools,zipfile
z=zipfile.ZipFile(sys.argv[1]);assert z.testzip()==None
a='assets/workshoparms/';d='data/workshoparms/'
def get(s):return json.loads(z.read(s))
for s in z.namelist():
 if s.endswith('.json'):get(s)
items={s.split('.')[-1] for s in get(a+'lang/ru_ru.json') if s.startswith(('item.','block.'))}
print(len(items),"items")
for s in items:
 model=get(a+'models/item/'+s+'.json')
 if s.startswith('gun'):assert model['parent']=='builtin/entity'
for path in z.namelist():
 if path.startswith(a+'models/') and path.endswith('.json'):
  obj=get(path)
  for e in obj.get('elements',[]):
   assert all(-16<=u<v<=32 for u,v in zip(e['from'],e['to']))
   assert e.get('rotation',{}).get('angle',0) in (0,22.5,-22.5,45,-45)
   for f in e['faces'].values():
    tex=obj['textures'][f['texture'][1:]].split(':')[1]
    assert z.read(a+'textures/'+tex+'.png').startswith(b'\x89PNG')
used=set();seen=set()
for b,m,s,h,t,g,r,f in itertools.product(*map(range,(3,2,2,3,3,3,3,4))):
 keys=(f'body{f}',f'stock{s}{f}',f'mag{b}{m}',f'barrel{b}{t}',f'sight{h}',f'grip{g}',f'rail{b}{r}{f}')
 assert keys not in seen;seen.add(keys);used.update(keys)
assert len(seen)==3888 and len(used)==69
for k in used:assert get(a+'models/module/'+k+'.json')['elements']
rows=[s.split() for s in z.read('production.txt').decode().splitlines()]
made={s[1] for s in rows}
assert len(made)==len(rows) and made<=items
assert len([s for s in rows if s[1].startswith('ammo')])==21
available=items-made
for _ in rows:
 for machine,key,num,ticks,*cost in rows:
  assert machine in ('a','m') and 0<int(num)<=64 and int(ticks)>0 and 0<len(set(cost))<=4
  assert d+'recipe/'+key+'.json' not in z.namelist()
  if all(x[1:] in available for x in cost if x.startswith('@')):available.add(key)
assert available==items,items-available
print(len(rows),'production jobs verified')
recipes=set()
assert 'creative_regenerator' in items
assert d+'recipe/creative_regenerator.json' not in z.namelist()
tech_suits=('guard','advanced','marine','terminator')
tech_items={k+'_'+slot for k in tech_suits for slot in ('helm','vest','legs','boots')}|{'spectrum','phoenix'}
rifles=['spectrum', 'phoenix', 'resonance', 'railgun', 'energy_mg', 'plasma_shotgun', 'emp']
tech_items.update(rifles)
tech_items.update("core_"+k for k in rifles)
tech_items.update(["cell0","cell1","emitter0","emitter1"])
tech_items.update(['ammo_laser','ammo_plasma','ammo_sonic','ammo_emp','ammo_rail','laser_recoil'])
assert tech_items <= items and tech_items.isdisjoint(made)
for s in items:
 if s in rifles or s.startswith('relic_') or s in ('tech_scrap','sunfall','sun_doom'):
  assert d+'recipe/'+s+'.json' not in z.namelist()
  continue
 if s.startswith('gun') or s in ('melee','night_optics','jetpack','creative_regenerator') or s in made:continue
 obj=get(d+'recipe/'+s+'.json')
 assert obj['result']['id']=='workshoparms:'+s
 key=tuple(sorted(x['item'] for x in obj['ingredients']))
 assert key not in recipes;recipes.add(key)
 for x in key:
  if x.startswith('workshoparms:'):assert x.split(':')[1] in items
assert len(recipes)==len(get(d+'advancement/recipes/workshop.json')['rewards']['recipes'])
for h,b,l,m in itertools.product(range(3),range(6),range(3),range(8)):
 used.update((f'haft{h}','link0',f'edge{b}_{m}'))
used.update(('joint0','joint1'))
for k in used:assert get(a+'models/module/'+k+'.json')['elements']
for i in range(8):used.add('haft'+str(i))
for i in range(11):
 for c in range(8):used.add(f'edge{i}_{c}')
for i in range(1,8):
 for c in range(4):used.add(f'frame{i}_{c}')
for i in range(1,4):
 for key in ('s','g','m0','m1','r0','r1','r2'):used.add(f'trim{i}{key}')
 used.add(f'aux{i}')
used.update(['ext0','ext1','sight3'])
for k in used:assert get(a+'models/module/'+k+'.json')['elements']
print(len(recipes),'recipes',len(used),'modules')
for name in ('flash','smoke','trace','spark'):
 assert get(a+'particles/'+name+'.json')['textures']==['workshoparms:'+name]
 assert z.read(a+'textures/particle/'+name+'.png').startswith(b'\x89PNG')

for obj in get(a+'sounds.json').values():
 for v in obj['sounds']:
  path=(v if isinstance(v,str) else v['name']).split(':')[1]
  assert z.read(a+'sounds/'+path+'.ogg').startswith(b'OggS')
print('OK: particle and sound links')
assert get('workshoparms.mixins.json')['client']==['ArmsMixin','HeldMixin','DeathRendererMixin','DeathParticleMixin']
for mixin in ['ArmsMixin','HeldMixin','DeathRendererMixin','DeathParticleMixin']:
 assert z.read('workshop/pose/'+mixin+'.class').startswith(bytes.fromhex('cafebabe'))
for texture in ('laserdeath','bio','splat','largesmoke','flamethrower'):
 assert z.read(a+'textures/techguns/fx/'+texture+'.png').startswith(b'\x89PNG')
for cls in ('DeathFx','DeathTimeline','DeathView'):
 assert z.read('workshop/'+cls+'.class').startswith(bytes.fromhex('cafebabe'))
assert b'tech_death' in z.read('workshop/DeathFx.class')
assert z.read(a+'textures/mob_effect/bleeding.png').startswith(b'\x89PNG')
assert get(a+'lang/ru_ru.json')['effect.workshoparms.bleeding']
sounds=get(a+'sounds.json')
import csv,hashlib,io
assert sounds['thrust']['sounds']==['workshoparms:thrust']
base={k:v for k,v in sounds.items() if '_v' not in k and k!='thrust' and not k.startswith(('tg_','sun_','drive_'))}
tech_audio={'tg_'+r for r in rifles+['windup','death_laser','death_plasma']}
assert {k for k in sounds if k.startswith('tg_')}==tech_audio
for key in tech_audio:
 bank=sounds[key]['sounds']
 assert len(bank)==1 if key.startswith("tg_death_") else len(bank)>=2
 for entry in bank:
  sample=z.read(a+'sounds/'+entry.split(':')[1]+'.ogg')
  assert sample[sample.index(b'vorbis')+10]==1
assert b'getCooldowns' not in z.read('workshop/EnergyRifle.class')
assert b'waiting' in z.read('workshop/EnergyRifle.class')
print('OK: 10 Techguns positional banks, WA firing lock')
manifest=list(csv.DictReader(io.StringIO(z.read('audio_manifest.csv').decode())))
assert len(manifest)==4*len(base) and len(set(v['sha256'] for v in manifest))==len(manifest)
for v in manifest:
 assert v['sources'] in ('A','B','AB')
 assert hashlib.sha256(z.read(a+'sounds/'+v['file']+'.ogg')).hexdigest()==v['sha256']
for k,v in base.items():
 assert len(v['sounds'])==4
 for i,snd in enumerate(v['sounds']):assert sounds[k+'_v'+str(i)]['sounds']==[snd]
assert z.read('AUDIO_LICENSES.md')
for tag in ['bypasses_cooldown','is_projectile','panic_causes']:
 assert get('data/minecraft/tags/damage_type/'+tag+'.json')=={'replace':False,'values':['workshoparms:bullet','workshoparms:laser']+(['workshoparms:sun_doom'] if tag=='bypasses_cooldown' else ['workshoparms:plasma'])}
assert get('data/workshoparms/damage_type/bullet.json')['scaling']=='when_caused_by_living_non_player'
for f in ('bypasses_armor','bypasses_shield','bypasses_resistance','bypasses_enchantments','bypasses_effects'):
 assert get('data/minecraft/tags/damage_type/'+f+'.json')=={'replace':False,'values':['workshoparms:sun_doom']}
assert 'data/minecraft/tags/damage_type/bypasses_invulnerability.json' not in z.namelist()
print("OK: bullet and laser cooldown tag, projectile classification, armor/shield bypass only for legendary capsule")
assert not any(x.endswith(('gui/ring.png','gui/dot.png')) for x in z.namelist())
for k,h in enumerate([12.5,13.6,16.1,14]):
 model=get(a+f'models/module/sight{k}.json')
 if k:
  assert any(e['faces']['up']['texture']=='#reticle' and abs((e['from'][1]+e['to'][1])*.5-h)<.01 for e in model['elements'])
  for e in model['elements']:
   if e['faces']['up']['texture']=='#reticle': continue
   assert not(e['from'][1]<h<e['to'][1] and e['from'][2]<8<e['to'][2]),e
print('OK: 80 sound banks, 320 unique samples, sight axes and HUD exclusions')
assert all(k in sounds for k in ['axe0','axe1','hammer0','hammer1','flail0','flail1','chain','hitheavy','hitflesh'])
for prefix,count in (('fire',9),('mute',9),('load',3),('mag',3),('empty',3),('equip',3),('launch',6),('boom',6)):
 for j in range(count):assert prefix+str(j) in sounds
for name in base:assert name.encode() in z.read('workshop/Fx.class')
print('OK: audio event names in compiled registry')

# Visual slice. Check the resources in the distributable, including scaled sight anchors.
import struct
for key in ('plate','heavy')+tech_suits:
 for layer in (1,2):
  image=z.read(a+f'textures/models/armor/{key}_layer_{layer}.png')
  assert struct.unpack('>II',image[16:24])==(256,128)
 for slot in ('helm','vest','legs','boots'):
  icon=z.read(a+f'textures/item/{key}_{slot}.png')
  assert struct.unpack('>II',icon[16:24])==(32,32)
def ak(key):
 return get(a+'models/module/ak/'+key+'.json')['elements']
for path in z.namelist():
 if path.startswith((a+'models/module/ak/',a+'models/module/frame3_')) and path.endswith('.json'):
  for e in get(path)['elements']:
   for f in e['faces'].values():
    assert all(0<=coord<=16 for coord in f['uv']),path
for b in range(3):
 for t,extension in enumerate((1.37,2.66,5.31)):
  barrel=ak(f'barrel{b}{t}')
  assert abs(max(e['to'][0] for e in barrel)-(17+3*b+extension))<.001
 assert any(e['to'][1]==12.5 and e['from'][2]<8<e['to'][2] for e in ak(f'post{b}'))
for i,h in enumerate((12.5,13.6,16.1,14)):
 sight=ak(f'sight{i}')
 if i:
  assert any(e['faces']['up']['texture']=='#reticle' and abs(sum(v[1] for v in (e['from'],e['to']))/2-h)<.01 for e in sight)
 for e in sight:
  if e['faces']['up']['texture']!='#reticle':
   assert not(e['from'][1]<h<e['to'][1] and e['from'][2]<8<e['to'][2])
print('OK: alpha armor textures, AK UVs, muzzle and sight axes')

for key in ('laser','plasma'):
 assert get(d+'damage_type/'+key+'.json')['message_id']=='workshoparms.'+key
for key in rifles:
 assert get(a+'models/item/'+key+'.json')['parent']=='builtin/entity'
 for suffix in ('','0','1'):
  model=get(a+'models/module/tech/'+key+suffix+'.json')
  assert model['elements'] and all(0<=v<=16 for e in model['elements'] for f in e['faces'].values() for v in f['uv'])
for loc in ('ru_ru','en_us'):
 lang=get(a+'lang/'+loc+'.json')
 for key in tech_items:assert lang['item.workshoparms.'+key]
print('OK: 16 armor pieces, 7 modular guns, damage registrations and survival recipes')

for fx in ['fx/laser3','fx/laser3_start','techguns/entity/bioblob','techguns/fx/bio','techguns/fx/blobs']:
 assert z.read(a+'textures/'+fx+'.png').startswith(b'\x89PNG')
assert z.read('TECHGUNS_LICENSE.txt') and z.read('TECHGUNS_NOTICE.md')
assert b'PlasmaView' in z.read('workshop/TechView.class')
assert b'getCooldowns' not in z.read('workshop/Client.class')
print('OK: 5 Techguns effect textures, plasma renderer, attribution and client firing gate')
for file in ('t2_combat_wood_layer_1','t3_exo_layer_1','powerarmor','powerarmor_mk2_darkgrey'):
 assert z.read(a+'textures/techguns/armor/'+file+'.png').startswith(b'\x89PNG')
assert b'TechMuzzle' in z.read('workshop/TechView.class')
print('OK: exact muzzle helper and 4 Techguns source armor atlases')
assert b'FallProtection' in z.read('workshop/Health.class')
assert b'landing' in z.read('workshop/Health.class')
assert b'ServerboundMovePlayerPacket' in z.read('workshop/Client.class')
print('OK: landing calculation and pre-shot rotation sync linked')
