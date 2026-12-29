package workshop;

import java.util.*;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3f;

/** Two-pass body material and deterministic, bounded Techguns sprite systems. */
@SuppressWarnings("resource")
public final class DeathView {
    private record Key(int id,UUID uuid){}
    private static final class Active {
        final DeathFx event;final long born;final List<Dust> dust;final LivingEntity target;
        boolean sawDeath,revived;
        Active(DeathFx event,long born,List<Dust> dust,LivingEntity target){
            this.event=event;this.born=born;this.dust=dust;this.target=target;
        }
    }
    private record Dust(int type,int frame,double delay,double life,Vec3 start,Vec3 speed,double size,double angle,double turn){}
    private static final Map<Key,Active> effects=new LinkedHashMap<>();
    private static final Map<Key,Long> seen=new LinkedHashMap<>();
    private static ClientLevel level;
    private static final ResourceLocation LASER=texture("laserdeath"),PLASMA=texture("bio");
    private static final RenderType[] MATERIALS={
        RenderType.entityTranslucentEmissive(texture("flamethrower")),
        RenderType.entityTranslucent(texture("largesmoke")),
        RenderType.entityTranslucentEmissive(texture("splat"))};
    private static ResourceLocation texture(String name){
        return ResourceLocation.fromNamespaceAndPath(Workshop.ID,"textures/techguns/fx/"+name+".png");
    }
    static void init(){
        NeoForge.EVENT_BUS.addListener(DeathView::render);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e)->{effects.clear();seen.clear();level=null;});
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e)->{
            if(level!=Minecraft.getInstance().level){effects.clear();seen.clear();level=Minecraft.getInstance().level;}
            if(level==null)return;
            // Retain a dead player's suppression until respawn (but release ordinary removed bodies).
            effects.entrySet().removeIf(entry->{
                Active a=entry.getValue();long age=level.getGameTime()-a.born;
                if(age<0)return true;
                if(a.target!=null){
                    if(a.target.isDeadOrDying())a.sawDeath=true;
                    else if(a.sawDeath)a.revived=true;
                }
                if(age<=DeathTimeline.FX_TICKS)return false;
                var entity=level.getEntity(a.event.entity());
                return a.revived||entity!=a.target||a.target==null||!a.target.isDeadOrDying();
            });
        });
    }
    private static long lastAsh=-20;
    private static final ResourceLocation WHITE=ResourceLocation.fromNamespaceAndPath(Workshop.ID,"textures/techguns/fx/sun_white.png");
    static void receive(DeathFx p){
        var world=Minecraft.getInstance().level;
        if(world==null||!p.sane()||!world.dimension().location().equals(p.dimension()))return;
        if(level!=world){effects.clear();seen.clear();level=world;}
        Key key=new Key(p.entity(),p.uuid());
        Long last=seen.get(key);
        if(last!=null&&last>=p.tick())return;
        while(seen.size()>=512)seen.remove(seen.keySet().iterator().next());
        seen.put(key,p.tick());
        long elapsed=Math.clamp(world.getGameTime()-p.tick(),0,8);
        while(effects.size()>=128)effects.remove(effects.keySet().iterator().next());
        var entity=world.getEntity(p.entity());
        LivingEntity target=entity instanceof LivingEntity l&&l.getUUID().equals(p.uuid())?l:null;
        effects.put(key,new Active(p,world.getGameTime()-elapsed,particles(p,ShotView.quality),target));
        if(p.nuclear()){
            if(p.tick()>=lastAsh&&p.tick()-lastAsh<6)return;
            lastAsh=p.tick();
        }
        world.playLocalSound(p.origin().x,p.origin().y+p.height()*.5,p.origin().z,
            Fx.sound(p.nuclear()?"sun_ash":p.plasma()?"tg_death_plasma":"tg_death_laser"),SoundSource.PLAYERS,1f,1f,false);
    }
    private static Active find(LivingEntity entity){
        if(effects.isEmpty()||level==null||entity.level()!=level||!entity.isDeadOrDying())return null;
        Active effect=effects.get(new Key(entity.getId(),entity.getUUID()));
        return effect!=null&&effect.target==entity&&!effect.revived?effect:null;
    }
    public static boolean active(LivingEntity entity){return find(entity)!=null;}
    /** Called exactly at vanilla's posed model draw; no extra renderer recursion, no entity mutation. */
    public static boolean body(LivingEntity entity,EntityModel<?> model,ResourceLocation skin,PoseStack pose,
                               MultiBufferSource buffers,int light,float partial){
        Active a=find(entity);if(a==null)return false;
        a.sawDeath=true;
        double t=level.getGameTime()-a.born+partial;
        // If normal entity data arrived slightly ahead of the packet, never extend beyond corpse lifetime.
        t=Math.max(t,entity.deathTime);
        if(t>=DeathTimeline.BODY_TICKS)return true;
        if(a.event.nuclear()){
            if(t>=11)return true;
            int alpha=(int)(255*Math.clamp((11-t)/6,0,1));
            int tint=t<3?0xfff8dc:t<5?0xff8822:0x1e1718;
            model.renderToBuffer(pose,buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE)),
                LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY,(alpha<<24)|tint);
            return true;
        }
        boolean plasma=a.event.plasma();
        model.renderToBuffer(pose,buffers.getBuffer(RenderType.entityTranslucent(skin)),light,OverlayTexture.NO_OVERLAY,DeathTimeline.body(plasma,t));
        pose.pushPose();
        float scale=DeathTimeline.expansion(plasma,t);
        pose.scale(scale,scale,scale);
        model.renderToBuffer(pose,buffers.getBuffer(RenderType.entityTranslucentEmissive(plasma?PLASMA:LASER)),
            LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY,DeathTimeline.overlay(plasma,t));
        pose.popPose();
        return true;
    }
    private static List<Dust> particles(DeathFx p,int quality){
        Random r=new Random(p.uuid().getMostSignificantBits()^p.uuid().getLeastSignificantBits()^p.tick());
        List<Dust> result=new ArrayList<>();
        float w=Math.clamp(p.width(),.25f,5f),h=Math.clamp(p.height(),.35f,6f);
        double s=Math.clamp((w+h)/2,.45,2.6);
        // Original systems: laser fire (4x4) and ash (2x2), BIO (3x3, six frames).
        for(int type=p.plasma()?2:0;type<=(p.plasma()?2:1);type++){
            int count=(type==0?7:type==1?12:9)+quality*(type==0?4:6);
            for(int i=0;i<count;i++){
                double theta=r.nextDouble()*Math.PI*2,rad=w*(.12+.4*r.nextDouble());
                Vec3 start=p.origin().add(Math.cos(theta)*rad,h*(.12+.78*r.nextDouble()),Math.sin(theta)*rad);
                double vel=(type==1?.017:type==0?.075:.045)*s*(.5+r.nextDouble());
                Vec3 speed=new Vec3(Math.cos(theta)*vel,(type==0?.045:type==1?-.014:.035)*s*(.6+r.nextDouble()),Math.sin(theta)*vel);
                if(p.nuclear())speed=new Vec3(.125*Math.cos(theta),.085*r.nextDouble(),.125*Math.sin(theta)).scale(s);
                double delay=type==0?r.nextDouble()*4:type==1?3+r.nextDouble()*10:r.nextDouble()*7;
                double life=(type==0?16:type==1?29:24)+r.nextDouble()*8;
                double size=(type==0?.23:type==1?.21:.30)*s*(.65+r.nextDouble()*.65);
                result.add(new Dust(type,r.nextInt(type==1?4:3),delay,life,start,speed,size,r.nextDouble()*Math.PI*2,(r.nextDouble()-.5)*.13));
            }
        }
        return result;
    }
    private static void render(RenderLevelStageEvent e){
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_ENTITIES||effects.isEmpty()||level!=Minecraft.getInstance().level||level==null)return;
        double now=level.getGameTime()+e.getPartialTick().getGameTimeDeltaPartialTick(false);
        var camera=e.getCamera();var eye=camera.getPosition();
        var x=new Vector3f(1,0,0).rotate(camera.rotation());var y=new Vector3f(0,1,0).rotate(camera.rotation());
        Vec3 right=new Vec3(x.x,x.y,x.z),up=new Vec3(y.x,y.y,y.z);
        var pose=e.getPoseStack().last();var buffers=Minecraft.getInstance().renderBuffers().bufferSource();
        int budget=384+ShotView.quality*384;
        for(int type=0;type<3;type++){
            var out=buffers.getBuffer(MATERIALS[type]);int left=budget/3;
            for(Active a:effects.values()){
                double age=now-a.born;
                if(age<0||age>DeathTimeline.FX_TICKS||eye.distanceToSqr(a.event.origin())>80*80)continue;
                for(Dust d:a.dust){
                    if(d.type!=type||left<=0)continue;
                    double t=age-d.delay,fade=DeathTimeline.fade(t,d.life);
                    if(fade<=0)continue;
                    left--;
                    double travel=(1-Math.pow(.94,t))/.06;
                    Vec3 pos=d.start.add(d.speed.scale(travel)).add(0,(type==0?.001:type==1?-.00045:-.0016)*t*t,0);
                    if(type!=0&&pos.y<a.event.origin().y+.06)pos=new Vec3(pos.x,a.event.origin().y+.06,pos.z);
                    int cols=type==0?4:type==1?2:3;
                    int tile=type==1?d.frame:type==0?Math.min(15,(int)(t/d.life*16)):Math.min(5,(int)(t/d.life*6));
                    float u=(float)(tile%cols)/cols,v=(float)(tile/cols)/cols,step=1f/cols;
                    double radius=d.size*(.7+.55*t/d.life),rot=d.angle+d.turn*t;
                    Vec3 rr=right.scale(Math.cos(rot)*radius).add(up.scale(Math.sin(rot)*radius));
                    Vec3 uu=up.scale(Math.cos(rot)*radius).subtract(right.scale(Math.sin(rot)*radius));
                    int color=type==0?DeathTimeline.color(1,.9f,.7f,(float)fade):
                        type==1?DeathTimeline.color(.65f,.61f,.57f,(float)fade*.8f):DeathTimeline.color(.2f,1,.15f,(float)fade);
                    vertex(out,pose,pos.subtract(rr).subtract(uu).subtract(eye),u,v+step,color,type);
                    vertex(out,pose,pos.add(rr).subtract(uu).subtract(eye),u+step,v+step,color,type);
                    vertex(out,pose,pos.add(rr).add(uu).subtract(eye),u+step,v,color,type);
                    vertex(out,pose,pos.subtract(rr).add(uu).subtract(eye),u,v,color,type);
                }
            }
            buffers.endBatch(MATERIALS[type]);
        }
    }
    private static void vertex(VertexConsumer out,PoseStack.Pose pose,Vec3 p,float u,float v,int color,int type){
        out.addVertex(pose.pose(),(float)p.x,(float)p.y,(float)p.z).setColor(color).setUv(u,v)
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(type==1?LightTexture.pack(7,7):LightTexture.FULL_BRIGHT).setNormal(pose,0,0,1);
    }
}
