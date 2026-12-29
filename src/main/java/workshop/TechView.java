package workshop;

import java.util.ArrayDeque;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3f;
import org.joml.Matrix4f;
import net.neoforged.neoforge.client.event.RenderHandEvent;

/** World-space cosmetics only. Tech rays carry a contact bit instead of a block ID.
 * For Phoenix a second message with the launch tick and tracer bit stops the flight. */
final class TechView {
    private record Pulse(Tech.Rifle type,int owner,long launch,long born,Vec3 from,Vec3 to,double life,int code,boolean hit){}
    private static final ArrayDeque<Pulse> pulses=new ArrayDeque<>();
    private static ClientLevel world;
    private static final java.util.IdentityHashMap<Pulse,Vec3> frozen=new java.util.IdentityHashMap<>();
    private record Anchor(int kit,long tick,boolean first,Matrix4f matrix,Matrix4f projection,Matrix4f view){}
    private static final WeakHashMap<Motion.Frame,Anchor> anchors=new WeakHashMap<>();
    private static Matrix4f worldView=new Matrix4f(),worldProjection=new Matrix4f();
    private static Vec3 worldCamera=Vec3.ZERO;
    private static final RenderType BEAM=texture("laser3"),START=texture("laser3_start");
    private static RenderType texture(String key){
        return RenderType.entityTranslucentEmissive(ResourceLocation.fromNamespaceAndPath(Workshop.ID,"textures/fx/"+key+".png"));
    }
    static void capture(Kit k,Motion.Frame frame,PoseStack ps,boolean first){
        var mc=Minecraft.getInstance();
        if(mc.level==null)return;
        anchors.put(frame,new Anchor(k.code(),mc.level.getGameTime(),first,
            new Matrix4f(ps.last().pose()),new Matrix4f(RenderSystem.getProjectionMatrix()),new Matrix4f(RenderSystem.getModelViewMatrix())));
    }
    static Vec3 muzzle(int owner,int code,Vec3 from,Vec3 to){
        return muzzle(owner,code,from,to,0);
    }
    static Vec3 muzzle(int owner,int code,Vec3 from,Vec3 to,long shot){
        var mc=Minecraft.getInstance();
        Vec3 delta=to.subtract(from),dir=delta.normalize();
        Kit k=Arsenal.read(code);
        if(k!=null&&mc.level!=null&&mc.level.getEntity(owner) instanceof Player p){
            var state=Motion.states.get(p);
            Anchor a=state==null?null:anchors.get(state.frame);
            boolean fp=p==mc.player&&mc.options.getCameraType().isFirstPerson();
            if(a!=null&&a.kit==code&&a.first==fp&&Math.abs(mc.level.getGameTime()-a.tick)<=2){
                Vector3f v=a.matrix.transformPosition(TechMuzzle.point(k,shot));
                if(fp)v=TechMuzzle.between(v,a.view,a.projection,worldView,worldProjection);
                Vec3 point=worldCamera.add(v.x,v.y,v.z);
                if(point.distanceToSqr(from)<9)return point;
            }
        }
        return from.add(dir.scale(Math.min(.65,delta.length()*.3))).add(0,-.16,0);
    }
    private static boolean ownHand(Pulse p){
        var mc=Minecraft.getInstance();
        return mc.player!=null&&!mc.options.hideGui&&mc.options.getCameraType().isFirstPerson()&&mc.player.getId()==p.owner
            &&mc.player.getMainHandItem().getItem() instanceof EnergyRifle
            &&Kit.from(mc.player.getMainHandItem()).code()==p.code
            &&TechMuzzle.aligned(p.from,p.to,mc.player.getLookAngle());
    }
    /** Draw the local beam in the same hand pass and projection as the gun, after its exact
     * current muzzle matrix is captured. The endpoint is projected from the world pass. */
    static void hand(RenderHandEvent e,Motion.State state){
        if(world==null||state.k==null||!state.k.laser()||pulses.isEmpty())return;
        Anchor a=anchors.get(state.frame);if(a==null||!a.first)return;
        double now=world.getGameTime()+e.getPartialTick();
        var buffers=e.getMultiBufferSource();
        var identity=new PoseStack().last();
        var draw=new TechView(null,identity,Vec3.ZERO);
        for(int pass=0;pass<2;pass++){
            VertexConsumer vertices=null;
            for(Pulse p:pulses){
                if(!ownHand(p)||p.type.kind!=Tech.Kind.LASER||now<p.born||now-p.born>=p.life)continue;
                Vector3f start=a.matrix.transformPosition(TechMuzzle.point(state.k,p.launch));
                if(!frozen.containsKey(p)){
                    Vector3f ws=TechMuzzle.between(start,a.view,a.projection,worldView,worldProjection);
                    if(ws.isFinite())frozen.put(p,worldCamera.add(ws.x,ws.y,ws.z));
                }
                Vec3 relative=p.to.subtract(worldCamera);
                Vector3f endpoint=new Vector3f((float)relative.x,(float)relative.y,(float)relative.z);
                if(worldView.transformPosition(new Vector3f(endpoint)).z>=-.05f)continue;
                // Both vertices are relative to the camera, as expected by the CURRENT global model-view.
                Vector3f end=TechMuzzle.between(endpoint,worldView,worldProjection,a.view,a.projection);
                if(!end.isFinite())continue;
                if(vertices==null)vertices=buffers.getBuffer(pass==0?START:BEAM);
                draw.beamBetween(vertices,pass==0,p,(now-p.born)/p.life,
                    new Vec3(start.x,start.y,start.z),new Vec3(end.x,end.y,end.z));
            }
        }
    }
    static void init(){
        PlasmaView.init();
        NeoForge.EVENT_BUS.addListener(TechView::render);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e)->{world=null;pulses.clear();anchors.clear();frozen.clear();});
    }
    static void accept(ClientLevel level,ShotFx s,Tech.Rifle type){
        if(level!=world){world=level;pulses.clear();frozen.clear();}
        if(type==Tech.Rifle.PHOENIX||type==Tech.Rifle.SCATTER){PlasmaView.accept(level,s,type);return;}
        add(level,s,type,s.first());
        if(s.second()!=null)add(level,s,type,s.second());
    }
    static void add(ClientLevel level,ShotFx s,Tech.Rifle type,ShotFx.Ray ray){
        Vec3 end=ray.end(),delta=end.subtract(s.start());
        double length=delta.length();
        if(!Double.isFinite(length)||length>256)return;
        int q=ShotView.quality;
        if(length>.04){
            while(pulses.size()>=16+16*q)frozen.remove(pulses.removeFirst());
            double life=switch(type){
                case PHOENIX -> length/2+.5;
                case RESONANCE -> 8;
                case EMP -> 5;
                case SCATTER -> 3;
                case RAIL -> 3.5;
                case SUPPORT -> 1.15;
                case SPECTRUM -> 1.5;
                default -> 2.4;
            };
            pulses.add(new Pulse(type,s.shooter(),s.shot(),level.getGameTime(),s.start(),end,life,s.kit(),ray.state()!=0));
        }
        if(ray.state()==0||type==Tech.Rifle.RESONANCE)return;
        if(type.kind==Tech.Kind.LASER)return; // Textured contact, no vanilla particle sprites.
        Vec3 at=end.subtract(delta.normalize().scale(.065));
        var rnd=level.random;
        int count=(type==Tech.Rifle.SCATTER?1:type==Tech.Rifle.RAIL?5:3)*(1+q);
        for(int i=0;i<count&&ShotView.left>0;i++){
            ParticleOptions kind=switch(type){

                case EMP -> ParticleTypes.ELECTRIC_SPARK;
                case RAIL -> i%3==0?ParticleTypes.SMOKE:Fx.SPARK.get();
                default -> i%2==0?ParticleTypes.ELECTRIC_SPARK:Fx.SPARK.get();
            };
            double x=rnd.nextGaussian()*.095,y=.025+rnd.nextDouble()*.13,z=rnd.nextGaussian()*.095;
            ShotView.emit(level,kind,at.add(x*.45,y*.35,z*.45),x,y,z);
        }
    }
    static void render(RenderLevelStageEvent e){
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_ENTITIES)return;
        worldProjection.set(e.getProjectionMatrix());
        worldView.set(e.getModelViewMatrix());
        worldCamera=e.getCamera().getPosition();
        if(pulses.isEmpty())return;
        var mc=Minecraft.getInstance();
        if(mc.level!=world||world==null){pulses.clear();frozen.clear();world=null;return;}
        double now=world.getGameTime()+e.getPartialTick().getGameTimeDeltaPartialTick(false);
        pulses.removeIf(p->{boolean expired=now-p.born>=p.life||now<p.born;if(expired)frozen.remove(p);return expired;});
        if(pulses.isEmpty())return;
        var buffers=mc.renderBuffers().bufferSource();
        var type=RenderType.debugQuads();
        var draw=new TechView(buffers.getBuffer(type),e.getPoseStack().last(),e.getCamera().getPosition());
        for(var p:pulses)draw.paint(p,now-p.born);
        buffers.endBatch(type);
        for(int pass=0;pass<2;pass++){
            RenderType material=pass==0?START:BEAM;
            VertexConsumer vertices=null;
            for(var p:pulses)if(p.type.kind==Tech.Kind.LASER&&!ownHand(p)){
                if(vertices==null)vertices=buffers.getBuffer(material);
                draw.beam(vertices,pass==0,p,(now-p.born)/p.life);
            }
            if(vertices!=null)buffers.endBatch(material);
        }
    }

    private final VertexConsumer out;
    private final PoseStack.Pose pose;
    private final Vec3 eye;
    private TechView(VertexConsumer out,PoseStack.Pose pose,Vec3 eye){this.out=out;this.pose=pose;this.eye=eye;}
    private void vertex(Vec3 v,int color){
        out.addVertex(pose,(float)(v.x-eye.x),(float)(v.y-eye.y),(float)(v.z-eye.z)).setColor(color);
    }
    private void strip(Vec3 a,Vec3 b,double width,int rgb,double opacity){
        Vec3 dir=b.subtract(a);
        Vec3 side=eye.subtract(a).cross(dir).normalize();
        if(side.lengthSqr()<.01)side=axis(dir.normalize());
        side=side.scale(width);
        int color=rgb|((int)Math.clamp(opacity*255,0,255)<<24);
        vertex(a.subtract(side),color);vertex(b.subtract(side),color);
        vertex(b.add(side),color);vertex(a.add(side),color);
    }
    private static Vec3 axis(Vec3 d){
        return d.cross(Math.abs(d.y)>.95?new Vec3(1,0,0):new Vec3(0,1,0)).normalize();
    }
    // Techguns RenderLaserProjectile: crossed, scrolling strips, separate start cap and pulsed envelope.
    private static Vec3 shotStart(Pulse p){
        if(p.type.kind!=Tech.Kind.LASER)return muzzle(p.owner,p.code,p.from,p.to,p.launch);
        return frozen.computeIfAbsent(p,q->muzzle(q.owner,q.code,q.from,q.to,q.launch));
    }
    private void beam(VertexConsumer vertices,boolean startPass,Pulse p,double t){
        beamBetween(vertices,startPass,p,t,shotStart(p),p.to);
    }
    private void beamBetween(VertexConsumer vertices,boolean startPass,Pulse p,double t,Vec3 a,Vec3 end){
        Vec3 d=end.subtract(a).normalize();
        Vec3 u=axis(d),v=d.cross(u);
        double len=end.distanceTo(a),cap=Math.min(.36,len*.45);
        double power=.45*(1-t)+.55*Math.sin(Math.sqrt(t)*Math.PI);
        double width=(p.type==Tech.Rifle.SUPPORT?.065:.085)*(.58+.48*power);
        Vec3 b=a.add(d.scale(cap));
        for(int i=0;i<2;i++){
            double angle=.7854+i*Math.PI/2+t*Math.PI;
            Vec3 side=u.scale(Math.cos(angle)*width).add(v.scale(Math.sin(angle)*width));
            if(startPass)textured(vertices,a,b,side,0,1,power);
            else textured(vertices,b,end,side,(float)t,(float)(t+len*.67),power);
        }
        if(startPass&&p.hit){
            Vec3 center=end.subtract(d.scale(.045));
            Vec3 normal=eye.subtract(center).normalize(),x=axis(normal),y=normal.cross(x);
            double r=.055+.095*(1-t);
            for(int j=0;j<2+ShotView.quality;j++){
                double angle=j*2.39996+p.launch%17;
                Vec3 along=x.scale(Math.cos(angle)).add(y.scale(Math.sin(angle)));
                textured(vertices,center.add(along.scale(r)),center,normal.cross(along).scale(.04),0,1,power);
            }
        }
    }
    private void textured(VertexConsumer buf,Vec3 a,Vec3 b,Vec3 side,float start,float end,double power){
        int alpha=(int)Math.clamp(power*345,0,255);
        tex(buf,a.subtract(side),start,0,alpha);tex(buf,b.subtract(side),end,0,alpha);
        tex(buf,b.add(side),end,1,alpha);tex(buf,a.add(side),start,1,alpha);
    }
    private void tex(VertexConsumer buf,Vec3 p,float u,float v,int alpha){
        buf.addVertex(pose,(float)(p.x-eye.x),(float)(p.y-eye.y),(float)(p.z-eye.z))
            .setColor(255,146,138,alpha).setUv(u,v).setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(LightTexture.FULL_BRIGHT).setNormal(pose,0,0,1);
    }
    private void paint(Pulse p,double age){
        int q=ShotView.quality;
        double t=age/p.life,fade=1-t;
        Vec3 d=p.to.subtract(p.from).normalize(),u=axis(d),v=d.cross(u);
        double len=p.to.distanceTo(p.from);
        if(p.type.kind==Tech.Kind.LASER&&ownHand(p))return;
        Vec3 a=shotStart(p);
        switch(p.type){
            case PHOENIX,SCATTER -> { return; } // handled by PlasmaView
            case SPECTRUM,SUPPORT -> {
                strip(a,p.to,.024,0xff0010,.7*fade);
                strip(a,p.to,.006,0xffad9b,fade);
            }
            case RAIL -> {
                Vec3 tail=a.lerp(p.to,t*t);
                if(q>0)strip(tail,p.to,.062,0xff8b34,.26*fade);
                strip(tail,p.to,.028,0xff8b34,.9*fade);
                strip(tail,p.to,.007,0xfff6bc,fade);
            }
            case EMP -> {
                int n=8+q*6;
                Vec3 prev=a;
                for(int i=1;i<=n;i++){
                    double seed=p.launch%997+i*9.71+Math.floor(age)*4;
                    Vec3 b=a.lerp(p.to,i/(double)n);
                    if(i<n)b=b.add(u.scale(.19*Math.sin(seed))).add(v.scale(.15*Math.cos(seed*2.13)));
                    strip(prev,b,.045,0x8851ff,.55*fade);
                    strip(prev,b,.015,0xe6faff,fade);
                    if(q>0&&i%3==0&&i<n)strip(b,b.add(v.scale(.39*Math.cos(seed))).add(d.scale(.27)),.011,0x86caff,fade);
                    prev=b;
                }
            }
            case RESONANCE -> {
                int n=12+q*8;
                for(int j=0;j<=q;j++){
                    double f=t-j*.15;if(f<=0)break;
                    Vec3 center=a.lerp(p.to,f);
                    double radius=.1+len*f*.36;
                    Vec3 prev=center.add(u.scale(radius));
                    for(int i=1;i<=n;i++){
                        double angle=i*2*Math.PI/n;
                        Vec3 b=center.add(u.scale(radius*Math.cos(angle))).add(v.scale(radius*Math.sin(angle)));
                        strip(prev,b,.036+.085*f,0x82eaff,fade*.66);
                        prev=b;
                    }
                }
            }
        }
    }
}
