package workshop.pose;

import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import workshop.DeathView;

/** Keep the original model and pose, replace only the death rendering path. */
@Mixin(value=LivingEntityRenderer.class,remap=false)
abstract class DeathRendererMixin {
    @Redirect(method="setupRotations",at=@At(value="FIELD",target="Lnet/minecraft/world/entity/LivingEntity;deathTime:I"),require=2,remap=false)
    private int workshoparms$deathRotation(LivingEntity entity){
        return DeathView.active(entity)?0:entity.deathTime;
    }
    @Redirect(method="render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
        at=@At(value="INVOKE",target="Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V"),remap=false)
    @SuppressWarnings({"rawtypes","unchecked"})
    private void workshoparms$material(EntityModel model,PoseStack pose,VertexConsumer out,int light,int overlay,int color,
        LivingEntity entity,float yaw,float partial,PoseStack original,MultiBufferSource buffers,int packed){
        LivingEntityRenderer renderer=(LivingEntityRenderer)(Object)this;
        if(!DeathView.active(entity)||!DeathView.body(entity,model,renderer.getTextureLocation(entity),pose,buffers,light,partial))
            model.renderToBuffer(pose,out,light,overlay,color);
    }
    @Redirect(method="render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
        at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;isSpectator()Z"),remap=false)
    private boolean workshoparms$layers(LivingEntity entity){
        // Equipment stays in the real inventory and drops normally; no floating armor/items.
        return DeathView.active(entity)||entity.isSpectator();
    }
}
