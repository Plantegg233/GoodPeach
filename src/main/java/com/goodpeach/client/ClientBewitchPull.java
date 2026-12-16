package com.goodpeach.client;

import com.goodpeach.net.BewitchPullPayload;
import com.goodpeach.registry.ModEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;

/**
 * Client-side memory of "who am I bewitched by".
 *
 * <p>Nothing is taken away from the player: the mouse keeps working (with reduced sensitivity),
 * WASD and jumping keep working. Instead a spring-damped angular velocity is added on top of the
 * player's own turning every frame, and a small drift impulse is added on top of the player's own
 * movement -- which reads as a constant tug towards the caster rather than a hard lock.
 */
public final class ClientBewitchPull {
    private static UUID caster = BewitchPullPayload.NONE;
    private static float yawVelocity;
    private static float pitchVelocity;
    private static Entity cached;

    public static void set(UUID uuid) {
        UUID next = uuid == null ? BewitchPullPayload.NONE : uuid;
        if (!next.equals(caster)) {
            yawVelocity = 0.0F;
            pitchVelocity = 0.0F;
            cached = null;
        }
        caster = next;
    }

    public static boolean isLocked() {
        return !caster.equals(BewitchPullPayload.NONE);
    }

    private static Entity findCaster(Minecraft minecraft) {
        if (cached != null && cached.getUUID().equals(caster) && cached.isAlive()) {
            return cached;
        }
        if (minecraft.level == null) {
            return null;
        }
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity.getUUID().equals(caster)) {
                cached = entity;
                return entity;
            }
        }
        cached = null;
        return null;
    }

    /** Called once per client tick: keeps the caster cached and resets everything when the effect ends. */
    public static void tick(Minecraft minecraft) {
        Player player = minecraft.player;
        if (player == null || minecraft.level == null) {
            return;
        }
        if (!player.hasEffect(ModEffects.BEWITCHMENT)) {
            caster = BewitchPullPayload.NONE;
            cached = null;
            yawVelocity = 0.0F;
            pitchVelocity = 0.0F;
            return;
        }
        findCaster(minecraft);
    }

    /**
     * Extra movement impulse in the player's local frame: {@code [forward, left]}, in units of the
     * normal walking input (so 0.25 is about 1.1 blocks per second). The player's own input is added
     * on top of this, so they can still walk away -- the tug just always wins a little.
     */
    public static float[] drift(Player player) {
        Entity target = cached;
        if (target == null || !isLocked()) {
            return null;
        }
        double dx = target.getX() - player.getX();
        double dz = target.getZ() - player.getZ();
        if (dx * dx + dz * dz < 0.5625D) {
            return null;
        }
        float yawTo = (float) (Mth.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
        double radians = Math.toRadians(Mth.wrapDegrees(yawTo - player.getYRot()));
        float strength = player.isShiftKeyDown() ? 0.35F : 0.25F;
        return new float[] {(float) (Math.cos(radians) * strength), (float) (Math.sin(radians) * strength)};
    }

    /** Called once per rendered frame (RenderFrameEvent.Post) so the easing is frame-rate smooth. */
    public static void frame(Minecraft minecraft) {
        Player player = minecraft.player;
        if (player == null || !isLocked() || !player.hasEffect(ModEffects.BEWITCHMENT)) {
            return;
        }
        Entity target = cached;
        if (target == null) {
            return;
        }
        double dx = target.getX() - player.getX();
        double dy = target.getEyeY() - player.getEyeY();
        double dz = target.getZ() - player.getZ();
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        if (horizontal < 0.01D) {
            return;
        }
        float wantedYaw = (float) (Mth.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
        float wantedPitch = Mth.clamp((float) (-(Mth.atan2(dy, horizontal) * (180.0D / Math.PI))), -90.0F, 90.0F);

        // Spring + damping: the player may still look around (the mouse is only desensitised), but
        // every frame the accumulated angular velocity nudges the view back towards the caster.
        yawVelocity += Mth.wrapDegrees(wantedYaw - player.getYRot()) * 0.06F;
        yawVelocity *= 0.88F;
        pitchVelocity += (wantedPitch - player.getXRot()) * 0.06F;
        pitchVelocity *= 0.88F;

        float yawStep = Mth.clamp(yawVelocity, -16.0F, 16.0F);
        float pitchStep = Mth.clamp(pitchVelocity, -10.0F, 10.0F);
        if (Math.abs(yawStep) < 0.01F && Math.abs(pitchStep) < 0.01F) {
            return;
        }
        player.setYRot(player.getYRot() + yawStep);
        player.setXRot(Mth.clamp(player.getXRot() + pitchStep, -90.0F, 90.0F));
        player.setYHeadRot(player.getYRot());
    }

    private ClientBewitchPull() {
    }
}
