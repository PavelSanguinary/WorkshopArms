package workshop;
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
   for(int k=0;k<s.count();k++)if(Moves.step(s,k,0,true)!=(k+1)%s.count())throw new AssertionError(b);
  }
  System.out.println("WA: "+Blade.COUNT+" durability, repair, conversion, 3D part indices, combo and charge thresholds");
 }
}
