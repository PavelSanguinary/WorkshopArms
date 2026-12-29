package workshop;
import java.util.*;
import static workshop.Trauma.*;
import static workshop.Prognosis.*;
public class CareChecks{
 public static void main(String[] args){
  int[] d=new int[SIZE];
  assert !validEdit(0,8,0,50)&&!validEdit(0,0,8,50)&&!validEdit(0,0,0,0)&&!validEdit(0,0,0,101)&&!validEdit(4,0,0,50);
  editWound(d,0,4,100);assert d[4]==100&&d[NAUSEA]>0;
  editWound(d,3,BLEED,77);assert d[30]==77&&d[37]==77;
  d[38]=20;d[39]=50;d[COOLDOWN]=10;
  clearZone(d,3);for(int i=30;i<40;i++)assert d[i]==0;
  assert d[4]==100&&d[NAUSEA]>0&&d[COOLDOWN]==10;
  clearZone(d,0);for(int n:d)assert n==0;
  Arrays.fill(d,100);clear(d);for(int n:d)assert n==0;
  d[0]=34;headInjury(d,30);assert d[NAUSEA]==0;
  d[0]=35;headInjury(d,8);assert d[NAUSEA]==4;
  tick(d,false);headInjury(d,20);assert d[NAUSEA]==3;
  for(int i=0;i<10;i++)tick(d,false);assert d[NAUSEA]==0;
  d[0]=100;headInjury(d,30);assert d[NAUSEA]==12&&d[STRENGTH]==100;
  apply(d,0,8);assert d[NAUSEA]==0&&d[0]==100;
  assert !VisualCare.clear(0,0,10,10)&&!VisualCare.clear(.05,0,6,6);
  assert VisualCare.clear(1,0,8,8)&&!VisualCare.clear(1,0,-10,-10);
  Properties prop=new Properties();prop.setProperty("a","-4");
  assert VisualCare.option(prop,"a",6,5,256)==5;
  prop.setProperty("a","NaN");assert VisualCare.option(prop,"a",6,5,256)==6;
  var random=new Random(312);
  for(int k=0;k<1200;k++){
   d=new int[SIZE];int z=4+random.nextInt(4);boolean med=random.nextBoolean();
   config[82]=new int[]{1,2,12,27}[k%4];
   int interval=config[82]*100;
   d[CREDIT]=random.nextInt(interval);d[PAIN]=random.nextInt(100);
   for(int j=4;j<8;j++){
    for(int i=0;i<7;i++)if(random.nextInt(4)==0)d[j*10+i]=random.nextInt(101);
    d[j*10+BLEED]=damage(d,j)>0?random.nextInt(45):0;
    d[j*10+BRACE]=random.nextInt(80);
    d[j*10+REGEN]=random.nextBoolean()?random.nextInt(25):0;
   }
   int t=eta(d,z,config,med),end=duration(d,4,8,1,config,med),sprint=duration(d,4,8,30,config,med);
   int expected=0,last=0,lastSprint=0;
   for(int n=1;n<=3000;n++){
    if(damage(d,z)>0)expected=n;
    int w=worst(d,4,8);if(w>0)last=n;if(w>=30)lastSprint=n;
    d[CREDIT]+=speed(config,med);tick(d,d[CREDIT]>=interval);d[CREDIT]%=interval;
    if(worst(d,4,8)==0&&damage(d,z)==0&&n>110)break;
   }
   assert expected==t:k+" eta "+expected+" vs "+t;
   assert end==last:k+" end "+end+" vs "+last;
   assert sprint==lastSprint:k+" sprint "+sprint+" vs "+lastSprint;
  }
  config[82]=0;d=new int[SIZE];d[4]=60;
  assert eta(d,0,config,false)==-1&&duration(d,0,1,1,config,false)==-1;
  d[REGEN]=15;assert eta(d,0,config,false)==12;
  System.out.println("OK: 1200 recovery, penalty and sprint simulations; nausea onset/expiry, painkiller, tracer bounds and center exclusion");
 }
}
