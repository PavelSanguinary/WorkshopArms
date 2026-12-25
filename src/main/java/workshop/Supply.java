package workshop;
import net.minecraft.world.item.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.network.chat.Component;
import java.util.*;
import static workshop.Trauma.*;
class Supply extends Item {
    static final int CREATIVE_FULL=-2;
    final int id;
    Supply(Properties p,int i){super(p);id=i;}
    @Override public void appendHoverText(ItemStack st,TooltipContext c,List<Component> lines,TooltipFlag flags){
        if(id==CREATIVE_FULL){
            lines.add(Component.literal("§aМгновенно: все зоны, HP и медицинские таймеры"));
            lines.add(Component.literal("§dТолько творческий режим • ПКМ • без расхода"));
            return;
        }
        lines.add(Component.literal(id<0?"§c+3 сердца • раны остаются":"§a"+uses[id]));
        lines.add(Component.literal("§7ПКМ • "+(id<0?"восстановить здоровье":"автовыбор зоны   H • вручную")));
    }
    @Override public boolean isFoil(ItemStack st){return id==CREATIVE_FULL||super.isFoil(st);}
    @Override public InteractionResultHolder<ItemStack> use(Level l,Player p,InteractionHand h){
        var st=p.getItemInHand(h);
        if(id==CREATIVE_FULL){
            if(!p.isCreative()||!p.isAlive()||p.isSpectator()){
                if(!l.isClientSide)notice(p,"Только творческий режим");
                return InteractionResultHolder.fail(st);
            }
            if(p instanceof ServerPlayer sp)Health.fullRecovery(sp);
            return InteractionResultHolder.sidedSuccess(st,l.isClientSide);
        }
        if(p instanceof ServerPlayer sp){
            int[] d=Health.data(sp);
            if(d[COOLDOWN]>0)notice(p,"Подожди "+d[COOLDOWN]+" с");
            else if(id<0){
                if(p.getHealth()>=p.getMaxHealth())notice(p,"Здоровье полное");
                else{
                    float n=p.getHealth();p.heal(6*(MedicalGear.full(p)==10?Sets.up(17):1));
                    if(p.getHealth()>n){
                        if(!p.isCreative())st.shrink(1);
                        d[COOLDOWN]=Math.round(config[87]/(MedicalGear.full(p)==10?Sets.up(10):1));Health.save(sp,d);
                        notice(p,"Здоровье восстановлено • раны без изменений");
                    }
                }
            }else{
                int z=choose(d,id);
                if(z<0)notice(p,"Нет подходящих ранений");
                else Health.treat(sp,z,id);
            }
        }
        return InteractionResultHolder.sidedSuccess(st,l.isClientSide);
    }
    static void notice(Player p,String label){p.displayClientMessage(Component.literal(label),true);}
}
