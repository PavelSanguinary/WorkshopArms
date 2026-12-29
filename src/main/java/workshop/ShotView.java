package workshop;
import java.nio.file.*;
import java.util.WeakHashMap;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.neoforged.fml.loading.FMLPaths;

final class ShotView {
    static final Path config=FMLPaths.CONFIGDIR.get().resolve("workshoparms-effects.txt");
    static final String[] names={"Низкое","Среднее","Высокое"};
    static int quality=read();
    static int read(){
        try{return Math.clamp(Integer.parseInt(Files.readString(config).trim()),0,2);}
        catch(Exception ex){return 1;}
    }
    static void cycle(Minecraft mc){
        quality=(quality+1)%3;
        String text="Эффекты • "+names[quality];
        try{Files.writeString(config,Integer.toString(quality));}
        catch(java.io.IOException ex){text+=" (не удалось сохранить)";}
        mc.player.displayClientMessage(Component.literal(text),true);
    }
    record Flash(long sequence,long when,int kit,int shape){}
    private static final WeakHashMap<Motion.Frame,Flash> flashes=new WeakHashMap<>();
    static long stamp=Long.MIN_VALUE;
    static int left;
    static final int[] budget={24,60,120},counts={2,5,8};
    static void receive(ShotFx s){
        var mc=Minecraft.getInstance();var level=mc.level;
        if(level==null||mc.player==null)return;
        long now=level.getGameTime();
        if(now!=stamp){stamp=now;left=budget[quality];}
        if(s.kit()>=Arsenal.BASE){
            var kit=Arsenal.read(s.kit());
            if(kit!=null)TechView.accept(level,s,kit.rifle());
            return;
        }
        if(level.getEntity(s.shooter()) instanceof Player p && p.getMainHandItem().getItem() instanceof Gun){
            var state=Motion.state(p);
            var last=flashes.get(state.frame);
            if(last!=null&&last.sequence>=s.shot())return;
            if(state.k.code()==s.kit())flashes.put(state.frame,new Flash(s.shot(),now,s.kit(),level.random.nextInt(3)));
        }
        ray(level,s.start(),s.first(),mc.player);
        if(left>0&&VisualCare.opacity>0&&VisualCare.brightness>0){
            Vec3 delta=s.first().end().subtract(s.start());
            double length=delta.length();
            if(length>VisualCare.start+.6){
                Vec3 dir=delta.scale(1/length);
                var eye=mc.gameRenderer.getMainCamera().getPosition();
                double near=eye.subtract(s.start()).dot(dir);
                double d=Math.max(VisualCare.start,near-14)+Math.floorMod(s.shot()*31+s.shooter(),11)*.13;
                double step=s.tracer()?3.4:7;
                int limit=s.tracer()?6+2*quality:2+quality;
                for(int i=0;i<limit&&d+.6<length&&left>0;i++,d+=step){
                    var at=s.start().add(dir.scale(d));
                    if(eye.distanceToSqr(at)<1024)emit(level,Fx.TRACE.get(),at,dir.x*.26,dir.y*.26,dir.z*.26);
                }
            }
        }
        if(s.second()!=null&&quality>0)ray(level,s.start(),s.second(),mc.player);
    }
    static void emit(ClientLevel l,ParticleOptions type,Vec3 here,double dx,double dy,double dz){
        if(left<=0)return;
        left--;l.addParticle(type,here.x,here.y,here.z,dx,dy,dz);
    }
    static void ray(ClientLevel l,Vec3 start,ShotFx.Ray ray,Player viewer){
        if(left<=0)return;
        var rnd=l.random;
        var end=ray.end();var dir=end.subtract(start).normalize();
        double distance=start.distanceTo(end);
        if(ray.state()!=0&&viewer.distanceToSqr(end)<1024){
            BlockState state=Block.stateById(ray.state());
            SoundType sound=state.getSoundType(l,net.minecraft.core.BlockPos.containing(end.add(dir.scale(.001))),viewer);
            boolean metal=sound==SoundType.METAL||sound==SoundType.ANVIL||sound==SoundType.COPPER||sound==SoundType.CHAIN;
            boolean glass=sound==SoundType.GLASS;
            boolean sand=state.is(BlockTags.SAND)||sound==SoundType.SAND;
            boolean soil=state.is(BlockTags.DIRT)||sound==SoundType.GRAVEL||sound==SoundType.GRASS;
            boolean wood=state.is(BlockTags.PLANKS)||state.is(BlockTags.LOGS)||sound==SoundType.WOOD;
            var debris=new BlockParticleOption(ParticleTypes.BLOCK,state);
            Vec3 at=end.subtract(dir.scale(.052));
            for(int i=0;i<counts[quality]&&left>0;i++){
                double x=rnd.nextGaussian()*.038,y=.018+rnd.nextDouble()*.055,z=rnd.nextGaussian()*.038;
                ParticleOptions type=metal?Fx.SPARK.get():debris;
                if(!metal&&!glass&&!wood&&!soil&&i<(sand?counts[quality]/2:1))
                    type=new DustParticleOptions(
                        sand?new org.joml.Vector3f(.78f,.68f,.44f):new org.joml.Vector3f(.51f,.51f,.49f),sand?.8f:.5f);
                emit(l,type,at.add(x*.6,y*.2,z*.6),x,y,z);
            }
        }
        // Cosmetic query only. Never extend beyond the real entity/block intersection.
        if(left>0&&distance>.05&&l.getChunkSource().hasChunk((int)Math.floor(start.x)>>4,(int)Math.floor(start.z)>>4)&&
            !l.getFluidState(net.minecraft.core.BlockPos.containing(start)).is(FluidTags.WATER)){
            var surface=l.clip(new ClipContext(start,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.WATER,viewer));
            if(surface.getType()==HitResult.Type.BLOCK&&l.getFluidState(surface.getBlockPos()).is(FluidTags.WATER))
                for(int i=0;i<counts[quality]&&left>0;i++)
                    emit(l,ParticleTypes.SPLASH,surface.getLocation(),rnd.nextGaussian()*.05,.10,rnd.nextGaussian()*.05);
        }
    }
    static final ResourceLocation[] textures=new ResourceLocation[3];
    static {
        for(int i=0;i<3;i++)textures[i]=ResourceLocation.fromNamespaceAndPath(Workshop.ID,"textures/particle/flare"+i+".png");
    }
    @SuppressWarnings("resource")
    static void flash(Kit k,Motion.Frame frame,PoseStack ps,MultiBufferSource buf){
        Flash f=flashes.get(frame);
        if(f==null||f.kit!=k.code())return;
        var world=Minecraft.getInstance().level;
        if(world==null)return;
        float age=world.getGameTime()-f.when+frame.partial;
        if(age<0||age>=1.65f)return;
        int alpha=(int)(224*(1-age/1.65f));
        // Already inside the barrel transform. Avoid scaling the anchor twice.
        float x=(Muzzle.x(k)-8)/16;
        ps.pushPose();ps.translate(x,(Muzzle.Y-8)/16,0);
        ps.scale(1/k.barrelScale(),1,1);
        ps.mulPose(Axis.XP.rotationDegrees(f.shape*37));
        var vc=buf.getBuffer(RenderType.entityTranslucent(textures[f.shape]));
        float half=.063f+.014f*k.b()+.012f*f.shape;
        float reach=half*(2.1f+.55f*f.shape);
        for(int i=0;i<2;i++){
            quad(vc,ps,0,reach,half,alpha,f.shape);
            ps.mulPose(Axis.XP.rotationDegrees(90));
        }
        ps.mulPose(Axis.YP.rotationDegrees(90));
        quad(vc,ps,-half,half,half,alpha,f.shape);
        ps.popPose();
    }
    static void quad(VertexConsumer v,PoseStack ps,float a,float b,float h,int alpha,int shape){
        vertex(v,ps,a,-h,0,1,alpha,shape);vertex(v,ps,b,-h,1,1,alpha,shape);
        vertex(v,ps,b,h,1,0,alpha,shape);vertex(v,ps,a,h,0,0,alpha,shape);
    }
    static void vertex(VertexConsumer v,PoseStack ps,float x,float y,float u,float w,int alpha,int shape){
        v.addVertex(ps.last().pose(),x,y,0).setColor(255,236+shape*8,193+shape*20,alpha)
            .setUv(u,w).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
            .setNormal(ps.last(),0,0,1);
    }
}
