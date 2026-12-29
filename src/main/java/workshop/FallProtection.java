package workshop;
import java.util.Properties;

/** Landing protection is applied once after the vanilla damage/enchantment calculation. */
final class FallProtection {
    static int modern,technology;
    static void configure(Properties p){
        modern=Trauma.param(p,"armor.fall.modernPercent",40,99);
        technology=Trauma.param(p,"armor.fall.technologyPercent",95,99);
    }
    static int category(int set){return set>=Tech.FIRST?2:set>=6?1:0;}
    static float reduction(int modern,int technology,int... equipped){
        float total=0;
        for(int set:equipped){
            int cat=category(set);
            total+=(cat==2?technology:cat==1?modern:0)*.0025f;
        }
        return Math.clamp(total,0,.99f);
    }
    static float remaining(float base,float reduction){return base*(1-Math.clamp(reduction,0,.99f));}
}
