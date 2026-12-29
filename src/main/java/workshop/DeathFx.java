package workshop;

import java.util.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Cosmetic only: vanilla die(), drops, experience, statistics and player clone still run. */
record DeathFx(int entity,UUID uuid,boolean plasma,boolean nuclear,long tick,ResourceLocation dimension,Vec3 origin,float width,float height) implements CustomPacketPayload {
    static final Type<DeathFx> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath(Workshop.ID,"tech_death"));
    static final StreamCodec<RegistryFriendlyByteBuf,DeathFx> CODEC=StreamCodec.of(
        (b,p)->{b.writeVarInt(p.entity);b.writeUUID(p.uuid);b.writeBoolean(p.plasma);b.writeBoolean(p.nuclear);b.writeVarLong(p.tick);
            b.writeResourceLocation(p.dimension);b.writeVec3(p.origin);b.writeFloat(p.width);b.writeFloat(p.height);},
        b->new DeathFx(b.readVarInt(),b.readUUID(),b.readBoolean(),b.readBoolean(),b.readVarLong(),b.readResourceLocation(),b.readVec3(),b.readFloat(),b.readFloat()));
    public Type<DeathFx> type(){return TYPE;}
    static void register(PayloadRegistrar r){r.playToClient(TYPE,CODEC,(p,c)->DeathView.receive(p));}
    private record Pending(LivingEntity victim,ServerLevel level,LivingDeathEvent event,DeathFx packet){}
    private static final Map<LivingEntity,Pending> pending=new IdentityHashMap<>();
    private static final Map<LivingEntity,Long> sent=new WeakHashMap<>();

    static void init(){
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,DeathFx::death);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e)->flush());
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e)->{pending.clear();sent.clear();});
    }
    private static void death(LivingDeathEvent e){
        if(e.isCanceled()||!(e.getEntity().level() instanceof ServerLevel level))return;
        var kind=EnergyRifle.kind(e.getSource());
        boolean nuclear=e.getSource().is(Sun7.DAMAGE)||e.getSource().is(Doom7.DAMAGE);
        if(kind!=Tech.Kind.LASER&&kind!=Tech.Kind.PLASMA&&!nuclear)return;
        var victim=e.getEntity();
        long now=level.getGameTime();
        Long last=sent.get(victim);
        // A second callback for the same death cannot create a second broadcast.
        if(last!=null&&now-last<40)return;
        pending.putIfAbsent(victim,new Pending(victim,level,e,new DeathFx(victim.getId(),victim.getUUID(),
            kind==Tech.Kind.PLASMA,nuclear,now,level.dimension().location(),victim.position(),victim.getBbWidth(),victim.getBbHeight())));
    }
    private static void flush(){
        // Wait for die() to finish (including cancellation/totem processing).
        for(Pending p:pending.values()){
            if(p.event.isCanceled()||!p.victim.isDeadOrDying()||p.victim.level()!=p.level)continue;
            sent.put(p.victim,p.packet.tick);
            for(var watcher:p.level.players()){
                if(watcher==p.victim||watcher.distanceToSqr(p.packet.origin)<(p.event.getSource().is(Doom7.DAMAGE)?128*128:80*80))
                    PacketDistributor.sendToPlayer(watcher,p.packet);
            }
        }
        pending.clear();
    }
    boolean sane(){
        return !(plasma&&nuclear)&&Double.isFinite(origin.x)&&Double.isFinite(origin.y)&&Double.isFinite(origin.z)
            &&Float.isFinite(width)&&Float.isFinite(height)&&width>0&&height>0;
    }
}
