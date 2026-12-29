package workshop;

public final class TechBalanceChecks {
    public static void main(String[] args){
        float[][] expected={
            {10,2.5f,3.5f,2,1.2f},
            {24,20.4f,15.6f,15.6f,9.6f},
            {4,2.4f,2,.12f,.04f},
            {27.6f,20.769f,19.251f,12.8754f,12.5718f},
            {7,1.75f,2.45f,1.4f,.84f},
            {36,30.6f,23.4f,23.4f,14.4f}
        };
        for(Tech.Rifle r:Tech.Rifle.values()){
            Kit k=Arsenal.stock(r.ordinal());
            if(r==Tech.Rifle.EMP){assert k.damage()==0;continue;}
            boolean ap=r==Tech.Rifle.RAIL;
            float raw=k.damage()*(r==Tech.Rifle.SCATTER?6:1)*Ammo.factor(ap?2:0,false);
            assert Math.abs(raw-expected[r.ordinal()][0])<.001;
            for(int set=12;set<=15;set++){
                float net=raw*(1-Tech.mitigation(set,r.kind,0,0,ap));
                assert Math.abs(net-expected[r.ordinal()][set-11])<.001:r+" "+set+" "+net;
            }
            if(k.laser()){
                int count=0;long ready=0;
                for(long tick=0;tick<200;tick++){
                    if(Tech.locked(tick,ready))continue;
                    count++;
                    ready=tick+k.delay();
                }
                assert count==(r==Tech.Rifle.SPECTRUM?25:50);
                assert k.with(11,1).delay()==k.delay();
            }
        }
        System.out.println("OK: 30 unarmored/zonal damage calculations, laser time gates (no reload)");
    }
}
