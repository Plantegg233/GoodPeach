package com.goodpeach.mixin;

import com.goodpeach.registry.ModEffects;
import net.minecraft.world.entity.ai.goal.RunAroundLikeCrazyGoal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A bewitched horse stays under the rider: no bucking, no crazed sprinting. */
@Mixin(RunAroundLikeCrazyGoal.class)
public abstract class RunAroundLikeCrazyGoalMixin {
    @Shadow
    @Final
    private AbstractHorse horse;

    @Inject(method = "canUse", at = @At("HEAD"), cancellable = true)
    private void goodpeach$noCrazyRun(CallbackInfoReturnable<Boolean> cir) {
        if (this.horse.hasEffect(ModEffects.BEWITCHMENT)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "canContinueToUse", at = @At("HEAD"), cancellable = true)
    private void goodpeach$noCrazyContinue(CallbackInfoReturnable<Boolean> cir) {
        if (this.horse.hasEffect(ModEffects.BEWITCHMENT)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void goodpeach$noBuck(CallbackInfo ci) {
        if (this.horse.hasEffect(ModEffects.BEWITCHMENT)) {
            ci.cancel();
        }
    }
}
