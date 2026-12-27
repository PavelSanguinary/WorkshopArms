// Centres in vanilla model pixels. Y grows downwards. Each row is a rigid piece.
const {pixelMap,fs}=require('./materials.cjs');
const sides=[-1,1];
function suit(plate){
 const parts=[];
 let slot='HEAD',bone='head';
 const add=(mat,x,y,z,w,h,d)=>parts.push({slot,bone,mat,x,y,z,w,h,d});
 if(plate){
  add('steel',0,-4.1,0,8.85,8.6,8.85);
  add('silver',0,-8.57,0,7.8,1.15,7.95);
  add('gold',0,-9.24,.1,1.2,.62,7.4);
  add('wine',0,-10.29,.45,1.75,2.04,5.7);
  add('wine',0,-11.47,2.42,1.56,1.52,4.5);
  add('wine',0,-10.74,4.88,1.45,1.89,1.9);
  add('wine',0,-9.1,5.6,1.26,2.33,1.2);
  add('black/mask',0,-4.5,-4.55,8.65,2,.48);
  add('silver/stud',0,-6.1,-4.62,9.25,2.1,1.02);
  add('gold',0,-5.14,-5.16,9.3,.35,.25);
  add('steel/vent',0,-1.88,-4.59,8.95,3.96,1.15);
  add('gold',0,-2.86,-5.26,.61,5.56,.52);
  add('silver',0,-.11,-4.74,7.9,.67,1.4);
  add('gold',0,.17,-4.79,7.96,.28,1.47);
  for(const s of sides){
   add('steel/stud',s*4.4,-4.89,-1.55,.65,3.8,6.6);
   add('gold',s*4.87,-5.1,-.82,.47,1.47,1.47);
   add('silver',s*4.42,-.85,.22,.49,1.52,8.65);
  }
 }else{
  add('black',0,-4,0,8.65,8.4,8.7);
  add('green/stud',0,-6.53,.16,9.48,4.6,9.46);
  add('sage',0,-8.79,.35,8.05,1.08,7.95);
  add('black',0,-4.4,-4.68,9.07,3.48,1.1);
  add('glass',0,-4.41,-5.16,8.46,2.57,.56);
  add('green',0,-6.25,-4.59,9.64,1.05,2.18);
  add('sage',0,-6.96,-4.8,2.2,1.1,1.61);
  add('green',0,-1.46,-4.65,7.74,2.96,.98);
  add('iron/vent',0,-1.54,-5.43,3.59,2.79,1.25);
  add('black/mesh',0,-.14,-5.12,3.07,.85,1.58);
  add('green/mesh',0,-2.12,4.46,8.95,3.97,1.1);
  add('amber',0,-5.73,4.98,3.72,.61,.25);
  for(const s of sides){
   add('black',s*4.66,-3.41,.34,1.03,4.42,3.61);
   add('green/stud',s*5.19,-3.44,.4,.67,3.36,3.27);
   add('sage',s*3.31,-8.76,.3,1.07,1.21,7.33);
   add('iron',s*3.06,-1.57,-5.04,2.13,2.08,1.59);
   add('black/mesh',s*3.06,-1.56,-5.91,1.69,1.55,.29);
   add('amber',s*5.57,-3.55,.24,.15,.59,1.64);
  }
  add('black',-4.91,-6.79,2.54,.44,7.24,.49);
 }
 slot='CHEST';bone='body';
 if(plate){
  add('mail',0,6,0,8.5,12.4,4.52);
  add('steel/stud',0,4.5,0,9.07,8.29,5.39);
  add('silver',0,3.58,-2.78,8.88,5.34,1.44);
  add('gold',0,4.25,-3.59,.56,5.73,.35);
  add('wine',0,.88,-.11,9.38,1.46,5.92);
  add('wine',0,4.07,2.73,5.84,6.45,1.13);
  add('gold',0,4.14,3.31,.8,6.11,.26);
  for(let i=0;i<3;i++)add(i===2?'silver':'steel',0,6.58+i*1.39,0,8.9-i*.14,1.65,6.71-i*.24);
  add('leather/stud',0,10.58,0,9.31,1.59,6.16);
  add('gold',0,10.59,-3.25,2.59,1.78,.52);
  add('leather',0,10.58,-3.58,1.49,.89,.25);
  for(const s of sides){
   for(let i=0;i<3;i++)add('gold',s*(1.02+i*1.07),4.18-.68*i,-3.57-i*.018,1.12,.72,.28);
   add('gold',s*3.52,1.97,-3.45,1.33,1.27,.48);
   add('steel',s*3.22,11.78,-.04,2.97,1.76,5.81);
  }
 }else{
  add('cloth',0,6,0,8.68,12.11,4.79);
  add('black',0,5.34,0,9.08,9.16,5.75);
  add('green/stud',0,4.67,-2.94,8.19,7.05,1.85);
  add('sage/chevron',0,3.94,-3.92,5.92,3.21,.58);
  add('black',0,1.31,0,8.93,1.46,6.34);
  add('green',0,5.67,4.07,8.21,9.71,3.43);
  add('iron/mesh',0,5.34,5.96,5.5,7.83,1.41);
  add('amber/stripe',0,7.73,6.74,5.3,1.52,.41);
  add('black',0,10.72,0,9.11,1.75,5.66);
  add('iron',0,10.72,-3.07,2.4,1.42,.7);
  for(const s of sides){
   add('cloth/rib',s*3.19,2.35,-2.91,1.4,4.87,2.34);
   add('amber',s*3.2,2.72,-4.13,1.26,.54,.31);
   add('sage/stud',s*3.38,5.73,5.87,1.69,8.42,2.71);
   for(let i=0;i<2;i++)add('black',s*3.4,3.75+4.36*i,6.06,1.81,.74,2.72);
  }
  for(let i=-1;i<=1;i++){
   add('cloth',i*2.69,7.74,-4.01,2.52,3.88,1.89);
   add('green',i*2.69,6.68,-4.29,2.59,1.72,1.77);
   add('black',i*2.69,7.75,-5.11,.73,1.45,.34);
  }
 }
 for(const s of sides){
  bone=s<0?'right_arm':'left_arm';
  // Arm centre shifts by half a pixel for the slim skin at export.
  add(plate?'mail':'cloth',s,3.86,0,4.39,11.92,4.48);
  if(plate){
   add('steel/stud',s*1.15,.42,0,5.35,4.45,5.76);
   add('silver',s*1.21,-1.19,0,4.79,2.31,5.14);
   add('gold',s*1.17,1.87,0,5.48,.65,5.91);
   add('steel',s*1.18,3.04,0,4.96,1.74,5.21);
   add('gold',s*3.79,-.14,0,.45,1.51,1.51);
   add('leather',s,5.09,0,4.58,1.21,4.68);
   add('silver/stud',s,7.08,0,4.84,3.19,4.91);
   add('gold',s,8.47,0,4.87,.45,4.99);
  }else{
   add('black',s*1.13,.69,0,5.04,5.27,5.32);
   add('green/stud',s*1.29,.33,0,5.22,4.36,5.73);
   add('sage',s*1.19,-1.64,0,4.66,1.4,4.99);
   add('amber/stripe',s*1.31,1.48,0,5.27,.96,5.81);
   add('black',s,5.15,0,4.61,1.44,4.72);
   add('green/rib',s,7.31,0,4.86,3.22,4.91);
   add('iron',s*3.39,7.09,0,.58,2.51,3.43);
  }
 }
 for(const s of sides){
  bone=s<0?'right_leg':'left_leg';slot='LEGS';
  add(plate?'mail':'cloth',s*.09,4.37,0,4.16,8.86,4.54);
  if(plate){
   add('wine',s*.07,2.06,.1,4.09,4.74,5.03);
   for(let i=0;i<2;i++)add('steel/stud',s*.54,1.26+i*1.54,0,3.73-i*.06,1.91,5.99-i*.28);
   add('gold',s*.54,3.67,0,3.75,.47,5.78);
   add('silver',s*.14,5.86,-2.39,3.84,2.63,1.33);
   add('gold',s*.19,5.78,-3.07,1.01,1.07,.28);
  }else{
   add('black',s*.13,2.83,0,4.23,1.61,4.83);
   add('green/stud',s*2.29,2.32,.36,1.71,3.62,3.86);
   add('sage',s*2.4,1.43,.39,1.88,1.01,3.93);
   add('black',s*.23,5.94,-2.33,3.94,3.98,1.27);
   add('green/rib',s*.22,5.93,-2.93,3.49,2.89,.74);
   add('amber',s*1.39,6.46,-3.31,.54,.74,.17);
  }
  slot='FEET';
  add(plate?'steel':'black',s*.15,9.55,0,4.24,4.96,4.7);
  add(plate?'silver':'green/mesh',s*.19,8.55,-2.31,3.91,2.96,1.19);
  add(plate?'leather':'iron',s*.17,11.73,-.68,4.32,.87,6.39);
  add(plate?'silver':'green',s*.16,10.87,-2.85,4.28,1.27,2.45);
  add(plate?'gold':'cloth',s*.16,9.98,-.36,4.35,.45,5.42);
 }
 // The vanilla leg pivots are only 3.8 px apart. Stagger the overlapping shells.
 for(const p of parts)if(p.bone==='left_leg'){
  p.d=+(p.d+.038).toFixed(3);
  p.h=+(p.h+.038).toFixed(3);
 }
 return parts;
}
module.exports=suit;
