import json,zipfile,sys,gzip
z=zipfile.ZipFile(sys.argv[1]);files=set(z.namelist())
def read(p):return json.loads(z.read(p))
d='data/workshoparms/'
def check(item):
 if item.startswith('workshoparms:'):assert 'assets/workshoparms/models/item/'+item.split(':')[1]+'.json' in files,item
sites=[f for f in files if f.startswith(d+'worldgen/structure/') and f.endswith('.json')]
assert len(sites)==6
for p in sites:
 site=p.split('/')[-1][:-5]
 pool=read(p)['start_pool'].split(':')[1]
 location=read(d+'worldgen/template_pool/'+pool+'.json')['elements'][0]['element']['location'].split(':')[1]
 raw=gzip.decompress(z.read(d+'structure/'+location+'.nbt'))
 assert b'_boss' in raw
 for suffix in ('','_vault'):
  name='chests/'+site+suffix
  assert name.encode() in raw
  for group in read(d+'loot_table/'+name+'.json')['pools']:
   for entry in group['entries']:check(entry['name'])
for p in files:
 if p.startswith(d+'recipe/') and p.endswith('.json'):
  r=read(p)
  for i in r.get('ingredients',[]):check(i.get('item',''))
for ns in ['workshoparms','waboss']:
 for e in read('assets/'+ns+'/sounds.json').values():
  for sound in e['sounds']:
   key=sound if isinstance(sound,str) else sound['name']
   if key.startswith(('workshoparms:','waboss:')):assert 'assets/'+key.replace(':','/sounds/')+'.ogg' in files,key
print('OK: six structure/pool/NBT chains, 12 loot tables, ingredient models and sound files')
