package workshop;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import org.joml.Vector3f;
import org.joml.Matrix4f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.client.event.*;
import org.lwjgl.opengl.GL11;
import static workshop.Workshop.*;

final class View {
    static float aim,oldAim;
    static int reserve,remaining;
    static int reload,total,texture,side;
    private static int reloadSlot=-1,reloadBuild=-1;
    private static long reloadStart;
    private static net.minecraft.world.entity.player.Player reloadOwner;
    private static net.minecraft.world.level.Level reloadLevel;
    private static void clearReload(){
        reload=total=0;reloadSlot=reloadBuild=-1;reloadOwner=null;reloadLevel=null;
    }
    static void beginReload(net.minecraft.world.entity.player.Player p,int build,int duration,long started){
        reloadOwner=p;reloadLevel=p.level();
        reloadSlot=p.getInventory().selected;reloadBuild=build;
        reloadStart=started;total=duration;
        reload=Feed.remaining(total,reloadStart,p.level().getGameTime());
        if(reload==0)clearReload();
    }
    static boolean captured;
    static Item held;
    static boolean localZoom;
    static void fov(ViewportEvent.ComputeFov e){
        var mc=Minecraft.getInstance();
        if(!localZoom&&e.usedConfiguredFov()&&aim>0&&mc.options.getCameraType().isFirstPerson()&&mc.player!=null&&mc.player.getMainHandItem().getItem() instanceof Gun){
            float t=net.minecraft.util.Mth.lerp((float)e.getPartialTick(),oldAim,aim);
            double factor=1+(Motion.state(mc.player).k.zoom()-1)*t;
            e.setFOV(Math.toDegrees(2*Math.atan(Math.tan(Math.toRadians(e.getFOV()*.5))/factor)));
        }
    }
    static void update(Minecraft mc){
        Item item=mc.player==null?null:mc.player.getMainHandItem().getItem();
        if(!(item instanceof Gun)){aim=oldAim=0;}if(held!=item){oldAim=aim=0;held=item;captured=false;}
        if(item instanceof Gun gun){
            remaining=gun.rounds(mc.player.getMainHandItem());
            reserve=mc.player.getAbilities().instabuild?0:mc.player.getInventory().countItem(part(Ammo.key(gun.b,Ammo.type(mc.player.getMainHandItem()))));
        }
        if(reload>0){
            if(mc.player!=reloadOwner||mc.level!=reloadLevel){Client.delay=0;clearReload();return;}
            if(!(item instanceof Gun)||mc.player.getInventory().selected!=reloadSlot
                    ||Kit.from(mc.player.getMainHandItem()).code()!=reloadBuild){clearReload();return;}
            reload=Feed.remaining(total,reloadStart,mc.player.level().getGameTime());
            if(reload==0)clearReload();
        }
    }
    // Read the world before drawing hands. Only the central crop is copied on the GPU.
    static void capture(Minecraft mc,float radius){
        var target=mc.getMainRenderTarget();
        int n=Math.min(target.width,Math.round(target.height*radius/3f));
        if(n<2)return;
        RenderSystem.activeTexture(org.lwjgl.opengl.GL13.GL_TEXTURE0);
        if(texture==0)texture=GlStateManager._genTexture();
        GlStateManager._bindTexture(texture);
        if(side!=n){
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D,0,GL11.GL_RGBA8,n,n,0,GL11.GL_RGBA,GL11.GL_UNSIGNED_BYTE,0L);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_WRAP_S,org.lwjgl.opengl.GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_WRAP_T,org.lwjgl.opengl.GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MIN_FILTER,GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MAG_FILTER,GL11.GL_LINEAR);
            side=n;
        }
        GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D,0,0,0,(target.width-n)/2,(target.height-n)/2,n,n);
        GlStateManager._bindTexture(0);captured=true;
    }
    static void hand(RenderHandEvent e){
        var mc=Minecraft.getInstance();var p=mc.player;
        if(p!=null&&p.getMainHandItem().getItem() instanceof Special special){EquipmentView.draw(e,special);return;}
        if(p==null||!Motion.valid(p))return;
        var st=p.getMainHandItem();
        if(e.getHand()!=InteractionHand.MAIN_HAND){
            e.setCanceled(true);
            return;
        }
        e.setCanceled(true);
        Motion.State s=Motion.state(p);Rig r=s.rig;
        var f=Motion.sample(s,p,e.getPartialTick());
        var ps=e.getPoseStack();var buf=e.getMultiBufferSource();
        int side=p.getMainArm()==net.minecraft.world.entity.HumanoidArm.LEFT?-1:1;
        captured=false;
        var inverse=new Matrix4f(ps.last().pose()).invert();
        ps.pushPose();
        if(s.k!=null){
            float a=f.a;
            float lift=-(s.k.sightHeight()-8)*r.scale()/16;
            float eye=s.k.sight()==2?r.eyeRelief(s.k):.253f;
            float depth=eye+7.5f*r.scale()/16;
            if(localZoom&&s.k.sight()==2&&a>.97f)
                capture(mc,RenderSystem.getProjectionMatrix().m11()*2.03f*r.scale()/(16*eye));
            ps.translate(side*(.208f+f.sway)*(1-a)+f.yaw*.0015f,
                (-.251f+f.bob-.05f*f.run)*(1-a)+lift*a-.039f*f.load+f.kick*.16f,
                -.91f*(1-a)-depth*a+f.kick*.42f+.062f*f.load);
            ps.mulPose(Axis.ZP.rotationDegrees(side*(-1.8f*(1-a)-27*f.load-12*f.run)));
            ps.mulPose(Axis.YP.rotationDegrees(90+side*(11*(1-a)+9*f.run)-f.yaw*(1-a)));
            ps.mulPose(Axis.ZP.rotationDegrees((-1-r.tilt()+f.pitch-9*f.run)*(1-a)+f.kick*32+f.load*11));
        }
        float scale=r.scale();
        ps.scale(scale,scale,scale);
        if(captured)lens(ps.last().pose(),s.k.sightHeight());
        Client.assembled(s,st,ps,buf,e.getPackedLight(),OverlayTexture.NO_OVERLAY,true);
        var local=inverse.mul(ps.last().pose());
        ps.popPose();
        Vector3f main=local.transformPosition(new Vector3f((r.rearX()-8)/16,(r.rearY()-8)/16,0));
        Vector3f other=local.transformPosition(new Vector3f((f.supportX(r)-8)/16,(f.supportY(r)-8)/16,0));
            main.add(side*.027f,-.068f,.008f);
            other.add(-side*(.039f+.067f*f.transfer),-.073f,.009f);
        if(f.two)SkinArms.render(ps,buf,e.getPackedLight(),p,other,-side);
        SkinArms.render(ps,buf,e.getPackedLight(),p,main,side);
        TechView.hand(e,s);
    }
    // Optional GPU crop projected on the actual rear lens in model space, before the reticle.
    static void lens(Matrix4f matrix,float height){
        RenderSystem.enableDepthTest();RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1,1,1,1);RenderSystem.setShaderTexture(0,texture);
        var b=Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_FAN,DefaultVertexFormat.POSITION_TEX);
        float x=-7.5f/16,y=(height-8)/16;
        b.addVertex(matrix,x,y,0).setUv(.5f,.5f);
        for(int i=0;i<=8;i++){
            float u=(float)Math.cos((i+.5)*Math.PI/4),v=(float)Math.sin((i+.5)*Math.PI/4);
            b.addVertex(matrix,x,y+.138f*v,.138f*u).setUv(.5f+.499f*u,.5f+.499f*v);
        }
        BufferUploader.drawWithShader(b.buildOrThrow());RenderSystem.enableCull();
    }
    static void cross(RenderGuiLayerEvent.Pre e){
        var m=Minecraft.getInstance();
        if(aim>.9f&&m.player!=null&&m.player.getMainHandItem().getItem() instanceof Gun&&m.options.getCameraType().isFirstPerson()&&e.getName().equals(VanillaGuiLayers.CROSSHAIR))e.setCanceled(true);
    }
    static void hud(RenderGuiEvent.Post e){
        var m=Minecraft.getInstance();
        if(m.player==null||m.player.isSpectator()||m.options.hideGui||m.screen!=null)return;
        for(int i=7;i<80;i+=10)if(HealthNet.body[i]>0){e.getGuiGraphics().drawString(m.font,"Кровотечение • "+Client.HEALTH.getTranslatedKeyMessage().getString(),8,8,0xffff806b,true);break;}
        var st=m.player.getMainHandItem();
        if(st.getItem() instanceof EnergyRifle rifle){
            var g=e.getGuiGraphics();
            String label=rifle.charging(st,m.player.level().getGameTime())?"Перезарядка…":rifle.left(st)+" / "+Kit.from(st).cap();
            if(rifle.spec==Tech.Rifle.RAIL&&!rifle.charging(st,m.player.level().getGameTime())
                &&EnergyRifle.locked(st,m.player.level().getGameTime()))label="Разгон…";
            var ammo=part(TechAmmo.of(rifle.spec).id);
            String stock=ammo.getDescription().getString()+"  "+(m.player.getAbilities().instabuild?"∞":m.player.getInventory().countItem(ammo));
            g.drawString(m.font,stock,g.guiWidth()-m.font.width(stock)-12,g.guiHeight()-56,0xffd9e3ed,true);
            int col=rifle.spec.kind==Tech.Kind.LASER?0xff63efff:0xffffaa61;
            g.drawString(m.font,label,g.guiWidth()-m.font.width(label)-12,g.guiHeight()-44,col,true);
            return;
        }
        if(st.getItem() instanceof Combat&&Motion.using(m.player)){
            var g=e.getGuiGraphics();int cx=g.guiWidth()/2,cy=g.guiHeight()/2+21;
            float f=Math.min(1f,m.player.getTicksUsingItem()/(float)Blade.read(st).style().charge());
            g.fill(cx-34,cy,cx+34,cy+5,0xdf10191c);
            g.fill(cx-33,cy+1,cx-33+Math.round(66*f),cy+4,f>=1?0xff65efbe:0xfff8bf57);
            g.drawCenteredString(m.font,f>=1?"Отпусти ПКМ":"Заряд",cx,cy+8,0xfff6edda);
            return;
        }
        if(!(st.getItem() instanceof Gun))return;
        Kit k=Motion.state(m.player).k;
        var g=e.getGuiGraphics();int w=g.guiWidth(),h=g.guiHeight();
        int left=w-153,top=h-(w<400?83:56);
        g.fill(left,top,w-7,top+33,0xc10d1419);
        g.fill(left,top,left+2,top+33,0xffedb85b);
        boolean free=m.player.getAbilities().instabuild;
        String amount=free?"∞":Integer.toString(remaining);
        var ps=g.pose();ps.pushPose();ps.translate(left+7,top+5,0);ps.scale(1.65f,1.65f,1);
        g.drawString(m.font,amount,0,0,!free&&remaining==0?0xffff785c:0xfffaf4e5,false);ps.popPose();
        g.drawString(m.font,"/ "+k.cap()+"  •  "+(free?"∞":reserve),left+42,top+9,0xffbacbd1,false);
        g.drawString(m.font,reload>0?"ЗАРЯДКА":CAL[k.b()]+"  "+Ammo.names[Ammo.type(st)],left+7,top+21,0xffecbf71,false);
        if(reload>0)g.fill(left,top+32,left+146*(total-reload)/total,top+34,0xff72e4bc);
    }
}
