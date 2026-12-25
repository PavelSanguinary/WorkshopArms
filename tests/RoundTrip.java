package workshop;
import java.io.*;
import net.minecraft.nbt.*;

public final class RoundTrip {
    public static void main(String[] args)throws Exception{
        for(int i=0;i<Blade.COUNT;i++){
            Kit kit=i<Patterns.KITS.length?Patterns.KITS[i]:Kit.decode((int)((long)i*279481%Kit.COUNT));
            var data=new CompoundTag();
            data.putInt("kit",kit.code());data.putInt("rounds",kit.cap()-1);
            data.putInt("blade",i);data.putString("donor","minecraft:stone");
            var bytes=new ByteArrayOutputStream();
            NbtIo.write(data,new DataOutputStream(bytes));
            var result=NbtIo.read(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));
            if(!data.equals(result)||!Kit.decode(result.getInt("kit")).equals(kit)||Blade.decode(result.getInt("blade")).code()!=i)
                throw new AssertionError(i);
        }
        for(int i=0;i<Kit.COUNT;i+=11){
            Kit k=Kit.decode(i);Rig r=Rig.gun(k);
            float shift=-(k.sightHeight()-8)*r.scale()/16;
            if(k.sight()==2){
                float depth=16*r.eyeRelief(k)/r.scale();
                float edge=9.5f+(7+3*k.b()+(k.tip()==2?5.31f:k.tip()==1?2.66f:1.37f))*k.barrelScale();
                if((k.sightHeight()-10.64f)/(depth+edge)<2f/(depth+3.4f))throw new AssertionError(k);
            }
            float y=shift+r.scale()*(k.sightHeight()-8)/16;
            if(Math.abs(y)>.00001||r.eyeRelief(k)<.2)throw new AssertionError(k);
        }
        System.out.println("OK: "+Blade.COUNT+" binary NBT round trips; "+Patterns.KITS.length+" patterns; sight height");
    }
}
