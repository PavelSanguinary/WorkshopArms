package workshop;
import java.util.*;
import java.nio.file.*;
final class Sets {
    static final String[] keys={"fur.freeze","hide.speed","bone.melee","gambeson.impact","mail.cut","plate.knockback","light.speed","heavy.explosion","tactical.reload","assault.recoil","medic.recovery","engineer.production","plate.physical","light.quiet","heavy.knockback","tactical.recoil","assault.bullet","medic.power"};
    static final int[] defaults={25,20,25,30,30,50,25,40,30,35,50,40,25,65,60,20,20,30};
    static final String[] labels={"Холод −","Скорость +","Ближний урон +","Удары −","Порезы −","Стойкость +","Скорость +","Взрывы −","Перезарядка +","Отдача −","Заживление +","Станки +","Физ. урон −","Шаги −","Стойкость +","Отдача −","Пули −","Лекарства +"};
    static int extra(int s){return s>=5&&s<=10?s+7:-1;}
    static int value(int i){return Trauma.config[110+i];}
    static float up(int i){return 1+value(i)*.01f;}
    static float down(int i){return 1-value(i)*.01f;}
    static String line(int i){return labels[i]+HealthNet.display[110+i]+"%";}
    static void load(Path file){
        Properties p=new Properties();
        try{
            if(Files.exists(file))try(var in=Files.newInputStream(file)){p.load(in);}
            for(int i=0;i<keys.length;i++)Trauma.config[110+i]=Trauma.param(p,keys[i],defaults[i],100);
            if(!Files.exists(file)){Files.createDirectories(file.getParent());try(var out=Files.newOutputStream(file)){p.store(out,"Full set bonuses in percent (0-100)");}}
        }catch(Exception e){System.getLogger("Workshop Arms").log(System.Logger.Level.ERROR,"Set config",e);}
    }
}
