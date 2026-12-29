package workshop;
import java.util.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.*;

import net.minecraft.world.phys.Vec3;
import net.minecraft.world.damagesource.*;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.fml.loading.FMLPaths;
import static workshop.Trauma.*;

@SuppressWarnings("resource")
final class Health {

    static final ThreadLocal<DamageSource> bleeding=new ThreadLocal<>();
    static final String DATA="workshoparms_health1";
    static final Map<ServerPlayer,int[]> cache=new WeakHashMap<>();
    record Contact(Entity victim,List<Body.Hit> hits,boolean bullet,int ammo){}
    static final ThreadLocal<Contact> contact=new ThreadLocal<>();
    record Portion(Body.Hit hit,float stopped,float net,int count){}
    record Impact(DamageSource source,int type,List<Portion> parts,float net,float refund){}
    static final Map<ServerPlayer,Impact> pending=new WeakHashMap<>();
    static final ResourceLocation PENALTY=ResourceLocation.fromNamespaceAndPath(Workshop.ID,"injury");
    static void init(){
        var bus=NeoForge.EVENT_BUS;
        bus.addListener((ServerAboutToStartEvent e)->{Sets.load(FMLPaths.CONFIGDIR.get().resolve("workshoparms/sets.properties"));cache.clear();pending.clear();load(FMLPaths.CONFIGDIR.get().resolve("workshoparms/health.properties"));});
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent e)->HitDebug.active.remove(e.getEntity()));
        bus.addListener((PlayerEvent.PlayerLoggedInEvent e)->sync(e.getEntity()));
        bus.addListener((PlayerEvent.PlayerRespawnEvent e)->sync(e.getEntity()));
        bus.addListener((PlayerEvent.PlayerChangedDimensionEvent e)->sync(e.getEntity()));
        bus.addListener((PlayerEvent.Clone e)->{
            if(!(e.getEntity() instanceof ServerPlayer replacement)||!(e.getOriginal() instanceof ServerPlayer old))return;
            if(HitDebug.active.remove(old))HitDebug.active.add(replacement);
            if(e.isWasDeath()){
                // Reset both persistent and cached medical state; RespawnEvent synchronizes the new player.
                int[] d=new int[SIZE];
                replacement.getPersistentData().putIntArray(DATA,d.clone());
                cache.put(replacement,d);
                clearInjuryEffects(replacement);
            }else{
                int[] d=data(old).clone();
                replacement.getPersistentData().putIntArray(DATA,d.clone());
                cache.put(replacement,d);
            }
            cache.remove(old);pending.remove(old);pending.remove(replacement);
        });
        bus.addListener((LivingIncomingDamageEvent e)->{
            var s=e.getSource();
            if(s.is(Doom7.DAMAGE))return;
            if(s.getDirectEntity() instanceof Player who&&s.is(DamageTypes.PLAYER_ATTACK)&&MedicalGear.full(who)==2)e.setAmount(e.getAmount()*Sets.up(2));
            if(e.getEntity() instanceof Player victim){
                int set=MedicalGear.full(victim);
                // Resolve rated combat damage once per zone, including mob strikes and
                // explosions which do not provide a Workshop Arms contact.
                Contact c=contact.get();
                if(c!=null&&c.victim!=victim)c=null;
                boolean tech=techPoints(victim)>0&&ratedKind(s,classify(s,c))!=null;
                if(tech||c!=null&&!c.hits.isEmpty()&&c.hits.stream().allMatch(h->{
                    ItemStack st=victim.getItemBySlot(slot(h.zone()));
                    return st.getItem() instanceof MedicalGear g&&fits(h.zone(),g.set)
                            &&(g.set>=Tech.FIRST||EnergyRifle.kind(s)!=null);
                }))e.addReductionModifier(DamageContainer.Reduction.ARMOR,(container,reduction)->0f);
                if(set==0&&s.is(DamageTypes.FREEZE))e.setAmount(e.getAmount()*Sets.down(0));
                if(set==7&&s.is(DamageTypeTags.IS_EXPLOSION))e.setAmount(e.getAmount()*Sets.down(7));
            }
        });
        bus.addListener((net.neoforged.neoforge.event.PlayLevelSoundEvent.AtEntity e)->{
            if(e.getEntity() instanceof Player who&&e.getSound()!=null&&e.getSound().value().getLocation().getPath().endsWith(".step")&&MedicalGear.full(who)==6)
                e.setNewVolume(e.getNewVolume()*(1-(who.level().isClientSide?HealthNet.display[123]:Sets.value(13))*.01f));
        });
        bus.addListener(Health::before);bus.addListener(Health::after);bus.addListener(Health::tick);
        bus.addListener((ArmorHurtEvent e)->{
            if(e.getEntity() instanceof ServerPlayer)for(var slot:e.getArmorMap().keySet())if(e.getArmorItemStack(slot).getItem() instanceof MedicalGear)e.setNewDamage(slot,0f);
        });
    }
    static int[] data(ServerPlayer p){
        return cache.computeIfAbsent(p,k->{int[] d=Arrays.copyOf(k.getPersistentData().getIntArray(DATA),SIZE);
            for(int i=0;i<SIZE;i++)d[i]=Math.clamp(d[i],0,i==CREDIT?Math.max(0,config[82]*100-1):i<80&&i%10<7?100:600);return d;});
    }
    static void sync(Player p){if(p instanceof ServerPlayer sp){HealthNet.send(sp,config);HealthNet.send(sp,data(sp));}}
    static void save(ServerPlayer p,int[] d){p.getPersistentData().putIntArray(DATA,d.clone());HealthNet.send(p,d);}
    static void clearInjuryEffects(ServerPlayer p){
        p.removeEffect(Combat.BLEED);
        // Preserve unrelated potion effects and equipment bonuses.
        penalty(p.getAttribute(Attributes.MOVEMENT_SPEED),0);
        penalty(p.getAttribute(Attributes.JUMP_STRENGTH),0);
        penalty(p.getAttribute(Attributes.ATTACK_SPEED),0);
    }
    static boolean creativeAccess(ServerPlayer p){
        return p.isCreative()&&p.isAlive()&&!p.isSpectator();
    }
    static void fullRecovery(ServerPlayer p){
        if(!creativeAccess(p))return;
        int[] d=data(p);Trauma.clear(d);
        pending.remove(p);
        clearInjuryEffects(p);
        p.setHealth(p.getMaxHealth());
        save(p,d);
        Supply.notice(p,"Здоровье и все зоны восстановлены");
    }
    static void editDamage(ServerPlayer p,int action,int z,int type,int severity){
        if(!creativeAccess(p)||!Trauma.validEdit(action,z,type,severity))return;
        if(action==2){fullRecovery(p);return;}
        int[] d=data(p);
        if(action==0)Trauma.editWound(d,z,type,severity);
        else if(action==1)Trauma.clearZone(d,z);
        else{
            // Select three different zones and a random injury and severity for each.
            int mask=0;
            while(Integer.bitCount(mask)<3){
                int zone=p.getRandom().nextInt(8);
                if((mask&(1<<zone))!=0)continue;
                mask|=1<<zone;
                Trauma.editWound(d,zone,p.getRandom().nextInt(BLEED+1),1+p.getRandom().nextInt(100));
            }
        }
        pending.remove(p);
        save(p,d);
    }
    static int arms(Player p){return worst(p instanceof ServerPlayer sp?data(sp):HealthNet.body,2,4);}
    static int reload(Player p,Kit k){return Math.round(k.reload()*(1+arms(p)*.006f)/(MedicalGear.full(p)==8?1+(p.level().isClientSide?HealthNet.display[118]:Sets.value(8))*.01f:1f));}
    static void treat(ServerPlayer p,int z,int id){
        if(z<0||z>=8||id<0||id>=meds.length||!p.isAlive()||p.isSpectator())return;
        int[] d=data(p);
        if(d[COOLDOWN]>0||!can(d,z,id))return;
        var item=Workshop.part(meds[id]);var inv=p.getInventory();
        if(!p.getAbilities().instabuild){
            int slot=-1;for(int i=0;i<inv.getContainerSize();i++)if(inv.getItem(i).is(item)){slot=i;break;}
            if(slot<0)return;
            inv.removeItem(slot,1);inv.setChanged();
        }
        int n=damage(d,z);apply(d,z,id,MedicalGear.full(p)==10?Sets.up(17):1f);
        if(MedicalGear.full(p)==10){
            d[COOLDOWN]=Math.round(d[COOLDOWN]/Sets.up(10));

        }
        save(p,d);
        int eta=Prognosis.eta(d,z,config,MedicalGear.full(p)==10);
        Supply.notice(p,names[id]+" • "+zones[z]+" "+(100-damage(d,z))+"% • "+(eta==0?"Здоров":eta<0?"Нужно лечение":"До 100% ≈ "+Prognosis.time(eta)));
        if(n>damage(d,z))p.heal((n-damage(d,z))*.045f);
    }
    static int classify(DamageSource s,Contact c){
        if(EnergyRifle.kind(s)!=null)return 5;
        if(s.getMsgId().equals("workshoparms.sonic"))return 2;
        if(c!=null&&c.bullet)return 3;
        if(s.is(DamageTypeTags.IS_EXPLOSION))return 6;
        if(s.is(DamageTypeTags.IS_FIRE))return 5;
        if(s.is(DamageTypeTags.IS_FALL))return 2;
        if(s.is(DamageTypeTags.IS_PROJECTILE)){
            String id=s.getMsgId().toLowerCase(Locale.ROOT);
            return id.contains("bullet")||id.contains("gun")||id.contains("shot")?3:1;
        }
        if(s.getDirectEntity() instanceof LivingEntity a){
            var stack=a.getMainHandItem();var it=stack.getItem();
            if(it instanceof Combat){
                int h=Blade.read(stack).head();return Moves.blunt(h)?2:h==4||h==6?1:0;
            }
            if(it instanceof SwordItem||it instanceof AxeItem)return 0;
            if(it instanceof TridentItem)return 1;
            return 2;
        }
        return s.is(DamageTypes.FALLING_BLOCK)||s.is(DamageTypes.FALLING_ANVIL)||s.is(DamageTypes.FLY_INTO_WALL)?2:-1;
    }
    static List<Body.Hit> zones(ServerPlayer p,DamageSource s,Contact c){
        if(c!=null)return c.hits;
        Body body=Body.of(p);
        if(s.is(DamageTypeTags.IS_FALL))return List.of(new Body.Hit(6,body.boxes[6].center()),new Body.Hit(7,body.boxes[7].center()));
        if(s.is(DamageTypeTags.IS_EXPLOSION)){
            Vec3 origin=s.getSourcePosition();
            if(origin!=null){
                Body.Hit hit=body.cast(origin,body.boxes[1].center());
                if(hit!=null)return List.of(hit);
            }
            return List.of(new Body.Hit(1,body.boxes[1].center()));
        }
        if(s.is(DamageTypeTags.IS_FIRE)){
            if(s.is(DamageTypes.HOT_FLOOR))return List.of(new Body.Hit(6,body.boxes[6].center()),new Body.Hit(7,body.boxes[7].center()));
            return List.of(new Body.Hit(1,body.boxes[1].center()));
        }
        if(s.getDirectEntity() instanceof net.minecraft.world.entity.projectile.Projectile shot){
            Vec3 dir=shot.getDeltaMovement().normalize();
            Vec3 a=shot.position().subtract(dir.scale(1.5)),b=shot.position().add(dir.scale(3));
            Body.Hit h=body.cast(a,b);
            return List.of(h!=null?h:body.nearest(p.getBoundingBox().clip(a,b).orElse(shot.position())));
        }
        if(s.getDirectEntity() instanceof LivingEntity who){
            Vec3 start=who.getEyePosition(),end=start.add(who.getLookAngle().scale(start.distanceTo(p.position())+3));
            Body.Hit h=body.cast(start,end);
            if(h!=null)return List.of(h);
            // A vanilla sweep or a mob can already have landed a hit outside the eye ray.
            Vec3 edge=p.getBoundingBox().clip(start,end).orElse(null);
            if(edge!=null)return List.of(body.nearest(edge));
            h=body.cast(start,body.boxes[1].center());
            if(h!=null)return List.of(h);
        }
        int z=s.is(DamageTypes.FALLING_BLOCK)||s.is(DamageTypes.FALLING_ANVIL)?0:1;
        return List.of(new Body.Hit(z,body.boxes[z].center()));
    }
    static EquipmentSlot slot(int z){return z==0?EquipmentSlot.HEAD:z<4?EquipmentSlot.CHEST:z<6?EquipmentSlot.LEGS:EquipmentSlot.FEET;}
    static int techPoints(Player p){
        int points=0;
        for(ItemStack st:p.getArmorSlots())
            if(st.getItem() instanceof MedicalGear g&&g.set>=Tech.FIRST)points+=g.getDefense();
        return points;
    }
    static Tech.Kind ratedKind(DamageSource s,int type){
        Tech.Kind energy=EnergyRifle.kind(s);
        if(energy!=null)return energy;
        if(type==3)return Tech.Kind.BULLET;
        if(s.is(DamageTypeTags.IS_EXPLOSION))return Tech.Kind.BLAST;
        if(type>=0&&type<=2&&!s.is(DamageTypeTags.IS_FALL)
                &&s.getDirectEntity() instanceof LivingEntity)return Tech.Kind.MELEE;
        return null;
    }
    private static void landing(LivingDamageEvent.Pre e,ServerPlayer p){
        // Enchanted boots and other vanilla reductions are already in e.getNewDamage().
        int[] sets={-1,-1,-1,-1};int i=0;
        for(var slot:new EquipmentSlot[]{EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET}){
            var stack=p.getItemBySlot(slot);
            if(stack.getItem() instanceof MedicalGear g)sets[i]=g.set;
            i++;
        }
        float factor=FallProtection.reduction(FallProtection.modern,FallProtection.technology,sets);
        float net=FallProtection.remaining(e.getNewDamage(),factor);
        var hits=zones(p,e.getSource(),null);
        var parts=new ArrayList<Portion>(hits.size());
        // Absorbed landing energy must not be passed to the blunt-trauma conversion.
        for(var h:hits)parts.add(new Portion(h,0,net/hits.size(),1));
        var boots=p.getItemBySlot(EquipmentSlot.FEET);
        if(config[84]>0&&boots.getItem() instanceof MedicalGear)
            boots.hurtAndBreak(Math.max(1,Math.round(e.getOriginalDamage()*config[84]/300)),p,EquipmentSlot.FEET);
        e.setNewDamage(net);
        pending.put(p,new Impact(e.getSource(),2,parts,net,0));
    }
    static void before(LivingDamageEvent.Pre e){
        // This one rare blast bypasses the mod's additional armor mitigation.
        // Leave health, totems, death and respawn to the ordinary damage pipeline.
        if(e.getSource().is(Doom7.DAMAGE)){if(e.getEntity() instanceof ServerPlayer p)pending.remove(p);return;}
        Contact direct=contact.get();
        int ammo=direct!=null&&direct.victim==e.getEntity()?direct.ammo:0;
        float refund=0;
        if(ammo==2&&e.getEntity().getArmorValue()>0&&e.getNewDamage()>0){
            float lost=e.getEntity() instanceof ServerPlayer player&&techPoints(player)>0?
                    Math.max(0,e.getContainer().getReduction(DamageContainer.Reduction.ARMOR)):
                    Math.max(0,e.getOriginalDamage()-e.getNewDamage());
            refund=Math.min(lost,e.getOriginalDamage()*.04f*e.getEntity().getArmorValue())*.45f;e.setNewDamage(e.getNewDamage()+refund);
        }
        if(!(e.getEntity() instanceof ServerPlayer p)){
            e.setNewDamage(e.getNewDamage()*Ammo.factor(ammo,e.getEntity().getArmorValue()>0));return;
        }
        if(p.isCreative()||p.isSpectator())return;
        pending.remove(p);
        var s=e.getSource();var c=contact.get();if(c!=null&&c.victim!=p)c=null;
        if(s==bleeding.get()||s.is(DamageTypes.FELL_OUT_OF_WORLD)||s.is(DamageTypes.GENERIC_KILL)||e.getNewDamage()<=0)return;
        if(s.is(DamageTypeTags.IS_FALL)){
            landing(e,p);
            return;
        }
        int t=classify(s,c);
        boolean fist=s.is(DamageTypes.PLAYER_ATTACK)&&s.getDirectEntity() instanceof Player who&&who.getMainHandItem().isEmpty();
        if(t<0){
            float general=0;
            for(ItemStack piece:p.getArmorSlots())if(piece.getItem() instanceof MedicalGear g&&g.set<Tech.FIRST){
                float share=switch(g.getType()){case CHESTPLATE->.4f;case LEGGINGS->.3f;default->.15f;};
                general+=share*mitigation(config,g.set,-1,(float)piece.getDamageValue()/piece.getMaxDamage(),false,false);
            }
            if(general>0)e.setNewDamage(e.getNewDamage()*(1-general));
            return;
        }
        Tech.Kind kind=ratedKind(s,t);
        int points=kind==null?0:techPoints(p);
        // A mixed loadout keeps its ordinary armor on non-tech zones. Do not let
        // a tech helmet give the whole body a second layer of protection.
        float otherArmor=Math.max(0,p.getArmorValue()-points);
        float ordinary=e.getNewDamage();
        if(points>0&&otherArmor>0&&EnergyRifle.kind(s)==null&&!s.is(DamageTypeTags.BYPASSES_ARMOR)){
            float reduced=CombatRules.getDamageAfterAbsorb(p,ordinary,s,otherArmor,(float)p.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
            ordinary=ammo==2?reduced+(ordinary-reduced)*.45f:reduced;
        }
        List<Body.Hit> hits=zones(p,s,c);
        int full=MedicalGear.full(p);
        List<Portion> parts=new ArrayList<>(hits.size());
        float total=0;int done=0;
        var wear=new EnumMap<EquipmentSlot,Float>(EquipmentSlot.class);
        for(var hit:hits){
            int z=hit.zone();
            if((done&(1<<z))!=0)continue;
            done|=1<<z;
            int count=0;for(var other:hits)if(other.zone()==z)count++;
            float weight=count/(float)hits.size();
            EquipmentSlot slot=slot(z);var st=p.getItemBySlot(slot);
            boolean covered=!st.isEmpty()&&(!(st.getItem() instanceof MedicalGear armorItem)||fits(z,armorItem.set));
            boolean rated=st.getItem() instanceof MedicalGear gear&&gear.set>=Tech.FIRST;
            float net=(rated?e.getNewDamage():ordinary)*weight*Ammo.factor(ammo,covered),stopped=0;
            if(st.getItem() instanceof MedicalGear g&&fits(z,g.set)){
                float damageRatio=(float)st.getDamageValue()/st.getMaxDamage();
                if(g.set>=Tech.FIRST){
                    if(kind!=null)stopped=net*Tech.mitigation(g.set,kind,damageRatio,config[89],ammo==2);
                }else stopped=net*mitigation(config,g.set,t,damageRatio,fist,ammo==2);
                net-=stopped;
                wear.merge(slot,weight,Float::sum);
            }
            float beforeBonus=net;
            if(full==4&&t==0||full==5&&t<=2||full==9&&t==3)
                net*=Sets.down(full==4?4:full==5?12:16);
            if(t==2&&full==3)net*=Sets.down(3);
            parts.add(new Portion(hit,stopped+beforeBonus-net,net,count));total+=net;
        }
        if(config[84]>0)wear.forEach((slot,w)->p.getItemBySlot(slot).hurtAndBreak(Math.max(1,Math.round(w*e.getOriginalDamage()*config[84]/300)),p,slot));
        e.setNewDamage(total);
        pending.put(p,new Impact(s,t,parts,total,refund));
    }
    static void wound(int[] d,int z,int type,int n,ServerPlayer p){
        int i=z*10+type;d[i]=Math.min(100,d[i]+n);
        if(p.getRandom().nextInt(100)<config[47+type])d[z*10+BLEED]=Math.max(d[z*10+BLEED],config[83]);
    }
    static void after(LivingDamageEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        var impact=pending.remove(p);if(impact==null||impact.source!=e.getSource())return;
        HitDebug.report(p,e,impact);
        if(!p.isAlive())return;
        boolean changed=false;
        for(Portion a:impact.parts){
            float n=impact.net>0?e.getNewDamage()*a.net/impact.net:0;
            // Heavy plates that stopped nearly all of a hit must not turn the
            // absorbed energy back into a large wound via the blunt-trauma roll.
            if(n*10<config[88]&&p.getItemBySlot(slot(a.hit.zone())).getItem() instanceof MedicalGear g
                    &&g.set>=Tech.FIRST&&Tech.suit(g.set).melee()>=97&&impact.type<=3)continue;
            changed|=trauma(p,a,impact.type,n,EnergyRifle.kind(impact.source)!=null);
        }
        if(changed)save(p,data(p));
    }
    static boolean trauma(ServerPlayer p,Portion a,int t,float n,boolean energy){
        var r=p.getRandom();int z=a.hit.zone();
        if(!energy&&a.stopped>=3&&r.nextInt(100)<config[85]){t=2;n=a.stopped*.55f;}
        else{
            if(n<=0||n*10<config[88])return false;
            if(t==2&&n>=5&&r.nextInt(100)<config[44])t=4;
            else if(r.nextInt(100)>=config[40+t])return false;
        }
        int severity=Math.min(100,Math.round((n*5+5)*config[86]/100));
        if(severity<1)return false;
        var d=data(p);wound(d,z,t,severity,p);
        if(z==0)headInjury(d,severity);
        if(t==6){
            int second=(z+1+r.nextInt(7))%8;
            wound(d,second,6,Math.max(1,severity/2),p);
            if(second==0)headInjury(d,severity/2);
            if(r.nextBoolean())wound(d,z,5,Math.max(1,severity/3),p);
        }
        return true;
    }
    static void penalty(AttributeInstance a,double amount){
        if(a==null)return;
        var old=a.getModifier(PENALTY);
        if(old!=null&&old.amount()==-amount)return;
        if(old!=null)a.removeModifier(PENALTY);
        if(Math.abs(amount)>1e-6)a.addTransientModifier(new AttributeModifier(PENALTY,-amount,AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }
    static void tick(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p)||!p.isAlive())return;
        int[] d=data(p);boolean active=!p.isCreative()&&!p.isSpectator();
        int leg=active?worst(d,4,8):0;
        if(leg>=30&&p.isSprinting())p.setSprinting(false);
        if(p.tickCount%10!=0)return;
        double load=0;
        if(active)for(ItemStack st:p.getArmorSlots())if(st.getItem() instanceof MedicalGear g)
            load+=(g.set>=Tech.FIRST?Tech.suit(g.set).weight():config[offset(g.set)+4])*switch(g.getType()){case CHESTPLATE->.004;case LEGGINGS->.003;default->.0015;};
        int full=active?MedicalGear.full(p):-1;
        if(full==0&&p.getTicksFrozen()>0)p.setTicksFrozen(Math.max(0,p.getTicksFrozen()-Math.round(Sets.value(0)*.1f)));
        if(full==1||full==6)load-=Sets.value(full)*.01;
        var kb=p.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if(kb!=null){
            double bonus=full==5?Sets.value(5)*.01:full==7?Sets.value(14)*.01:0;
            var old=kb.getModifier(PENALTY);
            if(old!=null&&old.amount()!=bonus)kb.removeModifier(PENALTY);
            if(bonus>0&&kb.getModifier(PENALTY)==null)kb.addTransientModifier(new AttributeModifier(PENALTY,bonus,AttributeModifier.Operation.ADD_VALUE));
            
        }
        penalty(p.getAttribute(Attributes.MOVEMENT_SPEED),Math.min(.65,load+leg*.005));
        penalty(p.getAttribute(Attributes.JUMP_STRENGTH),leg*.007);
        penalty(p.getAttribute(Attributes.ATTACK_SPEED),active?arms(p)*.005:0);
        if(!active||p.tickCount%20!=0)return;

        if(p.isSprinting()&&worst(d,1,2)>0)p.causeFoodExhaustion(.008f*worst(d,1,2));
        if(p.tickCount%100==0&&p.getHealth()>1)for(int z=0;z<8;z++)if(d[z*10+BLEED]>0){
            var source=p.damageSources().generic();bleeding.set(source);
            try{p.hurt(source,Math.min(1,p.getHealth()-1));}finally{bleeding.remove();}
            break;
        }
        int interval=config[82]*100;
        int credit=d[CREDIT]+Prognosis.speed(config,full==10);
        boolean recover=interval>0&&credit>=interval;
        d[CREDIT]=interval==0?0:credit%interval;
        if(Trauma.tick(d,recover))save(p,d);
        else if(interval>0)for(int z=0;z<8;z++)if(damage(d,z)>0){HealthNet.send(p,d);break;}
    }
}
