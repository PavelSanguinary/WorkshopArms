package workshop;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.world.Clearable;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;

/** Legendary boss trophy. Only server-side jobs change the world. */
final class Doom7 {
    static final String AMMO="sun_doom";
    static final int RADIUS=100,CRATER=20,DROP_CHANCE=100,MAX_JOBS=4;
    static final int BLOCK_BUDGET=256,ENTITY_BUDGET=48;
    static final float DAMAGE_AMOUNT=10000f;
    static final ResourceKey<DamageType> DAMAGE=ResourceKey.create(Registries.DAMAGE_TYPE,Sun7.id("sun_doom"));
    static final List<BlockPos> OFFSETS=offsets();
    private static final ArrayDeque<Job> jobs=new ArrayDeque<>();
    static void register(){
        Workshop.PARTS.put(AMMO,Workshop.ITEMS.registerItem(AMMO,p->new Item(p){
            @Override public Component getName(ItemStack s){return super.getName(s).copy().withStyle(ChatFormatting.GOLD);}
            @Override public void appendHoverText(ItemStack s,TooltipContext ctx,List<Component> lines,TooltipFlag flags){
                lines.add(Component.translatable("tooltip.workshoparms.doom_legendary").withStyle(ChatFormatting.GOLD));
                lines.add(Component.translatable("tooltip.workshoparms.doom_warning").withStyle(ChatFormatting.RED));
                lines.add(Component.translatable("tooltip.workshoparms.doom_select").withStyle(ChatFormatting.GRAY));
            }
        },new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    }
    static List<BlockPos> offsets(){
        var result=new ArrayList<BlockPos>();
        for(int y=-CRATER;y<=CRATER;y++)for(int x=-CRATER;x<=CRATER;x++)for(int z=-CRATER;z<=CRATER;z++)
            if(x*x+y*y+z*z<=CRATER*CRATER)result.add(new BlockPos(x,y,z));
        // Expand outwards, listing the upper blocks of each shell first.
        result.sort(Comparator.<BlockPos>comparingInt(p->p.getX()*p.getX()+p.getY()*p.getY()+p.getZ()*p.getZ())
            .thenComparing(Comparator.<BlockPos>comparingInt(BlockPos::getY).reversed()));
        return List.copyOf(result);
    }
    static boolean inRange(double distanceSquared){return distanceSquared<=RADIUS*RADIUS;}
    static boolean busy(List<Sun7.Flight> flights){
        return jobs.size()+flights.stream().filter(f->f.doom).count()>=MAX_JOBS;
    }
    static void blast(ServerLevel world,ServerPlayer owner,Vec3 at){
        jobs.add(new Job(world,owner,at));
    }
    static void clear(){jobs.clear();}
    static void tick(){
        if(jobs.isEmpty())return;
        // Divide one global budget between simultaneous blasts, across dimensions.
        int n=jobs.size();
        long deadline=System.nanoTime()+5_000_000L;
        for(int i=0;i<n;i++){
            Job job=jobs.removeFirst();
            job.step(BLOCK_BUDGET/n,ENTITY_BUDGET/n,deadline);
            if(!job.done())jobs.addLast(job);
        }
        if(jobs.size()>1)jobs.addLast(jobs.removeFirst());
    }
    private static final class Job {
        final ServerLevel world;
        final ServerPlayer owner;
        final BlockPos center;
        final DamageSource source;
        final ArrayDeque<LivingEntity> victims;
        int cursor;
        Job(ServerLevel world,ServerPlayer owner,Vec3 at){
            this.world=world;this.owner=owner;center=BlockPos.containing(at);
            source=new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE),owner,owner,at);
            victims=new ArrayDeque<>(world.getEntitiesOfClass(LivingEntity.class,new AABB(at,at).inflate(RADIUS),
              e->e.isAlive()&&!e.isSpectator()&&inRange(e.getBoundingBox().getCenter().distanceToSqr(at))));
        }
        boolean done(){return victims.isEmpty()&&cursor>=OFFSETS.size();}
        void step(int blocks,int entities,long deadline){
            while(entities-->0&&!victims.isEmpty()){
                var e=victims.removeFirst();
                if(!e.isAlive()||e.isRemoved()||e.level()!=world||e.isSpectator()||e instanceof Player p&&p!=owner&&!owner.canHarmPlayer(p))continue;
                e.hurt(source,DAMAGE_AMOUNT);
            }
            var pos=new BlockPos.MutableBlockPos();
            while(blocks-->0&&cursor<OFFSETS.size()&&System.nanoTime()<deadline){
                var d=OFFSETS.get(cursor++);
                pos.set(center.getX()+d.getX(),center.getY()+d.getY(),center.getZ()+d.getZ());
                if(!owner.mayBuild()||world.isOutsideBuildHeight(pos)||!world.getWorldBorder().isWithinBounds(pos)
                   ||world.getChunkSource().getChunkNow(pos.getX()>>4,pos.getZ()>>4)==null||!world.mayInteract(owner,pos))continue;
                var state=world.getBlockState(pos);
                if(state.isAir()||state.getDestroySpeed(world,pos)<0)continue;
                // Let protection mods veto destruction. No block drops or per-block explosion packets.
                if(NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(world,pos.immutable(),state,owner)).isCanceled())continue;
                Clearable.tryClear(world.getBlockEntity(pos));
                world.setBlock(pos,Blocks.AIR.defaultBlockState(),Block.UPDATE_CLIENTS|Block.UPDATE_NEIGHBORS|Block.UPDATE_SUPPRESS_DROPS);
            }
        }
    }
}
