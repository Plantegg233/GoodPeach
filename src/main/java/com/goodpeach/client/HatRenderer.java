package com.goodpeach.client;

import com.goodpeach.GoodPeachMod;
import com.goodpeach.HatUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.player.Player;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Draws the pea-inted hat on the head of any living entity that wears it. The hat is a Blockbench mesh emitted by
 * export_hat_mesh.py: blocks, base at y=0, +Z towards the face.
 * <p>
 * The hat frame is built from the very same numbers the vanilla renderer uses for the head part
 * ({@code LivingEntityRenderer.render} + {@code ModelPart.translateAndRotate}), so body yaw, crouching, swimming,
 * elytra flight, head pitch and even model animations (a villager shaking its head, for instance) carry the hat along.
 * The head part is looked up reflectively, which covers humanoids, villagers and illagers alike.
 */
public final class HatRenderer {
    /** Hat base sits this far below the top of a head, in blocks. */
    private static final float HAT_SINK = 0.3125F;
    /** Undead and piglin faces sit a little lower in the skin, so their hats are raised to clear the eyes. */
    private static final float UNDEAD_LIFT = 0.125F;
    /** The exported mesh reads a bit small next to the head, so it is drawn at double size. */
    private static final float HAT_SCALE = 2.0F;
    /**
     * Baby heads sit on a body scaled to half size, so once the age scale is applied the hat lands a couple of pixels
     * low on the face. This nudges it back up (model units: 0.25 = 4 pixels before the age scale is applied).
     */
    private static final float BABY_LIFT = 0.25F;


    private static final Map<Class<?>, Optional<Field>> HEAD_FIELDS = new ConcurrentHashMap<>();

    public static void render(LivingEntity entity, float partialTick, PoseStack poseStack,
                              MultiBufferSource bufferSource, int packedLight, EntityModel<?> model) {
        if (entity.isInvisible() || !HatUtil.wearsHat(entity)) {
            return;
        }

        int overlay = OverlayTexture.pack(0.0F, entity.hurtTime > 0);
        poseStack.pushPose();
        poseStack.mulPose(hatMatrix(entity, partialTick, model));
        // The age scale in hatMatrix only exists to move the hat down onto a smaller head: the head cube itself is
        // still eight pixels across, so the hat keeps the adult size and would otherwise clip into the skull.
        float size = HAT_SCALE / entity.getAgeScale();
        poseStack.scale(size, size, size);
        drawHat(poseStack, bufferSource, packedLight, overlay);
        poseStack.popPose();
    }

    /**
     * Maps hat space (blocks, origin at the top centre of the head, +Y up, +Z towards the face) to the entity's local
     * space.
     */
    public static Matrix4f hatMatrix(LivingEntity entity, float partialTick, EntityModel<?> model) {
        ModelPart head = model == null ? null : headOf(model);
        Matrix4f matrix = new Matrix4f();

        float scale = entity.getScale() * entity.getAgeScale();
        matrix.scale(scale, scale, scale);
        matrix.rotate(Axis.YP.rotationDegrees(180.0F - bodyYaw(entity, partialTick)));

        float tilt = tilt(entity, partialTick);
        if (tilt != 0.0F) {
            matrix.rotate(Axis.XP.rotationDegrees(tilt));
        }
        if (isSwimming(entity)) {
            matrix.translate(0.0F, -1.0F, 0.3F);
        }
        matrix.scale(-1.0F, -1.0F, 1.0F);
        matrix.translate(0.0F, -1.501F, 0.0F);

        if (head != null) {
            matrix.translate(head.x / 16.0F, head.y / 16.0F, head.z / 16.0F);
            if (head.zRot != 0.0F) {
                matrix.rotate(Axis.ZP.rotation(head.zRot));
            }
            if (head.yRot != 0.0F) {
                matrix.rotate(Axis.YP.rotation(head.yRot));
            }
            if (head.xRot != 0.0F) {
                matrix.rotate(Axis.XP.rotation(head.xRot));
            }
            matrix.scale(head.xScale, head.yScale, head.zScale);
        } else {
            // No head part (rare): turn the head around the neck with the entity's own angles instead.
            float pitch = entity instanceof ArmorStand stand
                    ? stand.getHeadPose().getX() * Mth.DEG_TO_RAD
                    : Mth.lerp(partialTick, entity.xRotO, entity.getXRot()) * Mth.DEG_TO_RAD;
            float yaw = entity instanceof ArmorStand stand
                    ? stand.getHeadPose().getY() * Mth.DEG_TO_RAD
                    : Mth.wrapDegrees(Mth.rotLerp(partialTick, entity.yHeadRotO, entity.yHeadRot)
                            - bodyYaw(entity, partialTick)) * Mth.DEG_TO_RAD;
            matrix.rotate(Axis.YP.rotation(-yaw));
            matrix.rotate(Axis.XP.rotation(-pitch));
        }

        if (isShivering(entity)) {
            float t = entity.tickCount + partialTick;
            matrix.translate((float) (Math.sin(t * 6.5F) * 0.014F), (float) (Math.sin(t * 8.5F) * 0.008F),
                    (float) (Math.cos(t * 5.5F) * 0.014F));
        }

        // Model space is a block space with +Y down and +Z backwards: flip it, then drop the hat base a little below
        // the top of the head.
        matrix.translate(0.0F, -lift(entity, head != null), 0.0F);
        matrix.scale(1.0F, -1.0F, -1.0F);
        return matrix;
    }

    /** Height of the hat base above the head pivot, in blocks. */
    private static float lift(LivingEntity entity, boolean hasHeadPart) {
        if (hasHeadPart) {
            // Model space has +Y down, so a larger lift means the hat sits higher on the head.
            return 0.5F - HAT_SINK + extraLift(entity) + (entity.isBaby() ? BABY_LIFT : 0.0F);
        }
        // No head part to measure: use the height of the entity's model instead.
        return HatUtil.hatBase(entity) - 1.501F;
    }

    /** Undead and piglin heads carry their eyes higher in the skin, so their hats sit higher as well. */
    private static float extraLift(LivingEntity entity) {
        if (entity instanceof Zombie || entity instanceof Husk || entity instanceof Drowned
                || entity instanceof AbstractSkeleton || entity instanceof AbstractPiglin
                || entity instanceof ZombifiedPiglin) {
            return UNDEAD_LIFT;
        }
        return 0.0F;
    }

    /** Finds the {@code head} part of a model, whatever its type is. */
    public static ModelPart headOf(EntityModel<?> model) {
        Optional<Field> field = HEAD_FIELDS.computeIfAbsent(model.getClass(), type -> {
            for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
                try {
                    Field candidate = current.getDeclaredField("head");
                    if (ModelPart.class.isAssignableFrom(candidate.getType())) {
                        candidate.setAccessible(true);
                        return Optional.of(candidate);
                    }
                } catch (NoSuchFieldException ignored) {
                    // keep walking up
                }
            }
            return Optional.empty();
        });
        if (field.isEmpty()) {
            return null;
        }
        try {
            return (ModelPart) field.get().get(model);
        } catch (IllegalAccessException exception) {
            return null;
        }
    }

    private static void drawHat(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int overlay) {
        for (GoodPeachMeshData.Part part : HatMeshData.get()) {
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
                            .setColor(255, 255, 255, 255)
                            .setUv(uv[0], uv[1])
                            .setOverlay(overlay)
                            .setLight(packedLight)
                            .setNormal(normal.x, normal.y, normal.z);
                }
            }
        }
    }

    private static float bodyYaw(LivingEntity entity, float partialTick) {
        if (entity instanceof ArmorStand stand) {
            return Mth.lerp(partialTick, stand.yRotO, stand.getYRot());
        }
        return Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
    }

    /** The X tilt vanilla adds to the player model for swimming and elytra flight, in degrees. */
    private static float tilt(LivingEntity entity, float partialTick) {
        if (!(entity instanceof Player player)) {
            return 0.0F;
        }
        float swim = player.getSwimAmount(partialTick);
        float view = player.getViewXRot(partialTick);
        if (player.isFallFlying()) {
            if (player.isAutoSpinAttack()) {
                return 0.0F;
            }
            float ticks = (float) player.getFallFlyingTicks() + partialTick;
            float f = Mth.clamp(ticks * ticks / 100.0F, 0.0F, 1.0F);
            return f * (-90.0F - view);
        }
        if (swim > 0.0F) {
            float target = player.isInWater() ? -90.0F - view : -90.0F;
            return Mth.lerp(swim, 0.0F, target);
        }
        return 0.0F;
    }

    public static boolean isSwimming(LivingEntity entity) {
        return entity instanceof Player player && player.isVisuallySwimming();
    }

    private static boolean isShivering(LivingEntity entity) {
        if (entity instanceof AbstractPiglin piglin) {
            return piglin.isConverting();
        }
        if (entity instanceof net.minecraft.world.entity.monster.ZombieVillager villager) {
            return villager.isConverting();
        }
        return false;
    }

    private HatRenderer() {
    }
}
