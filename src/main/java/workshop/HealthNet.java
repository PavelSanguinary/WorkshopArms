package workshop;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

final class HealthNet {
    static volatile int[] body=new int[Trauma.SIZE],display=Trauma.config.clone();
    static int configLength(){return Trauma.config.length;}
    record Readout(int[] data,boolean settings) implements CustomPacketPayload{
        static final Type<Readout> ID=new Type<>(ResourceLocation.fromNamespaceAndPath(Workshop.ID,"health"));
        public Type<Readout> type(){return ID;}
        static final StreamCodec<RegistryFriendlyByteBuf,Readout> CODEC=StreamCodec.of((b,v)->{
            b.writeBoolean(v.settings);for(int x:v.data)b.writeVarInt(x);
        },b->{boolean s=b.readBoolean();int[] d=new int[s?configLength():Trauma.SIZE];for(int i=0;i<d.length;i++)d[i]=b.readVarInt();return new Readout(d,s);});
    }
    record Use(int zone,int med) implements CustomPacketPayload{
        static final Type<Use> ID=new Type<>(ResourceLocation.fromNamespaceAndPath(Workshop.ID,"treat"));
        public Type<Use> type(){return ID;}
        static final StreamCodec<RegistryFriendlyByteBuf,Use> CODEC=StreamCodec.of((b,v)->{b.writeByte(v.zone);b.writeByte(v.med);},b->new Use(b.readUnsignedByte(),b.readUnsignedByte()));
    }
    record Edit(int action,int zone,int wound,int severity) implements CustomPacketPayload{
        static final Type<Edit> ID=new Type<>(ResourceLocation.fromNamespaceAndPath(Workshop.ID,"health_edit"));
        public Type<Edit> type(){return ID;}
        static final StreamCodec<RegistryFriendlyByteBuf,Edit> CODEC=StreamCodec.of((b,v)->{
            b.writeByte(v.action);b.writeByte(v.zone);b.writeByte(v.wound);b.writeByte(v.severity);
        },b->new Edit(b.readUnsignedByte(),b.readUnsignedByte(),b.readUnsignedByte(),b.readUnsignedByte()));
    }
    static void register(PayloadRegistrar r){
        r.playToClient(Readout.ID,Readout.CODEC,(v,c)->{if(v.settings)display=v.data;else body=v.data;});
        r.playToServer(Use.ID,Use.CODEC,(v,c)->Health.treat((ServerPlayer)c.player(),v.zone,v.med));
        r.playToServer(Edit.ID,Edit.CODEC,(v,c)->{
            if(c.player() instanceof ServerPlayer p)Health.editDamage(p,v.action,v.zone,v.wound,v.severity);
        });
    }
    static void send(ServerPlayer p,int[] d){PacketDistributor.sendToPlayer(p,new Readout(d.clone(),d.length==configLength()));}
}
