"""Resource isolation/regression checks for the new legendary capsule."""
import sys,zipfile,json
z=zipfile.ZipFile(sys.argv[1])
old=zipfile.ZipFile(sys.argv[2])
a='assets/workshoparms/'
d='data/workshoparms/'
def get(p):return json.loads(z.read(p))
assert get(a+'lang/ru_ru.json')['item.workshoparms.sun_doom']=='Детям Донбасса'
assert get(a+'lang/en_us.json')['item.workshoparms.sun_doom']=='Детям Донбасса'
assert d+'recipe/sun_doom.json' not in z.namelist()
for p in z.namelist():
 if p.startswith(d+'loot_table/') and p.endswith('.json'):
  assert 'workshoparms:sun_doom' not in z.read(p).decode()
for p in [a+'models/item/sunfall.json',a+'models/item/sun_core.json',a+'textures/item/sun_core.png',
          a+'sounds/sun/blast.ogg',a+'sounds/sun/launch.ogg',a+'sounds/sun/ash.ogg',
          d+'recipe/sun_core.json',d+'damage_type/sunfall.json']:
 assert z.read(p)==old.read(p),p
for p in old.namelist():
 if p.startswith(d+'recipe/') and p.endswith('.json'):assert z.read(p)==old.read(p),p
assert set(get('data/minecraft/tags/damage_type/is_explosion.json')['values'])=={'workshoparms:sunfall','workshoparms:sun_doom'}
assert len(get(a+'models/item/sun_doom.json')['elements'])>len(get(a+'models/item/sun_core.json')['elements'])
print('OK: exact legendary name, boss-only survival availability resources, separate model, ordinary ammo and recipes identical')
