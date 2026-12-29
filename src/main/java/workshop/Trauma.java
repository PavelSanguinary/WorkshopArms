package workshop;

import java.util.*;
import java.nio.file.*;

final class Trauma {
    static final String[] zones={"Голова","Туловище","Левая рука","Правая рука","Левая нога","Правая нога","Левая стопа","Правая стопа"};
    static final String[] wounds={"Порез","Прокол","Ушиб","Пулевое","Перелом","Ожог","Осколки"};
    static final String[] keys={"cut","pierce","bruise","bullet","fracture","burn","fragment"};
    static final String[] armor={"fur","hide","bone","gambeson","mail","plate","light","heavy","tactical","assault","medic","engineer","guard","advanced","marine","terminator"};
    static final String[] meds={"plantain","herbs","woodbrace","bandage","salve","tincture","splint","firstaid","painkiller","surgery","clot","stim","regen","nano"};
    static final String[] names={"Подорожник","Травяная повязка","Деревянная шина","Бинт","Мазь","Настойка","Шина","Аптечка","Обезболивающее","Меднабор","Гемостатик","Супер-шприц","Регенератор","Нанонабор"};
    static final String[] uses={"Порез или ушиб","Перевязка, лёгкие раны","Фиксация перелома","Остановить кровь","Ожог или ушиб","Ушиб или прокол","Лечить перелом","Раны мягких тканей","Временно снять боль","Глубокие раны","Остановить кровь","Все травмы зоны","Ускорить заживление","Полное лечение зоны"};
    static final int[][] base={{15,5,10,0},{30,15,15,0},{40,25,20,0},{45,25,55,5},{90,55,15,5},{95,85,50,10},{65,40,25,40},{85,75,40,75},{68,50,30,52},{74,60,35,62},{55,35,22,43},{72,45,48,49}};
    static final int[] mass={4,5,9,6,12,19,7,15,10,12,8,12}, odds={32,38,24,58,32,28,46},blood={36,47,0,60,0,0,50};
    static final int[] amount={12,18,8,0,32,28,45,45,0,72,0,75,5,100},time={0,18,60,0,0,0,40,0,90,0,0,0,30,0};
    static final int[] mask={5,75,16,0,36,6,16,111,0,127,0,127,127,127};
    static final int STRIDE=10, BLEED=7, BRACE=8, REGEN=9, PAIN=80, COOLDOWN=81, NAUSEA=82, STRENGTH=83, CREDIT=84, SIZE=85;
    static final int[] config=new int[128];
    static {System.arraycopy(Sets.defaults,0,config,110,18);configure(new Properties());}
    static int param(Properties p,String k,int def,int max){
        int v=def;
        try{v=Integer.parseInt(p.getProperty(k,""+def).trim());}catch(NumberFormatException ignored){}
        v=Math.clamp(v,0,max);p.setProperty(k,""+v);return v;
    }
    static void configure(Properties p){
        FallProtection.configure(p);
        for(int i=0;i<Tech.FIRST;i++){
            for(int j=0;j<4;j++)config[offset(i)+j]=param(p,"armor."+armor[i]+"."+keys[j],base[i][j],100);
            config[offset(i)+4]=param(p,"armor."+armor[i]+".weightPercent",mass[i],50);
        }
        for(int i=0;i<7;i++){
            config[40+i]=param(p,"injury."+keys[i]+".chance",odds[i],100);
            config[47+i]=param(p,"injury."+keys[i]+".bleed",blood[i],100);
        }
        for(int i=0;i<14;i++){
            config[54+i]=param(p,"medicine."+meds[i]+".power",amount[i],100);
            config[68+i]=param(p,"medicine."+meds[i]+".seconds",time[i],600);
        }
        config[82]=param(p,"healing.intervalSeconds",12,300);
        config[83]=param(p,"bleed.seconds",24,120);
        config[84]=param(p,"armor.wearPercent",100,500);
        config[85]=param(p,"armor.bluntChance",22,100);
        config[86]=param(p,"wound.severityPercent",100,300);
        config[87]=param(p,"medicine.cooldownSeconds",3,60);
        config[88]=param(p,"injury.minimumTenths",12,500);
        config[89]=param(p,"armor.wornPenalty",60,100);
    }
    static void load(Path f){
        Properties p=new Properties();
        try{
            if(Files.exists(f))try(var in=Files.newInputStream(f)){p.load(in);}
            configure(p);
            if(!Files.exists(f)){Files.createDirectories(f.getParent());try(var out=Files.newOutputStream(f)){p.store(out,"Workshop Arms WA - server settings");}}
        }catch(Exception ex){configure(new Properties());System.getLogger("Workshop Arms").log(System.Logger.Level.ERROR,"Cannot load "+f,ex);}
    }
    static void clear(int[] d){Arrays.fill(d,0);}
    static void clearZone(int[] d,int z){
        if(z<0||z>=8)return;
        Arrays.fill(d,z*STRIDE,(z+1)*STRIDE,0);
        if(z==0)d[NAUSEA]=d[STRENGTH]=0;
        for(int i=0;i<8;i++)if(damage(d,i)>0)return;
        clear(d);
    }
    static boolean validEdit(int action,int z,int type,int severity){
        return action>=0&&action<=3&&z>=0&&z<8&&type>=0&&type<=BLEED&&severity>=1&&severity<=100;
    }
    static void editWound(int[] d,int z,int type,int severity){
        if(!validEdit(0,z,type,severity))return;
        int a=z*STRIDE;
        if(type==BLEED){
            // Bleeding has no severity scalar: use seconds and ensure a supporting cut.
            d[a+BLEED]=severity;
            if(damage(d,z)==0)d[a]=severity;
        }else{
            d[a+type]=severity;
        }
        if(z==0){
            if(damage(d,0)<35)d[NAUSEA]=d[STRENGTH]=0;
            else headInjury(d,severity);
        }
    }
    static int damage(int[] d,int z){
        int sum=0;for(int i=0;i<7;i++)sum+=d[z*10+i];return Math.min(100,sum);
    }
    static int worst(int[] d,int first,int limit){
        int v=0;
        for(int z=first;z<limit;z++){
            int n=damage(d,z);
            if(d[z*10+BRACE]>0)n-=d[z*10+4]*2/3;
            v=Math.max(v,n);
        }
        return Math.max(0,v-18)*(d[PAIN]>0?1:3)/3;
    }
    static float protection(int[] cfg,int set,int type,float wear){
        int n=offset(set);
        float rating=type<4?cfg[n+type]:type==6?cfg[n+3]*.7f:type==5?cfg[n+2]*.35f:cfg[n+2];
        return rating*.01f*(1-Math.clamp(wear,0f,1f)*cfg[89]*.01f);
    }
    static final int[] defense={4,6,9,8,12,18,8,17,11,14,8,11};
    static float mitigation(int[] cfg,int set,int type,float wear,boolean fist,boolean piercing){
        float condition=1-Math.clamp(wear,0f,1f)*cfg[89]*.01f;
        float rating=type<0?defense[set]*.019f*condition:protection(cfg,set,type,wear);
        if(fist)rating=Math.max(rating,Math.min(.96f,.28f+defense[set]*.04f)*condition);
        return Math.clamp(rating*(piercing?.55f:1f),0f,1f);
    }
    static int offset(int set){return set<8?5*set:90+(set-8)*5;}
    static int choose(int[] d,int id){
        int z=-1,best=-1;
        for(int i=0;i<8;i++)if(can(d,i,id)){
            int score=damage(d,i)*100+d[i*10+BLEED];
            if(score>best){best=score;z=i;}
        }
        return z;
    }
    static boolean fits(int z,int set){return z<2||z>=4||set<6||set>=Tech.FIRST;}
    static boolean can(int[] d,int z,int id){
        int a=z*10;
        if(id==3||id==10)return d[a+BLEED]>0;
        if(id==8)return d[PAIN]==0&&damage(d,z)>0;
        if(id==12&&d[a+REGEN]>0)return false;
        if(id==2&&d[a+BRACE]>0)return false;
        if((id==1||id==7||id==9||id==11||id==13)&&d[a+BLEED]>0)return true;
        for(int i=0;i<7;i++)if((mask[id]&(1<<i))!=0&&d[a+i]>0)return true;
        return false;
    }
    static void apply(int[] d,int z,int id){
        apply(d,z,id,1f);
    }
    static void apply(int[] d,int z,int id,float efficacy){
        apply(d,z,id,efficacy,config);
    }
    static void apply(int[] d,int z,int id,float efficacy,int[] cfg){
        int a=z*10,power=Math.round(cfg[54+id]*efficacy),sec=Math.round(cfg[68+id]*efficacy);
        if(id==8)d[PAIN]=sec;
        if(id==12)d[a+REGEN]=sec;
        if(id==2||id==6)d[a+BRACE]=sec;
        if(id==1)d[a+BLEED]=Math.max(0,d[a+BLEED]-sec);
        if(id==3||id==7||id==9||id==10||id==11||id==13)d[a+BLEED]=0;
        if(id!=12)for(int i=0;i<7;i++)if((mask[id]&(1<<i))!=0){
            int n=d[a+i];d[a+i]=Math.max(0,n-(id<3&&n>30?power/3:power));
        }
        if(damage(d,z)==0)d[a+BLEED]=0;
        d[COOLDOWN]=cfg[87];
        if(id==8||z==0&&(id==9||id==11||id==13||damage(d,0)<35))d[NAUSEA]=d[STRENGTH]=0;
    }
    static void headInjury(int[] d,int severity){
        int n=damage(d,0);
        if(n<35||severity<8||d[PAIN]>0||d[NAUSEA]>0)return;
        d[NAUSEA]=4+(n-35)*8/65;
        d[STRENGTH]=25+(n-35)*75/65;
    }
    static boolean tick(int[] d,boolean heal){
        boolean changed=false;
        for(int z=0;z<8;z++){
            int a=z*10;
            for(int i=0;i<7;i++)if(d[a+i]>0&&(d[a+REGEN]>0||heal&&d[a+BLEED]==0)){
                d[a+i]=Math.max(0,d[a+i]-(d[a+REGEN]>0?config[66]:1));changed=true;
            }
            for(int i=7;i<10;i++)if(d[a+i]>0){d[a+i]--;changed=true;}
            if(damage(d,z)==0)d[a+BLEED]=0;
        }
        for(int i=PAIN;i<=NAUSEA;i++)if(d[i]>0){d[i]--;changed=true;}
        if(d[NAUSEA]==0||damage(d,0)<35)d[NAUSEA]=d[STRENGTH]=0;
        return changed;
    }
}
