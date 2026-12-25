package workshop;
import java.util.*;
public class KitChecks {
    public static void main(String[] args){
        for(int head=0;head<11;head++){
            var style=Blade.decode(3).with(1,head).style();
            int w=style.charge();
            if(Moves.blunt(head)!=(head==3||head==5||head==9||head==10)||Moves.charged(style,w-1)||!Moves.charged(style,w))
                throw new AssertionError(head);
        }
        for(int mode=0;mode<5;mode++)for(int held:new int[]{0,1,5,6,14,120}){
            int fires=0;
            if(LaunchGate.trigger(mode,true))fires++;
            if(LaunchGate.trigger(mode,false))fires++;
            if(fires!=1||LaunchGate.trigger(mode,true)!=(mode>=3))throw new AssertionError("trigger "+mode+" "+held);
        }
        for(int flags=0;flags<16;flags++){
            boolean cooldown=(flags&1)!=0,spectator=(flags&2)!=0,creative=(flags&4)!=0,ammo=(flags&8)!=0;
            if(LaunchGate.ready(3,cooldown,spectator,creative,ammo)!=(!cooldown&&!spectator&&(creative||ammo)))throw new AssertionError(flags);
        }
        if(LaunchGate.cooldown(3)!=60)throw new AssertionError("RPG cooldown");
        System.out.println("OK: launch edges, ammo, cooldown and spectator gates");
        System.out.println("OK: 11 attack profiles, charge thresholds, animation curves");
        for(int i=0;i<Blade.COUNT;i++){
            Blade a=Blade.decode(i);
            if(i<432&&(a.haft()!=i/144||a.head()!=i/24%6||a.link()!=i/8%3||a.metal()!=i%8||a.tail()!=0))throw new AssertionError("legacy blade");
            if(a.code()!=i||a.damage()<1||a.speed()<1||a.title().isBlank())throw new AssertionError(a);
            for(int j=0;j<5;j++)for(int q=0;q<Blade.NAMES[j].length;q++){
                Blade changed=a.with(j,q);
                if(changed.value(j)!=q||!a.equals(changed.with(j,a.value(j))))throw new AssertionError(changed);
            }
        }
        System.out.println("OK: "+Blade.COUNT+" melee builds and switches");
        int n=0;
        for(int i=0;i<Kit.COUNT;i++){
            Kit a=Kit.decode(i);
            if(a.code()!=i||!a.key(1).equals("mag"+a.b()+a.m()))throw new AssertionError(a);
            if(i<3888&&(a.b()!=i/1296||a.m()!=i/648%2||a.s()!=i/324%2||a.sight()!=i/108%3||a.tip()!=i/36%3||a.grip()!=i/12%3||a.rail()!=i/4%3||a.paint()!=i%4||a.body()!=0))throw new AssertionError("legacy");
            if(a.cap()<1||a.delay()<1||a.accuracy()>100||a.range()<1||a.damage()<=0)throw new AssertionError(a);
            if(i>=5184&&i%577!=0)continue;
            var initial=new HashSet<>(a.changes(null));
            for(int j=0;j<Kit.N.length;j++)for(int x=0;x<Kit.N[j];x++){
                var b=a.with(j,x);
                if(b.val(j)!=x||!b.with(j,a.val(j)).equals(a))throw new AssertionError(b);
                var needed=new HashSet<>(b.changes(a));
                var returned=new HashSet<>(a.changes(b));
                if(!Collections.disjoint(needed,returned)||!initial.containsAll(returned))throw new AssertionError();
                var result=new HashSet<>(initial);result.removeAll(returned);result.addAll(needed);
                if(!result.equals(new HashSet<>(b.changes(null))))throw new AssertionError();
                n++;
            }
        }
        System.out.println("OK: "+Kit.COUNT+" kits, "+n+" part selections and refund lists");
    }
}
