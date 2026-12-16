package com.goodpeach.mixin;

import com.goodpeach.registry.ModEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets a bewitched, saddle-less horse charge and release a jump like a saddled one. */
@Mixin(AbstractHorse.class)
public abstract class AbstractHorseJumpMixin {
    @Shadow
    protected boolean allowStandSliding;

    @Shadow
    protected float playerJumpPendingScale;

    private AbstractHorse goodpeach$self() {
        return (AbstractHorse) (Object) this;
    }

    @Inject(method = "canJump", at = @At("HEAD"), cancellable = true)
    private void goodpeach$canJump(CallbackInfoReturnable<Boolean> cir) {
        if (this.goodpeach$self().hasEffect(ModEffects.BEWITCHMENT)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "onPlayerJump", at = @At("HEAD"), cancellable = true)
    private void goodpeach$onPlayerJump(int power, CallbackInfo ci) {
        AbstractHorse horse = this.goodpeach$self();
        if (!horse.hasEffect(ModEffects.BEWITCHMENT) || horse.isSaddled()) {
            return;
        }
        int clamped = Math.max(power, 0);
        if (clamped > 0) {
            this.allowStandSliding = true;
            horse.standIfPossible();
        }
        this.playerJumpPendingScale = clamped >= 90 ? 1.0F : 0.4F + 0.4F * (float) clamped / 90.0F;
        ci.cancel();
    }
}
