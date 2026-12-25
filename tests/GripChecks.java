package workshop;
public final class GripChecks {
 public static void main(String[] args){
  int both=0;
  for(int i=0;i<Blade.COUNT;i++){
   var b=Blade.decode(i);
   if(!b.allowed(b.two()?2:1))throw new AssertionError(i);
   if(b.allowed(1)&&b.allowed(2))both++;
   for(int mode=0;mode<=2;mode++){
    var g=b.grip(mode).validGrip();
    if(g.code()!=i||g.gripMode()!=(b.allowed(mode)?mode:0)||g.two()!=g.style().two()||
        g.snapshot()!=i+Blade.COUNT*g.gripMode()||!g.grip(0).equals(b))throw new AssertionError(g);
   }
  }
  if(both==0||both==Blade.COUNT)throw new AssertionError();
  System.out.println("OK: 31680 grip requests, "+both+" builds allow both manual modes");
 }
}
