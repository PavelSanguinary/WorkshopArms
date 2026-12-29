from pathlib import Path
from PIL import Image
import sys, zipfile, io
jar=Path(sys.argv[1]);previous=Path(sys.argv[2]) if len(sys.argv)>2 else None
keys='fur hide bone gambeson mail plate light heavy tactical assault medic engineer guard advanced marine terminator'.split()
prefix='assets/workshoparms/textures/models/armor/'
def face_rects(u,v,w,h,d):
 return [(u+d,v,w,d),(u+d+w,v,w,d),(u,v+d,d,h),(u+d,v+d,w,h),(u+d+w,v+d,d,h),(u+2*d+w,v+d,w,h)]
with zipfile.ZipFile(jar) as z:
 old=zipfile.ZipFile(previous) if previous else None
 for key in keys:
  for layer in (1,2):
   name=f'{prefix}{key}_layer_{layer}.png'
   im=Image.open(io.BytesIO(z.read(name))).convert('RGBA')
   s=im.width//256
   before=Image.open(io.BytesIO(old.read(name))).convert('RGBA') if old else None
   for r in face_rects(192,110,9,3,5)+face_rects(220,100,5,13,5):
    x,y,w,h=(n*s for n in r)
    assert im.crop((x,y,x+w,y+h)).getchannel('A').getextrema()==(255,255)
    if before:
     assert before.crop((x,y,x+w,y+h)).getchannel('A').getextrema()==(0,0)
     before.paste(im.crop((x,y,x+w,y+h)),(x,y))
   if before:assert before.tobytes()==im.tobytes(),name
 print('OK: 32 atlases; every new face opaque; prior pixels unchanged' if old else 'OK: 32 atlases; every new face opaque')
