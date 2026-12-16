package com.goodpeach.mixin;

import com.goodpeach.registry.ModEffects;
import net.minecraft.world.entity.animal.camel.Camel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Camels override the horse jump hooks and additionally require a saddle, which is why a
 * bewitched, unsaddled camel used to just flap in place. Both hooks get the same treatment as
 * {@link AbstractHorseJumpMixin}, but the fields live on {@code AbstractHorse}, so they are
 * written through {@link AbstractHorseAccessor}.
 */
@Mixin(Camel.class)
public abstract class CamelJumpMixin {
    @Inject(method = "canJump", at = @At("HEAD"), cancellable = true)
    private void goodpeach$canJump(CallbackInfoReturnable<Boolean> cir) {
        Camel self = (Camel) (Object) this;
        if (self.hasEffect(ModEffects.BEWITCHMENT)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "onPlayerJump", at = @At("HEAD"), cancellable = true)
    private void goodpeach$onPlayerJump(int power, CallbackInfo ci) {
        Camel self = (Camel) (Object) this;
        if (!self.hasEffect(ModEffects.BEWITCHMENT) || self.isSaddled()) {
            return;
        }
        AbstractHorseAccessor accessor = (AbstractHorseAccessor) this;
        accessor.goodpeach$setAllowStandSliding(true);
        self.standIfPossible();
        accessor.goodpeach$setJumpPendingScale(power >= 90 ? 1.0F : 0.4F + 0.4F * (float) power / 90.0F);
        ci.cancel();
    }
}
