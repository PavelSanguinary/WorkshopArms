package workshop;
import java.util.*;
import java.io.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.*;
import net.neoforged.neoforge.capabilities.*;
import net.neoforged.neoforge.items.*;
import net.neoforged.bus.api.IEventBus;
import static workshop.Workshop.*;

final class Factory extends BlockEntity {
    static final DeferredRegister<BlockEntityType<?>> TYPES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,ID);
    static final DeferredBlock<Machine> MILL=BLOCKS.register("mill",()->new Machine(false)),PRESS=BLOCKS.register("press",()->new Machine(true));
    static final DeferredHolder<BlockEntityType<?>,BlockEntityType<Factory>> TYPE=TYPES.register("factory",()->BlockEntityType.Builder.of(Factory::new,MILL.get(),PRESS.get()).build(null));
    static final String[] blanks={"alloy","blank","chassis","casing"};
    static final List<Job> jobs=new ArrayList<>();
    record Job(boolean ammo,String key,int count,int ticks,Map<String,Integer> cost){
        ItemStack result(){return new ItemStack(part(key),count);}
    }
    static Item ingredient(String s){return s.startsWith("@")?part(s.substring(1)):BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(s));}
    static void init(IEventBus bus){
        TYPES.register(bus);
        PARTS.put("mill",ITEMS.registerSimpleBlockItem(MILL));PARTS.put("press",ITEMS.registerSimpleBlockItem(PRESS));
        for(String k:blanks)part(k,"Производственный материал");
        for(int b=0;b<3;b++)for(int i=1;i<7;i++)part(Ammo.key(b,i),Ammo.info[i]+" • B сменить");
        try(var r=new BufferedReader(new InputStreamReader(Objects.requireNonNull(Factory.class.getResourceAsStream("/production.txt")),java.nio.charset.StandardCharsets.UTF_8))){
            r.lines().forEach(row->{
                String[] a=row.split(" ");var cost=new LinkedHashMap<String,Integer>();
                for(int i=4;i<a.length;i++)cost.merge(a[i],1,Integer::sum);
                jobs.add(new Job(a[0].equals("a"),a[1],Integer.parseInt(a[2]),Integer.parseInt(a[3]),cost));
            });
        }catch(IOException e){throw new UncheckedIOException(e);}
        bus.addListener((RegisterCapabilitiesEvent e)->e.registerBlockEntity(Capabilities.ItemHandler.BLOCK,TYPE.get(),(be,side)->be.port));
    }
    static class Machine extends Block implements EntityBlock {
        final boolean ammo;
        Machine(boolean ammo){super(BlockBehaviour.Properties.of().strength(3).noOcclusion().sound(SoundType.METAL));this.ammo=ammo;}
        public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new Factory(p,s);}
        @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> type){
            return l.isClientSide?null:(level,pos,state,be)->{if(be instanceof Factory f)f.step();};
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            if(l.isClientSide)Client.factory(pos,ammo);
            return InteractionResult.sidedSuccess(l.isClientSide);
        }
        @Override protected void onRemove(BlockState s,Level l,BlockPos p,BlockState after,boolean moved){
            if(!s.is(after.getBlock())&&!l.isClientSide&&l.getBlockEntity(p) instanceof Factory f)
                for(int i=0;i<13;i++)Containers.dropItemStack(l,p.getX()+.5,p.getY()+.5,p.getZ()+.5,f.stock.extractItem(i,64,false));
            super.onRemove(s,l,p,after,moved);
        }
    }
    final boolean ammo;
    final WorkQueue queue=new WorkQueue();
    int progress,status;boolean loop,dirty;

    final ItemStackHandler stock=new ItemStackHandler(13){
        @Override protected void onContentsChanged(int slot){mark();}
    };
    final IItemHandler port=new IItemHandler(){
        public int getSlots(){return 13;}
        public int getSlotLimit(int i){return 64;}
        public ItemStack getStackInSlot(int i){return stock.getStackInSlot(i);}
        public boolean isItemValid(int i,ItemStack s){
            if(i>=9||queue.isEmpty())return false;
            for(String k:job().cost.keySet())if(s.is(ingredient(k)))return count(s.getItem())<64;
            return false;
        }
        public ItemStack insertItem(int i,ItemStack s,boolean simulate){return isItemValid(i,s)?stock.insertItem(i,s,simulate):s;}
        public ItemStack extractItem(int i,int n,boolean simulate){return i<9?ItemStack.EMPTY:stock.extractItem(i,n,simulate);}
    };
    Factory(BlockPos p,BlockState s){super(TYPE.get(),p,s);ammo=((Machine)s.getBlock()).ammo;}
    Job job(){return jobs.get(queue.get(0));}
    void mark(){dirty=true;setChanged();}
    int count(Item v){int n=0;for(int i=0;i<9;i++)if(stock.getStackInSlot(i).is(v))n+=stock.getStackInSlot(i).getCount();return n;}
    int output(ItemStack s){
        for(int i=9;i<13;i++)if(stock.insertItem(i,s,true).isEmpty())return i;return -1;
    }
    void step(){
        if(!queue.isEmpty()){
            Job j=job();
            if(status==0||dirty||level.getGameTime()%10==0){
                int prior=status;status=0;
                for(var a:j.cost.entrySet())if(count(ingredient(a.getKey()))<a.getValue()){status=1;break;}
                if(status==0&&output(j.result())<0)status=2;
                if(status!=prior)mark();
            }
            if(status==0){
                UUID maker=queue.owner(0);var owner=maker==null?null:level.getPlayerByUUID(maker);
                progress+=owner!=null&&owner.distanceToSqr(worldPosition.getCenter())<=36&&MedicalGear.full(owner)==11?100+Sets.value(11):100;
                setChanged();
                if(progress>=j.ticks*100){
                    int out=output(j.result());
                    if(out>=0){
                        for(var a:j.cost.entrySet()){
                            int n=a.getValue();
                            for(int i=0;i<9&&n>0;i++)if(stock.getStackInSlot(i).is(ingredient(a.getKey())))n-=stock.extractItem(i,n,false).getCount();
                        }
                        stock.insertItem(out,j.result(),false);
                        queue.finish(loop);
                        progress=0;mark();
                    }
                }
            }
        }
        if(dirty||!queue.isEmpty()&&status==0&&level.getGameTime()%10==0){
            dirty=false;level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),2);
        }
    }
    void fill(Player p,Job j,int batches){
        var inv=p.getInventory();
        for(var entry:j.cost.entrySet()){
            Item item=ingredient(entry.getKey());
            int need=Math.min(64,entry.getValue()*batches)-count(item);
            for(int i=0;i<inv.items.size()&&need>0;i++){
                ItemStack from=inv.getItem(i);
                if(!from.is(item)||from.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME))continue;
                int n=Math.min(need,from.getCount());ItemStack rest=from.copyWithCount(n);
                for(int k=0;k<9&&!rest.isEmpty();k++)rest=stock.insertItem(k,rest,false);
                int used=n-rest.getCount();from.shrink(used);need-=used;
            }
        }
        inv.setChanged();
    }
    static void command(Player p,BlockPos pos,int id,int amount,int mode){
        if(p.distanceToSqr(pos.getCenter())>36||!p.level().mayInteract(p,pos)||!(p.level().getBlockEntity(pos) instanceof Factory f))return;
        if(mode==1||mode==2){
            for(int i=mode==1?9:0;i<(mode==1?13:9);i++){
                ItemStack take=f.stock.extractItem(i,64,false);
                if(!take.isEmpty())p.getInventory().placeItemBackInInventory(take);
            }
        }else if(mode==3){f.queue.clear();f.progress=f.status=0;f.loop=false;}
        else if(mode==4){f.loop=!f.loop;}
        else if(mode==5){if(!f.queue.isEmpty())f.fill(p,f.job(),f.queue.frequency(f.queue.get(0)));}
        else if(mode==0&&id>=0&&id<jobs.size()&&jobs.get(id).ammo==f.ammo&&amount>0&&amount<=16){
            if(!f.queue.offer(id,p.getUUID(),amount)){p.displayClientMessage(Component.literal("Очередь заполнена"),true);return;}

            f.fill(p,jobs.get(id),f.queue.frequency(id));
        }else return;
        f.mark();
    }
    @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider r){
        super.saveAdditional(tag,r);tag.put("stock",stock.serializeNBT(r));tag.putIntArray("queue",queue.ids());
        tag.putInt("progress100",progress);tag.putBoolean("repeat",loop);tag.putInt("status",status);for(int i=0;i<queue.size();i++)if(queue.owner(i)!=null)tag.putUUID("maker"+i,queue.owner(i));
    }
    @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider r){
        super.loadAdditional(tag,r);if(tag.contains("stock"))stock.deserializeNBT(r,tag.getCompound("stock"));
        queue.clear();int[] ids=tag.getIntArray("queue");
        for(int i=0;i<Math.min(32,ids.length);i++){
            int n=ids[i];
            if(n>=0&&n<jobs.size()&&jobs.get(n).ammo==ammo)queue.offer(n,tag.hasUUID("maker"+i)?tag.getUUID("maker"+i):null,1);
        }
        progress=tag.contains("progress100")?tag.getInt("progress100"):tag.getInt("progress")*10;loop=tag.getBoolean("repeat");status=tag.getInt("status");dirty=true;
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider r){return saveWithoutMetadata(r);}
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
}
