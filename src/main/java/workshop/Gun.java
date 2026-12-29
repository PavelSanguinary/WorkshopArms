package workshop;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import java.util.WeakHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import static workshop.Workshop.*;

class Gun extends Item {
    final int b,m,s;
    Gun(Properties p,int b,int m,int s){
        super(p);this.b=b;this.m=m;this.s=s;
    }
    @Override public boolean shouldCauseReequipAnimation(ItemStack before,ItemStack after,boolean changed){
        return changed||before.getItem()!=after.getItem();
    }
    @Override public int getUseDuration(ItemStack st,LivingEntity user){return 72000;}
    @Override public boolean canContinueUsing(ItemStack a,ItemStack b){return a.getItem()==b.getItem();}
    @Override public InteractionResultHolder<ItemStack> use(net.minecraft.world.level.Level level,Player p,InteractionHand hand){
        if(hand!=InteractionHand.MAIN_HAND)return InteractionResultHolder.pass(p.getItemInHand(hand));
        p.startUsingItem(hand);
        return InteractionResultHolder.consume(p.getItemInHand(hand));
    }
    int rounds(ItemStack st){
        return Math.clamp(st.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getInt("rounds"),0,Math.max(Kit.from(st).cap(),Kit.CAP[b]*(1+m)));
    }
    private static final WeakHashMap<Player,Long> LOCK=new WeakHashMap<>();
    static boolean waiting(Player p){return Tech.locked(p.level().getGameTime(),LOCK.getOrDefault(p,0L));}
    static void delay(Player p,int ticks){LOCK.put(p,p.level().getGameTime()+ticks);}
    @Override public void appendHoverText(ItemStack st,TooltipContext c,List<Component> t,TooltipFlag f){
        Kit k=Kit.from(st);
        t.add(Component.literal("§b"+CAL[b]+"   "+rounds(st)+"/"+k.cap()+"   §7"+Kit.LABEL[7][k.paint()]));
        t.add(Component.literal("§6"+Ammo.names[Ammo.type(st)]+" • B сменить"));
        t.add(Component.literal("§fУрон "+k.damage()+" • Дальность "+k.range()+" бл."));
        t.add(Component.literal("§7Темп "+1200/k.delay()+" в мин • Зарядка "+k.reload()/20f+" с"));
        t.add(Component.literal("§7"+Kit.LABEL[3][k.sight()]+" • "+Kit.LABEL[4][k.tip()]));
        t.add(Component.literal("§eЛКМ огонь • ПКМ прицел • R зарядка"));
        t.add(Component.literal("§7Для замены деталей нажми ПКМ по станку"));
    }
    static int family(Kit k){return k.body()==1||k.body()==2?0:k.body()>=6?2:1;}
    private static final WeakHashMap<Player,Long> LAST_DRAW=new WeakHashMap<>();
    @Override public void inventoryTick(ItemStack st,net.minecraft.world.level.Level level,net.minecraft.world.entity.Entity e,int slot,boolean selected){
        if(!selected||level.isClientSide||!(e instanceof Player p))return;
        long now=level.getGameTime();
        if(now-LAST_DRAW.getOrDefault(p,-20L)>1)
            Combat.sound(p,p.position(),"equip"+family(Kit.from(st)),.28f,1);
        LAST_DRAW.put(p,now);
    }
    void trigger(Player p,ItemStack st,boolean loading,boolean aimed){
        if(waiting(p))return;
        if(p.level() instanceof ServerLevel world){
            Kit k=Kit.from(st);
            int n=rounds(st),type=Ammo.type(st);
            boolean free=p.getAbilities().instabuild;
            if(loading||(!free&&n==0)){
                int cap=k.cap();if(n>=cap){delay(p,6);info(p,"Магазин полон");return;}
                int add=free?cap-n:p.getInventory().clearOrCountMatchingItems(a->a.is(part(Ammo.key(b,type))),cap-n,new SimpleContainer(0));
                if(add==0){delay(p,8);Combat.sound(p,p.position(),"empty"+family(k),.47f,1);info(p,"Нужны патроны "+CAL[b]);return;}
                CustomData.update(DataComponents.CUSTOM_DATA,st,tag->tag.putInt("rounds",free?n:n+add));
                int ticks=Math.max(1,Health.reload(p,k));
                delay(p,ticks);
                Signal.reload(p,ticks,k.code());
                ReloadAudio.start(p,st,ticks,k);
                info(p,"Заряжено "+(n+add)+"/"+cap);return;
            }
            if(!free)CustomData.update(DataComponents.CUSTOM_DATA,st,tag->tag.putInt("rounds",n-1));
            delay(p,k.delay());
            fire(world,p,k,aimed,type);
            p.swing(InteractionHand.MAIN_HAND,true);

        }
    }
    void info(Player p,String text){p.displayClientMessage(Component.literal(text),true);}
    // Only Workshop bullets hitting mobs ignore the vanilla ten-tick repeat damage window.
    private static final net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType> BULLET =
        net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE,
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(ID,"bullet"));
    private static void damage(ServerLevel level,Player p,net.minecraft.world.entity.Entity target,float amount,int type){
        var src=target instanceof net.minecraft.world.entity.Mob
            ? new net.minecraft.world.damagesource.DamageSource(level.registryAccess()
                .registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).getHolderOrThrow(BULLET),p,p)
            : level.damageSources().mobProjectile(p,p);
        if(target.hurt(src,amount)&&type==4)target.igniteForSeconds(4);
    }
    // Stop at the first unloaded chunk. A distant shot must not load terrain.
    static Vec3 loadedEnd(ServerLevel level,Vec3 start,Vec3 dir,int range){
        int x=net.minecraft.util.Mth.floor(start.x)>>4,z=net.minecraft.util.Mth.floor(start.z)>>4;
        int dx=dir.x<0?-1:1,dz=dir.z<0?-1:1;
        double tx=dir.x==0?Double.POSITIVE_INFINITY:((x+(dx>0?1:0))*16-start.x)/dir.x;
        double tz=dir.z==0?Double.POSITIVE_INFINITY:((z+(dz>0?1:0))*16-start.z)/dir.z;
        while(Math.min(tx,tz)<=range){
            double t=Math.min(tx,tz);
            if(tx==t){x+=dx;tx+=16/Math.abs(dir.x);}
            if(tz==t){z+=dz;tz+=16/Math.abs(dir.z);}
            if(!level.hasChunk(x,z))return start.add(dir.scale(Math.max(0,t-.001)));
        }
        return start.add(dir.scale(range));
    }
    void fire(ServerLevel level,Player p,Kit k,boolean aimed,int type){
        Vec3 start=p.getEyePosition();
        int pellets=k.category()==6?6:1;
        var batch=pellets>1?new java.util.IdentityHashMap<Player,Body>():null;
        var points=new java.util.HashMap<net.minecraft.world.entity.Entity,java.util.ArrayList<Body.Hit>>();
        var impacts=new java.util.HashMap<net.minecraft.world.entity.Entity,Integer>();
        ShotFx.Ray first=null,second=null;boolean contacted=false;
        for(int i=0;i<pellets;i++){
        Vec3 dir=p.getLookAngle().offsetRandom(p.getRandom(),(100-k.accuracy()+Health.arms(p)*.42f)*(pellets>1?.0011f:aimed?.000095f:.00084f)*(p.isSprinting()?1.65f:p.isShiftKeyDown()?.7f:1)).normalize();
        var block=level.clip(new ClipContext(start,loadedEnd(level,start,dir,k.range()),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p));
        Vec3 end=block.getLocation();
        var hit=Body.trace(p,start,end,
            e->e instanceof LivingEntity&&e.isPickable()&&!e.isSpectator()&&e!=p,0.1f,batch);
        if(hit!=null){
            end=hit.getLocation();points.computeIfAbsent(hit.getEntity(),x->new java.util.ArrayList<>()).add(hit.hit());
            if(!(hit.getEntity() instanceof Player other)||p.canHarmPlayer(other))impacts.merge(hit.getEntity(),1,Integer::sum);
        }
        boolean suppressed=k.tip()==2;
        if(i==0){
            contacted=hit!=null||block.getType()==HitResult.Type.BLOCK;
            Combat.sound(p,p.position(),(suppressed?"mute":"fire")+k.category(),
                suppressed?.42f:k.delay()<5?.72f:1.01f,1.04f-.038f*k.b()-.027f*k.length());
            if(hit!=null||block.getType()==HitResult.Type.BLOCK)
                Combat.sound(p,end,"bullet"+(hit!=null?"flesh":Combat.surface(block,p)),k.delay()<5?.28f:.43f,1);
        }
        if(i==0)first=ShotFx.Ray.of(level,end,hit==null?block:null);
        else if(i==1)second=ShotFx.Ray.of(level,end,hit==null?block:null);
        }
        ShotFx.send(level,p,k,start,first,second,type==6);
        impacts.forEach((target,count)->{
            Health.contact.set(new Health.Contact(target,points.get(target),true,type));
            try{damage(level,p,target,count*k.damage(),type);}finally{Health.contact.remove();}
        });
        Ammo.effects(level,p,type,start,first.end(),contacted);
    }
}
