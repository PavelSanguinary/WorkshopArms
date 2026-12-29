package workshop;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import org.joml.Vector3f;

/** Techguns nuke.txt adapted to a deterministic, short-lived sprite field, no spawned entities. */
@SuppressWarnings("resource")
final class SunView {
    static final Map<Long,Sun7.Pulse> pulses=new LinkedHashMap<>();
    static ClientLevel level;
    static RenderType layer(String key){return RenderType.entityTranslucentEmissive(Sun7.id("textures/techguns/fx/"+key+".png"));}
    static final RenderType FLARE=layer("blasterflare01"),FIRE=layer("fireblast"),SMOKE=layer("largesmoke"),RING=layer("shockwave");
    static void init(){
        NeoForge.EVENT_BUS.addListener(SunView::render);
        NeoForge.EVENT_BUS.addListener(SunView::flash);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e)->{pulses.clear();level=null;});
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e)->{
            if(level!=Minecraft.getInstance().level){level=null;pulses.clear();}
            if(level!=null)pulses.values().removeIf(p->level.getGameTime()-p.tick()>(flight(p)?68:p.mode()==4?322:112));
        });
    }
    static boolean flight(Sun7.Pulse p){return p.mode()==0||p.mode()==3;}
    static void receive(Sun7.Pulse p){
        var world=Minecraft.getInstance().level;
        if(world==null||!world.dimension().location().equals(p.dimension()))return;
        if(world!=level){pulses.clear();level=world;}
        pulses.remove(p.seq());
        if(p.mode()==2)return;
        if(p.mode()==4)level.playLocalSound(p.at().x,p.at().y,p.at().z,Fx.sound("sun_blast"),SoundSource.PLAYERS,28,.62f,false);
        if(p.mode()==1)level.playLocalSound(p.at().x,p.at().y,p.at().z,Fx.sound("sun_blast"),SoundSource.PLAYERS,5,.95f,false);
        if(pulses.size()>=14)pulses.remove(pulses.keySet().iterator().next());
        pulses.put(p.seq(),p);
    }
    static void flash(RenderGuiEvent.Post e){
        var mc=Minecraft.getInstance();
        if(level==null||level!=mc.level||mc.player==null||mc.screen!=null)return;
        double alpha=0,time=level.getGameTime()+e.getPartialTick().getGameTimeDeltaPartialTick(false);
        for(var p:pulses.values())if(p.mode()==4){
            double t=Math.max(0,time-p.tick());
            if(t<12){
                double distance=mc.gameRenderer.getMainCamera().getPosition().distanceTo(p.at());
                alpha=Math.max(alpha,Math.clamp(1-distance/180,0,1)*(1-t/12)*.87);
            }
        }
        int a=(int)(255*alpha*mc.options.screenEffectScale().get());
        if(a>0){var g=e.getGuiGraphics();g.fill(0,0,g.guiWidth(),g.guiHeight(),(a<<24)|0xfff8e7);}
    }
    static void render(RenderLevelStageEvent e){
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_ENTITIES||pulses.isEmpty()||level==null||level!=Minecraft.getInstance().level)return;
        var c=e.getCamera();var viewer=c.getPosition();
        var r=new Vector3f(1,0,0).rotate(c.rotation());var u=new Vector3f(0,1,0).rotate(c.rotation());
        Vec3 right=new Vec3(r.x,r.y,r.z),up=new Vec3(u.x,u.y,u.z);
        var ps=e.getPoseStack();var buffers=Minecraft.getInstance().renderBuffers().bufferSource();
        double time=level.getGameTime()+e.getPartialTick().getGameTimeDeltaPartialTick(false);
        int q=ShotView.quality;
        for(var p:pulses.values()){
            double t=Math.max(0,time-p.tick());Vec3 center=p.at().subtract(viewer);
            if(flight(p)){
                Vec3 pos=Sun7.trajectory(center,p.velocity(),t);
                if(pos.lengthSqr()>128*128||t>64)continue;
                ps.pushPose();ps.translate(pos.x,pos.y,pos.z);
                var v=p.velocity().add(0,-.026*t,0);
                ps.mulPose(Axis.YP.rotation((float)Math.atan2(v.x,v.z)));
                ps.mulPose(Axis.XP.rotation((float)(Math.PI*.5-Math.atan2(v.y,v.horizontalDistance()))));
                ps.scale(.7f,.7f,.7f);
                Minecraft.getInstance().getItemRenderer().renderStatic(new ItemStack(Workshop.part(p.mode()==3?Doom7.AMMO:"sun_core")),ItemDisplayContext.NONE,
                    LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY,ps,buffers,level,0);
                ps.popPose();
                var trail=buffers.getBuffer(FIRE);
                for(int i=0;i<4+q*3;i++){
                    double a=t-.23*i;if(a<=0)break;
                    sprite(trail,ps,Sun7.trajectory(center,p.velocity(),a),right,up,.095+.026*i,5,3+i,0xffffbd72-i*0x14000000);
                }
                buffers.endBatch(FIRE);continue;
            }
            if(p.mode()==4){doom(p,t,center,right,up,ps,buffers,q);continue;}
            if(t>110)continue;
            if(t<12){
                sprite(buffers.getBuffer(FLARE),ps,center,right,up,5+t*1.6,4,(int)(t*.6),0xfffff6da);
                buffers.endBatch(FLARE);
            }
            if(t<27){
                sprite(buffers.getBuffer(RING),ps,center.add(0,.28,0),new Vec3(1,0,0),new Vec3(0,0,1),
                    2+t*1.3,1,0,DeathTimeline.color(1,.85f,.62f,(float)(1-t/27)));
                buffers.endBatch(RING);
            }
            // Horizontal torus rolls up over a turbulent vertical stem. Radial dust travels first.
            for(int pass=0;pass<2;pass++){
                var material=pass==0?FIRE:SMOKE;var sink=buffers.getBuffer(material);
                int n=14+q*8;
                for(int i=0;i<n;i++){
                    double angle=i*2.399963+p.seq()*.76,phase=t-i%6;
                    if(phase<0)continue;
                    double f=phase/110,radial=1-Math.exp(-phase*.06);
                    double rise=radial*16+phase*.085;
                    double theta=angle+f*.45;
                    double radius=pass==0?radial*(5+3*Math.sin(angle*7)):radial*(9+3*Math.cos(angle*3));
                    double height=rise+(pass==0?0:1.3)+Math.cos(angle*5)*2.1;
                    if(i%3==0){radius*=.31;height=rise*i/n;}
                    if(i%5==1){radius=radial*16;height=phase*.035;}
                    Vec3 pos=center.add(Math.cos(theta)*radius,height,Math.sin(theta)*radius);
                    float alpha=(float)Math.clamp((pass==0?1-f*1.7:Math.min(1,phase/30)*(1-f))*.94,0,1);
                    if(alpha<=0)continue;
                    sprite(sink,ps,pos,right,up,(i%3==0?2.9:4.3)*(.48+radial*.78),
                        pass==0?5:2,pass==0?Math.min(19,(int)(phase*.31)):i%4,
                        pass==0?DeathTimeline.color(1,.88f,.6f,alpha):DeathTimeline.color(.47f,.42f,.37f,alpha));
                }
                buffers.endBatch(material);
            }
        }
    }
    /** A broader, longer mushroom and a separate ground-hugging shockwave. */
    static void doom(Sun7.Pulse p,double t,Vec3 center,Vec3 right,Vec3 up,PoseStack ps,MultiBufferSource.BufferSource buffers,int q){
        if(t>320)return;
        if(t<16){
            float alpha=(float)Math.max(0,1-t/16);
            sprite(buffers.getBuffer(FLARE),ps,center.add(0,3,0),right,up,14+t*3.3,4,Math.min(15,(int)(t*.7)),DeathTimeline.color(1,1,.92f,alpha));
            buffers.endBatch(FLARE);
        }
        if(t<100){
            var sink=buffers.getBuffer(RING);
            for(int i=0;i<3;i++){
                double phase=t-i*7;
                if(phase<0||phase>=86)continue;
                double radius=3+phase*1.21;
                sprite(sink,ps,center.add(0,.6+i*.8,0),new Vec3(1,0,0),new Vec3(0,0,1),radius,1,0,
                    DeathTimeline.color(1,.8f,.45f,(float)((1-phase/86)*.91)));
            }
            buffers.endBatch(RING);
        }
        for(int pass=0;pass<2;pass++){
            var material=pass==0?FIRE:SMOKE;var sink=buffers.getBuffer(material);
            int n=30+q*15;
            for(int i=0;i<n;i++){
                double angle=i*2.399963+p.seq()*.76,phase=t-i%9*1.6;
                if(phase<0)continue;
                double f=phase/320,radial=1-Math.exp(-phase*.032),rise=radial*46+phase*.09;
                double theta=angle+f*.8,rad=(pass==0?15:25)*radial*(.84+.26*Math.cos(angle*5));
                double h=rise+4.3*Math.sin(angle*7);
                if(i%4==0){rad*=.25;h=rise*(.12+.83*i/n);}
                if(i%5==1){rad=Math.min(100,phase*1.1);h=1.4+phase*.018;}
                float alpha=(float)Math.clamp(pass==0?1-phase/95:Math.min(1,phase/30)*(1-f),0,1);
                if(alpha<=0)continue;
                sprite(sink,ps,center.add(Math.cos(theta)*rad,h,Math.sin(theta)*rad),right,up,
                    (i%4==0?5.3:9.6)*(.42+radial*.92),pass==0?5:2,pass==0?Math.min(19,(int)(phase*.27)):i%4,
                    pass==0?DeathTimeline.color(1,.72f,.39f,alpha):DeathTimeline.color(.36f,.32f,.29f,alpha*.93f));
            }
            buffers.endBatch(material);
        }
    }
    static void sprite(VertexConsumer out,PoseStack ps,Vec3 center,Vec3 right,Vec3 up,double size,int cols,int tile,int color){
        float w=1f/cols,u=(tile%cols)*w,v=(tile/cols)*w;
        Vec3 x=right.scale(size),y=up.scale(size);
        point(out,ps,center.subtract(x).subtract(y),u,v+w,color);
        point(out,ps,center.add(x).subtract(y),u+w,v+w,color);
        point(out,ps,center.add(x).add(y),u+w,v,color);
        point(out,ps,center.subtract(x).add(y),u,v,color);
    }
    static void point(VertexConsumer out,PoseStack ps,Vec3 p,float u,float v,int color){
        out.addVertex(ps.last().pose(),(float)p.x,(float)p.y,(float)p.z).setColor(color).setUv(u,v)
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(ps.last(),0,0,1);
    }
}
