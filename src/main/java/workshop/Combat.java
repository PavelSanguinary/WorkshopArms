package workshop;
import net.minecraft.world.level.block.SoundType;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import java.util.WeakHashMap;
import net.minecraft.world.entity.player.Player;

import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.*;
import net.minecraft.sounds.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.registries.*;

@SuppressWarnings("resource")
final class Combat extends Item {
    static final DeferredRegister<MobEffect> EFFECTS=DeferredRegister.create(Registries.MOB_EFFECT,Workshop.ID);
    static final DeferredHolder<MobEffect,Bleeding> BLEED=EFFECTS.register("bleeding",Bleeding::new);
    static final class Bleeding extends MobEffect {
        Bleeding(){super(MobEffectCategory.HARMFUL,0xb53532);}
    }
    private static final WeakHashMap<Player,Turn> turns=new WeakHashMap<>();
    private static final ThreadLocal<Player> resolving=new ThreadLocal<>();
    static final class Turn {
        final ItemStack weapon;
        final CustomData data;
        final Style style;
        final int start,slot,variant,build,extra;
        final boolean heavy;
        boolean cancelled,hit,worn;
        Turn(Player p,Style style,boolean heavy,int variant,int build){
            this.build=build;
            this.weapon=p.getMainHandItem();this.style=style;this.heavy=heavy;this.variant=variant;
            data=weapon.get(DataComponents.CUSTOM_DATA);
            extra=Math.round(style.duration(heavy)*Health.arms(p)*.006f);start=p.tickCount;slot=p.getInventory().selected;
        }
        boolean busy(Player p){return !cancelled&&p.tickCount-start<style.duration(heavy)+extra;}
    }
    static void init(IEventBus bus){
        EFFECTS.register(bus);
        NeoForge.EVENT_BUS.addListener(Combat::tick);
        NeoForge.EVENT_BUS.addListener(Combat::protect);
        NeoForge.EVENT_BUS.addListener(Combat::bonus);
        NeoForge.EVENT_BUS.addListener(Combat::injury);
    }
    static void protect(net.neoforged.neoforge.event.entity.player.AttackEntityEvent e){
        Player p=e.getEntity();
        if(p.getMainHandItem().getItem() instanceof Combat&&resolving.get()!=p)e.setCanceled(true);
    }
    static boolean busy(Player p){
        Turn prev=turns.get(p);return prev!=null&&prev.busy(p);
    }
    static void begin(Player p,boolean heavy){
        if(p.level().isClientSide||!p.isAlive()||p.isSpectator()||busy(p)||(!heavy&&p.isUsingItem()))return;
        var b=Blade.read(p.getMainHandItem());if(b==null)return;
        if(Wear.used(p.getMainHandItem())>=Wear.max(b)){
            p.displayClientMessage(Component.literal("Оружие изношено • ремонт в мастерской"),true);return;
        }
        var prior=turns.get(p);
        Style style=b.style();
        int variant=prior==null||heavy?0:Moves.step(style,prior.variant,
            p.tickCount-prior.start-prior.style.duration(prior.heavy)-prior.extra,
            !prior.heavy&&!prior.cancelled&&prior.weapon==p.getMainHandItem()&&prior.slot==p.getInventory().selected&&prior.build==b.snapshot());
        Turn turn=new Turn(p,style,heavy,variant,b.snapshot());
        turns.put(p,turn);
        Signal.attack(p,heavy?Signal.HEAVY:Signal.LIGHT,variant,turn.build);
    }
    static void tick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post e){
        Player p=e.getEntity();
        if(p.level().isClientSide)return;
        var st=p.getMainHandItem();var turn=turns.get(p);
        if(turn!=null){
            boolean changed=!p.isAlive()||p.isSpectator()||st!=turn.weapon||p.getInventory().selected!=turn.slot
                    ||(st.get(DataComponents.CUSTOM_DATA)!=turn.data&&(!st.is(Workshop.MELEE.get())||Blade.read(st).snapshot()!=turn.build));
            if(changed||p.tickCount-turn.start>turn.style.duration(turn.heavy)+turn.extra+15){
                if(changed&&turn.busy(p)&&!turn.hit)Signal.attack(p,Signal.CANCEL,0,turn.build);
                turns.remove(p);return;
            }
        }
        if(turn!=null&&turn.busy(p)){
            int age=p.tickCount-turn.start;
            if(age>=1&&!turn.hit){
                p.swing(InteractionHand.MAIN_HAND,true);
                String id=turn.style.action(turn.variant)+(turn.heavy?1:0);
                sound(p,p.position(),id,.52f,1.1f-turn.style.load()*.22f-(turn.heavy?.08f:0));
                if(turn.style.chain())sound(p,p.position(),"chain",.34f,.91f);
            }
            if(age>=1&&!turn.hit){
                turn.hit=true;resolve(p,turn);
            }
        }else if(st.getItem() instanceof Combat&&p.tickCount%13==0&&p.getDeltaMovement().horizontalDistanceSqr()>.012&&Blade.read(st).link()>0)
            sound(p,p.position(),"chain",.16f,1.14f);
    }
    static void sound(Player p,Vec3 at,String id,float volume,float pitch){
        var random=p.getRandom();
        p.level().playSound(null,at.x,at.y,at.z,Fx.sound(p,id),SoundSource.PLAYERS,
            volume*(.93f+random.nextFloat()*.12f),pitch*(.97f+random.nextFloat()*.06f));
    }
    static String surface(BlockHitResult block,Player p){
        var l=p.level();var state=l.getBlockState(block.getBlockPos());
        var sound=state.getSoundType(l,block.getBlockPos(),p);
        if(sound==SoundType.GLASS)return "glass";
        if(state.is(net.minecraft.tags.BlockTags.SAND)||sound==SoundType.SAND)return "sand";
        if(state.is(net.minecraft.tags.BlockTags.DIRT)||sound==SoundType.GRASS||sound==SoundType.GRAVEL)return "soil";
        if(sound==SoundType.CHAIN)return "metal";
        return sound==SoundType.WOOD||state.is(net.minecraft.tags.BlockTags.MINEABLE_WITH_AXE)?"wood":
               sound==SoundType.METAL||sound==SoundType.ANVIL||sound==SoundType.COPPER?"metal":"stone";
    }
    static void resolve(Player p,Turn turn){
        Level l=p.level();Vec3 start=p.getEyePosition(),look=p.getLookAngle();
        double range=p.entityInteractionRange();
        var block=l.clip(new ClipContext(start,start.add(look.scale(range)),
             ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p));
        Vec3 end=block.getLocation();
        var hit=MeleeSweep.trace(p,start,look,range,turn.style);
        if(hit!=null&&p.canInteractWithEntity(hit.getEntity(),0)&&
           (!(hit.getEntity() instanceof Player other)||p.canHarmPlayer(other))){
            resolving.set(p);
            Health.contact.set(new Health.Contact(hit.getEntity(),List.of(hit.hit()),false,0));
            try{if(Wear.used(turn.weapon)<Wear.max(Blade.read(turn.weapon)))p.attack(hit.getEntity());}finally{resolving.remove();Health.contact.remove();}
        }else{
            boolean missed=block.getType()==HitResult.Type.MISS;
            String id=missed?"miss"+(turn.heavy?1:0):"hit"+surface(block,p);
            sound(p,missed?start:end,id,.48f,turn.heavy?.81f:1.04f);
            p.resetAttackStrengthTicker();
        }
    }
    static void bonus(LivingIncomingDamageEvent e){
        Player p=resolving.get();
        if(p==null||!e.getSource().is(DamageTypes.PLAYER_ATTACK)||p!=e.getSource().getDirectEntity())return;
        var t=turns.get(p);float amount=e.getAmount();
        if(t.heavy)amount*=Moves.POWER;
        if(t.style.head()==2)amount*=1+Math.min(.28f,e.getEntity().getArmorValue()*.014f);
        e.setAmount(amount);
    }
    static void injury(LivingDamageEvent.Post e){
        Player p=resolving.get();LivingEntity v=e.getEntity();
        if(p==null||e.getNewDamage()<=0||p!=e.getSource().getDirectEntity()||!e.getSource().is(DamageTypes.PLAYER_ATTACK))return;
        var t=turns.get(p);if(t==null)return;
        if(!t.worn&&!p.getAbilities().instabuild&&p.getMainHandItem()==t.weapon){
            t.worn=true;
            int cap=Wear.max(Blade.read(t.weapon)),n=Math.min(cap,Wear.used(t.weapon)+1);
            Wear.set(t.weapon,n);
            if(n==cap)p.displayClientMessage(Component.literal("Оружие изношено • ремонт в мастерской"),true);
        }
        boolean heavy=t.heavy;
        sound(p,v.position(),heavy?"hitheavy":"hitflesh",heavy?.75f:.56f,heavy?.86f:1.05f);
    }
    // Refresh only the Workshop attribute IDs once when an older item is equipped.
    @Override public void inventoryTick(ItemStack st,Level l,Entity e,int slot,boolean selected){
        if(!selected||l.isClientSide||!(e instanceof Player)||!st.is(Workshop.MELEE.get()))return;
        var data=st.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY);
        if(data.contains("balance36"))return;
        var fresh=Blade.read(st).create().get(DataComponents.ATTRIBUTE_MODIFIERS);
        var existing=st.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS,net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY);
        var builder=net.minecraft.world.item.component.ItemAttributeModifiers.builder();
        for(var entry:existing.modifiers()){
            var id=entry.modifier().id();
            if(!id.equals(Item.BASE_ATTACK_DAMAGE_ID)&&!id.equals(Item.BASE_ATTACK_SPEED_ID)&&!id.toString().equals("workshoparms:reach"))
                builder.add(entry.attribute(),entry.modifier(),entry.slot());
        }
        for(var entry:fresh.modifiers())builder.add(entry.attribute(),entry.modifier(),entry.slot());
        st.set(DataComponents.ATTRIBUTE_MODIFIERS,builder.build());
        CustomData.update(DataComponents.CUSTOM_DATA,st,tag->{tag.putBoolean("balance35",true);tag.putBoolean("balance36",true);});
    }
    Combat(Properties p){super(p);}
    @Override public void appendHoverText(ItemStack st,TooltipContext c,List<Component> lines,TooltipFlag f){
        var b=Blade.read(st);if(b==null)return;var a=b.style();
        int cap=Wear.max(b),wear=Wear.used(st);
        lines.add(Component.literal((wear>=cap?"§c":"§a")+"Прочность "+Wear.display(wear,cap)));
        lines.add(Component.literal("§7Мастерская • ремонт за 1 × "+b.label()+" (+25%)"));
        lines.add(Component.literal("§7Тип • "+(Moves.blunt(b.head())?"Ударный":b.head()==4||b.head()==6?"Колющий":"Режущий")));
        lines.add(Component.literal("§b"+(a.two()?"Две руки":"Одна рука")+"  •  серия ЛКМ ×"+a.count()));
        lines.add(Component.literal("§7ЛКМ • цикл "+a.duration(false)/20f+" с"));
        lines.add(Component.literal("§eПКМ • удерживай "+a.charge()/20f+" с и отпусти"));
    }
    @Override public int getUseDuration(ItemStack s,LivingEntity e){return 72000;}
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player p,InteractionHand h){
        var st=p.getItemInHand(h);
        if(h!=InteractionHand.MAIN_HAND)return InteractionResultHolder.pass(st);
        if(Wear.used(st)>=Wear.max(Blade.read(st)))return InteractionResultHolder.fail(st);
        if(level.isClientSide?Client.recovering(p):busy(p))return InteractionResultHolder.fail(st);
        if(!level.isClientSide)turns.remove(p);
        p.startUsingItem(h);return InteractionResultHolder.consume(st);
    }
    @Override public void releaseUsing(ItemStack st,Level level,LivingEntity user,int left){
        if(level.isClientSide||!(user instanceof Player p)||p.getMainHandItem()!=st)return;
        Blade b=Blade.read(st);
        if(b!=null&&Moves.charged(b.style(),getUseDuration(st,p)-left))begin(p,true);
    }
}
