package workshop;
import java.util.Properties;

public class FallChecks {
    static void near(float a,float b){assert Math.abs(a-b)<.00001f:a+" != "+b;}
    public static void main(String[] args){
        for(int i=-1;i<16;i++){
            float rate=FallProtection.reduction(40,95,i,i,i,i);
            near(rate,i>=12?.95f:i>=6?.4f:0);
            near(FallProtection.remaining(20,rate),i>=12?1:i>=6?12:20);
        }
        near(FallProtection.reduction(40,95,12,6,-1,0),.3375f);
        near(FallProtection.reduction(40,95,12,12,-1,-1),.475f);
        near(FallProtection.remaining(8,.95f),.4f);
        Properties p=new Properties();
        p.setProperty("armor.fall.modernPercent","20");
        p.setProperty("armor.fall.technologyPercent","90");
        FallProtection.configure(p);
        assert FallProtection.modern==20&&FallProtection.technology==90;
        FallProtection.configure(new Properties());
        assert FallProtection.modern==40&&FallProtection.technology==95;
        System.out.println("OK: fall category, partial/mixed sets, post-enchantment damage, configured protection");
    }
}
