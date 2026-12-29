package workshop;
import java.util.*;
public class ArsenalChecks {
    public static void main(String[] args){
        int[][] expected={{100,10,8,24,30},{60,24,18,8,50},{12,4,20,8,40},{140,30,30,4,60},
            {80,7,4,80,80},{24,6,18,6,50},{35,0,80,3,60}};
        assert Arsenal.read(Arsenal.BASE-1)==null&&Arsenal.read(Arsenal.LIMIT)==null;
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
        for(int i=0;i<2016;i++){
            Kit base=Arsenal.read(Arsenal.BASE+i);
            Kit mod=base.with(11,1);
            if(!base.laser()){assert mod.equals(base);continue;}
            assert mod.boosted()&&mod.code()>=Arsenal.BASE+2016;
            assert Arsenal.read(mod.code()).equals(mod)&&mod.with(11,0).equals(base);
            assert mod.damage()==2*base.damage()&&mod.techKick()==3.5f*base.techKick();
            assert mod.changes(base).equals(List.of("laser_recoil"))&&base.changes(mod).isEmpty();
            assert !mod.with(8,9).boosted()&&mod.with(8,9).decor()==0;
            keys.addAll(mod.changes(base));Collections.addAll(models,Arsenal.layers(mod));
        }
        models.remove("");
        for(String k:keys)asset("item/"+k);
        for(String m:models)asset("module/"+m);
        System.out.println("OK: 2016 stock + 576 boosted tech builds, 7 profiles, delta refunds, "+models.size()+" layers");
    }
    static void asset(String key){
        if(ArsenalChecks.class.getResource("/assets/workshoparms/models/"+key+".json")==null)throw new AssertionError(key);
    }
}
