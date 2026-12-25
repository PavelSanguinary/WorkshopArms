package workshop;

import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.effect.*;
import net.minecraft.world.item.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.*;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import static workshop.Workshop.*;

// Vanilla projectile tracking and item renderer. Only projectiles marked on the server get effects.
final class Special extends Item {
    static final String[] IDS={"frag","smoke_can","stun","rpg","disposable"};
    static final String TAG="workshoparms_payload";
    final int mode;
    Special(Properties prop,int type){super(prop);mode=type;}
    static void register(){
        for(int i=0;i<5;i++){
            int type=i;
            PARTS.put(IDS[i],ITEMS.registerItem(IDS[i],p->new Special(p,type),new Properties().stacksTo(i<3?8:1)));
        }
        part("charge","Для РПГ или подствольного модуля");
        NeoForge.EVENT_BUS.addListener(Special::impact);
        NeoForge.EVENT_BUS.addListener(Special::tick);
    }
    public UseAnim getUseAnimation(ItemStack st){return mode<3?UseAnim.SPEAR:UseAnim.BOW;}
    public int getUseDuration(ItemStack st,LivingEntity user){return 72000;}
    public InteractionResultHolder<ItemStack> use(Level l,Player p,InteractionHand h){
        if(LaunchGate.trigger(mode,true)){
            var st=p.getItemInHand(h);
            if(l instanceof ServerLevel world&&launch(world,p,st,mode,1))p.swing(h,true);
            // Latch this use until release. The projectile was already created on press.
            if(!st.isEmpty())p.startUsingItem(h);
            return InteractionResultHolder.sidedSuccess(st,l.isClientSide);
        }
        p.startUsingItem(h);return InteractionResultHolder.consume(p.getItemInHand(h));
    }
    public void releaseUsing(ItemStack st,Level l,LivingEntity user,int left){
        if(l instanceof ServerLevel world&&user instanceof Player p&&p.isAlive()&&!p.isSpectator()){
            int ticks=getUseDuration(st,p)-left;
            if(!LaunchGate.trigger(mode,false))return;
            if(launch(world,p,st,mode,Math.min(1,ticks/14f)))p.swing(p.getUsedItemHand(),true);
        }
    }
    static boolean launch(ServerLevel l,Player p,ItemStack st,int mode,float strength){
        boolean cooling=p.getCooldowns().isOnCooldown(st.getItem());
        boolean free=p.getAbilities().instabuild;
        boolean ammo=free||!LaunchGate.needsCharge(mode)||p.getInventory().countItem(part("charge"))>0;
        if(!LaunchGate.ready(mode,cooling,p.isSpectator(),free,ammo)){
            if(!ammo&&!cooling&&!p.isSpectator())p.displayClientMessage(net.minecraft.network.chat.Component.literal("Нужен заряд"),true);
            return false;
        }
        var ball=new Snowball(l,p);
        ball.setItem(new ItemStack(mode<3?st.getItem():part("charge")));
        ball.getPersistentData().putInt(TAG,mode);
        ball.setNoGravity(mode==3||mode==4);
        ball.shootFromRotation(p,p.getXRot(),p.getYRot(),0,mode<3?.65f+.88f*strength:mode==5?1.56f:2.26f,.32f);
        if(!l.addFreshEntity(ball))return false;
        p.getCooldowns().addCooldown(st.getItem(),LaunchGate.cooldown(mode));
        if(!free){
            if(LaunchGate.needsCharge(mode))p.getInventory().clearOrCountMatchingItems(a->a.is(part("charge")),1,new SimpleContainer(0));
            else st.shrink(1);
        }
        Combat.sound(p,p.position(),"launch"+mode,.85f,1);
        return true;
    }
    static void tick(EntityTickEvent.Post e){
        if(!(e.getEntity() instanceof Snowball s)||!(s.level() instanceof ServerLevel l)||!s.getPersistentData().contains(TAG)||s.isRemoved())return;
        int type=s.getPersistentData().getInt(TAG);
        if(type>=3)l.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,s.getX(),s.getY(),s.getZ(),2,.04,.04,.04,.01);
        if(s.tickCount>65)burst(l,s,s.position());
    }
    static void impact(ProjectileImpactEvent e){
        if(e.getProjectile() instanceof Snowball s&&s.level() instanceof ServerLevel l&&s.getPersistentData().contains(TAG)){
            e.setCanceled(true);
            burst(l,s,e.getRayTraceResult().getLocation().subtract(s.getDeltaMovement().normalize().scale(.12)));
        }
    }
    static void burst(ServerLevel l,Snowball s,Vec3 at){
        if(s.isRemoved())return;
        int type=s.getPersistentData().getInt(TAG);s.discard();
        var owner=s.getOwner();
        l.playSound(null,net.minecraft.core.BlockPos.containing(at),Fx.sound("boom"+type),SoundSource.PLAYERS,1.22f,1);
        if(type==1){
            AreaEffectCloud fog=new AreaEffectCloud(l,at.x,at.y,at.z);
            fog.setRadius(3.6f);fog.setWaitTime(0);fog.setDuration(125);
            fog.setParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE);
            fog.addEffect(new MobEffectInstance(MobEffects.BLINDNESS,28,0,false,false));
            l.addFreshEntity(fog);
            l.sendParticles(ParticleTypes.LARGE_SMOKE,at.x,at.y+.7,at.z,72,.98,.66,.98,.06);
            return;
        }
        l.sendParticles(type==2?ParticleTypes.FLASH:ParticleTypes.EXPLOSION_EMITTER,at.x,at.y,at.z,1,0,0,0,0);
        double radius=new double[]{4,0,7,5.8,4.8,3.6}[type];
        for(var v:l.getEntitiesOfClass(LivingEntity.class,new AABB(at,at).inflate(radius))){
            if(!v.isAlive()||v.isSpectator()||v!=owner&&owner instanceof Player p&&v instanceof Player q&&!p.canHarmPlayer(q))continue;
            double distance=v.position().distanceTo(at);
            if(distance>=radius||l.clip(new ClipContext(at,v.getEyePosition(),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,v)).getType()!=HitResult.Type.MISS)continue;
            float power=(float)(1-distance/radius);
            if(type==2){
                int duration=15+Math.round(70*power);
                v.addEffect(new MobEffectInstance(MobEffects.BLINDNESS,duration));
                v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,duration,1));
            }else{
                v.hurt(l.damageSources().explosion(s,owner),power*(type==3?21:type==4?17:type==0?13:10));
                Vec3 shove=v.position().subtract(at).normalize().scale(.59*power);
                v.push(shove.x,.24*power,shove.z);
            }
        }
    }
}
