package com.goodpeach.mixin;

import com.goodpeach.client.TintContext;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @Unique
    private LivingEntity goodpeach$current;

    @Inject(method = "render", at = @At("HEAD"))
    private void goodpeach$tintStart(LivingEntity entity, float entityYaw, float partialTick,
                                     PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                                     CallbackInfo ci) {
        this.goodpeach$current = entity;
        TintContext.set(entity);
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void goodpeach$tintEnd(LivingEntity entity, float entityYaw, float partialTick,
                                   PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                                   CallbackInfo ci) {
        this.goodpeach$current = null;
        TintContext.clear();
    }

    @ModifyArg(method = "render",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V"),
            index = 4)
    private int goodpeach$tintColor(int color) {
        return TintContext.apply(color, this.goodpeach$current);
    }
}
