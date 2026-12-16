package com.goodpeach.mixin;

import com.goodpeach.registry.ModEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Bewitched horses / donkeys / mules / llamas / camels can be ridden by anyone:
 * they do not buck and they hand the controls to the player even when unsaddled.
 */
@Mixin(AbstractHorse.class)
public abstract class AbstractHorseMixin {
    @Inject(method = "getControllingPassenger", at = @At("HEAD"), cancellable = true)
    private void goodpeach$bewitchedRider(CallbackInfoReturnable<LivingEntity> cir) {
        AbstractHorse self = (AbstractHorse) (Object) this;
        if (self.hasEffect(ModEffects.BEWITCHMENT) && self.getFirstPassenger() instanceof Player player) {
            cir.setReturnValue(player);
        }
    }

    @Inject(method = "makeMad", at = @At("HEAD"), cancellable = true)
    private void goodpeach$noBuck(CallbackInfo ci) {
        AbstractHorse self = (AbstractHorse) (Object) this;
        if (self.hasEffect(ModEffects.BEWITCHMENT)) {
            ci.cancel();
        }
    }


}
