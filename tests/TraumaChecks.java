package workshop;
import static workshop.Trauma.*;
import java.util.*;
import java.nio.file.*;
public class TraumaChecks {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args)throws Exception{
        int cases=0;
        for(int set=0;set<12;set++)for(int type=-1;type<=6;type++){
            float m=mitigation(config,set,type,0,false,false);
            assert m>=0&&m<=1;
            assert mitigation(config,set,type,.9f,false,false)<=m;
            assert mitigation(config,set,type,0,false,true)<=m;
        }
        assert mitigation(config,7,2,0,true,false)>=.95f;
        assert mitigation(config,5,2,0,true,false)>=.95f;
        System.out.println("OK: 96 resistance cases, heavy armor fist reduction");
        WorkQueue orders=new WorkQueue();UUID first=UUID.randomUUID(),second=UUID.randomUUID();
        check(orders.offer(1,first,1)&&orders.offer(2,second,16)&&!orders.offer(3,first,16));
        orders.finish(true);check(orders.owner(0).equals(second)&&orders.frequency(2)==16&&orders.get(16)==1);
        for(int i=0;i<16;i++)orders.finish(false);
        check(orders.owner(0).equals(first)&&orders.size()==1&&orders.ids()[0]==1);
        for(int ticks=1;ticks<1000;ticks++){
            int actual=WorkQueue.duration(ticks,true);
            check(actual*14>=ticks*10&&(actual-1)*14<ticks*10);
        }
        System.out.println("OK: two queue owners, capacity, repeat, 999 engineer durations");
        int[] sample=new int[SIZE];
        check(choose(sample,3)==-1);
        sample[BLEED]=10;sample[0]=12;sample[40+BLEED]=12;sample[40]=57;
        check(choose(sample,3)==4);
        apply(sample,4,3);check(choose(sample,3)==0);
        for(int t=0;t<7;t++)for(int b=0;b<3;b++)check(Ammo.key(b,t).equals("ammo"+b+(t==0?"":"_"+t)));
        check(Ammo.factor(5,true)<1&&Ammo.factor(5,false)>1&&Ammo.factor(1,true)>1);
        for(int set=0;set<12;set++)for(int z=0;z<8;z++){
            check(fits(z,set)==(set<6||z<2||z>3));
            for(int type=0;type<4;type++){
                float v=protection(config,set,type,0);
                check(Math.abs(v*100-base[set][type])<.001);
                check(protection(config,set,type,.8f)<=v&&v<=1&&v>=0);cases++;
            }
        }
        for(int z=0;z<8;z++)for(int id=0;id<14;id++){
            int[] d=new int[SIZE];check(!can(d,z,id));
            Arrays.fill(d,z*10,z*10+7,50);d[z*10+7]=20;
            check(can(d,z,id));apply(d,z,id);
            for(int q=0;q<8;q++)if(q!=z)check(damage(d,q)==0);
            check(d[COOLDOWN]==3);
            if(id==3||id==10){check(d[z*10+7]==0);check(d[z*10]==50);}
            if(id==8){check(d[z*10+4]==50&&d[PAIN]==90);check(worst(d,z,z+1)<30);}
            if(id==2)check(d[z*10+8]==60&&d[z*10+4]>0);
            if(id==13)check(damage(d,z)==0);
            if(id==12){for(int i=0;i<30;i++)tick(d,false);check(damage(d,z)==0);}
            for(int i=0;i<150;i++)tick(d,true);
            check(damage(d,z)==0&&d[PAIN]==0&&d[COOLDOWN]==0);
        }
        int[] d=new int[SIZE];d[0]=18;check(worst(d,0,1)==0);d[0]=65;check(worst(d,0,1)==47);
        d[7]=2;tick(d,true);check(d[0]==65);tick(d,true);tick(d,true);check(d[0]==64);
        Path dir=Files.createTempDirectory("wa-health-");Path f=dir.resolve("health.properties");
        load(f);check(Files.size(f)>1000);Files.writeString(f,"armor.heavy.bullet=999\nmedicine.bandage.seconds=-1\ninjury.cut.chance=broken\n");
        load(f);check(config[38]==100&&config[71]==0&&config[40]==32);Files.delete(f);Files.delete(dir);
        configure(new Properties());
        System.out.println("OK: "+cases+" armor cases, 112 treatment scenarios, pain, stabilization, bleeding, natural healing, config limits");
    }
}
