package com.goodpeach.mixin;

import com.goodpeach.RideUtil;
import com.goodpeach.registry.ModEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Bewitched pigs steer for the rider without a carrot on a stick (a rod or stick still wins). */
@Mixin(Pig.class)
public abstract class PigMixin {
    @Inject(method = "getControllingPassenger", at = @At("HEAD"), cancellable = true)
    private void goodpeach$bewitchedRider(CallbackInfoReturnable<LivingEntity> cir) {
        Pig self = (Pig) (Object) this;
        if (self.hasEffect(ModEffects.BEWITCHMENT)
                && self.getFirstPassenger() instanceof Player player) {
            // Always claim the rider: vanilla also requires a saddle here, so an unsaddled
            // bewitched mount would otherwise have no controller at all and simply stand there
            // (which is exactly what happened when the correct control item was held).
            cir.setReturnValue(player);
        }
    }

    /**
     * Vanilla pigs always "walk forward" on their own (`Vec3(0, 0, 1)`), which reads as the pig
     * dragging the player wherever they look. A bewitched pig without a control item is driven by
     * the rider's WASD input instead; with one, vanilla marching resumes and the item steers.
     */
    @Inject(method = "getRiddenInput", at = @At("HEAD"), cancellable = true)
    private void goodpeach$riderSteers(Player player, Vec3 input, CallbackInfoReturnable<Vec3> cir) {
        Pig self = (Pig) (Object) this;
        if (self.hasEffect(ModEffects.BEWITCHMENT) && !RideUtil.usesMountControl(player, self)) {
            cir.setReturnValue(new Vec3(player.xxa, 0.0D, player.zza));
        }
    }
}
