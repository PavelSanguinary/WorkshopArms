package workshop;
import java.util.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.item.*;
import net.minecraft.world.effect.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.*;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import static workshop.Workshop.*;
final class Gear {
    static final String[] ids={"jetpack","night_optics"};
    static final int[] cap={2400,12000};
    static final String KEY="workshoparms_equipment";
    static final WeakHashMap<ServerPlayer,Gear> live=new WeakHashMap<>();
    final ItemStack[] slots={ItemStack.EMPTY,ItemStack.EMPTY};
    boolean armed,night,ownVision,thrust;
    int until;
    static int index(Item i){return i==part(ids[0])?0:i==part(ids[1])?1:-1;}
    static void init(){
        for(int i=0;i<2;i++)PARTS.put(ids[i],ITEMS.registerItem(ids[i],Item::new,new Item.Properties().durability(cap[i])));
        var bus=NeoForge.EVENT_BUS;
        bus.addListener(Gear::tick);
        bus.addListener((PlayerEvent.PlayerLoggedInEvent e)->{if(e.getEntity() instanceof ServerPlayer p)get(p).sync(p);});
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent e)->{if(e.getEntity() instanceof ServerPlayer p){
            Gear a=get(p);a.stop(p);a.save(p);live.remove(p);
        }});
        bus.addListener((PlayerEvent.Clone e)->{
            if(e.getOriginal() instanceof ServerPlayer old&&e.getEntity() instanceof ServerPlayer p){
                Gear a=get(old);a.stop(old);a.save(p);live.remove(old);live.remove(p);
            }
        });
        bus.addListener((PlayerEvent.PlayerRespawnEvent e)->{if(e.getEntity() instanceof ServerPlayer p)get(p).sync(p);});
        bus.addListener((PlayerEvent.PlayerChangedDimensionEvent e)->{if(e.getEntity() instanceof ServerPlayer p){get(p).stop(p);get(p).sync(p);}});
        bus.addListener((PlayerEvent.StartTracking e)->{
            if(e.getEntity() instanceof ServerPlayer watcher&&e.getTarget() instanceof ServerPlayer subject)
                PacketDistributor.sendToPlayer(watcher,get(subject).state(subject));
        });
    }
    void stop(ServerPlayer p){armed=night=thrust=false;until=0;clearVision(p);}
    void clearVision(ServerPlayer p){
        var effect=p.getEffect(MobEffects.NIGHT_VISION);
        if(ownVision&&effect!=null&&effect.getAmplifier()==0&&!effect.isVisible()&&!effect.isInfiniteDuration()&&effect.getDuration()<=260)p.removeEffect(MobEffects.NIGHT_VISION);
        ownVision=false;p.getPersistentData().remove("waOwnVision");
    }
    static Gear get(ServerPlayer p){
        return live.computeIfAbsent(p,x->{
            Gear g=new Gear();var tag=x.getPersistentData().getCompound(KEY);
            for(int i=0;i<2;i++){
                var item=ItemStack.parseOptional(x.registryAccess(),tag.getCompound(ids[i]));
                if(item.is(part(ids[i])))g.slots[i]=item;
            }
            if(x.getPersistentData().getBoolean("waOwnVision")){g.ownVision=true;g.clearVision(x);}
            return g;
        });
    }
    void save(ServerPlayer p){
        CompoundTag t=new CompoundTag();
        for(int i=0;i<2;i++)if(!slots[i].isEmpty())t.put(ids[i],slots[i].save(p.registryAccess()));
        p.getPersistentData().put(KEY,t);
    }
    int energy(int i){return slots[i].isEmpty()?-1:Math.max(0,cap[i]-slots[i].getDamageValue());}
    record State(UUID id,int jet,int eyes,int flags) implements CustomPacketPayload {
        static final Type<State> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath(ID,"wearables"));
        public Type<State> type(){return TYPE;}
        boolean bit(int mask){return (flags&mask)!=0;}
    }
    static void register(PayloadRegistrar r){
        StreamCodec<RegistryFriendlyByteBuf,State> c=StreamCodec.of((b,s)->{
            b.writeUUID(s.id);b.writeInt(s.jet);b.writeInt(s.eyes);b.writeByte(s.flags);
        },b->new State(b.readUUID(),b.readInt(),b.readInt(),b.readUnsignedByte()));
        r.playToClient(State.TYPE,c,(s,ctx)->GearClient.accept(s));
    }
    State state(ServerPlayer p){return new State(p.getUUID(),energy(0),energy(1),(armed?1:0)|(night?2:0)|(thrust?4:0));}
    void sync(ServerPlayer p){PacketDistributor.sendToPlayersTrackingEntityAndSelf(p,state(p));}
    static void command(ServerPlayer p,int code){
        var a=get(p);
        if(code==4||code==5){a.until=code==4&&a.armed?p.tickCount+8:0;return;}
        if(code<0||code>7)return;
        int i=code%2;
        var inv=p.getInventory();
        if(code<2){
            if(a.slots[i].isEmpty()){
                int k=-1;
                for(int j=0;j<inv.getContainerSize();j++)if(inv.getItem(j).is(part(ids[i]))){k=j;break;}
                if(k<0){p.displayClientMessage(Component.literal("Нет предмета в инвентаре"),true);return;}
                a.slots[i]=inv.removeItem(k,1);
            }else{
                if(i==0){a.armed=false;a.until=0;a.thrust=false;}else{a.night=false;a.clearVision(p);}
                ItemStack old=a.slots[i];a.slots[i]=ItemStack.EMPTY;inv.placeItemBackInInventory(old);
            }
        }else if(code>=6){
            if(a.energy(i)<0||a.energy(i)>=cap[i])return;
            if(!p.isCreative()){
                int k=inv.findSlotMatchingItem(new ItemStack(Items.REDSTONE));
                if(k<0){p.displayClientMessage(Component.literal("Нужна красная пыль"),true);return;}
                inv.removeItem(k,1);
            }
            a.slots[i].setDamageValue(Math.max(0,a.slots[i].getDamageValue()-cap[i]/4));
        }else{
            if(a.energy(i)<=0){p.displayClientMessage(Component.literal("Открой экипировку • K"),true);return;}
            if(i==0){a.armed=!a.armed;a.until=0;}
            else{a.night=!a.night;if(!a.night)a.clearVision(p);}
        }
        inv.setChanged();a.save(p);a.sync(p);
    }
    static void tick(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        Gear g=get(p);
        if(!p.isAlive()||p.isSpectator()){if(g.armed||g.night||g.thrust){g.stop(p);g.sync(p);}return;}
        boolean flight=g.armed&&p.tickCount<g.until&&!p.isPassenger()&&!p.isFallFlying()&&!p.isSleeping()&&g.energy(0)>0;
        boolean changed=flight!=g.thrust;g.thrust=flight;
        if(flight){
            var v=p.getDeltaMovement();var dir=p.getLookAngle();
            double forward=p.isShiftKeyDown()?0:.024;
            p.setDeltaMovement(v.x*.95+dir.x*forward,Math.clamp(v.y+.145,-.45,.48),v.z*.95+dir.z*forward);
            p.hurtMarked=true;if(p.getDeltaMovement().y>=-.2)p.fallDistance=0;
            if(p.tickCount%3==0)p.serverLevel().sendParticles(ParticleTypes.FLAME,p.getX()-dir.x*.48,p.getY()+.62,p.getZ()-dir.z*.48,4,.14,.07,.14,.025);
            if(changed||p.tickCount%10==0)p.level().playSound(null,p.blockPosition(),Fx.sound("thrust"),SoundSource.PLAYERS,.52f,1f);
            g.slots[0].setDamageValue(g.slots[0].getDamageValue()+1);
            if(g.energy(0)==0){g.armed=g.thrust=false;changed=true;}
        }
        boolean using=g.night;
        if(using){
            var fx=p.getEffect(MobEffects.NIGHT_VISION);
            if(fx==null||g.ownVision&&fx.getDuration()<225&&!fx.isInfiniteDuration()&&!fx.isVisible()&&fx.getAmplifier()==0){
                p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION,260,0,false,false,false));g.ownVision=true;p.getPersistentData().putBoolean("waOwnVision",true);
            }
            g.slots[1].setDamageValue(g.slots[1].getDamageValue()+1);
            if(g.energy(1)==0){g.night=false;g.clearVision(p);changed=true;}
        }
        if(flight||using||changed){
            if(changed||p.tickCount%10==0){g.save(p);if(changed)g.sync(p);else PacketDistributor.sendToPlayer(p,g.state(p));}
        }
    }
}
