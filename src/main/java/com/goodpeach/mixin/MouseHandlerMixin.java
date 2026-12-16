package com.goodpeach.mixin;

import com.goodpeach.registry.ModEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * "Caution: reversing": a bewitched player's mouse look is mirrored. The camera is still nudged
 * back towards the caster by {@link com.goodpeach.client.ClientBewitchPull}, which reads as a drag
 * you can fight against instead of a hard lock.
 */
@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
    @Shadow
    private double accumulatedDX;
    @Shadow
    private double accumulatedDY;

    @Inject(method = "turnPlayer", at = @At("HEAD"), cancellable = true)
    private void goodpeach$swapLook(double partialTick, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || !minecraft.player.hasEffect(ModEffects.BEWITCHMENT)) {
            return;
        }
        this.accumulatedDX = -this.accumulatedDX;
        this.accumulatedDY = -this.accumulatedDY;
    }
}
