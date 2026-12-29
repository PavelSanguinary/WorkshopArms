"""Generate new waist and lining UVs using the existing under-suit fabric.
Run once on alpha.6.1 resources (or regenerate with --base from a backup).
Existing allocated UVs may not be overwritten."""
from PIL import Image
from pathlib import Path
import re, math, statistics, argparse
a=argparse.ArgumentParser()
a.add_argument('--base',type=Path)
args=a.parse_args()
root=Path('src/main/resources/assets/workshoparms/textures/models/armor')
names='fur hide bone gambeson mail plate light heavy tactical assault medic engineer guard advanced marine terminator'.split()
def net(w,h,d):
 return [(d,0,w,d),(d+w,0,w,d),(0,d,d,h),(d,d,w,h),(d+w,d,d,h),(2*d+w,d,w,h)]
def old_core(n):
 if n<12 and n not in (5,7):
  hashcode=0
  for ch in 'thigh':hashcode=31*hashcode+ord(ch)
  return 144,hashcode%2*26,4,5,5
 fn='AlphaArmor.java' if n<12 else 'TechArmor.java'
 src=Path('src/main/java/workshop',fn).read_text()
 sections=src.split('if(slot==EquipmentSlot.LEGS)')
 section=sections[(0 if n==5 else 1) + 1 if n<12 else n-11]
 m=re.search(r'"(?:cloth|mail|black)\d+",(\d+),(\d+),([^;]+)',section)
 assert m,(n,section[:400])
 floats=re.findall(r'([\d.]+)f',m[3])
 return int(m[1]),int(m[2]),*(math.ceil(float(x)) for x in floats[-3:])
for n,key in enumerate(names):
 for layer in (1,2):
  name=f'{key}_layer_{layer}.png'
  im=Image.open((args.base or root)/name).convert('RGBA');scale=im.width//256
  u,v,w,h,d=old_core(n)
  # Sample an existing opaque portion of the under-suit front. Keep its material palette.
  patch=im.crop(((u+d)*scale,(v+d)*scale,(u+d+w)*scale,(v+d+h)*scale))
  px=[p for p in patch.getdata() if p[3]==255]
  assert px,key
  px.sort(key=lambda p:sum(p[:3]))
  shades=[px[int((len(px)-1)*q)] for q in (.25,.48,.73)]
  # All three values come from this set, with modest separation when the source is uniform.
  shades=[tuple(max(0,min(255,c+off)) for c in p[:3])+(255,) for p,off in zip(shades,(-5,0,6))]
  for u,v,w,h,d in [(192,110,9,3,5),(220,100,5,13,5)]:
   for side,(dx,dy,W,H) in enumerate(net(w,h,d)):
    for y in range(H*scale):
     for x in range(W*scale):
      X=(u+dx)*scale+x;Y=(v+dy)*scale+y
      assert im.getpixel((X,Y))[3]==0,(key,X,Y)
      # Simple fabric surfaces, with a top edge on the waist and a shaded lower edge.
      t=1
      if side==1 or (y>=H*scale-scale and H>=3):t=0
      if side==0 or (w==9 and side>=2 and y<scale):t=2
      im.putpixel((X,Y),shades[t])
  im.save(root/name)
 print(key,old_core(n))
