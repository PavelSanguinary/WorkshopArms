package workshop;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Only discrete events travel over the network. Pose interpolation stays client side. */
record Signal(int playerId,int event,int duration,long started,int variant,int build,long serial) implements CustomPacketPayload {
    static final int RELOAD=1,HEAVY=2,LIGHT=3,CANCEL=4;
    static final Type<Signal> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath(Workshop.ID,"motion"));
    public Type<Signal> type(){return TYPE;}
    static void register(PayloadRegistrar r){
        StreamCodec<RegistryFriendlyByteBuf,Signal> codec=StreamCodec.of(
            (b,s)->{b.writeVarInt(s.playerId);b.writeByte(s.event);b.writeVarInt(s.duration);b.writeLong(s.started);b.writeByte(s.variant);b.writeVarInt(s.build);b.writeVarLong(s.serial);},
            b->new Signal(b.readVarInt(),b.readByte(),b.readVarInt(),b.readLong(),b.readByte(),b.readVarInt(),b.readVarLong()));
        r.playToClient(TYPE,codec,(s,c)->{
            if(c.player().level().getEntity(s.playerId) instanceof Player p)Motion.receive(p,s);
        });
    }
    private static long next;
    static void attack(Player p,int event,int variant,int build){
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p,new Signal(p.getId(),event,0,p.level().getGameTime(),variant,build,++next));
    }
    static void reload(Player p,int duration,int build){
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p,new Signal(p.getId(),RELOAD,duration,
            p.level().getGameTime(),p.getInventory().selected,build,++next));
    }
}
