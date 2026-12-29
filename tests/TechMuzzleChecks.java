package workshop;
import org.joml.Matrix4f;
import org.joml.Vector3f;
public class TechMuzzleChecks {
    public static void main(String[] args){
        Matrix4f world=new Matrix4f().perspective(1.3f,1.777f,.05f,256f);
        for(float fov:new float[]{.55f,1f,1.8f})for(int i=0;i<100;i++){
            Matrix4f hand=new Matrix4f().perspective(fov,1.777f,.05f,256f);
            Vector3f p=new Vector3f((i-50)*.006f,-.19f,-.5f-i*.01f);
            Vector3f mapped=TechMuzzle.reproject(p,hand,world);
            Vector3f a=hand.transformProject(new Vector3f(p)),b=world.transformProject(new Vector3f(mapped));
            assert java.lang.Math.abs(a.x-b.x)<.0001f&&java.lang.Math.abs(a.y-b.y)<.0001f;
            assert java.lang.Math.abs(p.z-mapped.z)<.0001f : p+" "+mapped;
        }
        float[] ends={20.24f,21.54f,19.2f,23.4f,22.51f,20.01f,22.45f};
        for(int r=0;r<7;r++)for(int barrel=0;barrel<2;barrel++){
            Kit k=Arsenal.stock(r).with(0,barrel);
            for(long shot=0;shot<20;shot++){
                var p=TechMuzzle.point(k,shot);
                assert java.lang.Math.abs(16*p.x+8-ends[r]-3*barrel)<.0001f;
                assert java.lang.Math.abs(p.y)<.2f&&java.lang.Math.abs(p.z)<.2f;
            }
        }
        System.out.println("OK: 300 projection conversions, 280 muzzle positions (7 profiles and 2 barrels)");
    }
}
