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

final class EnergyRifle extends Item {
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
    static void init(){
        for(var rifle:Tech.Rifle.values())Workshop.PARTS.put(rifle.id,
            Workshop.ITEMS.registerItem(rifle.id,p->new EnergyRifle(p,rifle),new Item.Properties().stacksTo(1)));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e)->{
            for(int i=flights.size()-1;i>=0;i--){
                var flight=flights.remove(i);
                if(flight.step())flights.add(flight);
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e)->flights.clear());
    }
    EnergyRifle(Properties p,Tech.Rifle spec){super(p);this.spec=spec;}
    @Override public boolean shouldCauseReequipAnimation(ItemStack before,ItemStack after,boolean changed){
        return changed||before.getItem()!=after.getItem();
    }
    private static net.minecraft.nbt.CompoundTag state(ItemStack stack){
        return stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
    }
    int left(ItemStack st){return spec.remaining(state(st).getInt(SPENT));}
    boolean charging(ItemStack st,long now){
        var tag=state(st);
        return tag.getBoolean(RELOAD)&&tag.getLong(READY)>now;
    }
    @Override public void appendHoverText(ItemStack st,TooltipContext ctx,List<Component> lines,TooltipFlag flag){
        lines.add(Component.literal(spec==Tech.Rifle.SPECTRUM?"§bЛазер • мгновенный луч":"§6Плазма • летящий снаряд"));
        lines.add(Component.literal("§7Урон "+spec.power+" • до "+spec.range+" бл. • "+left(st)+"/"+spec.capacity));
        lines.add(Component.literal("§7ЛКМ • огонь   R • перезарядка "+spec.reload/20f+" с"));
    }
    void trigger(Player player,ItemStack st,boolean load){
        if(!(player instanceof ServerPlayer p)||!p.isAlive()||p.isSpectator()||p.isUsingItem())return;
        ServerLevel level=p.serverLevel();
        long now=level.getGameTime();
        if(p.getCooldowns().isOnCooldown(this)||state(st).getLong(READY)>now)return;
        int n=left(st);
        if(load&&n==spec.capacity)return;
        boolean refill=load||n==0;
        int wait=spec.delay(load,n);
        // As for WA magazines, credit charges on start and gate all uses until completion.
        CustomData.update(DataComponents.CUSTOM_DATA,st,tag->{
            tag.putLong(READY,now+wait);
            tag.putBoolean(RELOAD,refill);
            tag.putInt(SPENT,refill?0:spec.capacity-n+1);
        });
        p.getCooldowns().addCooldown(this,wait);
        if(refill){
            level.playSound(null,p.blockPosition(),SoundEvents.BEACON_POWER_SELECT,SoundSource.PLAYERS,.6f,1.35f);
            return;
        }
        boolean laser=spec==Tech.Rifle.SPECTRUM;
        level.playSound(null,p.blockPosition(),laser?SoundEvents.GUARDIAN_ATTACK:SoundEvents.BLAZE_SHOOT,
            SoundSource.PLAYERS,.85f,laser?1.75f:.65f);
        var flight=new Flight(p,spec);
        if(laser)flight.step();else flights.add(flight);
        p.swing(InteractionHand.MAIN_HAND,true);
    }

    /** A finite sweep per tick, with the launch direction fixed on the server. */
    private static final class Flight {
        final ServerLevel level;
        final ServerPlayer owner;
        final Tech.Rifle spec;
        final Vec3 direction;
        Vec3 start;
        int remaining;
        Flight(ServerPlayer owner,Tech.Rifle rifle){
            this.owner=owner;level=owner.serverLevel();spec=rifle;
            start=owner.getEyePosition();direction=owner.getLookAngle().normalize();remaining=spec.range;
        }
        boolean step(){
            if(!owner.isAlive()||owner.isRemoved()||owner.serverLevel()!=level||owner.isSpectator())return false;
            boolean laser=spec==Tech.Rifle.SPECTRUM;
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
                    var type=level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(laser?LASER:PLASMA);
                    var previous=Health.contact.get();
                    Health.contact.set(new Health.Contact(hit.entity(),List.of(hit.hit()),false,0));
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
