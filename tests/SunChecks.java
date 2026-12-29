package workshop;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
@SuppressWarnings("deprecation")
public class SunChecks {
    public static void main(String[] args){
        assert Sun7.power(0)==160 && Sun7.power(9)==80 && Sun7.power(18)==0 && Sun7.power(28)==0;
        Vec3 p=new Vec3(1,72,-12),v=new Vec3(1.85,.22,0);
        assert Sun7.trajectory(p,v,0).equals(p);
        for(int t=0;t<=64;t++){
            Vec3 at=Sun7.trajectory(p,v,t);
            assert Math.abs(at.x-1-1.85*t)<1e-8;
            assert at.z==p.z;
            assert (t<16||at.y<72.3);
            for(int mode=0;mode<5;mode++){
                var pulse=new Sun7.Pulse(123456L,mode,785+t,ResourceLocation.withDefaultNamespace("overworld"),at,v);
                var b=new RegistryFriendlyByteBuf(Unpooled.buffer(),RegistryAccess.EMPTY);
                try{
                    Sun7.Pulse.CODEC.encode(b,pulse);
                    assert pulse.equals(Sun7.Pulse.CODEC.decode(b));
                    assert !b.isReadable();
                }finally{b.release();}
            }
        }
        System.out.println("OK: Sunfall falloff, trajectory, 325 pulse packets");
    }
}
