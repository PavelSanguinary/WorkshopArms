package workshop;

import java.util.*;
import java.nio.file.*;
import java.io.IOException;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.damagesource.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.*;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

final class Sun7 extends Item {
    static ResourceLocation id(String name){return ResourceLocation.fromNamespaceAndPath(Workshop.ID,name);}
    static final ResourceKey<DamageType> DAMAGE=ResourceKey.create(Registries.DAMAGE_TYPE,id("sunfall"));
    static final List<Flight> flights=new ArrayList<>();
    private static int crater;
    private static long sequence;
    static void init(IEventBus bus){
        Workshop.PARTS.put("sunfall",Workshop.ITEMS.registerItem("sunfall",Sun7::new,new Properties().stacksTo(1).rarity(Rarity.EPIC)));
        Doom7.register();
        Workshop.PARTS.put("sun_core",Workshop.ITEMS.registerItem("sun_core",Item::new,new Properties().stacksTo(4).rarity(Rarity.RARE)));
        for(String name:List.of("sun_launch","sun_blast","sun_ash"))
            Fx.sounds.put(name,Fx.AUDIO.register(name,()->SoundEvent.createVariableRangeEvent(id(name))));
        bus.addListener((RegisterPayloadHandlersEvent e)->e.registrar("4.0.0-alpha.7.1").playToClient(Pulse.TYPE,Pulse.CODEC,(p,c)->SunView.receive(p)));
        if(FMLEnvironment.dist.isClient())SunView.init();
        NeoForge.EVENT_BUS.addListener((ServerAboutToStartEvent e)->load());
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e)->{flights.clear();Doom7.clear();});
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e)->{
            for(int i=flights.size()-1;i>=0;i--)if(flights.get(i).step())flights.remove(i);
            Doom7.tick();
        });
    }
    private static void load(){
        crater=0;
        try{
            var path=FMLPaths.CONFIGDIR.get().resolve("workshoparms/sunfall.properties");
            Files.createDirectories(path.getParent());
            if(!Files.exists(path))Files.writeString(path,"# 0 preserves terrain. Allowed explosion strengths 1-7. Restart server to apply.\nblockPower=0\n");
            var prop=new java.util.Properties();
            try(var in=Files.newInputStream(path)){prop.load(in);}
            crater=Math.clamp(Integer.parseInt(prop.getProperty("blockPower","0").trim()),0,7);
        }catch(IOException|IllegalArgumentException ex){
            System.getLogger("workshoparms").log(System.Logger.Level.WARNING,"Sunfall terrain damage disabled",ex);
        }
    }
    Sun7(Properties p){super(p);}
    @Override public void appendHoverText(ItemStack s,TooltipContext ctx,List<Component> lines,TooltipFlag flags){
        lines.add(Component.literal("§6ПКМ • Ядерная капсула • Радиус 18 блоков"));
        lines.add(Component.literal("§cОпасно для стрелка! Перезарядка 6 с"));
        lines.add(Component.translatable("tooltip.workshoparms.doom_select"));
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
        ItemStack s=player.getItemInHand(hand);
        if(!player.isAlive()||player.isSpectator()||player.getCooldowns().isOnCooldown(this))return InteractionResultHolder.fail(s);
        if(level instanceof ServerLevel world&&player instanceof ServerPlayer p){
            if(flights.size()>=32)return InteractionResultHolder.fail(s);
            boolean doom=hand==InteractionHand.MAIN_HAND&&p.getOffhandItem().is(Workshop.part(Doom7.AMMO));
            if(doom){
                if(Doom7.busy(flights)){p.displayClientMessage(Component.translatable("message.workshoparms.doom_busy"),true);return InteractionResultHolder.fail(s);}
                if(!p.getAbilities().instabuild)p.getOffhandItem().shrink(1);
            }else if(!p.getAbilities().instabuild){
                ItemStack ammo=ItemStack.EMPTY;
                for(int i=0;i<p.getInventory().getContainerSize();i++){
                    var x=p.getInventory().getItem(i);
                    if(x.is(Workshop.part("sun_core"))){ammo=x;break;}
                }
                if(ammo.isEmpty()){p.displayClientMessage(Component.literal("Нужна ядерная капсула"),true);return InteractionResultHolder.fail(s);}
                ammo.shrink(1);
            }
            var flight=new Flight(world,p,doom);flights.add(flight);flight.send(doom?3:0);
            world.playSound(null,p.blockPosition(),Fx.sound("sun_launch"),SoundSource.PLAYERS,2f,.9f);
            p.getCooldowns().addCooldown(this,120);
        }
        return InteractionResultHolder.sidedSuccess(s,level.isClientSide);
    }
    record Pulse(long seq,int mode,long tick,ResourceLocation dimension,Vec3 at,Vec3 velocity) implements CustomPacketPayload{
        static final Type<Pulse> TYPE=new Type<>(id("sun_pulse"));
        static final StreamCodec<RegistryFriendlyByteBuf,Pulse> CODEC=StreamCodec.of(
            (b,p)->{b.writeLong(p.seq);b.writeByte(p.mode);b.writeVarLong(p.tick);b.writeResourceLocation(p.dimension);b.writeVec3(p.at);b.writeVec3(p.velocity);},
            b->new Pulse(b.readLong(),b.readUnsignedByte(),b.readVarLong(),b.readResourceLocation(),b.readVec3(),b.readVec3()));
        public Type<Pulse> type(){return TYPE;}
    }
    static Vec3 trajectory(Vec3 start,Vec3 velocity,double t){return start.add(velocity.scale(t)).add(0,-.013*t*t,0);}
    static float power(double distance){return (float)(160*Math.clamp(1-distance/18,0,1));}
    static final class Flight {
        final long seq=++sequence;
        final ServerLevel world;
        final ServerPlayer owner;
        final boolean doom;
        final Vec3 start,velocity;
        Vec3 at; int age;
        Flight(ServerLevel w,ServerPlayer p,boolean doom){
            world=w;owner=p;this.doom=doom;at=start=p.getEyePosition();velocity=p.getLookAngle().scale(1.85).add(0,.22,0);
        }
        void send(int mode){
            var packet=new Pulse(seq,mode,world.getGameTime(),world.dimension().location(),at,velocity);
            for(var p:world.players())if(p.distanceToSqr(at)<(doom?448*448:mode==0?224*224:144*144)||p==owner)PacketDistributor.sendToPlayer(p,packet);
        }
        boolean step(){
            Vec3 next=trajectory(start,velocity,++age);
            if(owner.isRemoved()||owner.level()!=world||!world.getChunkSource().hasChunk((int)Math.floor(next.x) >> 4,(int)Math.floor(next.z) >> 4)||
               !world.getWorldBorder().isWithinBounds(BlockPos.containing(next))||world.isOutsideBuildHeight(BlockPos.containing(next))){
                send(2);return true;
            }
            var block=world.clip(new ClipContext(at,next,ClipContext.Block.COLLIDER,ClipContext.Fluid.ANY,owner));
            boolean hit=block.getType()!=HitResult.Type.MISS;
            Vec3 end=hit?block.getLocation():next;
            for(var target:world.getEntitiesOfClass(LivingEntity.class,new AABB(at,end).inflate(.3),e->e!=owner&&e.isAlive()&&!e.isSpectator())){
                var box=target.getBoundingBox().inflate(.17);
                var impact=box.contains(at)?Optional.of(at):box.clip(at,end);
                if(impact.isPresent()){end=impact.get();hit=true;}
            }
            if(!hit&&age<64){at=end;return false;}
            at=end.lerp(at,.06);
            if(doom){send(4);Doom7.blast(world,owner,at);return true;}
            send(1);
            var src=new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE),owner,owner,at);
            for(var e:world.getEntitiesOfClass(LivingEntity.class,new AABB(at,at).inflate(18))){
                if(!e.isAlive()||e.isSpectator()||e instanceof Player q&&q!=owner&&!owner.canHarmPlayer(q))continue;
                Vec3 center=e.getBoundingBox().getCenter();
                float damage=power(center.distanceTo(at));
                if(damage<=0)continue;
                if(world.clip(new ClipContext(at,center,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,owner)).getType()!=HitResult.Type.MISS)continue;
                if(e.hurt(src,damage)){
                    Vec3 v=center.subtract(at).normalize().scale(damage*.012);
                    e.push(v.x,.22+Math.max(v.y,0),v.z);e.hurtMarked=true;
                }
            }
            if(crater>0&&owner.mayBuild()&&world.mayInteract(owner,BlockPos.containing(at)))
                world.explode(owner,src,BLOCKS_ONLY,at,crater,false,Level.ExplosionInteraction.TNT);
            return true;
        }
    }
    private static final ExplosionDamageCalculator BLOCKS_ONLY=new ExplosionDamageCalculator(){
        @Override public boolean shouldDamageEntity(Explosion x,Entity e){return false;}
        @Override public float getKnockbackMultiplier(Entity e){return 0;}
    };
}
