package com.goodpeach.mixin;

import com.goodpeach.client.ClientBewitchPull;
import com.goodpeach.registry.ModEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * "Caution: reversing": while bewitched by a peach or a staff the player's walking direction is
 * inverted <em>and</em> pulled -- the inverted input is the tug-of-war, the drift impulse added on
 * top is the constant rope tension towards the caster.
 */
@Mixin(KeyboardInput.class)
public class KeyboardInputMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void goodpeach$swapMovement(boolean isMoving, float amount, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || !minecraft.player.hasEffect(ModEffects.BEWITCHMENT)) {
            return;
        }
        Input input = minecraft.player.input;
        input.forwardImpulse = -input.forwardImpulse;
        input.leftImpulse = -input.leftImpulse;

        float[] drift = ClientBewitchPull.drift(minecraft.player);
        if (drift != null) {
            input.forwardImpulse = Mth.clamp(input.forwardImpulse + drift[0], -1.0F, 1.0F);
            input.leftImpulse = Mth.clamp(input.leftImpulse + drift[1], -1.0F, 1.0F);
        }
    }
}
