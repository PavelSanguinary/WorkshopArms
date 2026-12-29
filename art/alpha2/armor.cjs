// Original shells for the four technology tiers, in player bone coordinates.
module.exports=function suit(id){
 const guard=id===12,tech=id===13,power=id===14,siege=id===15;
 const shell=['olive','ivory','cobalt','basalt'][id-12];
 const trim=['sand','teal','ivory','copper'][id-12];
 const glow=['amber','ice','red','glass'][id-12];
 const parts=[],sides=[-1,1];
 let slot='HEAD',bone='head';
 const box=(mat,x,y,z,w,h,d)=>{
  if(bone==='left_leg'){d+=.038;h+=.038}
  const clean=v=>+v.toFixed(3);
  parts.push({slot,bone,mat,x:clean(x),y:clean(y),z:clean(z),w:clean(w),h:clean(h),d:clean(d)});
 };
 if(guard){
  box('olive',0,-7.16,.15,9.64,3.61,9.44);
  box('olive/stud',0,-8.98,.46,8.15,1.23,8.18);
  box('olive',0,-5.88,-4.41,9.88,.78,2.12);
  box('sand',0,-6.91,-4.55,1.6,1.22,.42);
  box('olive',0,-3.45,4.06,9.27,4.46,1.55);
  for(const s of sides){
   box('olive/stud',s*4.3,-3.85,.61,1.07,4.9,7.56);
   box('leather',s*3.88,-2.58,-3.51,.58,4.88,1.83);
   box('black',s*4.84,-3.69,.25,.71,2.77,2.38);
   box('sand',s*5.13,-3.78,.21,.33,1.77,1.57);
  }
  box('leather',0,-.28,-3.98,8.09,.68,.73);
  box('black',-5.07,-6.37,1.32,.32,7.43,.36);
 }else{
  box('black',0,-4.09,0,8.64,8.49,8.68);
  box(shell,0,-6.91,.11,9.34,3.73,9.45);
  box(shell+'/stud',0,-3.88,4.21,9.27,6.91,1.43);
  box('black/mesh',0,-3.51,4.97,6.51,2.64,.49);
  box('black/mask',0,-4.31,-4.79,9.16,2.46,1.05);
  if(tech){
   box('ice',0,-4.33,-5.27,8.49,1.46,.44);
   box('ivory',0,-1.71,-4.64,6.73,2.83,1.19);
   box('teal',0,-2.49,-5.22,2.81,1.26,.45);
   box('black/vent',0,-1.12,-5.28,2.18,1.49,.29);
   for(const s of sides){
    box('teal',s*3.69,-2.08,-4.65,1.48,2.42,1.5);
    box('ivory',s*4.42,-4.39,.08,.93,6.27,8.46);
    box('teal',s*4.94,-4.29,.51,.58,2.72,4.19);
    box('ice',s*5.26,-4.24,.31,.16,.48,3.21);
    box('teal',s*2.7,-8.84,-.99,1.27,.58,7.01);
   }
  }else{
   box(shell,0,-1.55,-4.41,8.63,3.22,1.45);
   box(trim,0,-6.02,-4.81,9.24,.85,.89);
   box('iron/vent',0,-1.69,-5.44,siege?5.5:3.49,2.98,1.18);
   box(trim,0,-.36,-5.62,siege?5.62:3.67,.49,1.05);
   if(power){
    box('ivory',0,-7.23,.11,1.81,3.59,9.93);
    box('cobalt',0,-4.41,-5.13,.78,2.48,.65);
   }else{
    box('basalt',0,-8.83,.46,10.4,1.61,9.1);
    box('copper',0,-8.39,-4.43,10.47,1,1.64);
    box('basalt/mesh',0,-7.14,-4.78,4.33,1.53,.7);
   }
   for(const s of sides){
    box(glow,s*2.19,-4.42,-5.27,3.28,siege?1.28:.92,.51);
    box(shell+'/stud',s*4.54,-3.6,.24,1.36,5.94,7.74);
    box('iron',s*5.17,-3.51,.11,.84,3.83,4.11);
    box(trim,s*5.59,-3.46,.13,.43,2.17,2.7);
    box('black/rib',s*3.51,-1.73,-5.28,1.49,1.27,1.17);
   }
  }
 }
 slot='CHEST';bone='body';
 box(guard?'cloth':'black',0,5.93,0,8.67,12.01,4.72);
 box(shell+'/stud',0,4.61,0,9.1,8.69,5.65);
 box('black',0,10.64,0,9.18,1.89,5.84);
 box(trim,0,10.6,-3.03,2.67,1.37,.62);
 if(guard){
  box('olive/stud',0,4.63,-2.97,7.29,5.51,1.17);
  box('sand/badge',0,3.88,-3.68,3.88,2.49,.33);
  box('cloth/rib',0,5.3,3.21,7.41,6.98,1.77);
  for(const s of sides){
   box('leather',s*3.17,3.86,-3.05,1.17,7.7,1.41);
   box('sand',s*3.16,4.12,-3.86,1.42,1.38,.46);
   box('leather',s*2.48,4.64,4.09,.92,7.44,.71);
   for(const n of [1,3]){
    box('cloth',s*n,8.64,-3.29,1.88,3.54,1.94);
    box('olive',s*n,7.75,-3.76,1.94,1.51,1.27);
    box('leather',s*n,8.58,-4.35,.61,1.19,.33);
   }
  }
 }else if(tech){
  box('teal',0,4.26,-2.86,8.16,5.94,1.27);
  box('ivory/chevron',0,3.06,-3.58,7.82,3.32,.86);
  box('black',0,5.13,-3.87,2.48,2.41,.68);
  box('ice',0,5.12,-4.26,1.53,1.53,.28);
  for(let i=0;i<3;i++)box('ivory',0,6.95+i*1.13,-2.86,7.5-i*.58,1.08,1.04-i*.11);
  box('teal/mesh',0,5.61,3.13,4.83,9.56,1.71);
  for(const s of sides){
   box('ivory',s*2.64,5.14,3.7,1.53,8.34,1.91);
   box('ice',s*2.63,4.26,4.63,.55,4.89,.34);
   box('teal',s*3.27,10.7,-2.87,1.71,1.89,.86);
  }
 }else{
  box(shell,0,3.51,-2.94,9.48,6.26,2.48);
  box('iron/mesh',0,5.61,4.14,8.61,9.96,3.49);
  box(trim,0,.62,0,9.68,1.57,7.75);
  box('black/vent',0,4.75,5.97,4.43,6.57,1.42);
  for(let i=0;i<3;i++)box(shell,0,6.51+1.28*i,-3.04,8.23-i*.52,1.41,2.19-i*.33);
  for(const s of sides){
   box(shell+'/stud',s*3.28,5.24,5.4,2.31,9.81,3.02);
   box(trim,s*3.26,2.34,5.46,2.43,.96,3.15);
   box('black/mesh',s*3.24,6.21,6.98,1.72,4.66,.38);
   if(power){
    for(let j=0;j<3;j++)box('ivory',s*(1.35+j*1.15),4.67-j*.63,-4.25-j*.03,1.28,1.14,.51);
    box('iron',s*3.49,10.46,-2.89,1.62,2.41,1.14);
   }else{
    box('basalt',s*5.56,-1.42,1.76,1.61,6.37,7.69);
    box('copper',s*5.57,-4.36,1.74,1.69,.59,7.83);
    box('black/mesh',s*5.61,-2.28,-2.1,1.17,3.48,.44);
    box('basalt',s*3.78,.03,3.27,2.65,5.48,5.41);
    box('copper',s*3.82,-2.42,3.25,2.71,.89,5.59);
    box('iron/vent',s*2.68,3.53,-4.24,3.12,3.94,1.41);
    box('copper',s*2.67,5.32,-4.53,3.29,.51,1.11);
   }
  }
  box('black',0,3.92,-4.38,2.11,2.54,1.14);
  box(glow,0,3.93,-5.02,1.08,1.66,.38);
 }
 for(const s of sides){
  bone=s<0?'right_arm':'left_arm';
  box(guard?'cloth':'black/rib',s,3.92,0,4.26,11.88,4.37);
  if(guard||tech){
   box(shell+'/stud',s*1.19,.17,0,4.83,4.61,5.17);
   box(trim,s*1.21,1.9,0,4.9,.58,5.25);
   box(guard?'leather':'teal',s,5.97,0,4.44,1.73,4.59);
   box(shell,s,7.53,0,4.71,2.76,4.78);
   if(tech){
    box('teal',s*3.51,6.72,0,.73,4.37,3.21);
    box('ice',s*3.92,6.86,0,.14,2.89,1.37);
   }else box('sand/badge',s*3.61,-.17,0,.44,2.48,2.52);
  }else{
   box(shell+'/stud',s*1.73,.24,0,siege?6.39:5.99,siege?6.22:5.44,siege?7.66:6.61);
   if(power){
    box('cobalt',s*1.77,-2.21,0,5.12,2.19,5.52);
    box('ivory',s*1.71,2.53,0,6.13,.79,6.79);
    box('ivory/badge',s*4.78,-.21,0,.52,2.94,3.31);
   }else{
    box('basalt/rib',s*1.56,-3.03,0,5.86,1.74,6.76);
    box('basalt/stud',s*4.82,-.02,0,1.47,5.73,6.21);
    box('copper',s*5.59,-.32,0,.33,3.12,4.18);
    box('black/mesh',s*5.77,-.28,0,.26,2.26,3.24);
    for(const k of [-1,1])box('copper',s*1.76,.25,k*2.43,6.51,6.42,.78);
    box('copper/stripe',s*1.77,2.36,0,6.54,1.21,7.84);
   }
   box('iron/rib',s,4.51,0,4.94,2.29,5.02);
   box(shell+'/stud',s*1.24,7.22,0,5.13,3.58,5.64);
   box(trim,s*1.23,8.61,0,5.23,.6,5.71);
   box('black',s,9.61,0,4.66,1.29,4.73);
  }
 }
 for(const s of sides){
  bone=s<0?'right_leg':'left_leg';slot='LEGS';
  box(guard?'cloth':'black/rib',s*.11,4.23,0,4.13,8.64,4.59);
  if(guard){
   box('leather',s*.17,2.62,0,4.27,1.23,4.86);
   box('olive/stud',s*2.16,2.34,.24,1.14,3.27,3.35);
  }else{
   box(shell,s*.19,2,0,4.28,4.08,5.03);
   if(siege||power)box(trim,s*2.51,2.55,0,.89,3.99,4.26);
   if(siege)box('basalt/rib',s*.49,1.34,-2.76,3.64,2.78,1.26);
  }
  box('iron',s*.25,5.73,-2.26,3.99,3.54,1.13);
  box(shell+'/stud',s*.26,5.69,-2.89,3.56,2.86,1.04);
  box(trim,s*.23,5.16,-3.42,2.54,.57,.22);
  slot='FEET';
  box(guard?'leather':'iron',s*.18,9.44,0,4.26,5.16,4.74);
  box(guard?'black/mesh':shell,s*.19,8.81,-2.31,4.01,3.13,1.41);
  box('black',s*.19,11.83,-.66,4.38,.93,6.54);
  box(guard?'leather':shell,s*.17,10.84,-2.68,4.29,1.41,2.73);
  if(!guard)box(trim,s*.23,9.92,-2.17,4.16,.53,1.65);
  if(siege)box('basalt',s*2.34,9.38,.21,1.27,4.34,4.88);
 }
 return parts;
};
