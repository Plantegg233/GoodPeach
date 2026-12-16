package com.goodpeach.mixin;

import com.goodpeach.item.PeaIntedHatItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Vanilla draws any non-armor item worn on the head as a flat item sprite above the skull. The pea-inted hat has its
 * own mesh renderer (see {@code com.goodpeach.client.HatRenderer}), so silence the sprite version.
 */
@Mixin(CustomHeadLayer.class)
public abstract class CustomHeadLayerMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void goodpeach$skipHatSprite(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight,
                                         LivingEntity entity, float limbSwing, float limbSwingAmount,
                                         float partialTick, float ageInTicks, float netHeadYaw, float headPitch,
                                         CallbackInfo ci) {
        if (entity.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof PeaIntedHatItem) {
            ci.cancel();
        }
    }
}
