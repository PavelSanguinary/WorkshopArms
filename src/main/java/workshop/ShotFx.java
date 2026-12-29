package workshop;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** At most two authoritative ray endpoints per cosmetic message to nearby observers. */
record ShotFx(int shooter,int kit,long shot,Vec3 start,Ray first,Ray second,boolean tracer) implements CustomPacketPayload {
    record Ray(Vec3 end,int state){
        static Ray of(ServerLevel level,Vec3 end,BlockHitResult block){
            return new Ray(end,block!=null&&block.getType()==HitResult.Type.BLOCK?
                Block.getId(level.getBlockState(block.getBlockPos())):0);
        }
        void write(RegistryFriendlyByteBuf b,Vec3 start){
            b.writeFloat((float)(end.x-start.x));b.writeFloat((float)(end.y-start.y));
            b.writeFloat((float)(end.z-start.z));b.writeVarInt(state);
        }
        static Ray read(RegistryFriendlyByteBuf b,Vec3 start){
            return new Ray(start.add(b.readFloat(),b.readFloat(),b.readFloat()),b.readVarInt());
        }
        boolean nearby(Vec3 start,Vec3 eye){
            Vec3 v=end.subtract(start);
            double t=Math.clamp(eye.subtract(start).dot(v)/Math.max(1e-8,v.lengthSqr()),0,1);
            return eye.distanceToSqr(start.add(v.scale(t)))<32*32;
        }
    }
    static final Type<ShotFx> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath(Workshop.ID,"shot_fx"));
    public Type<ShotFx> type(){return TYPE;}
    static void register(PayloadRegistrar r){
        StreamCodec<RegistryFriendlyByteBuf,ShotFx> codec=StreamCodec.of(
            (b,s)->{
                b.writeBoolean(s.tracer);b.writeVarInt(s.shooter);b.writeVarInt(s.kit);b.writeVarLong(s.shot);b.writeVec3(s.start);
                s.first.write(b,s.start);b.writeBoolean(s.second!=null);
                if(s.second!=null)s.second.write(b,s.start);
            },
            b->{
                boolean tracer=b.readBoolean();int shooter=b.readVarInt(),kit=b.readVarInt();long shot=b.readVarLong();Vec3 start=b.readVec3();
                return new ShotFx(shooter,kit,shot,start,Ray.read(b,start),b.readBoolean()?Ray.read(b,start):null,tracer);
            });
        r.playToClient(TYPE,codec,(s,c)->ShotView.receive(s));
    }
    static void send(ServerLevel level,Player p,Kit k,Vec3 start,Ray first,Ray second,boolean tracer){
        sendAt(level,p,k,start,first,second,tracer,level.getGameTime());
    }
    static void sendAt(ServerLevel level,Player p,Kit k,Vec3 start,Ray first,Ray second,boolean tracer,long launch){
        var event=new ShotFx(p.getId(),k.code(),launch,start,first,second,tracer);
        for(var watcher:level.players()){
            Vec3 eye=watcher.getEyePosition();
            if(watcher==p||first.nearby(start,eye)||second!=null&&second.nearby(start,eye))
                PacketDistributor.sendToPlayer(watcher,event);
        }
    }
}
