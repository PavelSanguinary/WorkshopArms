package workshop;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.*;
import net.minecraft.sounds.*;
import static workshop.Workshop.*;

record Blade(int haft,int head,int link,int metal,Item donor,int tail,int gripMode){
    Blade(int haft,int head,int link,int metal,Item donor,int tail){this(haft,head,link,metal,donor,tail,0);}
    // The numeric blade ID and donor flags predate grip selection and remain stable.
    Blade grip(int mode){return new Blade(haft,head,link,metal,donor,tail,mode);}
    Blade validGrip(){return allowed(gripMode)?this:grip(0);}
    boolean allowed(int mode){
        if(mode==0)return true;
        return allowed(mode,Rig.blade(this));
    }
    private boolean allowed(int mode,Rig r){
        boolean room=r.frontX()-r.rearX()>4.1f && r.frontX()<4;
        if(mode==2)return room;
        return mode==1 && (!room || (size()<3 && r.mass()<2.65f && r.length()<42 && r.load()<.91f));
    }
    boolean two(){
        return two(Rig.blade(this));
    }
    boolean two(Rig r){
        if(gripMode!=0&&allowed(gripMode,r))return gripMode==2;
        if(!allowed(2,r))return false;
        return !allowed(1,r)||size()>=2||r.mass()>1.8f||r.length()>31||r.load()>.68f||
            (link==0&&(head==1||head==10||head>=6&&size()>0));
    }
    int snapshot(){return code()+COUNT*gripMode;}
    static final int COUNT=8*11*24*5;
    static final String[][] NAMES={
      {"Обмотка","Кожа","Дуб • S","Дуб • M","Дуб • L","Сталь • S","Сталь • M","Сталь • L"},
      {"Меч","Катана","Топор","Палица","Кинжал","Палка","Копьё","Глефа","Алебарда","Навершие","Молот"},
      {"Жёсткое","Цепь","Две цепи"},
      {"Дуб","Камень","Медь","Железо","Золото","Аметист","Алмаз","Обсидиан"},{"Нет","Пика","Груз","Топор","Клинок"}};
    static final String[] GROUP={"Рукоять","Наконечник","Соединение","Материал","Тыльник"};
    static Blade decode(int n){
        if(n>=9600)return new Blade((n-9600)/24%8,10,n/8%3,n%8,null,(n-9600)/192);
        int i=n/24%80;
        return new Blade(i<48?i/6:(i-48)/4,i<48?i%6:6+(i-48)%4,n/8%3,n%8,null,n/1920);
    }
    int code(){if(head==10)return 9600+tail*192+haft*24+link*8+metal;return (head<6?haft*6+head:48+haft*4+head-6)*24+link*8+metal+tail*1920;}
    int value(int j){return switch(j){case 0->haft;case 1->head;case 2->link;case 3->metal;default->tail;};}
    Blade with(int i,int v){return new Blade(i==0?v:haft,i==1?v:head,i==2?v:link,i==3?v:metal,i==3?null:donor,i==4?v:tail,gripMode).validGrip();}
    int size(){return haft<2?0:1+(haft-2)%3;}
    int span(){return 9+5*size();}

    int rearHead(){return switch(tail){case 1->6;case 2->3;case 3->2;default->4;};}
    static boolean suitable(ItemStack st){
        return !st.isEmpty()&&st.getMaxStackSize()>1&&st.getComponentsPatch().isEmpty();
    }
    Blade custom(Item it){
        int profile=Math.floorMod(BuiltInRegistries.ITEM.getKey(it).toString().hashCode(),8);
        return new Blade(haft,head,link,profile,it,tail,gripMode).validGrip();
    }
    int request(Blade old){return code()+(donor==null?0:old!=null&&donor==old.donor?COUNT*2:COUNT);}
    String label(){return donor==null?NAMES[3][metal]:donor.getDescription().getString();}
    String title(){
        if(head==9)return "Боевой посох";
        if(head==6&&size()==3)return "Пика";
        if(head==5&&link!=0)return "Нунчаки";
        if(head==3&&link!=0)return "Кистень";
        return (link==0?"":"Цепь • ")+NAMES[1][head];
    }
    Style style(){return Style.of(this,Rig.blade(this));}
    int damage(){return style().damage();}
    int speed(){return style().speed();}
    int reach(){return style().reach();}
    static Blade read(ItemStack st){
        if(!st.is(MELEE.get()))return null;
        var tag=st.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
        int i=tag.getInt("blade");
        Blade result=decode(i>=0&&i<COUNT?i:3);
        if(tag.contains("donor")){
            ResourceLocation id=ResourceLocation.tryParse(tag.getString("donor"));
            if(id!=null){
                var it=BuiltInRegistries.ITEM.get(id);
                if(it!=null&&suitable(new ItemStack(it)))return result.custom(it).grip(tag.getInt("gripMode")).validGrip();
            }
        }
        return result.grip(tag.getInt("gripMode")).validGrip();
    }
    Item material(){if(donor!=null)return donor;return switch(metal){
        case 0->Items.OAK_PLANKS;case 1->Items.COBBLESTONE;case 2->Items.COPPER_INGOT;
        case 3->Items.IRON_INGOT;case 4->Items.GOLD_INGOT;case 5->Items.AMETHYST_SHARD;
        case 6->Items.DIAMOND;default->Items.OBSIDIAN;};}
    List<Item> parts(){
        var a=new ArrayList<Item>();
        a.add(part("haft"+haft));a.add(part("head"+head));a.add(material());if(tail>0)a.add(part("head"+rearHead()));
        for(int i=0;i<link;i++)a.add(Items.CHAIN);
        return a;
    }
    List<Item> delta(Blade old){
        var a=parts();if(old!=null)for(Item i:old.parts())a.remove(i);return a;
    }
    Item missing(Player p,Blade old){
        if(p.getAbilities().instabuild)return null;
        var a=delta(old);
        var inv=p.getInventory();
        for(Item it:a){
            int count=0;
            for(int j=0;j<inv.getContainerSize();j++){
                var stack=inv.getItem(j);
                if(stack.is(it)&&stack.getComponentsPatch().isEmpty())count+=stack.getCount();
            }
            if(count<Collections.frequency(a,it))return it;
        }
        return null;
    }
    ItemStack create(){
        ItemStack st=new ItemStack(MELEE.get());
        CustomData.update(DataComponents.CUSTOM_DATA,st,tag->{
            tag.putInt("blade",code());
            tag.putBoolean("balance35",true);tag.putBoolean("balance36",true);tag.putInt("gripMode",gripMode);
            if(donor!=null)tag.putString("donor",BuiltInRegistries.ITEM.getKey(donor).toString());
        });
        st.set(DataComponents.ITEM_NAME,Component.literal(title()+" • ").append(donor==null?Component.literal(NAMES[3][metal]):donor.getDescription()));
        var stats=ItemAttributeModifiers.builder();
        stats.add(Attributes.ATTACK_DAMAGE,new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID,damage()-1,AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.MAINHAND);
        stats.add(Attributes.ATTACK_SPEED,new AttributeModifier(Item.BASE_ATTACK_SPEED_ID,speed()/10d-4,AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.MAINHAND);
        if(reach()!=0)stats.add(Attributes.ENTITY_INTERACTION_RANGE,new AttributeModifier(ResourceLocation.fromNamespaceAndPath(ID,"reach"),reach()/10d,AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.MAINHAND);
        st.set(DataComponents.ATTRIBUTE_MODIFIERS,stats.build());
        return st;
    }
    static void assemble(Player p,int n,int previous,int mode){
        if(n<0||n>=3*COUNT)return;
        var st=p.getMainHandItem();var old=read(st);
        if((old==null?-1:old.snapshot())!=previous)return;
        var next=decode(n%COUNT);var inv=p.getInventory();
        if(n>=COUNT*2){
            if(old==null||old.donor==null)return;
            next=next.custom(old.donor);
        }else if(n>=COUNT){
            if(!suitable(p.getOffhandItem()))return;
            next=next.custom(p.getOffhandItem().getItem());
        }
        if(!next.allowed(mode))return;
        next=next.grip(mode);
        if(next.code()!=n%COUNT||next.equals(old))return;
        if(next.missing(p,old)!=null)return;
        // A grip-only edit must preserve the stack, donor and third-party components.
        if(old!=null&&next.grip(0).equals(old.grip(0))){
            CustomData.update(DataComponents.CUSTOM_DATA,st,tag->{
                tag.putInt("gripMode",mode);tag.remove("balance35");tag.remove("balance36");
            });
            inv.setChanged();return;
        }
        var result=next.create();
        if(old!=null){
            Wear.set(result,Wear.convert(Wear.used(st),Wear.max(old),Wear.max(next)));
            if(st.has(DataComponents.CUSTOM_NAME))result.set(DataComponents.CUSTOM_NAME,st.get(DataComponents.CUSTOM_NAME));
            if(st.has(DataComponents.ENCHANTMENTS))result.set(DataComponents.ENCHANTMENTS,st.get(DataComponents.ENCHANTMENTS));
        }
        if(!p.getAbilities().instabuild){
            var cost=next.delta(old);
            if(n>=COUNT&&n<2*COUNT&&cost.remove(next.donor))p.getOffhandItem().shrink(1);
            for(var item:cost)for(int i=0;i<inv.getContainerSize();i++){
                var stack=inv.getItem(i);
                if(stack.is(item)&&stack.getComponentsPatch().isEmpty()){inv.removeItem(i,1);break;}
            }
        }
        if(old==null)inv.placeItemBackInInventory(result);
        else{
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,result);
            if(!p.getAbilities().instabuild)for(var item:old.delta(next))inv.placeItemBackInInventory(new ItemStack(item));
        }
        inv.setChanged();
        p.level().playSound(null,p.blockPosition(),SoundEvents.ANVIL_USE,SoundSource.BLOCKS,.55f,1.2f);
        p.displayClientMessage(result.getHoverName(),true);
    }
}
