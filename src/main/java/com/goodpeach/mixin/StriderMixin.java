package com.goodpeach.mixin;

import com.goodpeach.RideUtil;
import com.goodpeach.registry.ModEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Strider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Bewitched striders steer for the rider; a warped fungus on a stick still wins. */
@Mixin(Strider.class)
public abstract class StriderMixin {
    @Inject(method = "getControllingPassenger", at = @At("HEAD"), cancellable = true)
    private void goodpeach$bewitchedRider(CallbackInfoReturnable<LivingEntity> cir) {
        Strider self = (Strider) (Object) this;
        if (self.hasEffect(ModEffects.BEWITCHMENT)
                && self.getFirstPassenger() instanceof Player player) {
            // Always claim the rider: vanilla also requires a saddle here, so an unsaddled
            // bewitched mount would otherwise have no controller at all and simply stand there
            // (which is exactly what happened when the correct control item was held).
            cir.setReturnValue(player);
        }
    }

    /** Same reasoning as the pig: only the empty-handed case switches to WASD steering. */
    @Inject(method = "getRiddenInput", at = @At("HEAD"), cancellable = true)
    private void goodpeach$riderSteers(Player player, Vec3 input, CallbackInfoReturnable<Vec3> cir) {
        Strider self = (Strider) (Object) this;
        if (self.hasEffect(ModEffects.BEWITCHMENT) && !RideUtil.usesMountControl(player, self)) {
            cir.setReturnValue(new Vec3(player.xxa, 0.0D, player.zza));
        }
    }
}
