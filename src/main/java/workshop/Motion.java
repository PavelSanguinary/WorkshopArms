package workshop;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import org.joml.Vector3f;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import static workshop.Dynamics.*;

public final class Motion {
    static final WeakHashMap<Player,State> states=new WeakHashMap<>();
    static boolean using(Player p){return p.isUsingItem()&&p.getUsedItemHand()==InteractionHand.MAIN_HAND;}
    static final class State {
        Style style; boolean heavy; int variant=-1; Rig rig; Kit k; Blade b; Dynamics physics;
        Object data,item;
        String[] layers;
        float previous,aim,oldKick,kick,priorAngle,oldCharge,charge;
        float run,prevRun;
        long latest,reloadStart;
        int wound,release=-100,remoteLoad,total;
        final Frame frame=new Frame();
        final Mount mount=new Mount();
        boolean ready,tracked;
        float lastYaw,lastPitch;
        void refresh(ItemStack st){
            var raw=st.get(DataComponents.CUSTOM_DATA);
            if(data==raw&&item==st.getItem())return;
            data=raw;item=st.getItem();
            Kit gun=item instanceof Gun?Kit.from(st):null;
            Blade blade=gun==null?Blade.read(st):null;
            if(rig!=null&&java.util.Objects.equals(k,gun)&&java.util.Objects.equals(b,blade))return;
            k=gun;b=blade;
            rig=k!=null?Rig.gun(k):Rig.blade(b);
            layers=k!=null?Client.layers(k):null;
            physics=k==null?null:new Dynamics(rig);style=b==null?null:Style.of(b,rig);
            ready=tracked=false;release=-100;wound=remoteLoad=0;
            aim=previous=kick=oldKick=priorAngle=charge=oldCharge=0;
        }
    }
    static State state(Player p){
        State s=states.computeIfAbsent(p,key->new State());
        s.refresh(p.getMainHandItem());return s;
    }
    static boolean supported(Player p){Object i=p.getMainHandItem().getItem();return i instanceof Gun||i instanceof Combat;}
    static void receive(Player p,Signal event){
        if(!supported(p))return;
        var s=state(p);
        if(event.serial()<=s.latest)return;
        s.latest=event.serial();
        if(event.event()==Signal.RELOAD){
            if(s.k==null||s.k.code()!=event.build()||event.duration()<=0)return;
            if(p instanceof net.minecraft.client.player.LocalPlayer){
                if(p.getInventory().selected!=event.variant())return;
                View.beginReload(p,event.build(),event.duration(),event.started());
                Client.delay=View.reload;
            }
            s.total=event.duration();s.reloadStart=event.started();
            s.remoteLoad=Feed.remaining(s.total,s.reloadStart,p.level().getGameTime());
            return;
        }
        if(s.b==null||s.b.snapshot()!=event.build())return;
        if(event.event()==Signal.CANCEL){s.release=-100;s.charge=s.oldCharge=0;return;}
        if(event.event()==Signal.HEAVY||event.event()==Signal.LIGHT){
            s.heavy=event.event()==Signal.HEAVY;s.variant=event.variant();
            s.release=p.tickCount-Math.clamp(p.level().getGameTime()-event.started(),0,s.style.duration(s.heavy));s.wound=0;s.charge=s.oldCharge=0;
        }
    }
    static void tick(Minecraft mc){
        if(mc.level==null){states.clear();return;}
        for(Player p:mc.level.players()){
            if(!supported(p)){states.remove(p);continue;}
            if(p.getMainHandItem().getItem() instanceof Combat){if(states.containsKey(p))state(p);continue;}
            State s=state(p);
            boolean own=mc.player==p;
            if(own){s.remoteLoad=View.reload;s.total=View.total;}
            else if(s.remoteLoad>0)s.remoteLoad=Feed.remaining(s.total,s.reloadStart,p.level().getGameTime());
            s.prevRun=s.run;s.run+=((p.isSprinting()?1:0)-s.run)*.36f;
            s.previous=s.aim;s.oldKick=s.kick;s.oldCharge=s.charge;
            boolean aiming=s.k!=null&&s.remoteLoad==0&&(own?mc.screen==null&&mc.options.keyUse.isDown():using(p));
            s.aim=Math.clamp(s.aim+(aiming?1:-1)*s.rig.aimRate(),0f,1f);
            if(own){View.aim=Moves.ease(s.aim);View.oldAim=Moves.ease(s.previous);}
            s.kick*=.48f+.21f*s.rig.load();
            if(own)s.kick=Math.max(s.kick,Client.recoil);
            else if(p.swinging&&p.swingTime<=1)s.kick=(s.k.tech()?s.k.techKick():s.k.kick())*.012f;
            float angle=0;
            float acceleration=clamp((s.priorAngle-angle)*1.55f,45);
            s.priorAngle=angle;
            // Mouse input can update both current and previous vanilla rotation in the same tick.
            float dy=s.tracked?Mth.wrapDegrees(p.getYRot()-s.lastYaw):0;
            float dx=s.tracked?p.getXRot()-s.lastPitch:0;
            s.lastYaw=p.getYRot();s.lastPitch=p.getXRot();s.tracked=true;
            s.physics.tick(s.rig,dy,dx,
                (float)p.getDeltaMovement().horizontalDistance()*5,
                clamp(-112-angle*.67f+p.getXRot()*.75f,125),acceleration);
        }
    }
    static final class Frame {
        float stockScale=1,magazineX,partial,a,load,transfer,drop,kick,raise,light,yaw,pitch,bob,sway,run;
        boolean two;
        float supportX(Rig r){return mix(r.frontX(),magazineX,transfer);}
        float supportY(Rig r){return mix(r.frontY(),3.86f,transfer)-drop;}
    }
    static Frame sample(State s,Player p,float t){
        Frame f=s.frame;f.partial=t;
        f.a=Moves.ease(mix(s.previous,s.aim,t));f.kick=mix(s.oldKick,s.kick,t);
        f.run=mix(s.prevRun,s.run,t)*(1-f.a);
        f.magazineX=s.k==null?8.55f:s.k.body()==5?-1.21f:s.k.body()==1?2.61f:8.55f;
        float u=s.remoteLoad>0&&s.total>0?Math.clamp(1-(s.remoteLoad-t)/s.total,0f,1f):0;
        f.transfer=Moves.ease(u/.24f)*(1-Moves.ease((u-.77f)/.23f));
        f.drop=(s.k!=null?s.k.drop():0)*Moves.ease((u-.24f)/.23f)*(1-Moves.ease((u-.52f)/.25f));
        f.load=(float)Math.sin(Math.PI*u);
        Dynamics d=s.physics;
        float step=mix(d.prevPhase,d.phase,t);
        float stride=d.stride.at(t)*(1-f.a*.92f);
        f.bob=(float)Math.sin(step*2)*stride*.012f+(float)Math.sin((p.tickCount+t)*.10f)*.0022f;
        f.sway=(float)Math.sin(step)*stride*.016f;
        f.yaw=d.horizontal.at(t)*(1-f.a*.94f);
        f.pitch=d.vertical.at(t)*(1-f.a*.94f);
        f.two=true;
        return f;
    }
    static boolean valid(Player p){return p.getMainHandItem().getItem() instanceof Gun&&!p.isSwimming()&&!p.isFallFlying()&&!p.isSleeping()&&!p.isSpectator();}
    // Model coordinates have +Y down, forward is -Z. Both arms target points in this same frame.
    public static void apply(HumanoidModel<?> m,LivingEntity living,float age){
        if(!(m instanceof net.minecraft.client.model.PlayerModel<?>)||!(living instanceof Player p)||!valid(p))return;
        State s=state(p);Rig r=s.rig;
        Frame f=sample(s,p,Math.clamp(age-p.tickCount,0f,1f));
        int sign=p.getMainArm()==HumanoidArm.RIGHT?1:-1;
        ModelPart main=sign==1?m.rightArm:m.leftArm,other=sign==1?m.leftArm:m.rightArm;
        float pitch=clamp(m.head.xRot,1.18f),yaw=clamp(m.head.yRot,.98f);
        Mount mount=s.mount;
        mount.firearm(s.k,r,sign,pitch+f.pitch*.009f,yaw+f.yaw*.009f,f.a,f.run,f.load,f.kick,
            f.bob,f.sway,f.transfer,f.drop,f.supportX(r),f.supportY(r),
            main.x-sign*.8f,main.y,main.z,other.x+sign*.8f,other.y,other.z);
        f.stockScale=mount.stockScale;
        other.x-=sign*.85f;other.z-=1.5f;
        point(main,mount.rear,sign);
        if(f.two)point(other,mount.front,-sign);
        s.ready=true;
    }
    private static void point(ModelPart arm,Vector3f hand,int side){
        float x=hand.x-arm.x+side*.8f,y=hand.y-arm.y,z=hand.z-arm.z;
        float len=Math.max(.001f,(float)Math.sqrt(x*x+y*y+z*z));
        arm.xRot=-(float)Math.acos(clamp(y/len,1));
        arm.yRot=(float)Math.atan2(-x,-z);
        arm.zRot=0;
        float shift=Math.clamp(len-8.45f,-1.75f,2.2f)/len;
        // The classic hand centre is one pixel lateral to its pivot (half for slim).
        // Rotate that lateral offset with yaw, so a cross-body hold stays on the grip.
        arm.x+=x*shift+side*.8f*((float)Math.cos(arm.yRot)-1);
        arm.y+=y*shift;
        arm.z+=z*shift-side*.8f*(float)Math.sin(arm.yRot);
    }
    public static boolean third(LivingEntity entity,ItemStack st,HumanoidArm arm,PoseStack ps,MultiBufferSource buffers,int light){
        if(!(entity instanceof Player p)||!valid(p))return false;
        State s=states.get(p);
        if(s==null||!s.ready||s.item!=p.getMainHandItem().getItem())return false;
        if(arm!=p.getMainArm())return s.frame.two;
        if(st.getItem()!=s.item)return false;
        ps.pushPose();
        var o=s.mount.origin; ps.translate(o.x/16,o.y/16,o.z/16);
        ps.mulPose(s.mount.rotation);float sz=s.mount.scale;ps.scale(sz,sz,sz);
        Client.assembled(s,st,ps,buffers,light,OverlayTexture.NO_OVERLAY,false);
        ps.popPose();return true;
    }
}
