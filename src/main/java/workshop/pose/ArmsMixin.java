package workshop.pose;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import workshop.Motion;

@Mixin(value=HumanoidModel.class,remap=false)
abstract class ArmsMixin {
    @Inject(method="setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V",at=@At("TAIL"),remap=false)
    private void workshoparms$apply(LivingEntity entity,float limb,float amount,float age,float yaw,float pitch,CallbackInfo ci){
        Motion.apply((HumanoidModel<?>)(Object)this,entity,age);
    }
}
