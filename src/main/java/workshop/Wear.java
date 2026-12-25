package workshop;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.Component;

final class Wear {
    static final int[] material={64,110,168,310,90,225,720,540};
    static final int[] grip={0,14,20,24,28,52,60,68};
    static final int[] head={16,12,24,30,10,4,14,20,26,28,34};
    static int max(Blade b){
        return (material[b.metal()]+grip[b.haft()]+head[b.head()]+(b.tail()>0?12:0))*(100-8*b.link())/100;
    }
    static int used(ItemStack st){
        return Math.max(0,st.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getInt("waWear"));
    }
    static void set(ItemStack st,int n){CustomData.update(DataComponents.CUSTOM_DATA,st,t->t.putInt("waWear",n));}
    static int convert(int wear,int from,int to){
        if(wear>=from)return to;
        return (wear*to+from-1)/from;
    }
    static String display(int wear,int max){return Math.max(0,max-wear)+"/"+max;}
    static int repaired(int n,int cap){return Math.max(0,Math.min(n,cap)-(cap+3)/4);}
    static void repair(Player p,int snapshot){
        var st=p.getMainHandItem();Blade b=Blade.read(st);
        if(b==null||b.snapshot()!=snapshot)return;
        int n=used(st);if(n==0)return;
        if(!p.getAbilities().instabuild){
            var inv=p.getInventory();int slot=-1;
            for(int i=0;i<inv.getContainerSize();i++){
                var item=inv.getItem(i);
                if(item.is(b.material())&&item.getComponentsPatch().isEmpty()){slot=i;break;}
            }
            if(slot<0){p.displayClientMessage(Component.literal("Для ремонта нужен 1 × "+b.label()),true);return;}
            inv.removeItem(slot,1);
        }
        int cap=max(b);
        set(st,repaired(n,cap));
        p.getInventory().setChanged();
        p.displayClientMessage(Component.literal("Прочность "+display(used(st),cap)),true);
    }
}
