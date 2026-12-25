package workshop;
import java.util.Locale;
import net.minecraft.client.*;
import net.minecraft.client.renderer.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.bus.api.IEventBus;
import com.mojang.blaze3d.vertex.*;
final class HitView {
    static final KeyMapping KEY=new KeyMapping("WA • Хитбоксы",297,"key.categories.gameplay");
    static final int[] colors={0xff405c,0xfdb731,0x48ea82,0x4cbcff,0x925fff,0x14d6cb,0xff72cf,0xbbeb42};
    static boolean active;
    static HitDebug last;
    static long until;
    static void init(IEventBus bus){
        bus.addListener((RegisterKeyMappingsEvent e)->e.register(KEY));
        var events=NeoForge.EVENT_BUS;
        events.addListener((ClientPlayerNetworkEvent.LoggingOut e)->{active=false;last=null;});
        events.addListener((ClientTickEvent.Post e)->{while(KEY.consumeClick())if(Minecraft.getInstance().player!=null)PacketDistributor.sendToServer(new Order(10,BlockPos.ZERO,0,0));});
        events.addListener(HitView::render);
        events.addListener((RenderGuiEvent.Post e)->{
            if(!active)return;
            var m=Minecraft.getInstance();if(m.level==null||m.options.hideGui)return;
            var g=e.getGuiGraphics();g.drawString(m.font,"F8  /  WA   "+(last==null?"Зоны попаданий":last.zones()),7,7,0xffffc35c);
            if(last!=null)g.drawString(m.font,String.format(Locale.ROOT,"Вход %.2f   Броня %.2f   Итог %.2f",last.raw(),last.absorbed(),last.result()),7,19,0xffeeffff);
        });
    }
    static void accept(HitDebug s){
        if(s.target()<0){active=s.mask()!=0;last=null;}
        else if(active){last=s;until=System.nanoTime()+2000000000L;}
    }
    static void render(RenderLevelStageEvent e){
        if(!active||e.getStage()!=RenderLevelStageEvent.Stage.AFTER_ENTITIES)return;
        var mc=Minecraft.getInstance();if(mc.level==null||mc.player==null)return;
        var ps=e.getPoseStack();var camera=e.getCamera().getPosition();
        ps.pushPose();ps.translate(-camera.x,-camera.y,-camera.z);
        var buffers=mc.renderBuffers().bufferSource();var out=buffers.getBuffer(RenderType.lines());
        boolean flash=last!=null&&System.nanoTime()<until;
        for(var p:mc.level.players()){
            if(p.isSpectator()||p.isInvisibleTo(mc.player)||p.distanceToSqr(mc.player)>4096||p==mc.player&&mc.options.getCameraType().isFirstPerson())continue;
            Body body=Body.of(p);
            for(int i=0;i<8;i++){
                boolean lit=flash&&last.target()==p.getId()&&(last.mask()&(1<<i))!=0;
                int rgb=lit?0xffffff:colors[i];var b=body.boxes[i];
                Vec3[] corners=new Vec3[8];
                for(int j=0;j<8;j++)corners[j]=b.corner(j);
                for(int j=0;j<8;j++)for(int bit=1;bit<=4;bit*=2)if((j&bit)==0){
                    Vec3 a=corners[j],v=corners[j|bit],dir=v.subtract(a).normalize();
                    vertex(out,ps.last(),a,dir,rgb);vertex(out,ps.last(),v,dir,rgb);
                }
            }
        }
        if(flash){
            Vec3[] corners=last.corners();
            for(int j=0;j<8;j++)for(int bit=1;bit<=4;bit*=2)if((j&bit)==0){
                Vec3 a=corners[j],v=corners[j|bit],dir=v.subtract(a).normalize();
                vertex(out,ps.last(),a,dir,0xffdb64);vertex(out,ps.last(),v,dir,0xffdb64);
            }
            LevelRenderer.renderLineBox(ps,out,new AABB(last.point(),last.point()).inflate(.045),1,1,1,1);
        }
        buffers.endBatch(RenderType.lines());ps.popPose();
    }
    static void vertex(VertexConsumer v,PoseStack.Pose ps,Vec3 p,Vec3 dir,int color){
        v.addVertex(ps,(float)p.x,(float)p.y,(float)p.z).setColor(0xff000000|color).setNormal(ps,(float)dir.x,(float)dir.y,(float)dir.z);
    }
}
