"""Generate Workshop Arms expeditions. Standalone deterministic 1.21.1 data pack resources."""
import gzip,struct,json
from pathlib import Path
from collections import deque
root=Path(__file__).resolve().parent/'src/main/resources/data/workshoparms'
def write(path,obj):
 p=root/(path+'.json');p.parent.mkdir(exist_ok=True,parents=True)
 p.write_text(json.dumps(obj,indent=2)+'\n')
def tag(n):
 return {bool:1,int:3,float:6,str:8,list:9,dict:10}[type(n)]
def encode(n):
 if isinstance(n,str):
  b=n.encode();return struct.pack('>H',len(b))+b
 if isinstance(n,dict):
  return b''.join(bytes([tag(v)])+encode(k)+encode(v) for k,v in n.items())+b'\0'
 if isinstance(n,list):
  assert len(set(map(tag,n)))<=1
  return struct.pack('>Bi',tag(n[0]) if n else 0,len(n))+b''.join(map(encode,n))
 return struct.pack({1:'>b',3:'>i',6:'>d'}[tag(n)],n)
def ident(key):return key if ':' in key else 'minecraft:'+key
def wa(key):return 'workshoparms:'+key
def save(name):
 # Keep solid blocks ahead of dependent blocks (ladders, rails etc.) and tile entities.
 states=[];palette={};blocks=[]
 for (x,y,z),(key,props,nbt) in sorted(grid.items(),key=lambda q:(q[1][2]!=None,q[1][0] in ('ladder','rail','lever'),q[0][1])):
  state={'Name':ident(key)}
  if props:state['Properties']=props
  h=json.dumps(state,sort_keys=True)
  if h not in palette:palette[h]=len(states);states.append(state)
  b=dict(pos=[x,y,z],state=palette[h])
  if nbt:b['nbt']=nbt
  blocks.append(b)
 obj=dict(DataVersion=3955,size=[39,23,45],palette=states,blocks=blocks,entities=entities)
 p=root/'structure'/f'{name}.nbt';p.parent.mkdir(exist_ok=True,parents=True)
 p.write_bytes(gzip.compress(b'\x0a\0\0'+encode(obj),mtime=0))
def put(x,y,z,key,nbt=None,**props):
 assert 0<=x<39 and 0<=z<45 and 0<=y<23
 grid[x,y,z]=(key,props,nbt)
def fill(x,y,z,X,Y,Z,b,**props):
 for i in range(x,X+1):
  for j in range(y,Y+1):
   for k in range(z,Z+1):put(i,j,k,b,**props)
def mob(x,z,key):
 weapon={"pillager":"crossbow","vindicator":"iron_axe","skeleton":"bow","stray":"bow"}.get(key)
 entities.append(dict(pos=[x+.5,1.,z+.5],blockPos=[x,1,z],nbt=dict(id=ident(key),PersistenceRequired=True,Rotation=[180.,0.])))
 if weapon:entities[-1]["nbt"]["HandItems"]=[dict(id=ident(weapon),count=1),{}]
def chest(x,z,vault=False):
 put(x,1,z,'chest',dict(id='minecraft:chest',LootTable=wa('chests/'+name+('_vault' if vault else ''))),facing='north' if z>22 else 'south')
 chests.append((x,z))
def loot(vault):
 def item(key,count=1,weight=1):
  v={'type':'minecraft:item','name':ident(key),'weight':weight}
  if count>1:v['functions']=[dict(function='minecraft:set_count',count=dict(type='minecraft:uniform',min=1,max=count))]
  return v
 def pool(entries,rolls=1,chance=1):
  v=dict(rolls=rolls,entries=entries)
  if chance!=1:v['conditions']=[dict(condition='minecraft:random_chance',chance=chance)]
  return v
 pools=[pool([item(wa('tech_scrap'),4 if vault else 2)]),pool([item(wa('ammo_'+ammo),8 if vault else 4)]),
  pool([item(material,4,5),item('redstone',7,3),item('copper_ingot',5,3),item('golden_carrot',3,2),item('iron_ingot',4,4)],3 if vault else 2)]
 if vault:
  pools.extend([pool([item('diamond',2,4),item('golden_apple',2,4),item('ancient_debris',1,1)]),pool([item(wa('sun_core'))],chance=.15),pool([item(wa('sunfall'))],chance=.025)])
 write('loot_table/chests/'+name+('_vault' if vault else ''),dict(type='minecraft:chest',pools=pools))
def test():
 # Two-block height, no breaking, no jumping or walking through hazards.
 def clear(x,z):
  return all(grid.get((x,y,z),('wall',))[0] in ('air','ladder') for y in (1,2)) and grid[x,0,z][0] not in ('magma_block','lava')
 q=deque([(19,3)]);seen=set(q)
 while q:
  a,b=q.popleft()
  for v in [(a-1,b),(a+1,b),(a,b-1),(a,b+1)]:
   if v not in seen and clear(*v):seen.add(v);q.append(v)
 for x,z in chests:
  assert grid[x,1,z][0]=='chest' and grid[x,2,z][0]=='air'
  assert any(abs(x-a)+abs(z-b)==1 for a,b in seen),(name,x,z)
 for e in entities:
  x,_,z=e['blockPos'];assert (x,z) in seen,(name,x,z)
 for x in range(17,22):
  for z in range(31,36):
   assert all(grid[x,y,z][0]=='air' for y in range(1,7))
 assert len(chests)==5 and len(entities)==7
 print(name,len(grid),'blocks,',len(seen),'walkable cells, four caches + vault, six guards + boss')
sites=[
 ('military_bunker','assault','stone_bricks','polished_andesite','green_concrete','yellow_concrete','pillager','vindicator','rail','iron_ingot'),
 ('robotic_complex','robot','polished_deepslate','smooth_stone','orange_concrete','black_concrete','skeleton','stray','laser','quartz'),
 ('bio_lab','mutant','white_concrete','smooth_quartz','lime_concrete','green_stained_glass','husk','cave_spider','plasma','slime_ball'),
 ('energy_complex','reactor','deepslate_tiles','polished_tuff','oxidized_copper','cyan_stained_glass','stray','skeleton','emp','glowstone_dust'),
 ('research_center','commander','smooth_quartz','blue_terracotta','light_blue_concrete','blue_stained_glass','pillager','vindicator','sonic','amethyst_shard'),
 ('unknown_site','signal','polished_blackstone_bricks','end_stone_bricks','purple_concrete','tinted_glass','endermite','enderman','plasma','ender_pearl')]
write('worldgen/structure_set/expeditions',dict(placement=dict(type='minecraft:random_spread',salt=13474537,spacing=26,separation=11),structures=[dict(structure=wa(row[0]),weight=w) for row,w in zip(sites,[6,5,5,4,4,3])]))
write('tags/worldgen/biome/expeditions',dict(replace=False,values=[ident(k) for k in 'plains sunflower_plains snowy_plains desert savanna forest flower_forest birch_forest taiga snowy_taiga dark_forest old_growth_birch_forest sparse_jungle meadow'.split()]))
for i,(name,boss,wall,floor,accent,trim,guard,elite,ammo,material) in enumerate(sites):
 grid={};entities=[];chests=[]
 write('worldgen/structure/'+name,dict(type='minecraft:jigsaw',biomes='#workshoparms:expeditions',start_pool=wa(name),size=1,step='surface_structures',terrain_adaptation='none',project_start_to_heightmap='WORLD_SURFACE_WG',start_height=dict(absolute=-11),max_distance_from_center=64,use_expansion_hack=False,spawn_overrides={},liquid_settings='ignore_waterlogging'))
 write('worldgen/template_pool/'+name,dict(fallback='minecraft:empty',elements=[dict(weight=1,element=dict(element_type='minecraft:single_pool_element',location=wa(name),projection='rigid',processors=dict(processors=[])))]))
 loot(False);loot(True)
 # Lower deck, with sealed ceiling and subfloor. Mark two independent paths through the facility.
 for x in range(39):
  for z in range(45):
   edge=x in (0,38) or z in (0,44)
   put(x,0,z,wall if edge else accent if x in (16,22) or z in (10,22) else floor)
   put(x,8,z,'sea_lantern' if x%7==5 and z%7==4 else wall)
   for y in range(1,8):put(x,y,z,(accent if y==4 else wall) if edge else 'air')
 for x in (14,24):
  fill(x,1,1,x,7,21,wall)
  for z in (5,16):
   fill(x,1,z-1,x,4,z+1,'air');fill(x,5,z-1,x,5,z+1,trim)
 for x,X in [(1,13),(25,37)]:
  fill(x,1,10,X,7,10,wall)
  fill(x+4,1,10,x+6,4,10,'air')
  fill(x+8,2,10,x+11,4,10,'glass')
 fill(1,1,22,37,7,22,wall)
 # Central observation window requires a detour through the appropriate side wing.
 fill(16,2,22,22,4,22,'tinted_glass')
 for x in (6,32):
  if (x==6)==(i%2==0) or i in (0,4):fill(x-1,1,22,x+1,4,22,'air')
  else:fill(x-1,1,22,x+1,4,22,'iron_bars')
  fill(x-2,5,22,x+2,5,22,accent)
 # Above-ground access hut with a protected ladder, marked paths and site-specific skyline.
 fill(15,8,1,23,16,8,wall);fill(16,9,2,22,15,7,'air')
 fill(16,11,2,22,11,7,floor)
 fill(18,12,1,20,14,8,'air')
 fill(15,12,4,23,14,5,'air')
 fill(17,8,2,21,10,6,wall)
 fill(18,8,3,20,11,5,'air')
 fill(18,1,2,20,7,2,wall)
 for y in range(1,12):put(19,y,3,'ladder',facing='south')
 for x in (15,23):
  for z in (1,8):
   fill(x,12,z,x,17,z,accent);put(x,17,z,'sea_lantern')
 fill(16,16,2,22,16,7,accent)
 put(19,15,3,'sea_lantern')
 if i==0:
  fill(17,17,3,21,17,6,'mud_bricks');fill(19,18,5,19,21,5,'iron_bars')
 elif i==1:
  for x in (17,21):fill(x,17,3,x,19,5,'polished_basalt');put(x,20,4,'magma_block')
 elif i==2:
  fill(17,17,3,21,17,5,'lime_stained_glass');fill(18,18,4,20,18,4,'verdant_froglight')
 elif i==3:
  for x in (17,21):fill(x,17,4,x,20,4,'copper_block');put(x,21,4,'lightning_rod')
 elif i==4:
  fill(19,17,4,19,19,4,'iron_block');fill(17,20,3,21,20,5,'quartz_block');put(19,21,4,'end_rod')
 else:
  for y in range(17,22):fill(19-abs(y-19),y,4,19+abs(y-19),y,4,'crying_obsidian')
  put(19,19,3,'ochre_froglight')
 # Four staffed workrooms: stockroom / workbench, themed exhibits, hidden rear stash, sentry line.
 for x in (2,26):
  for z in (2,12):
   fill(x,1,z,x+2,1,z,'polished_andesite')
   put(x,2,z,['smithing_table','grindstone','brewing_stand','blast_furnace','cartography_table','enchanting_table'][i])
   put(x+1,2,z,'lantern')
   chest(x+3,z)
   for a in (x,x+10):
    fill(a,1,z+5,a,6,z+5,accent);put(a,4,z+5,'sea_lantern')
   for a in (x+2,x+8):
    b=z+3
    if i==0:
     fill(a-1,1,b,a+1,1,b+1,'spruce_planks')
     fill(a-1,2,b,a+1,2,b,'green_wool');put(a,3,b,'target')
    elif i==1:
     fill(a,1,b,a,5,b,'polished_basalt');fill(a-1,4,b,a+1,4,b,'iron_block')
     put(a,3,b-1,'observer',facing='north');put(a,2,b-1,'anvil')
     fill(a-1,1,b+2,a+1,1,b+2,'rail',shape='east_west')
    elif i==2:
     fill(a-1,1,b-1,a+1,5,b+1,'lime_stained_glass')
     fill(a,1,b,a,4,b,'slime_block' if z==2 else 'honey_block')
     put(a,5,b,'verdant_froglight');put(a,1,b-1,'moss_block')
    elif i==3:
     fill(a,1,b,a,7,b,'cut_copper');fill(a-1,5,b,a+1,5,b,'exposed_copper')
     fill(a,2,b-1,a,4,b-1,'sea_lantern');put(a,1,b-1,'copper_grate')
    elif i==4:
     fill(a,1,b-1,a,4,b+1,'bookshelf');put(a,1,b+2,'lectern')
     put(a,3,b,'chiseled_bookshelf')
    else:
     fill(a,1,b,a,4,b,'obsidian');put(a,4,b,'respawn_anchor');put(a,6,b,'amethyst_block')
     fill(a-1,0,b-1,a+1,0,b+1,'purple_stained_glass');put(a,0,b,'sea_lantern')
   mob(x+6,z+4,guard if z==2 else elite)
 # Lower arena and perimeter service rooms. Side passages have independent access to the main floor.
 for x in (8,30):
  fill(x,1,23,x,7,43,wall)
  for z in (26,39):
   fill(x,1,z-1,x,4,z+1,'air');put(x,5,z,'sea_lantern')
  fill(x,2,30,x,4,35,'glass')
 for x in (3,35):
  mob(x,32,elite)
  for z in range(28,39,3):
   fill(x,1,z,x+1,2,z,'polished_deepslate');put(x,3,z,trim)
 for x in range(9,30):
  for z in range(23,44):
   r=(x-19)**2+(z-33)**2
   if 44<=r<=57:put(x,0,z,accent)
   if 19<=r<=24:put(x,0,z,'sea_lantern')
   if i==5 and 65<=r<=86 and (x+z)%2:put(x,0,z,'magma_block')
 for x in (13,25):
  for z in (27,39):
   if i==0:
    fill(x-2,1,z,x+2,1,z,'mud_bricks');fill(x-1,2,z,x,2,z,'mud_bricks')
    put(x,1,z+1,'target')
   if i==1:
    fill(x,1,z,x,7,z,'polished_basalt');fill(x-1,5,z,x+1,6,z,accent)
    fill(x,6,27,x,6,39,'iron_block');put(x,4,z,'shroomlight')
   if i==2:
    fill(x-1,0,z-1,x+1,0,z+1,'slime_block')
    put(x,1,z,'moss_block');fill(x,2,z,x,4,z,'azalea_leaves',persistent='true')
    put(x,1,z+1,'cobweb')
   if i==3:
    fill(x-1,1,z-1,x+1,5,z+1,'cyan_stained_glass');fill(x,1,z,x,5,z,'sea_lantern')
    fill(x-1,6,z-1,x+1,6,z+1,'cut_copper');put(x,7,z,'lightning_rod')
    fill(x-1,0,z+2,x+1,0,z+2,'magma_block')
   if i==4:
    fill(x-1,1,z-1,x+1,1,z+1,'blue_concrete');fill(x,2,z,x,4,z,'quartz_pillar')
    fill(x-1,3,z+1,x+1,4,z+1,'blue_stained_glass')
   if i==5:
    for y in range(1,7):put(x+(1 if y%3==0 else 0),y,z,'crying_obsidian')
    put(x,3,z,'amethyst_block')
 # Concealed vault under rear gallery, linked to adjacent service wings.
 fill(15,1,41,23,4,41,wall);fill(16,2,41,22,3,41,accent)
 fill(14,5,41,24,5,43,wall);chest(19,43,True)
 mob(19,33,wa(boss+'_boss'))
 test();save(name)
