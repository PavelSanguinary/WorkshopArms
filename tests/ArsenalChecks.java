package workshop;
import java.util.*;
public class ArsenalChecks {
    public static void main(String[] args){
        int[][] expected={{100,6,6,24,30},{60,12,18,8,50},{12,3,20,8,40},{140,16,30,4,60},
            {80,4,3,80,80},{24,3,18,6,50},{35,0,80,3,60}};
        assert Arsenal.read(Arsenal.BASE-1)==null&&Arsenal.read(Arsenal.BASE+2016)==null;
        var keys=new HashSet<String>();var models=new HashSet<String>();
        for(int i=0;i<2016;i++){
            int code=Arsenal.BASE+i;
            Kit k=Arsenal.read(code);
            assert k.tech()&&k.code()==code&&k.cap()>0;
            var def=Arsenal.stock(i/288);
            assert Arrays.equals(expected[i/288],new int[]{def.range(),def.damage(),def.delay(),def.cap(),def.reload()});
            var held=new HashSet<>(def.changes(null));
            held.removeAll(def.changes(k));held.addAll(k.changes(def));
            assert held.equals(new HashSet<>(k.changes(null)));
            keys.addAll(held);Collections.addAll(models,Arsenal.layers(k));
            assert Float.isFinite(Rig.gun(k).load());
        }
        models.remove("");
        for(String k:keys)asset("item/"+k);
        for(String m:models)asset("module/"+m);
        System.out.println("OK: 2016 tech builds, 7 profiles, delta refunds, "+models.size()+" layers");
    }
    static void asset(String key){
        if(ArsenalChecks.class.getResource("/assets/workshoparms/models/"+key+".json")==null)throw new AssertionError(key);
    }
}
