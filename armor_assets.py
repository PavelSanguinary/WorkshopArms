from pathlib import Path
import json,numpy as np
from PIL import Image, ImageDraw,ImageFont,ImageColor
a=Path("src/main/resources/assets/workshoparms")
ids='fur hide bone gambeson mail plate light heavy tactical assault medic engineer'.split()
names='Меховая|Охотник|Костяная|Гамбезон|Кольчуга|Рыцарь|Разведчик|Тяжёлый штурм|Тактик|Штурмовик|Медик|Инженер'.split('|')
colors=['815d43 ffdeae 352722 563529 c98b5c','8e472c fba947 2a2523 683921 b78048','d5c9ab f4e6c4 493127 644339 9a7556','954339 fbc97c 392132 732e33 c79a61','889baa dba54e 252d3c 27445c bdc9d1','9caaba f4bb57 273446 70323a d6e2ea','586446 c2d468 202b27 474934 879470','354250 f89a35 121922 232831 667689','314655 57dbee 101c2a 283240 607888','533941 f55e38 1d1b24 2e2633 967076','e5e2d6 e4334e 193339 246368 a3b9b9','bf7635 ffcb54 221e29 513829 928375']
def rgb(s):return np.array(ImageColor.getrgb('#'+s),float)
def atlas(n):
 im=Image.new('RGBA',(256,128))
 for i,c in enumerate(colors[n].split()+['44fdd2']):
  col=rgb(c)
  for y in range(54):
   for x in range(48):
    k=.99+(((x*7+y*19+x*y*5+n)%13)-6)*.013
    if i==3:k*=.76+.19*((x+y)%2)
    if i==0 and n==0:k+=.085*((x*x+y*7+x*y)%6-3)
    elif i==0 and n==4:k+=.22*((x+y//2)%2)-.18*(y%2)
    elif i==0 and n==3:k-=.3*((x+y)%5==0 or (x-y)%5==0)
    elif i==0 and n==1:k-=.14*(y%4==0)
    elif i==0 and n in (6,8):k+=.05*((x//2+y//3+x*y//9)%4-2)
    elif i in (0,2,4):
     k+=.17*(y%5==1)-.19*(y%5==0)-.12*(x%7==0)
     if x%7==1 and y%5==2:k+=.21
    if i==5:k*=1.4 if y%3==0 else .85
    im.putpixel((i%5*48+x,i//5*64+y),tuple(np.clip(col*k,0,255).astype(int))+(255,))
 return im
def render(mesh,tex,sz,zoom,anchor,theta=.44):
 # Orthographic projection of the baked Minecraft quad stream with pixel UVs and a depth buffer.
 im=np.zeros((sz[1],sz[0],4),np.uint8);Z=np.ones(im.shape[:2])*1e4
 c,s=np.cos(theta),np.sin(theta);t=.12
 R=np.array([[c,0,s],[-s*t,1,c*t],[-s,-t,c]])
 uv=np.array(tex)
 for q in mesh:
  p=q[:,:3]@R.T
  normal=np.cross(p[1]-p[0],p[2]-p[0])
  if normal[2]>=0:continue
  normal/=np.linalg.norm(normal)
  light=.74+.34*normal.dot([.35,-.52,-.72])
  p[:,:2]=p[:,:2]*zoom+anchor
  L,T=np.maximum(0,np.floor(p[:,:2].min(axis=0))).astype(int)
  H,B=np.minimum(sz,np.ceil(p[:,:2].max(axis=0))).astype(int)
  if H<=L or B<=T:continue
  yy,xx=np.mgrid[T:B,L:H];xx=xx+.5-p[0,0];yy=yy+.5-p[0,1]
  u=p[1]-p[0];v=p[3]-p[0];det=u[0]*v[1]-v[0]*u[1]
  f=(xx*v[1]-yy*v[0])/det;g=(yy*u[0]-xx*u[1])/det
  z=p[0,2]+u[2]*f+v[2]*g;depth=Z[T:B,L:H]
  mask=(f>=0)&(f<=1)&(g>=0)&(g<=1)&(z<depth)
  if not mask.any():continue
  xy=(q[0,3:]+f[mask,None]*(q[1,3:]-q[0,3:])+g[mask,None]*(q[3,3:]-q[0,3:])).astype(int)
  pix=uv[xy[:,1],xy[:,0]].copy();assert (pix[:,3]>0).all()
  pix[:,:3]=np.clip(pix[:,:3]*light,0,255)
  im[T:B,L:H][mask]=pix;depth[mask]=z[mask]
 return Image.fromarray(im)
sheet=Image.new('RGB',(1440,1470),'#0c141d');pen=ImageDraw.Draw(sheet)
def txt(x,y,s,size,col):
 font=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',size);pen.text((x,y),s,font=font,fill=col)
txt(44,24,'WORKSHOP  /  ARMS',38,'#eff6fd');txt(1044,35,'3.6.0-WA    /    БРОНЯ',23,'#68d9cc')
data=np.fromfile('mesh.bin',dtype='>f4');parts=[];start=0
for end in np.flatnonzero(np.isnan(data)):
 parts.append(data[start:end].reshape(-1,4,5));start=end+1
assert len(parts)==48
for n,key in enumerate(ids):
 if key in ("plate","heavy"):continue  # Exported by art/alpha1
 tex=atlas(n)
 for layer in [1,2]:tex.save(a/f'textures/models/armor/{key}_layer_{layer}.png')
 group=parts[n*4:n*4+4];x=30+346*(n%4);y=98+n//4*450
 pen.rectangle((x,y,x+335,y+438),'#192530')
 pen.rectangle((x+12,y+14,x+15,y+35),'#'+colors[n].split()[1])
 txt(x+27,y+12,names[n],20,'#ecf2f4')
 pen.ellipse((x+63,y+384,x+279,y+409),'#111a22')
 pic=render(np.concatenate(group),tex,(330,385),10,(167,124))
 sheet.paste(pic,(x+1,y+43),pic)
 for k,part in enumerate(group):
  thumb=render(part,tex,(112,112),4.5,(56,56-[ -4,5.7,16,22][k]*4.5))
  thumb=thumb.crop(thumb.getbbox());thumb.thumbnail((30,30),Image.Resampling.LANCZOS)
  out=Image.new('RGBA',(32,32));out.paste(thumb,((32-thumb.width)//2,(32-thumb.height)//2));out.save(a/f"textures/item/{key}_{['helm','vest','legs','boots'][k]}.png")
sheet.save('WorkshopArms-3.6.0-WA-armor.png')
gear=Image.new('RGB',(128,64))
for x in range(128):
 for y in range(64):
  gear.putpixel((x,y),tuple(np.clip(rgb(['4e6476','ffae39','192433','4af9cf'][x//32])*(.82+.22*(y%4==1)+.13*(x%3==0)),0,255).astype(int)))
gear.save(a/'textures/gear.png')
for k in ['jetpack','night_optics']:
 pic=Image.new('RGBA',(16,16));draw=ImageDraw.Draw(pic)
 def box(x,y,w,h,c):draw.rectangle((x,y,x+w-1,y+h-1),'#'+c)
 if k=='jetpack':
  box(4,1,8,12,'162334');box(7,3,2,7,'6edfd9')
  for x in [0,10]:
   box(x,2,6,12,'101d2c');box(x+1,3,4,8,'597285');box(x+1,4,1,6,'abcad5')
   for y in [4,10]:box(x,y,6,1,'ef9e34')
   box(x+1,14,4,1,'5af1de')
 else:
  box(0,2,16,6,'324257');box(1,3,14,4,'000000');box(6,5,4,5,'526170')
  for x in [0,9]:
   box(x,6,7,7,'121d27');box(x+1,7,5,5,'107775');box(x+2,8,3,3,'64ffb5');box(x+2,8,1,1,'ffffff')
 pic.save(a/f'textures/item/{k}.png')
 (a/f'models/item/{k}.json').write_text(json.dumps(dict(parent='minecraft:item/generated',textures=dict(layer0='workshoparms:item/'+k))))
for l in ['ru_ru','en_us']:
 f=a/f'lang/{l}.json';s=json.loads(f.read_text());s['item.workshoparms.jetpack']='Реактивный ранец' if l=='ru_ru' else 'Jetpack';s['item.workshoparms.night_optics']='Очки ночного видения' if l=='ru_ru' else 'Night vision goggles';f.write_text(json.dumps(s,ensure_ascii=False,indent=1))
