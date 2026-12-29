package workshop;

import java.util.*;
import java.util.function.Supplier;
import net.minecraft.core.particles.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Arena opponents. All choices, telegraphs, collision and rewards run on the server. */
final class Boss7 extends PathfinderMob {
    static final String[] IDS={"assault","robot","mutant","reactor","commander","signal"};
    static final int[] HEALTH={175,270,210,250,195,310};
    static final float[] WIDTH={1.35f,1.95f,1.45f,1.65f,1.15f,1.5f}, HEIGHT={2.46f,3f,2.38f,2.68f,2.22f,2.56f};
    static final List<Supplier<EntityType<Boss7>>> TYPES=new ArrayList<>();
    static final Map<String,Supplier<SoundEvent>> SOUNDS=new HashMap<>();
    final int kind;
    private final ServerBossEvent bar;
    private int cooldown=28,round,wind,reinforced,burst;
    private LivingEntity locked;
    private Vec3 mark;
    private final List<Missile> missiles=new ArrayList<>();
    int flash,charge,weapon;
    private record Missile(Vec3 pos,Vec3 velocity,int ticks){}
    static void init(IEventBus bus){
        DeferredRegister<EntityType<?>> registry=DeferredRegister.create(Registries.ENTITY_TYPE,Workshop.ID);
        DeferredRegister<SoundEvent> sounds=DeferredRegister.create(Registries.SOUND_EVENT,"waboss");
        for(int i=0;i<6;i++){
            final int id=i;
            String key=IDS[i]+"_boss";
            TYPES.add(registry.register(key,()->EntityType.Builder.<Boss7>of((t,l)->new Boss7(t,l,id),MobCategory.MONSTER)
                .sized(WIDTH[id],HEIGHT[id]).clientTrackingRange(10).build(Workshop.ID+":"+key)));
            for(String suffix:new String[]{"attack","hurt","death"}){
                String event=IDS[i]+"_"+suffix;
                SOUNDS.put(event,sounds.register(event,()->SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("waboss",event))));
            }
        }
        registry.register(bus);sounds.register(bus);
        bus.addListener((EntityAttributeCreationEvent e)->{
            for(int i=0;i<6;i++)e.put(TYPES.get(i).get(),Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH,HEALTH[i]).add(Attributes.MOVEMENT_SPEED,i==2?.37:i==4?.31:.235)
                .add(Attributes.FOLLOW_RANGE,42).add(Attributes.ATTACK_DAMAGE,i==2?12:9)
                .add(Attributes.ARMOR,new int[]{17,14,5,12,10,8}[i])
                .add(Attributes.KNOCKBACK_RESISTANCE,i==2?.25:.78).build());
        });
        if(net.neoforged.fml.loading.FMLEnvironment.dist.isClient())BossVisuals.init(bus);
    }
    Boss7(EntityType<? extends Boss7> type,Level level,int id){
        super(type,level);kind=id;xpReward=65+id*10;setPersistenceRequired();
        bar=new ServerBossEvent(getDisplayName(),BossEvent.BossBarColor.values()[id],BossEvent.BossBarOverlay.NOTCHED_10);
        goalSelector.addGoal(0,new FloatGoal(this));
    }
    private SoundEvent sound(String suffix){return SOUNDS.get(IDS[kind]+"_"+suffix).get();}
    @Override protected SoundEvent getHurtSound(DamageSource s){return sound("hurt");}
    @Override protected SoundEvent getDeathSound(){return sound("death");}
    @Override public void startSeenByPlayer(ServerPlayer player){super.startSeenByPlayer(player);bar.addPlayer(player);}
    @Override public void stopSeenByPlayer(ServerPlayer player){super.stopSeenByPlayer(player);bar.removePlayer(player);}
    @Override public void addAdditionalSaveData(CompoundTag t){super.addAdditionalSaveData(t);t.putInt("WAReinforce",reinforced);t.putInt("WARound",round);}
    @Override public void readAdditionalSaveData(CompoundTag t){super.readAdditionalSaveData(t);reinforced=t.getInt("WAReinforce");round=t.getInt("WARound");}
    @Override protected void dropCustomDeathLoot(ServerLevel level,DamageSource source,boolean playerKill){
        super.dropCustomDeathLoot(level,source,playerKill);
        if(!playerKill)return;
        spawnAtLocation(new ItemStack(Workshop.part("relic_"+kind)));
        if(kind==1||kind==3||kind==5){
            spawnAtLocation(new ItemStack(Workshop.part("sun_core")));
            if(random.nextInt(6)==0)spawnAtLocation(new ItemStack(Workshop.part("sunfall")));
            if(random.nextInt(Doom7.DROP_CHANCE)==0)spawnAtLocation(new ItemStack(Workshop.part(Doom7.AMMO)));
        }
    }
    @Override public boolean hurt(DamageSource s,float amount){
        if(s.getEntity() instanceof LivingEntity attacker&&!s.is(DamageTypeTags.BYPASSES_INVULNERABILITY)){
            var k=EnergyRifle.kind(s);
            amount*=switch(kind){
                case 0->getLookAngle().dot(attacker.position().subtract(position()).normalize())<-.32?2.1f:.74f;
                case 1->k==Tech.Kind.PLASMA?1.6f:k==Tech.Kind.LASER?.52f:1;
                case 2->s.is(DamageTypeTags.IS_FIRE)||k==Tech.Kind.LASER?1.55f:1;
                case 3->wind>0?1.7f:k==Tech.Kind.LASER?.4f:1;
                case 4->distanceToSqr(attacker)<16?1.45f:1;
                default->wind>0?1.85f:k==Tech.Kind.PLASMA?.6f:1;
            };
        }
        return super.hurt(s,amount);
    }
    private static boolean valid(LivingEntity t){
        return t instanceof Player p&&p.isAlive()&&!p.isCreative()&&!p.isSpectator()&&!p.isRemoved();
    }
    int phase(){return getHealth()<getMaxHealth()*.33f?2:getHealth()<getMaxHealth()*.67f?1:0;}
    @Override public void handleEntityEvent(byte b){
        if(b==95)flash=tickCount+9;
        else if(b==96||b==97){charge=tickCount+14;weapon=b-96;}
        else super.handleEntityEvent(b);
    }
    private List<Player> nearby(double range){
        return level().getEntitiesOfClass(Player.class,getBoundingBox().inflate(range),p->valid(p)&&distanceToSqr(p)<=range*range&&hasLineOfSight(p));
    }
    private boolean clear(Vec3 a,Vec3 b){
        return level().clip(new ClipContext(a,b,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,this)).getType()==HitResult.Type.MISS;
    }
    private void trail(SimpleParticleType type,Vec3 a,Vec3 b){
        var w=(ServerLevel)level();int n=Math.min(20,2+(int)a.distanceTo(b));
        for(int i=0;i<n;i++){
            Vec3 p=a.lerp(b,(double)i/n);
            w.sendParticles(type,p.x,p.y,p.z,1,.035,.035,.035,0);
        }
    }
    private void fire(LivingEntity t,String type,float damage,SimpleParticleType fx){
        if(!valid(t)||t.level()!=level()||distanceToSqr(t)>42*42||!clear(getEyePosition(),t.getEyePosition()))return;
        var key=ResourceKey.create(Registries.DAMAGE_TYPE,ResourceLocation.fromNamespaceAndPath(Workshop.ID,type));
        var holder=level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key);
        trail(fx,getEyePosition(),t.getEyePosition());
        t.hurt(new DamageSource(holder,this,this),damage);
    }
    private void volley(Vec3 at){
        Vec3 v=at.subtract(getEyePosition()).normalize();
        missiles.add(new Missile(getEyePosition(),v.scale(.75),60));
    }
    private void updateRockets(ServerLevel w){
        for(int i=missiles.size()-1;i>=0;i--){
            Missile m=missiles.get(i);Vec3 b=m.pos.add(m.velocity);
            if(m.ticks<=0||!w.getChunkSource().hasChunk(net.minecraft.util.Mth.floor(b.x) >> 4,net.minecraft.util.Mth.floor(b.z) >> 4)){missiles.remove(i);continue;}
            var hit=w.clip(new ClipContext(m.pos,b,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,this));
            if(hit.getType()!=HitResult.Type.MISS||!w.getEntitiesOfClass(Player.class,new AABB(m.pos,b).inflate(.4),Boss7::valid).isEmpty()){
                missiles.remove(i);
                Vec3 at=hit.getType()==HitResult.Type.MISS?b:hit.getLocation().subtract(m.velocity.scale(.12));
                w.sendParticles(ParticleTypes.EXPLOSION_EMITTER,at.x,at.y,at.z,1,0,0,0,0);
                w.playSound(null,at.x,at.y,at.z,SoundEvents.GENERIC_EXPLODE.value(),SoundSource.HOSTILE,1,.85f);
                for(Player p:w.getEntitiesOfClass(Player.class,new AABB(at,at).inflate(4),Boss7::valid))
                    if(p.distanceToSqr(at)<16&&clear(at,p.getEyePosition()))p.hurt(damageSources().explosion(this,this),13);
            }else{
                w.sendParticles(ParticleTypes.FLAME,b.x,b.y,b.z,4,.08,.08,.08,.03);
                w.sendParticles(ParticleTypes.SMOKE,m.pos.x,m.pos.y,m.pos.z,2,.08,.08,.08,.02);
                missiles.set(i,new Missile(b,m.velocity,m.ticks-1));
            }
        }
    }
    @Override protected void customServerAiStep(){
        super.customServerAiStep();
        ServerLevel world=(ServerLevel)level();
        bar.setProgress(Math.clamp(getHealth()/getMaxHealth(),0f,1f));
        if(!missiles.isEmpty())updateRockets(world);
        if(tickCount%15==0||!valid(getTarget())){
            if(tickCount%10!=0&&!valid(getTarget()))return;
            var players=nearby(38);
            if(players.isEmpty()){bar.setVisible(false);setTarget(null);getNavigation().stop();wind=burst=0;locked=null;return;}
            bar.setVisible(true);
            if(!valid(getTarget())||!players.contains(getTarget())||tickCount%90==0)setTarget(players.get(random.nextInt(players.size())));
        }
        LivingEntity enemy=getTarget();if(!valid(enemy))return;
        double dist=distanceTo(enemy);
        getLookControl().setLookAt(enemy,35,35);
        if(tickCount%10==0){
            if(kind==4&&dist<7){
                Vec3 retreat=position().subtract(enemy.position()).normalize().scale(4).add(position());
                getNavigation().moveTo(retreat.x,retreat.y,retreat.z,1.15);
            }else if(dist>(kind==2?2.2:kind==0?7:12)||!hasLineOfSight(enemy))getNavigation().moveTo(enemy,1.0);
            else getNavigation().stop();
        }
        if(kind==2&&!isOnFire()&&tickCount%40==0&&hurtTime==0&&getHealth()<getMaxHealth())heal(3);
        if(kind==4&&phase()>reinforced){
            reinforced++;
            for(int i:new int[]{-1,1}){
                var add=EntityType.PILLAGER.create(world);if(add==null)continue;
                add.moveTo(getX()+i*2,getY(),getZ(),getYRot(),0);
                if(!world.noCollision(add))continue;
                add.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(net.minecraft.world.item.Items.CROSSBOW));
                add.setTarget(enemy);world.addFreshEntity(add);
            }
        }
        if(burst>0&&tickCount%5==0){
            burst--;fire(locked,"bullet",5,ParticleTypes.CRIT);playSound(sound("attack"),.7f,1.06f);
        }
        if(wind>0){
            wind--;if(!valid(locked)||locked.level()!=world){wind=0;burst=0;return;}
            if(wind==0&&hasLineOfSight(locked)&&distanceToSqr(locked)<42*42)attack(world,locked);
            return;
        }
        if(--cooldown>0||!hasLineOfSight(enemy))return;
        if(kind==2&&dist>11)return;
        locked=enemy;mark=enemy.getEyePosition();wind=14;
        world.broadcastEntityEvent(this,(byte)(96+(round&1)));
        world.sendParticles(ParticleTypes.ELECTRIC_SPARK,getX(),getEyeY(),getZ(),8,.38,.22,.38,.04);
        cooldown=(kind==2?14:kind==1?34-phase()*7:kind==4?20:28);
    }
    private void attack(ServerLevel w,LivingEntity t){
        w.broadcastEntityEvent(this,(byte)95);playSound(sound("attack"),1.05f,1-.06f*phase());
        int action=round++&1;
        switch(kind){
            case 0->{
                if(distanceToSqr(t)<16){
                    for(var p:nearby(4)){p.hurt(damageSources().mobAttack(this),11);p.knockback(1.6,getX()-p.getX(),getZ()-p.getZ());}
                }else if(action==0){fire(t,"bullet",7,ParticleTypes.CRIT);burst=3;}
                else fire(t,"bullet",14,ParticleTypes.ENCHANTED_HIT);
            }
            case 1->{
                if(action==0||phase()==2)fire(t,"laser",9+phase()*2,ParticleTypes.END_ROD);
                if(action==1||phase()==2)volley(mark);
                if(phase()>0)for(Player p:nearby(24))if(p!=t){volley(p.getEyePosition());break;}
            }
            case 2->{
                if(distanceToSqr(t)>8){
                    Vec3 leap=t.position().subtract(position()).multiply(1,0,1).normalize().scale(.88);
                    setDeltaMovement(leap.add(0,.56,0));hasImpulse=true;
                    // Follow-through is resolved on landing in aiStep.
                    leaping=true;
                }else if(action==0)doHurtTarget(t);
                else for(Player p:nearby(4)){p.hurt(damageSources().mobAttack(this),8);p.push(0,.48,0);}
            }
            case 3->{
                if(action==0)fire(t,"plasma",14,ParticleTypes.HAPPY_VILLAGER);
                else{
                    Vec3 from=t.getEyePosition();fire(t,"laser",9,ParticleTypes.ELECTRIC_SPARK);
                    int jumps=0;
                    for(Player p:nearby(28))if(p!=t&&p.distanceToSqr(from)<100&&clear(from,p.getEyePosition())){
                        trail(ParticleTypes.ELECTRIC_SPARK,from,p.getEyePosition());p.hurt(damageSources().lightningBolt(),8);
                        from=p.getEyePosition();if(++jumps==3)break;
                    }
                }
            }
            case 4->{
                if(action==0){fire(t,"bullet",8,ParticleTypes.CRIT);burst=2;}
                else fire(t,"plasma",12,ParticleTypes.HAPPY_VILLAGER);
            }
            default->{
                if(action==0){
                    Vec3 old=position();
                    for(int a=0;a<6;a++){
                        double yaw=random.nextDouble()*Math.PI*2;
                        if(randomTeleport(t.getX()+5*Math.sin(yaw),t.getY()+1,t.getZ()+5*Math.cos(yaw),false))break;
                    }
                    trail(ParticleTypes.PORTAL,old,position());fire(t,"sonic",7,ParticleTypes.SCULK_SOUL);
                }else for(Player p:nearby(20)){
                    fire(p,"sonic",9,ParticleTypes.REVERSE_PORTAL);
                    Vec3 pull=position().subtract(p.position()).normalize().scale(.65);
                    p.push(pull.x,.2,pull.z);p.hurtMarked=true;
                }
            }
        }
    }
    private boolean leaping;
    @Override public void aiStep(){
        super.aiStep();
        if(leaping&&level() instanceof ServerLevel w&&onGround()&&getDeltaMovement().y<=0){
            leaping=false;w.sendParticles(ParticleTypes.POOF,getX(),getY(),getZ(),18,1,.15,1,.05);
            for(Player p:nearby(3.8)){p.hurt(damageSources().mobAttack(this),12);p.push(0,.4,0);}
        }
    }
}
