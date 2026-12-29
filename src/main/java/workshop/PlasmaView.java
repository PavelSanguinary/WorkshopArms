package workshop;

import java.util.ArrayDeque;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3f;

/** Techguns RenderBioGunProjectile / RenderTextureProjectile inspired emissive
 * core, surrounded by a textured, pulsating 3D envelope. Client visuals only. */
final class PlasmaView {
    private record Drop(int shooter,long launch,long birth,Vec3 start,Vec3 end,
                        double flight,boolean pellet,boolean contact){}
    private static final ArrayDeque<Drop> active=new ArrayDeque<>();
    private static ClientLevel level;
    private static RenderType material(String path){
        return RenderType.entityTranslucentEmissive(ResourceLocation.fromNamespaceAndPath(
            Workshop.ID,"textures/techguns/"+path+".png"));
    }
    private static final RenderType SHELL=material("fx/bio"),CORE=material("entity/bioblob"),SPRAY=material("fx/blobs");
    static void init(){
        NeoForge.EVENT_BUS.addListener(PlasmaView::render);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e)->{active.clear();level=null;});
    }
    static void accept(ClientLevel world,ShotFx shot,Tech.Rifle type){
        if(level!=world){active.clear();level=world;}
        add(shot,type,shot.first());
        if(shot.second()!=null)add(shot,type,shot.second());
    }
    private static void add(ShotFx s,Tech.Rifle type,ShotFx.Ray ray){
        double len=s.start().distanceTo(ray.end());
        if(!Double.isFinite(len)||len>128)return;
        boolean pellet=type==Tech.Rifle.SCATTER;
        boolean stop=!pellet&&s.tracer();
        if(stop){
            active.removeIf(d->!d.pellet&&d.shooter==s.shooter()&&d.launch==s.shot());
            if(ray.state()==0)return;
        }
        Vec3 start=stop?s.start():TechView.muzzle(s.shooter(),s.kit(),s.start(),ray.end(),s.shot());
        double flight=stop?0:pellet?Math.min(2,.25+len/14):len*.5;
        while(active.size()>=18+ShotView.quality*12)active.removeFirst();
        active.add(new Drop(s.shooter(),s.shot(),level.getGameTime(),start,ray.end(),flight,pellet,ray.state()!=0));
    }
    private static void render(RenderLevelStageEvent e){
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_ENTITIES||active.isEmpty())return;
        Minecraft mc=Minecraft.getInstance();
        if(mc.level!=level||level==null){level=null;active.clear();return;}
        double now=level.getGameTime()+e.getPartialTick().getGameTimeDeltaPartialTick(false);
        active.removeIf(d->now<d.birth||now-d.birth>d.flight+(d.contact?7:0));
        if(active.isEmpty())return;
        var buffers=mc.renderBuffers().bufferSource();
        PlasmaView draw=new PlasmaView(e);
        for(RenderType pass:new RenderType[]{CORE,SHELL,SPRAY}){
            draw.out=buffers.getBuffer(pass);
            for(Drop d:active)draw.paint(d,now-d.birth,pass);
            buffers.endBatch(pass);
        }
    }
    private final Vec3 eye,right,up;
    private final PoseStack.Pose pose;
    private VertexConsumer out;
    private PlasmaView(RenderLevelStageEvent e){
        var cam=e.getCamera();eye=cam.getPosition();pose=e.getPoseStack().last();
        var x=new Vector3f(1,0,0).rotate(cam.rotation());
        var y=new Vector3f(0,1,0).rotate(cam.rotation());
        right=new Vec3(x.x,x.y,x.z);up=new Vec3(y.x,y.y,y.z);
    }
    private void vertex(Vec3 p,float u,float v,int alpha){
        out.addVertex(pose.pose(),(float)(p.x-eye.x),(float)(p.y-eye.y),(float)(p.z-eye.z))
            .setColor(255,255,255,alpha).setUv(u,v).setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(LightTexture.FULL_BRIGHT).setNormal(pose,0,0,1);
    }
    private void sprite(Vec3 p,double radius,int tile,int alpha){
        Vec3 u=right.scale(radius),v=up.scale(radius);
        float x=tile<0?0:(tile%4)*.25f,y=tile<0?0:(tile/4)*.25f,w=tile<0?1:.25f;
        vertex(p.subtract(u).subtract(v),x,y+w,alpha);
        vertex(p.add(u).subtract(v),x+w,y+w,alpha);
        vertex(p.add(u).add(v),x+w,y,alpha);
        vertex(p.subtract(u).add(v),x,y,alpha);
    }
    private void paint(Drop d,double age,RenderType pass){
        int q=ShotView.quality;
        Vec3 dir=d.end.subtract(d.start).normalize();
        Vec3 u=dir.cross(Math.abs(dir.y)>.95?new Vec3(1,0,0):new Vec3(0,1,0)).normalize(),v=dir.cross(u);
        double r=d.pellet?.073:.195;
        if(age>=d.flight){
            if(!d.contact||pass!=SPRAY)return;
            double t=age-d.flight,fade=1-t/7;
            Vec3 center=d.end.subtract(dir.scale(.055));
            int n=(d.pellet?3:7)+q*(d.pellet?1:3);
            for(int i=0;i<n;i++){
                double angle=i*2.39996+d.launch%17+d.end.x, speed=r*(.37+.6*Math.abs(Math.cos(i*8.3)));
                Vec3 p=center.add(u.scale(Math.cos(angle)*speed*t)).add(v.scale(Math.sin(angle)*speed*t))
                    .subtract(dir.scale(t*speed*.62)).add(0,t*.055-.017*t*t,0);
                sprite(p,r*(.9+.5*fade),(i+(int)(2*t))%16,(int)(255*fade));
            }
            return;
        }
        double f=age/d.flight;
        Vec3 head=d.start.lerp(d.end,f);
        if(pass==CORE){sprite(head,r*.91,-1,255);return;}
        if(pass==SPRAY){
            for(int i=1;i<=3+2*q;i++){
                double back=i*r*.86;
                if(back>head.distanceTo(d.start))break;
                Vec3 p=head.subtract(dir.scale(back)).add(u.scale(r*.33*Math.sin(age*2-i)));
                sprite(p,r*(1.45-.14*i),(i+(int)(age*2))%16,230-i*24);
            }
            return;
        }
        // Closed rings perpendicular to flight. The rear stretches into a liquid tail.
        int sides=6+q*3,rows=4+q;
        Vec3[] prev=new Vec3[sides+1],cur=new Vec3[sides+1];
        for(int j=0;j<=rows;j++){
            float y=(float)j/rows;
            double z=Math.cos(Math.PI*y),width=r*Math.sin(Math.PI*y)*(1+.19*z);
            Vec3 center=head.add(dir.scale(r*z*(z<0?2.2:1.12))).add(u.scale(.12*r*Math.sin(age*1.3+y*4)));
            for(int i=0;i<=sides;i++){
                double a=2*Math.PI*i/sides,b=width*(1+.13*Math.sin(a*3+age*1.7+y*5));
                cur[i]=center.add(u.scale(Math.cos(a)*b)).add(v.scale(Math.sin(a)*b));
                if(j==0||i==0)continue;
                float x=(float)i/sides,x0=(float)(i-1)/sides,y0=(float)(j-1)/rows;
                vertex(prev[i-1],x0,y0,195);vertex(cur[i-1],x0,y,195);
                vertex(cur[i],x,y,195);vertex(prev[i],x,y0,195);
            }
            Vec3[] swap=prev;prev=cur;cur=swap;
        }
    }
}
