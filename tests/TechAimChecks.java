package workshop;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import net.minecraft.world.phys.Vec3;

public class TechAimChecks {
    public static void main(String[] args){
        int count=0;
        // World vertices are relative to camera and the separate model-view rotates them.
        // Simulate the actual 1.21.1 hand pipeline with different projections, including
        // vanilla bob translation in the world projection and camera rotation in both views.
        for(int yaw=-180;yaw<180;yaw+=15)for(int pitch=-75;pitch<=75;pitch+=15)
        for(float fov:new float[]{.65f,1.15f,1.6f}){
            Matrix4f view=new Matrix4f().rotateX((float)Math.toRadians(pitch)).rotateY((float)Math.toRadians(yaw));
            Matrix4f worldProjection=new Matrix4f().perspective(fov,1.777f,.05f,256).translate(.024f,-.038f,.01f).rotateZ(.035f);
            Matrix4f handProjection=new Matrix4f().perspective(1.2f,1.777f,.05f,256);
            for(float depth:new float[]{.5f,3,25,100,168}){
                Vector3f relative=new Matrix4f(view).invert().transformPosition(new Vector3f(.07f*depth,-.035f*depth,-depth));
                Vector3f mapped=TechMuzzle.between(relative,view,worldProjection,view,handProjection);
                Vector3f expected=new Matrix4f(worldProjection).mul(view).transformProject(new Vector3f(relative));
                Vector3f actual=new Matrix4f(handProjection).mul(view).transformProject(new Vector3f(mapped));
                assert mapped.isFinite();
                assert Math.abs(expected.x-actual.x)<.0002f && Math.abs(expected.y-actual.y)<.0002f: yaw+" "+pitch+" "+depth;
                count++;
            }
        }
        Vec3 o=new Vec3(10,12,14),forward=new Vec3(0,0,1);
        assert TechMuzzle.aligned(o,o.add(0,0,100),forward);
        assert TechMuzzle.aligned(o,o.add(2,0,100),forward);
        assert !TechMuzzle.aligned(o,o.add(100,0,0),forward);
        assert !TechMuzzle.aligned(o,o.add(0,0,-100),forward);
        System.out.println("OK: "+count+" coupled projection / camera cases, shot alignment guard");
    }
}
