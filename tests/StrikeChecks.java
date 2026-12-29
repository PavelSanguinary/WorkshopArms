package workshop;
import java.util.List;
import net.minecraft.world.phys.*;
public class StrikeChecks {
 public static void main(String[] args){
  for(int i=0;i<Blade.COUNT;i++){
   Blade b=Blade.decode(i);Style s=b.style();
   int max=Wear.max(b);
   assert max>0&&Wear.max(b.grip(1))==max;
   assert Wear.convert(max,max,500)==500&&Wear.convert(0,max,500)==0;
   assert Wear.convert(1,max,max)==1;
   assert Wear.convert(max/2,max,500)*max>=500*(max/2);
   int worn=max;
   for(int j=0;j<4;j++)worn=Wear.repaired(worn,max);
   assert worn==0&&Wear.repaired(1,max)==0;
   int key=(b.head()*8+b.metal())*3+b.link();
   if(key<0||key>=264||b.haft()<0||b.haft()>7||b.tail()<0||b.tail()>4)throw new AssertionError(b);
   if(s.duration(true)<=1||s.duration(false)<=1||!Moves.charged(s,s.charge())||Moves.charged(s,s.charge()-1))throw new AssertionError(b);
   int old=s.prep()+s.wind()+s.active()+s.follow()+s.rest();
   if(Math.abs(s.duration(false)-old*.75f)>.51f||s.reach()<-5||s.reach()>16||
       s.sweepHorizontal()<12||s.sweepHorizontal()>34||s.sweepVertical()<15||s.sweepVertical()>24)throw new AssertionError(s);
   for(int k=0;k<s.count();k++)if(Moves.step(s,k,0,true)!=(k+1)%s.count())throw new AssertionError(b);
  }
  System.out.println("WA: "+Blade.COUNT+" durability, repair, conversion, 3D part indices, combo, shortened cooldowns and cone bounds");
  sweep();
 }
 static void sweep(){
  Vec3 eye=new Vec3(0,1,0),look=new Vec3(0,0,1);
  var off=new MeleeSweep.Shape(null,new AABB(.9,.7,2.2,1.2,1.3,2.6));
  assert MeleeSweep.find(eye,look,3,12,20,List.of(off),v->true)==null;
  assert MeleeSweep.find(eye,look,3,30,20,List.of(off),v->true)!=null;
  assert MeleeSweep.find(eye,look,3,30,20,List.of(off),v->false)==null;
  assert MeleeSweep.find(eye,look,2,30,20,List.of(off),v->true)==null;
  var rear=new MeleeSweep.Shape(null,new AABB(-.3,.7,-2.6,.3,1.3,-2.2));
  assert MeleeSweep.find(eye,look,3,34,24,List.of(rear),v->true)==null;
  var close=new MeleeSweep.Shape(null,new AABB(-.3,.7,1,.3,1.3,1.3));
  var far=new MeleeSweep.Shape(null,new AABB(-.3,.7,2,.3,1.3,2.3));
  assert MeleeSweep.find(eye,look,3,25,20,List.of(far,close,off),v->true).index()==1;
  assert MeleeSweep.find(eye,look,3,25,20,List.of(far,close),v->v.z>1.5)==null;
  Body body=new Body(new Vec3(.75,0,2),0,1.8,1,false,false,false,0,0);
  var shape=new MeleeSweep.Shape(body,new AABB(.45,0,1.7,1.05,1.8,2.3));
  var strike=MeleeSweep.find(eye,look,3,28,23,List.of(shape),v->true);
  assert strike!=null&&strike.hit().zone()>=0&&strike.hit().zone()<8&&strike.hit().box()!=null;
  var dir=strike.hit().point().subtract(eye).normalize();
  assert body.cast(eye,eye.add(dir.scale(3))).zone()==strike.hit().zone();
  var high=new MeleeSweep.Shape(null,new AABB(-.1,1.6,1.5,.1,1.9,1.8));
  assert MeleeSweep.find(eye,look,3,30,10,List.of(high),v->true)==null;
  assert MeleeSweep.find(eye,look,3,30,30,List.of(high),v->true)!=null;
  System.out.println("OK: melee expansion, category widths, blocked rays, range, rear rejection, nearest target and exact body zone");
 }
}
