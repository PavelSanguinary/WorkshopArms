package workshop;

import java.util.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3f;

final class EnergyRifle extends Gun {
    final Tech.Rifle spec;
    private static final ResourceKey<DamageType> LASER=key("laser"),PLASMA=key("plasma");
    private static final DustParticleOptions BEAM=new DustParticleOptions(new Vector3f(.08f,.92f,1),.62f);
    private static final DustParticleOptions BOLT=new DustParticleOptions(new Vector3f(1,.28f,.045f),1.65f);
    private static final List<Flight> flights=new ArrayList<>();
    private static final String SPENT="wa_spent",READY="wa_ready",RELOAD="wa_reload";
    private static ResourceKey<DamageType> key(String id){
        return ResourceKey.create(Registries.DAMAGE_TYPE,ResourceLocation.fromNamespaceAndPath(Workshop.ID,id));
    }
    static Tech.Kind kind(DamageSource s){
        return s.is(LASER)?Tech.Kind.LASER:s.is(PLASMA)?Tech.Kind.PLASMA:null;
    }
    private record Charge(ServerPlayer player,ServerLevel world,ItemStack stack,long due){}
    private static final List<Charge> charges=new ArrayList<>();
    static boolean locked(ItemStack st,long now){return state(st).getLong(READY)>now;}
    static void init(){
        for(var r:Tech.Rifle.values())Workshop.part("core_"+r.id,"Корпус • Техно");
        for(int i=0;i<2;i++){
            Workshop.part("emitter"+i,i==0?"Штатная дальность":"+20% дальности");
            Workshop.part("cell"+i,i==0?"Штатный заряд":"Больше зарядов • +0,5 с");
        }
        for(var rifle:Tech.Rifle.values())Workshop.PARTS.put(rifle.id,
            Workshop.ITEMS.registerItem(rifle.id,p->new EnergyRifle(p,rifle),new Item.Properties().stacksTo(1)));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e)->{
            for(int i=charges.size()-1;i>=0;i--){
                var c=charges.get(i);var p=c.player;
                if(!p.isAlive()||p.isRemoved()||p.isSpectator()||p.serverLevel()!=c.world||p.getMainHandItem()!=c.stack
                        ||p.getPersistentData().getLong("wa_emp")>c.world.getGameTime())charges.remove(i);
                else if(c.world.getGameTime()>=c.due){
                    charges.remove(i);
                    new Flight(p,Kit.from(c.stack)).step();
                    c.world.playSound(null,p.blockPosition(),SoundEvents.GENERIC_EXPLODE.value(),SoundSource.PLAYERS,.65f,1.6f);
                }
            }
            for(int i=flights.size()-1;i>=0;i--){
                var flight=flights.remove(i);
                if(flight.step())flights.add(flight);
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e)->{flights.clear();charges.clear();});
    }
    EnergyRifle(Properties p,Tech.Rifle spec){super(p,0,0,0);this.spec=spec;}
    @Override public boolean shouldCauseReequipAnimation(ItemStack before,ItemStack after,boolean changed){
        return changed||before.getItem()!=after.getItem();
    }
    private static net.minecraft.nbt.CompoundTag state(ItemStack stack){
        return stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
    }
    @Override int rounds(ItemStack st){return left(st);}
    int left(ItemStack st){int cap=Kit.from(st).cap();return cap-Math.clamp(state(st).getInt(SPENT),0,cap);}
    boolean charging(ItemStack st,long now){
        var tag=state(st);
        return tag.getBoolean(RELOAD)&&tag.getLong(READY)>now;
    }
    @Override public void appendHoverText(ItemStack st,TooltipContext ctx,List<Component> lines,TooltipFlag flag){
        lines.add(Component.literal("§bТехно • "+switch(spec){case SPECTRUM,SUPPORT->"Лазер";case PHOENIX->"Плазма";case SCATTER->"Плазма ×6";case RAIL->"Пробитие • подготовка 1,5 с";case EMP->"Блокировка технооружия • 3 с";case RESONANCE->"Звуковой конус";}));
        lines.add(Component.literal("§7Урон "+spec.power+" • до "+Kit.from(st).range()+" бл. • "+left(st)+"/"+Kit.from(st).cap()));
        lines.add(Component.literal("§7ЛКМ • огонь   R • перезарядка "+Kit.from(st).reload()/20f+" с"));
    }
    @Override void trigger(Player player,ItemStack st,boolean load,boolean aimed){
        if(!(player instanceof ServerPlayer p)||!p.isAlive()||p.isSpectator())return;
        ServerLevel level=p.serverLevel();
        long now=level.getGameTime();
        if(p.getPersistentData().getLong("wa_emp")>now){
            p.displayClientMessage(Component.literal("§cЭМИ • оружие отключено"),true);return;
        }
        Kit k=Kit.from(st);
        if(p.getCooldowns().isOnCooldown(this)||state(st).getLong(READY)>now)return;
        int n=left(st);
        if(load&&n==k.cap())return;
        boolean refill=load||n==0;
        int wait=refill?k.reload():k.delay();
        // As for WA magazines, credit charges on start and gate all uses until completion.
        CustomData.update(DataComponents.CUSTOM_DATA,st,tag->{
            tag.putLong(READY,now+wait);
            tag.putBoolean(RELOAD,refill);
            tag.putInt(SPENT,refill?0:k.cap()-n+1);
        });
        p.getCooldowns().addCooldown(this,wait);
        if(refill){
            Signal.reload(p,wait,k.code());
            level.playSound(null,p.blockPosition(),SoundEvents.BEACON_POWER_SELECT,SoundSource.PLAYERS,.6f,1.35f);
            return;
        }
        SoundEvent sound=switch(spec){
            case SPECTRUM,SUPPORT -> SoundEvents.GUARDIAN_ATTACK;
            case RESONANCE -> SoundEvents.WARDEN_SONIC_BOOM;
            case RAIL -> SoundEvents.BEACON_ACTIVATE;
            case EMP -> SoundEvents.BEACON_DEACTIVATE;
            default -> SoundEvents.BLAZE_SHOOT;
        };
        float pitch=switch(spec){
            case SPECTRUM -> 1.75f;
            case SUPPORT -> 1.23f;
            case PHOENIX -> .65f;
            case SCATTER -> 1.45f;
            default -> 1f;
        };
        level.playSound(null,p.blockPosition(),sound,SoundSource.PLAYERS,.85f,pitch);
        if(spec==Tech.Rifle.RAIL)charges.add(new Charge(p,level,st,now+30));
        else if(spec==Tech.Rifle.RESONANCE||spec==Tech.Rifle.SCATTER)spread(p,k);
        else{
            var flight=new Flight(p,k);
            if(spec==Tech.Rifle.PHOENIX)flights.add(flight);else flight.step();
        }
        p.swing(InteractionHand.MAIN_HAND,true);
    }

    private void spread(ServerPlayer p,Kit k){
        var level=p.serverLevel();
        Vec3 start=p.getEyePosition(),aim=p.getLookAngle();
        boolean sonic=spec==Tech.Rifle.RESONANCE;
        var grouped=new HashMap<LivingEntity,List<Body.Hit>>();
        Vec3 right=Vec3.directionFromRotation(0,p.getYRot()+90),up=right.cross(aim);
        int rays=sonic?49:6;
        for(int i=0;i<rays;i++){
            double angle=i*2.39996;
            double radius=sonic?.36*Math.sqrt(i/48d):i==0?0:.063;
            Vec3 dir=aim.add(right.scale(radius*Math.cos(angle))).add(up.scale(radius*Math.sin(angle))).normalize();
            Vec3 end=level.clip(new ClipContext(start,Gun.loadedEnd(level,start,dir,k.range()),
                ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p)).getLocation();
            var hit=Body.trace(p,start,end,e->e instanceof LivingEntity&&e.isAlive()&&!e.isSpectator()&&e.isPickable(),0);
            if(hit!=null){
                end=hit.getLocation();
                if(!(hit.entity() instanceof Player target)||p.canHarmPlayer(target))
                    grouped.computeIfAbsent((LivingEntity)hit.entity(),e->new ArrayList<>()).add(hit.hit());
            }
            for(int j=1;j<=(sonic?1:6);j++){
                var point=start.lerp(end,sonic?.28:j/6d);
                level.sendParticles(sonic?ParticleTypes.CLOUD:BOLT,point.x,point.y,point.z,1,0,0,0,0);
            }
        }
        grouped.forEach((target,hits)->{
            var type=level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(sonic?key("sonic"):PLASMA);
            Health.contact.set(new Health.Contact(target,sonic?List.of(hits.get(0)):hits,false,0));
            try{
                if(target.hurt(new DamageSource(type,p,p),spec.power*(sonic?1:hits.size()))&&sonic){
                    target.knockback(1.25,p.getX()-target.getX(),p.getZ()-target.getZ());
                    target.hurtMarked=true;
                }
            }finally{Health.contact.remove();}
        });
    }
    /** A finite sweep per tick, with the launch direction fixed on the server. */
    private static final class Flight {
        final ServerLevel level;
        final ServerPlayer owner;
        final Tech.Rifle spec;
        final Vec3 direction;
        Vec3 start;
        int remaining;
        Flight(ServerPlayer owner,Kit k){
            this.owner=owner;level=owner.serverLevel();spec=k.rifle();
            start=owner.getEyePosition();direction=owner.getLookAngle().normalize();remaining=k.range();
        }
        boolean step(){
            if(!owner.isAlive()||owner.isRemoved()||owner.serverLevel()!=level||owner.isSpectator())return false;
            boolean laser=spec!=Tech.Rifle.PHOENIX;
            int distance=laser?remaining:Math.min(2,remaining);
            Vec3 loaded=Gun.loadedEnd(level,start,direction,distance);
            var block=level.clip(new ClipContext(start,loaded,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,owner));
            Vec3 end=block.getLocation();
            var hit=Body.trace(owner,start,end,e->e instanceof LivingEntity&&e.isAlive()&&e.isPickable()&&!e.isSpectator()&&e!=owner,0);
            if(hit!=null)end=hit.getLocation();
            double len=start.distanceTo(end);
            int steps=laser?Math.min(48,(int)Math.ceil(len*1.4)):6;
            for(int i=1;i<=steps;i++){
                Vec3 v=start.lerp(end,i/(double)steps);
                if(laser&&v.distanceToSqr(start)<1)continue;
                level.sendParticles(laser?BEAM:BOLT,v.x,v.y,v.z,1,0,0,0,0);
            }
            if(!laser)level.sendParticles(ParticleTypes.FLAME,end.x,end.y,end.z,3,.05,.05,.05,.006);
            if(hit!=null||block.getType()==HitResult.Type.BLOCK){
                level.sendParticles(laser?ParticleTypes.ELECTRIC_SPARK:ParticleTypes.LAVA,end.x,end.y,end.z,6,.1,.1,.1,.025);
                if(hit!=null&&(!(hit.entity() instanceof Player other)||owner.canHarmPlayer(other))){
                    if(spec==Tech.Rifle.EMP){
                        if(hit.entity() instanceof ServerPlayer target&&!target.isCreative()){
                            target.getPersistentData().putLong("wa_emp",level.getGameTime()+60);
                            target.displayClientMessage(Component.literal("§cЭМИ • технооружие отключено на 3 с"),true);
                        }
                        return false;
                    }
                    boolean rail=spec==Tech.Rifle.RAIL;
                    var type=level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(rail?key("bullet"):laser?LASER:PLASMA);
                    var previous=Health.contact.get();
                    Health.contact.set(new Health.Contact(hit.entity(),List.of(hit.hit()),rail,rail?2:0));
                    try{hit.entity().hurt(new DamageSource(type,owner,owner),spec.power);}
                    finally{if(previous==null)Health.contact.remove();else Health.contact.set(previous);}
                }
                return false;
            }
            remaining-=distance;
            start=end;
            return remaining>0&&len>=distance-.0001;
        }
    }
}
