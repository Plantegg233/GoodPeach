package com.goodpeach;

import com.goodpeach.registry.ModEffects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.monster.ElderGuardian;
import com.goodpeach.entity.GoodPeachEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * 彩虹羊不靠改名字（jeb_）实现：直接循环切换羊毛颜色，魅惑结束后恢复原色。
 */
public final class BewitchUtil {
    private static final String RAINBOW = "goodpeach_rainbow";
    private static final String OLD_COLOR = "goodpeach_old_color";
    private static final String CASTER = "goodpeach_bewitch_caster";

    public static void tryRainbow(LivingEntity entity) {
        if (entity.level().isClientSide || !(entity instanceof Sheep sheep)) {
            return;
        }
        CompoundTag data = sheep.getPersistentData();
        if (data.getBoolean(RAINBOW) || sheep.getRandom().nextFloat() >= 0.02F) {
            return;
        }
        data.putInt(OLD_COLOR, sheep.getColor().getId());
        data.putBoolean(RAINBOW, true);
        sheep.setColor(DyeColor.byId((sheep.tickCount / 25) % 16));
    }

    public static void tickSheep(Sheep sheep) {
        CompoundTag data = sheep.getPersistentData();
        if (data.getBoolean("goodpeach_jeb")) {
            if (sheep.getCustomName() != null && "jeb_".equals(sheep.getCustomName().getString())) {
                sheep.setCustomName(null);
                sheep.setCustomNameVisible(false);
            }
            data.remove("goodpeach_jeb");
            data.remove("goodpeach_old_name");
            data.remove("goodpeach_old_visible");
        }
        if (!data.getBoolean(RAINBOW)) {
            return;
        }
        if (sheep.hasEffect(ModEffects.BEWITCHMENT)) {
            sheep.setColor(DyeColor.byId((sheep.tickCount / 25) % 16));
            return;
        }
        sheep.setColor(DyeColor.byId(data.getInt(OLD_COLOR)));
        data.remove(RAINBOW);
        data.remove(OLD_COLOR);
    }

    /** Remembers who bewitched this entity, so the bewitchment can pull / weaken it later. */
    public static void rememberCaster(LivingEntity target, LivingEntity caster) {
        if (target == null || target.level().isClientSide) {
            return;
        }
        if (caster == null) {
            // A caster-less bewitchment (hat bomb, /effect, a hat emptied into an inventory) must not
            // inherit whoever bewitched this entity last time.
            target.getPersistentData().remove(CASTER);
            return;
        }
        target.getPersistentData().putString(CASTER, caster.getUUID().toString());
    }

    public static void forgetCaster(LivingEntity target) {
        if (target != null && !target.level().isClientSide) {
            target.getPersistentData().remove(CASTER);
        }
    }

    /** The living entity that applied the current bewitchment, or null. */
    @Nullable
    public static LivingEntity casterOf(LivingEntity target) {
        if (target == null || target.level().isClientSide) {
            return null;
        }
        String raw = target.getPersistentData().getString(CASTER);
        if (raw.isEmpty()) {
            return null;
        }
        try {
            UUID uuid = UUID.fromString(raw);
            if (target.level() instanceof ServerLevel serverLevel) {
                Entity entity = serverLevel.getEntity(uuid);
                if (entity instanceof LivingEntity living && living.isAlive()
                        && living.distanceToSqr(target) < 96.0D * 96.0D) {
                    return living;
                }
                target.getPersistentData().remove(CASTER);
            }
        } catch (IllegalArgumentException ignored) {
        }
        return null;
    }

    /** The same blacklist the staff uses: these can never be bewitched, wherever it comes from. */
    public static boolean isImmuneToBewitchment(LivingEntity target) {
        return target instanceof EnderDragon
                || target instanceof WitherBoss
                || target instanceof Warden
                || target instanceof ElderGuardian
                || target instanceof GoodPeachEntity;
    }

    public static void applyBewitchment(LivingEntity target, LivingEntity caster, int ticks) {
        if (target == null || ticks <= 0) {
            return;
        }
        rememberCaster(target, caster);
        target.addEffect(new MobEffectInstance(ModEffects.BEWITCHMENT, ticks, 0, false, true, true));
    }

    private BewitchUtil() {
    }
}
