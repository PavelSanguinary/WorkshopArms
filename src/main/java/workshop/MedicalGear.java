package workshop;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.bus.api.IEventBus;
import java.util.*;
import static workshop.Trauma.*;

final class MedicalGear extends ArmorItem {
    final int set;
    static int full(net.minecraft.world.entity.LivingEntity e){
        int n=-1,total=0;
        for(ItemStack st:e.getArmorSlots()){
            if(!(st.getItem() instanceof MedicalGear g)||n>=0&&n!=g.set)return -1;
            n=g.set;total++;
        }
        return total==4?n:-1;
    }
    static final Type[] parts={Type.HELMET,Type.CHESTPLATE,Type.LEGGINGS,Type.BOOTS};
    static final String[] slots={"helm","vest","legs","boots"};
    static final int[] hp={95,140,180,195,270,425,310,470,365,405,285,395};
    static Item repair(int i){return switch(i){case 0->Items.RABBIT_HIDE;case 1->Items.LEATHER;case 2->Items.BONE;case 3->Items.WHITE_WOOL;case 4->Items.CHAIN;case 5->Items.IRON_INGOT;case 6->Items.PHANTOM_MEMBRANE;case 8->Items.IRON_BLOCK;case 9->Items.OBSIDIAN;case 10->Items.GOLD_INGOT;case 11->Items.COPPER_BLOCK;default->Items.DIAMOND;};}
    MedicalGear(Holder<ArmorMaterial> m,Type type,int set,Properties p){super(m,type,p);this.set=set;}
    static Map<Type,Integer> defenses(int set){
        // Tech armor uses zonal protection only. No vanilla armor points on top.
        if(set>=Tech.FIRST)return Map.of(Type.HELMET,0,Type.CHESTPLATE,0,Type.LEGGINGS,0,Type.BOOTS,0);
        int total=defense[set],head=Math.max(1,total/6),feet=Math.max(1,total/7),legs=Math.max(1,total*3/10);
        return Map.of(Type.HELMET,head,Type.CHESTPLATE,total-head-feet-legs,Type.LEGGINGS,legs,Type.BOOTS,feet);
    }
    static void init(IEventBus bus){
        DeferredRegister<ArmorMaterial> reg=DeferredRegister.create(Registries.ARMOR_MATERIAL,Workshop.ID);
        for(int i=0;i<armor.length;i++){
            final int set=i;
            var material=reg.register(armor[i],()->new ArmorMaterial(defenses(set),10,SoundEvents.ARMOR_EQUIP_IRON,
                ()->set>=Tech.FIRST?Ingredient.EMPTY:Ingredient.of(repair(set)),List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(Workshop.ID,armor[set]))),0,0));
            for(int j=0;j<4;j++){
                String name=armor[i]+"_"+slots[j];Type type=parts[j];
                Workshop.PARTS.put(name,Workshop.ITEMS.registerItem(name,p->new MedicalGear(material,type,set,p),new Item.Properties().durability(hp[i<Tech.FIRST?i:7])));
            }
        }
        reg.register(bus);
        Workshop.PARTS.put("creative_regenerator",Workshop.ITEMS.registerItem("creative_regenerator",
            p->new Supply(p,Supply.CREATIVE_FULL),new Item.Properties().stacksTo(1)));
        for(int i=-1;i<meds.length;i++){
            final int id=i;String name=i<0?"quickkit":meds[i];
            Workshop.PARTS.put(name,Workshop.ITEMS.registerItem(name,p->new Supply(p,id),new Item.Properties()));
        }
    }
    @Override public void appendHoverText(ItemStack st,TooltipContext c,List<Component> lines,TooltipFlag f){
        if(set>=Tech.FIRST){
            var suit=Tech.suit(set);
            float wear=(float)st.getDamageValue()/st.getMaxDamage();
            String[] name={"Пуля","Лазер","Плазма","Взрыв","Ближний бой"};
            for(var kind:Tech.Kind.values()){
                int pct=Math.round(100*Tech.mitigation(set,kind,wear,HealthNet.display[89],false));
                lines.add(Component.literal("§7"+name[kind.ordinal()]+"  §b"+pct+"%"));
            }
            lines.add(Component.literal("§7Полный комплект • −"+suit.weight()+"% скорости"));
            return;
        }
        lines.add(Component.literal("§6Комплект • "+Sets.line(set)));if(Sets.extra(set)>=0)lines.add(Component.literal("§6"+Sets.line(Sets.extra(set))));
        int[] cfg=HealthNet.display;
        lines.add(Component.literal("§7Вес комплекта • −"+cfg[offset(set)+4]+"% скорости"));
        float wear=(float)st.getDamageValue()/st.getMaxDamage();
        String[] types={"Разрез","Прокол","Удар","Пуля"};
        for(int i=0;i<4;i++)lines.add(Component.literal("§7"+types[i]+"  §b"+Math.round(protection(cfg,set,i,wear)*100)+"%"));
        if(set>=6&&getType()==Type.CHESTPLATE)lines.add(Component.literal("§6Только туловище • руки открыты"));
        lines.add(Component.literal("§7Ремонт • ").append(repair(set).getDescription()));
    }
}
