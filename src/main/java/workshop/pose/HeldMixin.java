package workshop.pose;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import workshop.Motion;

@Mixin(value=ItemInHandLayer.class,remap=false)
abstract class HeldMixin {
    @Inject(method="renderArmWithItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",at=@At("HEAD"),cancellable=true,remap=false)
    private void workshoparms$held(LivingEntity entity,ItemStack st,ItemDisplayContext display,HumanoidArm arm,PoseStack ps,MultiBufferSource buffers,int light,CallbackInfo ci){
        if(Motion.third(entity,st,arm,ps,buffers,light))ci.cancel();
    }
}
