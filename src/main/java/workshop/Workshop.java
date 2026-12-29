package workshop;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.*;

@Mod(Workshop.ID)
public class Workshop {
    static final String ID="workshoparms";
    static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(ID);
    static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(ID);
    static final DeferredRegister<CreativeModeTab> TABS=DeferredRegister.create(Registries.CREATIVE_MODE_TAB,ID);
    static final DeferredBlock<Bench> BENCH=BLOCKS.register("bench",()->new Bench());
    static final DeferredItem<BlockItem> TABLE=ITEMS.registerSimpleBlockItem(BENCH);
    static final DeferredItem<Item> GUIDE=ITEMS.registerItem("guide",Guide::new,new Item.Properties().stacksTo(1));
    static final DeferredItem<Item> MELEE=ITEMS.registerItem("melee",Combat::new,new Item.Properties().stacksTo(1));
    static final Map<String,Supplier<? extends Item>> PARTS=new LinkedHashMap<>();
    static final String[] CAL={"9 мм","5,56 мм","7,62 мм"};
    static final String[] NAME={"Искра","Вектор","Утёс"};
    static final List<DeferredItem<Gun>> GUNS=new ArrayList<>();
    static Item part(String key){return PARTS.get(key).get();}
    static Gun gun(int b,int m,int s){return GUNS.get(b*4+m*2+s).get();}
    static void part(String id,String hint){
        PARTS.put(id,ITEMS.registerItem(id,p->new Item(p){
            @Override public void appendHoverText(ItemStack st,TooltipContext c,List<Component> t,TooltipFlag f){
                t.add(Component.literal("§7"+hint));
            }
        }));
    }
    public Workshop(IEventBus bus){
        Boss7.init(bus);Sun7.init(bus);ChainDrive.init();
        part("tech_scrap","Технологический компонент");
        for(int i=0;i<6;i++)part("relic_"+i,"Трофей • Особый компонент");
        MedicalGear.init(bus);Health.init();EnergyRifle.init();DeathFx.init();ReloadAudio.init();
        for(var ammo:TechAmmo.values())part(ammo.id,ammo.hint);
        part("laser_recoil","Спектр • Энергопулемёт • +100% урона • +250% отдачи");
        Factory.init(bus);Gear.init();
        for(int b=0;b<3;b++){
            part("barrel"+b,"Урон "+Kit.DAMAGE[b]+" • Карабин "+Kit.RANGE[b]+" бл.");
            part("ammo"+b,"Для ствола «"+NAME[b]+"» • "+CAL[b]);
            for(int f=0;f<6;f++)part("mag"+b+f,CAL[b]+" • "+Kit.HINT[1][f]+" • ёмкость зависит от корпуса");
            for(int m=0;m<2;m++){
                for(int s=0;s<2;s++){
                    final int x=b,y=m,z=s;
                    GUNS.add(ITEMS.registerItem("gun"+b+m+s,p->new Gun(p,x,y,z),new Item.Properties().stacksTo(1)));
                }
            }
        }
        part("stock0","Быстрая перезарядка • Для всех стволов");
        part("stock1","Повышенная точность • Для всех стволов");
        for(int j=3;j<Kit.N.length;j++)for(int i=1;i<Kit.N[j];i++)part(Kit.PREFIX[j]+i,Kit.HINT[j][i]);
        for(int j=0;j<8;j++)part("haft"+j,"Рукоять • "+Blade.NAMES[0][j]);
        for(int j=0;j<11;j++)part("head"+j,"Основа • "+Blade.NAMES[1][j]);
        Fx.init(bus);Combat.init(bus);Special.register();
        bus.addListener(Order::register);
        if(net.neoforged.fml.loading.FMLEnvironment.dist.isClient())Client.init(bus);
        String[] ids={"arms","parts","ammunition","equipment","medical","production"};
        String[] titles={"Оружие","Оружейные детали","Боеприпасы и магазины","Броня и экипировка","Медицина","Станки и материалы"};
        String[] icons={"rpg","barrel1","ammo1","heavy_helm","quickkit","mill"};
        for(int i=0;i<6;i++){
            final int tab=i;
            TABS.register(ids[i],()->CreativeModeTab.builder().title(Component.literal(titles[tab]))
                .icon(()->new ItemStack(part(icons[tab]))).displayItems((params,out)->{
                    if(tab==0){
                        GUNS.forEach(g->out.accept(g.get()));
                        for(int code:new int[]{3,27,339,363,99,131})out.accept(Blade.decode(code).create());
                    }
                    if(tab==5){out.accept(TABLE.get());out.accept(GUIDE.get());}
                    PARTS.forEach((key,supplier)->{
                        Item item=supplier.get();
                        int group=key.equals("sunfall")||item instanceof ChainDrive||item instanceof EnergyRifle||item instanceof Special?0:item instanceof MedicalGear||Gear.index(item)>=0?3:item instanceof Supply?4:
                            key.equals("sun_core")||key.equals(Doom7.AMMO)||key.startsWith("ammo")||key.startsWith("mag")||key.equals("charge")?2:
                            item instanceof BlockItem||Arrays.asList(Factory.blanks).contains(key)?5:1;
                        if(tab==group)out.accept(item);
                    });
                }).build());
        }
        BLOCKS.register(bus);ITEMS.register(bus);TABS.register(bus);
    }
    static class Bench extends Block {
        Bench(){
            super(BlockBehaviour.Properties.of().strength(2.5f).noOcclusion().sound(SoundType.METAL));
            registerDefaultState(defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
            b.add(BlockStateProperties.HORIZONTAL_FACING);
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c){
            return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,c.getHorizontalDirection().getOpposite());
        }
        @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player p,BlockHitResult hit){
            if(level.isClientSide)Client.open(pos);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }
    static class Guide extends Item {
        Guide(Properties p){super(p);}
        @Override public InteractionResultHolder<ItemStack> use(Level l,Player p,InteractionHand h){
            if(l.isClientSide)Client.open(null);
            return InteractionResultHolder.sidedSuccess(p.getItemInHand(h),l.isClientSide);
        }
    }
}
