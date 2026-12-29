"""Bake the Sunfall rail cradle and its capsule using Techguns texture islands."""
import json
from pathlib import Path
dest=Path(__file__).resolve().parents[1]/'src/main/resources/assets/workshoparms/models/item'
elements=[]
def box(x,y,z,X,Y,Z,uv):
    elements.append(dict(**{'from':[x,y,z]},to=[X,Y,Z],faces={f:dict(uv=uv,texture='#body') for f in ['north','south','east','west','up','down']}))
def display(yaw,pitch,roll,x,y,z,s):
    return dict(rotation=[pitch,yaw,roll],translation=[x,y,z],scale=[s]*3)
def write(name,displays):
    data=dict(textures=dict(body='workshoparms:item/'+name,particle='#body'),display=displays,elements=elements)
    (dest/(name+'.json')).write_text(json.dumps(data,separators=(',',':'))+'\n')
    elements.clear()
plate=[.6,5.3,5.1,9.1]
green=[8,5.4,13.25,8.9]
iron=[5,10,7,12.75]
brass=[1.28,.3,1.45,2]
vent=[7.6,11.2,10.4,13.25]
sight=[4.25,2.6,6.15,4]
red=[9.95,.3,10.3,.68]
black=[.25,9.9,2,12.5]
# Shoulder stock, counterweight, receiver and trigger guard
box(-5,5,5.8,-3.8,12,10.2,black)
box(-3.8,7,6,1,11,10,green)
box(-3.4,6,6.5,0,7,9.5,vent)
box(0,6,5,10,11,11,plate)
box(1.5,1.2,6.9,3.8,6,9.1,iron)
box(1.2,1,6.65,4.2,1.6,9.35,black)
box(4.3,5,7.6,4.9,6,8.4,brass)
box(3.8,4.1,7.45,6,4.45,8.55,iron)
box(5.7,4.4,7.45,6,6,8.55,iron)
box(9,3,6.9,11.3,7,9.1,black)
box(9,5,6.8,11.3,5.4,9.2,brass)
# Forked rails with inset cooling vents, charge indicators and separate recoil buffers
box(10,7,6.5,21.5,8.25,9.5,iron)
for z in [4.9,9.45]:
    box(9.9,7.4,z,22.5,9.4,z+1.65,green)
    box(11,9.4,z+.3,22,9.75,z+1.35,black)
    box(20.4,7.2,z-.18,21.2,9.55,z+1.83,brass)
    box(22,7.1,z-.25,23,10,z+1.9,iron)
for z in [4.65,11]:
    box(1,7,z,5,9,z+.35,sight)
    box(6,7,z,9.6,9.6,z+.35,vent)
    box(12,7.8,z,18.7,9,z+.35,vent)
# Raised chamber with a transverse lock and a red reflex optic
box(.4,11,5.65,9.6,12.3,10.35,green)
box(7.6,10,4.8,8.4,12.6,11.2,iron)
box(7.7,12.6,5.4,8.3,12.85,10.6,brass)
box(2,12.3,7,5,12.8,9,black)
box(2.6,12.8,7,4.4,14.05,9,iron)
box(2.5,13,7.35,2.65,13.85,8.65,red)
write('sunfall',dict(gui=display(-29,25,29,0,0,0,.52),ground=display(0,0,0,0,2,0,.37),
    fixed=display(0,0,0,0,0,0,.54),**{mode+'_'+hand+'hand':display(90,0,0,0,y,z,s)
    for mode,y,z,s in [('firstperson',1,-3,.74),('thirdperson',3,-4,.83)] for hand in ['right','left']}))
yellow=[.12,.1,.8,1.75]
orange=[2.04,.1,2.22,2.4]
dark=[7.6,.65,9.4,2.6]
gold=[.1,5.2,1.1,7.4]
box(5,4,5,11,11,11,yellow)
box(5.5,11,5.5,10.5,13,10.5,gold)
box(6.5,13,6.5,9.5,14.3,9.5,orange)
box(4.8,9,4.8,11.2,10,11.2,dark)
box(4.8,5,4.8,11.2,5.6,11.2,orange)
box(6.5,1,6.5,9.5,4,9.5,dark)
box(5.8,.5,5.8,10.2,1.4,10.2,gold)
for i in [4,9.5]:
    box(i,.8,7.5,i+2.5,4,8.5,orange)
    box(7.5,.8,i,8.5,4,i+2.5,orange)
write('sun_core',dict(gui=display(25,22,-30,0,0,0,.96),ground=display(0,0,90,0,3,0,.5)))
