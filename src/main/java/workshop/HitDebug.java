package workshop;
import java.util.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
record HitDebug(int target,int mask,Vec3 point,float raw,float absorbed,float result,Vec3[] corners) implements CustomPacketPayload {
    static final Set<ServerPlayer> active=Collections.newSetFromMap(new WeakHashMap<>());
    static final Type<HitDebug> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath(Workshop.ID,"zone_debug"));
    public Type<HitDebug> type(){return TYPE;}
    static void register(PayloadRegistrar r){
        StreamCodec<RegistryFriendlyByteBuf,HitDebug> codec=StreamCodec.of((b,s)->{
            b.writeInt(s.target);b.writeInt(s.mask);b.writeVec3(s.point);b.writeFloat(s.raw);b.writeFloat(s.absorbed);b.writeFloat(s.result);if(s.target>=0)for(Vec3 point:s.corners)b.writeVec3(point);
        },b->{
            int target=b.readInt(),mask=b.readInt();Vec3 point=b.readVec3();
            float raw=b.readFloat(),armor=b.readFloat(),result=b.readFloat();
            Vec3[] corners=new Vec3[target<0?0:8];
            for(int i=0;i<corners.length;i++)corners[i]=b.readVec3();
            return new HitDebug(target,mask,point,raw,armor,result,corners);
        });
        r.playToClient(TYPE,codec,(s,c)->HitView.accept(s));
    }
    static boolean allowed(ServerPlayer p){return p.hasPermissions(2)||p.server.isSingleplayerOwner(p.getGameProfile());}
    static void toggle(ServerPlayer p){
        boolean on=!active.remove(p)&&allowed(p);if(on)active.add(p);
        PacketDistributor.sendToPlayer(p,new HitDebug(-1,on?1:0,Vec3.ZERO,0,0,0,new Vec3[0]));
        p.displayClientMessage(net.minecraft.network.chat.Component.literal(!allowed(p)?"Отладка • только оператор или хозяин мира":on?"Хитбоксы включены":"Хитбоксы выключены"),true);
    }
    String zones(){
        StringJoiner list=new StringJoiner(", ");
        for(int i=0;i<8;i++)if((mask&(1<<i))!=0)list.add(Trauma.zones[i]);
        return list.toString();
    }
    static void report(ServerPlayer victim,LivingDamageEvent.Post event,Health.Impact data){
        if(active.isEmpty())return;
        ServerPlayer attacker=event.getSource().getEntity() instanceof ServerPlayer a?a:null;
        boolean self=active.contains(victim)&&allowed(victim);
        boolean other=attacker!=null&&attacker!=victim&&active.contains(attacker)&&allowed(attacker);
        if(!self&&!other)return;
        float armor=Math.max(0,event.getReduction(DamageContainer.Reduction.ARMOR)-data.refund());
        int mask=0;var primary=data.parts().get(0);
        for(var part:data.parts()){
            mask|=1<<part.hit().zone();armor+=part.stopped();
            if(part.count()>primary.count())primary=part;
        }
        Body.Box exact=primary.hit().box();
        if(exact==null)exact=Body.of(victim).boxes[primary.hit().zone()];
        Vec3[] corners=new Vec3[8];
        for(int i=0;i<8;i++)corners[i]=exact.corner(i);
        HitDebug msg=new HitDebug(victim.getId(),mask,primary.hit().point(),event.getOriginalDamage(),armor,event.getNewDamage(),corners);
        if(self)PacketDistributor.sendToPlayer(victim,msg);
        if(other)PacketDistributor.sendToPlayer(attacker,msg);
        System.getLogger("workshoparms.hits").log(System.Logger.Level.INFO,"[WA-HIT] target="+victim.getScoreboardName()+" source="+event.getSource().getMsgId()+" zones="+msg.zones()+" raw="+msg.raw+" armor="+armor+" final="+msg.result+" contacts="+data.parts());
    }
}
