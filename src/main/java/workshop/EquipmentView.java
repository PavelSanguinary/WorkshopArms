package workshop;

import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class EquipmentView {
    static void draw(RenderHandEvent e,Special item){
        boolean tube=item.mode>=3;
        if(e.getHand()!=InteractionHand.MAIN_HAND){if(tube)e.setCanceled(true);return;}
        var mc=Minecraft.getInstance();var p=mc.player;
        if(p==null||p.isSpectator())return;
        e.setCanceled(true);
        int sign=p.getMainArm()==HumanoidArm.RIGHT?1:-1;
        var ps=e.getPoseStack();var st=p.getMainHandItem();var buf=e.getMultiBufferSource();
        float t=e.getPartialTick();
        float pull=Motion.using(p)?Moves.ease((p.getTicksUsingItem()+t)/(tube?6f:14f)):0;
        float swing=Moves.swing(p.getAttackAnim(t));
        float stride=(float)Math.sin(p.walkAnimation.position(t))*.016f*p.walkAnimation.speed(t);
        var inv=new Matrix4f(ps.last().pose()).invert();
        ps.pushPose();
        if(tube){
            ps.translate(sign*(.28f-.215f*pull+stride),-.19f-.035f*pull,-.91f+.12f*pull+.14f*swing);
            ps.mulPose(Axis.YP.rotationDegrees(90+sign*(1-pull)*10));
            ps.mulPose(Axis.ZP.rotationDegrees(9*swing));
            ps.scale(.73f,.73f,.73f);
        }else{
            ps.translate(sign*(.32f+.09f*pull+stride-.28f*swing),-.24f+.22f*pull+.15f*swing,-.68f+.16f*pull-.38f*swing);
            ps.mulPose(Axis.ZP.rotationDegrees(sign*(13-32*pull+49*swing)));
            ps.mulPose(Axis.YP.rotationDegrees(25*sign));
            ps.scale(.69f,.69f,.69f);
        }
        mc.getItemRenderer().renderStatic(st,ItemDisplayContext.NONE,e.getPackedLight(),OverlayTexture.NO_OVERLAY,ps,buf,p.level(),0);
        var local=inv.mul(ps.last().pose());ps.popPose();
        Vector3f grip=local.transformPosition(tube?new Vector3f(-.19f,-.17f,0):new Vector3f(0,-.18f,0));
        SkinArms.render(ps,buf,e.getPackedLight(),p,grip.add(.04f*sign,-.067f,0),sign);
        if(tube)SkinArms.render(ps,buf,e.getPackedLight(),p,local.transformPosition(new Vector3f(.32f,-.16f,0)).add(-.055f*sign,-.055f,0),-sign);
    }
}
