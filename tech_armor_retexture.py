"""Transfer material panels from the user-supplied Techguns 2 archive onto WA's UV nets.
Run against the original alpha.5 atlases (or use --base pointing to that resource directory).
"""
import argparse, re, math, zipfile, io
from pathlib import Path
from PIL import Image,ImageEnhance
p=argparse.ArgumentParser()
p.add_argument('zip',type=Path)
p.add_argument('--base',type=Path,default=Path('art/alpha51/base_textures'))
args=p.parse_args()
assets=Path('src/main/resources/assets/workshoparms/textures')
out=assets/'models/armor'
sources=assets/'techguns/armor'
sources.mkdir(parents=True,exist_ok=True)
# Rectangles cut from actual texture sheets. Shell, dark joints, accent plates, visor.
suits={
 12:('guard','t2_combat_wood_layer_1',{'shell':(16,0,32,16),'joint':(1,53,15,62),'accent':(44,40,58,47),'visor':(18,21,30,26)}),
 13:('advanced','t3_exo_layer_1',{'shell':(16,0,32,16),'joint':(32,48,47,56),'accent':(13,76,31,85),'visor':(16,22,31,26)}),
 14:('marine','powerarmor',{'shell':(139,92,177,110),'joint':(93,54,109,70),'accent':(208,72,218,78),'visor':(39,4,48,14)}),
 15:('terminator','powerarmor_mk2_darkgrey',{'shell':(144,96,158,106),'joint':(17,82,31,90),'accent':(96,49,112,58),'visor':(33,5,45,15)})
}
java=Path('src/main/java/workshop/TechArmor.java').read_text()
with zipfile.ZipFile(args.zip) as z:
 for setid,(key,name,patches) in suits.items():
  data=z.read('Techguns2-master/src/main/resources/assets/techguns/textures/models/armor/'+name+'.png')
  (sources/(name+'.png')).write_bytes(data)
  src=Image.open(io.BytesIO(data)).convert('RGBA')
  original=Image.open(args.base/(key+'_layer_1.png')).convert('RGBA')
  atlas=original.copy()
  section=java.split('if(set=='+str(setid)+')')[1].split('if(set==')[0]
  covered=set(); count=0
  for line in section.splitlines():
   m=re.search(r'box\(root.getChild\("([^"]+)"\),"([a-z]+)\d+",(\d+),(\d+),',line)
   if not m:continue
   bone,mat,u,v=m.groups();u,v=int(u),int(v)
   dims=re.findall(r'(-?\d+(?:\.\d+)?)f',line)
   # The last three floats are the uninflated box dimensions (before slim flag).
   w,h,d=[math.ceil(float(x)) for x in dims[-3:]]
   if (u,v) in covered:continue
   covered.add((u,v))
   if mat in ('ice','amber','red','glass'):continue # retain original WA lights
   kind='joint' if mat in ('black','cloth','leather','iron','mail') else 'accent' if mat in ('sand','teal','copper') or (mat=='ivory' and setid==14) else 'shell'
   if mat=='black' and bone=='head' and w>=5 and h<=3:kind='visor'
   patch=src.crop(patches[kind])
   for du,dv,W,H in [(d,0,w,d),(d+w,0,w,d),(0,d,d,h),(d,d,w,h),(d+w,d,d,h),(2*d+w,d,w,h)]:
    x,y=4*(u+du),4*(v+dv); W,H=4*W,4*H
    if W<=0 or H<=0:continue
    face=original.crop((x,y,x+W,y+H))
    # Nearest sampling retains original pixel art. Some source UVs are transparent:
    # composite onto the existing fully opaque face, retaining its edge/lighting.
    panel=patch.resize((W,H),Image.Resampling.NEAREST)
    panel=Image.alpha_composite(face,panel)
    # Keep a little of the WA edge shading and established suit colours.
    weight=.82 if key!='marine' else .68
    if key=='terminator' and kind=='accent':weight=.40
    if key=='marine' and kind=='shell':
     tinted=Image.new('RGBA',panel.size,(52,77,120,255))
     panel=Image.blend(panel,tinted,.26)
    result=Image.blend(face,panel,weight)
    atlas.paste(result,(x,y))
    count+=1
  assert count>70,(key,count)
  for layer in (1,2):atlas.save(out/(key+'_layer_'+str(layer)+'.png'))
  print(key,name,count,'UV faces adapted')
