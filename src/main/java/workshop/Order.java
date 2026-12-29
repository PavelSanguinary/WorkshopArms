package workshop;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import static workshop.Workshop.*;

record Order(int action,BlockPos pos,int code,int previous,int mode) implements CustomPacketPayload {
    Order(int action,BlockPos pos,int code,int previous){this(action,pos,code,previous,0);}
    static final Type<Order> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath(ID,"order"));
    public Type<Order> type(){return TYPE;}
    static final StreamCodec<RegistryFriendlyByteBuf,Order> CODEC=StreamCodec.of(
        (buf,o)->{buf.writeInt(o.action);buf.writeBlockPos(o.pos);buf.writeInt(o.code);buf.writeInt(o.previous);buf.writeByte(o.mode);},
        buf->new Order(buf.readInt(),buf.readBlockPos(),buf.readInt(),buf.readInt(),buf.readByte()));
    static void register(RegisterPayloadHandlersEvent e){
        var r=e.registrar("4.0.0-alpha.7.1");Gear.register(r);HitDebug.register(r);HealthNet.register(r);Signal.register(r);ShotFx.register(r);DeathFx.register(r);r.playToServer(TYPE,CODEC,(o,c)->o.execute(c.player()));
    }
    void execute(Player p){
        if(!p.isAlive()||p.isSpectator())return;
        ItemStack st=p.getMainHandItem();
        if(action==10&&p instanceof net.minecraft.server.level.ServerPlayer sp){HitDebug.toggle(sp);return;}
        if(action==9&&p instanceof net.minecraft.server.level.ServerPlayer sp){Gear.command(sp,code);return;}
        if(action==6&&!(st.getItem() instanceof EnergyRifle)&&st.getItem() instanceof Gun g){Ammo.switchType(p,st,g);return;}
        if(action==7){Factory.command(p,pos,code,previous,mode);return;}
        if(action==5&&st.getItem() instanceof Combat&&p.getInventory().selected==previous&&Blade.read(st).code()==code){Combat.begin(p,false);return;}
        if(action==4&&st.getItem() instanceof Gun&&Kit.from(st).decor()==3&&p.level() instanceof net.minecraft.server.level.ServerLevel level){
            if(Special.launch(level,p,st,5,1))p.swing(net.minecraft.world.InteractionHand.MAIN_HAND,true);return;
        }
        if(action==0||action==1){
            if(st.getItem() instanceof EnergyRifle rifle&&previous==p.getInventory().selected&&code==rifle.spec.ordinal())
                rifle.trigger(p,st,action==1,false);
            else if(!(st.getItem() instanceof EnergyRifle)&&st.getItem() instanceof Gun g)g.trigger(p,st,action==1,code==1);
            return;
        }
        if(action==8&&p.distanceToSqr(pos.getCenter())<=36&&p.level().getBlockState(pos).is(BENCH.get())&&p.level().mayInteract(p,pos)){
            Wear.repair(p,previous);return;
        }
        if((action!=2&&action!=3)||code<0||code>=Arsenal.LIMIT||p.distanceToSqr(pos.getCenter())>36||
            !p.level().getBlockState(pos).is(BENCH.get())||!p.level().mayInteract(p,pos))return;
        if(action==3){if(code>=Arsenal.BASE)return;Blade.assemble(p,code,previous,mode);return;}
        Kit old=st.getItem() instanceof Gun?Kit.from(st):null;
        if(previous!=(old==null?-1:old.code()))return;
        Kit next=code>=Arsenal.BASE?Arsenal.read(code):Kit.decode(code);
        if(next==null||old!=null&&old.tech()!=next.tech())return;
        if(old!=null&&old.tech()&&EnergyRifle.locked(st,p.level().getGameTime()))return;
        if(next.cap()==0||next.code()!=code||next.equals(old))return;
        boolean free=p.getAbilities().instabuild;
        var inv=p.getInventory();
        var needs=next.changes(old);
        if(!free){
            for(String k:needs)if(inv.countItem(part(k))==0){
                p.displayClientMessage(Component.literal("Не хватает • ").append(part(k).getDescription()),true);return;
            }
            for(String k:needs)for(int i=0;i<inv.getContainerSize();i++)
                if(inv.getItem(i).is(part(k))){inv.removeItem(i,1);break;}
        }
        ItemStack result=new ItemStack(next.tech()?part(next.rifle().id):gun(next.b(),next.m(),next.s()));
        if(old!=null)result.applyComponents(st.getComponentsPatch());
        CustomData.update(DataComponents.CUSTOM_DATA,result,tag->{tag.putInt("kit",code);tag.putInt("rounds",0);});
        if(next.tech()){
            int left=old==null?0:((Gun)st.getItem()).rounds(st);
            int keep=old==null?(free?next.cap():0):TechAmmo.retained(old.rifle(),next.rifle(),left,next.cap());
            if(!free&&left>keep){
                Item original=part(TechAmmo.of(old.rifle()).id);
                for(int extra=left-keep;extra>0;extra-=64)
                    inv.placeItemBackInInventory(new ItemStack(original,Math.min(extra,64)));
            }
            CustomData.update(DataComponents.CUSTOM_DATA,result,tag->tag.putInt("wa_spent",next.cap()-keep));
        }
        if(old==null)inv.placeItemBackInInventory(result);
        else{
            int n=next.tech()?0:((Gun)st.getItem()).rounds(st);
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,result);
            if(!free){
                for(String k:old.changes(next))inv.placeItemBackInInventory(new ItemStack(part(k)));
                while(n>0){int take=Math.min(64,n);inv.placeItemBackInInventory(new ItemStack(part(Ammo.key(old.b(),Ammo.type(st))),take));n-=take;}
            }
        }
        inv.setChanged();
        p.level().playSound(null,pos,SoundEvents.ANVIL_USE,SoundSource.BLOCKS,.55f,1.35f);
        p.displayClientMessage(Component.literal("§aГотово • "+(next.tech()?Arsenal.names[next.body()-8]:NAME[next.b()])+"   §fR — зарядить"),true);
    }
}
