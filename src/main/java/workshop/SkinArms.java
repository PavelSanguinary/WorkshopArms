package workshop;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.entity.player.PlayerModelPart;
import org.joml.*;

/** Detached vanilla model layers, so rendering the view never mutates the shared player renderer. */
final class SkinArms {
    private static final ModelPart[] ROOT=new ModelPart[2];
    private static ModelPart root(boolean slim){
        int index=slim?1:0;
        if(ROOT[index]==null)ROOT[index]=Minecraft.getInstance().getEntityModels().bakeLayer(slim?ModelLayers.PLAYER_SLIM:ModelLayers.PLAYER);
        return ROOT[index];
    }
    static void render(PoseStack ps,MultiBufferSource source,int light,AbstractClientPlayer player,Vector3f grip,int side){
        if(player.isInvisible())return;
        boolean slim=player.getSkin().model()==PlayerSkin.Model.SLIM,right=side>0;
        ModelPart model=root(slim);
        ModelPart arm=model.getChild(right?"right_arm":"left_arm");
        ModelPart sleeve=model.getChild(right?"right_sleeve":"left_sleeve");
        arm.loadPose(PartPose.ZERO);sleeve.loadPose(PartPose.ZERO);
        boolean melee=player.getMainHandItem().getItem() instanceof Combat;
        float shoulder=melee?grip.x+side*.27f:.26f*side;
        Vector3f direction=new Vector3f(grip.x-shoulder,grip.y+1.29f,grip.z+.19f).normalize();
        ps.pushPose();
        ps.translate(grip.x,grip.y,grip.z);
        ps.mulPose(new Quaternionf().rotationTo(0,1,0,direction.x,direction.y,direction.z));
        ps.mulPose(new Quaternionf().rotateY(side*.34f));
        ps.scale(.97f,.97f,.97f);
        ps.translate(side*(slim?.5f:1)/16f,-8.48f/16f,0);
        var tex=player.getSkin().texture();
        arm.render(ps,source.getBuffer(RenderType.entitySolid(tex)),light,OverlayTexture.NO_OVERLAY);
        if(player.isModelPartShown(right?PlayerModelPart.RIGHT_SLEEVE:PlayerModelPart.LEFT_SLEEVE))
            sleeve.render(ps,source.getBuffer(RenderType.entityTranslucent(tex)),light,OverlayTexture.NO_OVERLAY);
        if(player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).getItem() instanceof MedicalGear gear){
            var suit=ArmorShapes.instance.lookup(gear.set,net.minecraft.world.entity.EquipmentSlot.CHEST,slim);
            var part=right?suit.rightArm:suit.leftArm;
            var pose=part.storePose();boolean visible=part.visible;part.visible=true;part.loadPose(PartPose.ZERO);
            var skin=net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Workshop.ID,"textures/models/armor/"+Trauma.armor[gear.set]+"_layer_1.png");
            part.render(ps,source.getBuffer(RenderType.entityCutoutNoCull(skin)),light,OverlayTexture.NO_OVERLAY);
            part.loadPose(pose);part.visible=visible;
        }
        ps.popPose();
    }
}
