package workshop;
public class TechAmmoChecks {
    public static void main(String[] args){
        String[] keys={"laser","plasma","sonic","rail","laser","plasma","emp"};
        for(var r:Tech.Rifle.values()){
            assert TechAmmo.of(r).id.equals("ammo_"+keys[r.ordinal()]);
            for(var next:Tech.Rifle.values())for(int n=0;n<=120;n++){
                int keep=TechAmmo.retained(r,next,n,next.capacity);
                assert keep==(keys[r.ordinal()].equals(keys[next.ordinal()])?Math.min(n,next.capacity):0);
            }
        }
        System.out.println("OK: 7 ammo profiles, 5929 magazine transfers");
    }
}
