package workshop;
import static workshop.Trauma.*;
import java.util.Locale;

final class Prognosis {
    static String number(double n){
        return String.format(Locale.ROOT,"%.3f",n).replaceAll("0+$","").replaceAll("\\.$","").replace('.',',');
    }
    static String time(int t){
        if(t<0)return "нужно лечение";
        if(t==0)return "сейчас";
        return (t>=3600?t/3600+" ч ":"")+(t>=60?t/60%60+" мин ":"")+(t%60==0?"":t%60+" с");
    }
    static String grade(int n){return n==0?"Здоров":n<35?"Лёгкое":n<70?"Тяжёлое":"Критическое";}
    static int speed(int[] cfg,boolean medic){return 100+(medic?cfg[120]:0);}
    static int ceil(int n,int d){return (n+d-1)/d;}
    // Each wound heals in parallel. Timed regeneration has priority even during bleeding.
    static int eta(int[] d,int z,int[] cfg,boolean medic){
        int a=z*10,depth=0;
        for(int j=0;j<7;j++)depth=Math.max(depth,d[a+j]);
        if(depth==0)return 0;
        int regen=d[a+REGEN],power=cfg[66],delay=Math.max(regen,d[a+BLEED]);
        if(regen*power>=depth)return ceil(depth,power);
        int interval=100*cfg[82],rate=speed(cfg,medic);
        if(interval==0)return -1;
        int credit=(d[CREDIT]+delay*rate)%interval;
        int remain=depth-regen*power;
        return delay+(rate>=interval?remain:ceil(remain*interval-credit,rate));
    }
    static int next(int[] d,int z,int[] cfg,boolean medic){
        if(d[z*10+REGEN]>0&&cfg[66]>0)return 1;
        int delay=Math.max(d[z*10+BLEED],d[z*10+REGEN]);
        int interval=100*cfg[82],rate=speed(cfg,medic);
        if(interval==0)return -1;
        return delay+ceil(interval-(d[CREDIT]+delay*rate)%interval,rate);
    }
    static String rate(int[] d,int z,int[] cfg,boolean medic){
        int a=z*10,r=d[a+REGEN];
        if(r>0)return "Регенерация +"+cfg[66]+"/с на рану";
        if(d[a+BLEED]>0)return "Пауза до остановки крови";
        if(cfg[82]==0)return "Самолечение отключено";
        return "+1 на рану за "+number(Math.max(1,100.0*cfg[82]/speed(cfg,medic)))+" с";
    }
    static int cause(int[] d,int lo,int hi){
        int best=lo;for(int z=lo+1;z<hi;z++)if(worst(d,z,z+1)>worst(d,best,best+1))best=z;return best;
    }
    // Last second when the penalty can be present, including return after analgesia or bracing.
    static int duration(int[] input,int lo,int hi,int threshold,int[] cfg,boolean medic){
        int[] d=input.clone();int interval=cfg[82]*100,credit=d[CREDIT],rate=speed(cfg,medic);
        int last=0,t=0;
        for(;;){
            int step=interval>0?Math.max(1,ceil(interval-credit,rate)):Integer.MAX_VALUE;
            if(d[PAIN]>0)step=Math.min(step,d[PAIN]);
            boolean injury=false;
            for(int z=lo;z<hi;z++){
                int a=z*10;
                injury|=damage(d,z)>18;
                if(d[a+REGEN]>0)step=1;
                for(int j=BLEED;j<=BRACE;j++)if(d[a+j]>0)step=Math.min(step,d[a+j]);
            }
            if(!injury)return last;
            boolean active=worst(d,lo,hi)>=threshold;
            if(step==Integer.MAX_VALUE)return active?-1:last;
            t+=step;if(active)last=t;
            credit+=step*rate;boolean recover=interval>0&&credit>=interval;
            credit=interval==0?0:credit%interval;
            for(int z=lo;z<hi;z++){
                int a=z*10;
                int heal=d[a+REGEN]>0?cfg[66]:recover&&d[a+BLEED]==0?1:0;
                for(int j=0;j<7;j++)d[a+j]=Math.max(0,d[a+j]-heal);
                for(int j=BLEED;j<=REGEN;j++)d[a+j]=Math.max(0,d[a+j]-step);
            }
            d[PAIN]=Math.max(0,d[PAIN]-step);
        }
    }
}
