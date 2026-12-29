package workshop.pose;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import workshop.DeathView;

@Mixin(value=LivingEntity.class,remap=false)
abstract class DeathParticleMixin {
    @Inject(method="handleEntityEvent(B)V",at=@At("HEAD"),cancellable=true,remap=false)
    private void workshoparms$poof(byte event,CallbackInfo ci){
        // Vanilla's death poof, not damage, totem, or any other entity event.
        if(event==60&&DeathView.active((LivingEntity)(Object)this))ci.cancel();
    }
}
