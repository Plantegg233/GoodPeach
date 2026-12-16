package com.goodpeach.client;

import com.goodpeach.registry.ModEffects;
import net.minecraft.world.entity.LivingEntity;

public final class TintContext {
    private static final ThreadLocal<LivingEntity> CURRENT = new ThreadLocal<>();

    public static void set(LivingEntity entity) {
        CURRENT.set(entity);
    }

    public static void clear() {
        CURRENT.remove();
    }

    public static int apply(int color) {
        return apply(color, CURRENT.get());
    }

    public static int apply(int color, LivingEntity entity) {
        if (entity == null) {
            return color;
        }
        if (!entity.hasEffect(ModEffects.BEWITCHMENT) && !entity.hasEffect(ModEffects.BEWITCHMENT_CASTING)) {
            return color;
        }
        float k = 0.5F + 0.5F * (float) Math.sin(entity.tickCount * 0.25F);
        int green = (int) (255.0F - 130.0F * k);
        int blue = (int) (255.0F - 30.0F * k);
        return 0xFF000000 | (255 << 16) | (green << 8) | blue;
    }

    private TintContext() {
    }
}
