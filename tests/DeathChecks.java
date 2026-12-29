package workshop;

import java.util.UUID;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraft.resources.ResourceLocation;

@SuppressWarnings("deprecation")
public final class DeathChecks {
    private static final ResourceLocation DIM=ResourceLocation.withDefaultNamespace("overworld");
    public static void main(String[] args){
        int count=0;
        for(boolean plasma:new boolean[]{false,true}){
            int last=255;
            for(int i=-10;i<=240;i++){
                double age=i*.1;
                int body=DeathTimeline.body(plasma,age),overlay=DeathTimeline.overlay(plasma,age);
                int alpha=body>>>24;
                assert alpha<=last;last=alpha;
                assert (overlay>>>24)<=255;
                if(age>=20)assert alpha==0&&overlay>>>24==0;
                if(age<=0)assert alpha==255;
                assert DeathTimeline.expansion(plasma,age)>=1;
                count++;
            }
            for(int i=0;i<100;i++){
                DeathFx event=new DeathFx(i,new UUID(i,-i),plasma,!plasma&&(i%2==0),123456789L+i,DIM,new Vec3(-123.55+i,70+i*.5,90.25),.6f,1.8f);
                var buf=new RegistryFriendlyByteBuf(Unpooled.buffer(),RegistryAccess.EMPTY);
                try{
                    DeathFx.CODEC.encode(buf,event);
                    assert event.equals(DeathFx.CODEC.decode(buf));assert buf.readableBytes()==0;assert event.sane();
                }finally{buf.release();}
            }
        }
        assert !new DeathFx(1,new UUID(1,2),false,false,1,DIM,new Vec3(Double.NaN,0,0),1,1).sane();
        assert !new DeathFx(1,new UUID(1,2),true,false,1,DIM,Vec3.ZERO,0,1).sane();
        for(int life=15;life<46;life++)for(int age=-5;age<60;age++){
            float f=DeathTimeline.fade(age,life);assert f>=0&&f<=1;
            if(age<=0||age>=life)assert f==0;
        }
        System.out.println("OK: "+count+" material samples, 200 death packet round trips, sprite fade and bounds");
    }
}
