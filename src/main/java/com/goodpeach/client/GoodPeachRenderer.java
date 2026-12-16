package com.goodpeach.client;

import com.goodpeach.GoodPeachMod;
import com.goodpeach.entity.GoodPeachEntity;
import com.goodpeach.registry.ModEffects;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;
import org.joml.Vector4f;

public class GoodPeachRenderer extends EntityRenderer<GoodPeachEntity> {
    private static final ResourceLocation BODY = ResourceLocation.fromNamespaceAndPath(GoodPeachMod.MODID, "textures/entity/body.png");

    public GoodPeachRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(GoodPeachEntity entity) {
        return BODY;
    }

    @Override
    public void render(GoodPeachEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight) {
        float squash = 1.0F + 0.03F * Mth.sin((entity.tickCount + partialTick) * 0.15F);
        boolean bewitching = entity.hasEffect(ModEffects.BEWITCHMENT)
                || entity.hasEffect(ModEffects.BEWITCHMENT_CASTING);
        poseStack.pushPose();
        if (bewitching) {
            float jitter = entity.tickCount + partialTick;
            poseStack.translate(Math.sin(jitter * 2.9F) * 0.085F, Math.cos(jitter * 3.7F) * 0.085F, 0.0F);
        }
        float bodyYaw = Mth.lerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        if (!entity.isPassenger()) {
            poseStack.mulPose(Axis.YP.rotationDegrees(-bodyYaw));
        }

        if (entity.deathTime > 0) {
            float f = ((float) entity.deathTime + partialTick - 1.0F) / 20.0F * 1.6F;
            f = Mth.sqrt(f);
            if (f > 1.0F) {
                f = 1.0F;
            }
            poseStack.mulPose(Axis.ZP.rotationDegrees(f * 90.0F));
        }

        poseStack.scale(1.0F, squash, 1.0F);

        int overlay = OverlayTexture.pack(0.0F, entity.hurtTime > 0 || entity.deathTime > 0);

        int tintR = 255;
        int tintG = 255;
        int tintB = 255;
        if (bewitching) {
            float cycle = 0.5F + 0.5F * Mth.sin((entity.tickCount + partialTick) * 0.4F);
            tintR = (int) (255.0F - cycle * 40.0F);
            tintG = (int) (255.0F - cycle * 110.0F);
            tintB = 255;
        }

        for (GoodPeachMeshData.Part part : GoodPeachMeshData.get()) {
            ResourceLocation texture = ResourceLocation.fromNamespaceAndPath(GoodPeachMod.MODID,
                    "textures/entity/" + part.texture());
            RenderType type = RenderType.entityCutoutNoCull(texture);
            VertexConsumer consumer = bufferSource.getBuffer(type);

            for (GoodPeachMeshData.Face face : part.faces()) {
                for (int i = 0; i < face.v().length; i++) {
                    float[] vertex = part.vertices()[face.v()[i]];
                    Vector4f pos = new Vector4f(vertex[0], vertex[1], vertex[2], 1.0F);
                    poseStack.last().pose().transform(pos);

                    Vector3f normal = new Vector3f(face.n()[0], face.n()[1], face.n()[2]);
                    poseStack.last().normal().transform(normal);

                    float[] uv = face.uv()[i];
                    consumer.addVertex(pos.x, pos.y, pos.z)
                            .setColor(tintR, tintG, tintB, 255)
                            .setUv(uv[0], uv[1])
                            .setOverlay(overlay)
                            .setLight(packedLight)
                            .setNormal(normal.x, normal.y, normal.z);
                }
            }
        }
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }
}
