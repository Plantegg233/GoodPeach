package com.goodpeach;

import com.goodpeach.registry.ModEffects;
import com.goodpeach.registry.ModItems;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.piglin.PiglinBrute;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * Helpers for the pea-inted hat: it blocks the bewitchment effects, banks the blocked
 * duration inside the hat, and makes the wearer's own bewitchment last 15 seconds longer.
 */
public final class HatUtil {
    public static final int BEWITCH_BONUS_TICKS = 300;
    private static final String ABSORB_KEY = "goodpeach_absorb";

    /** Head-top offset used by the renderer for players and armor stands. */
    public static final float HUMAN_HEAD_TOP = 1.6875F;

    public static boolean wearsHat(LivingEntity entity) {
        return entity != null && entity.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.PEA_INTED_HAT.get());
    }

    /**
     * Which creatures can actually wear the hat. Humans, armor stands and the humanoid mobs the
     * dispenser/summon rules mention; everything else (horses, spiders, ...) silently ignores it.
     */
    public static boolean canWearHat(Entity entity) {
        if (entity instanceof Player || entity instanceof ArmorStand) {
            return true;
        }
        if (entity instanceof AbstractHorse) {
            return false;
        }
        if (entity instanceof Zombie || entity instanceof Skeleton || entity instanceof AbstractVillager
                || entity instanceof Raider || entity instanceof Piglin || entity instanceof PiglinBrute) {
            return true;
        }
        return entity instanceof Mob mob && mob.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.PEA_INTED_HAT.get());
    }

    /** Where the bottom of the hat sits for this creature, in blocks above its feet. */
    public static float hatBase(LivingEntity entity) {
        if (entity instanceof Player) {
            return HUMAN_HEAD_TOP;
        }
        if (entity instanceof ArmorStand) {
            return HUMAN_HEAD_TOP;
        }
        if (entity.isBaby()) {
            // Babies are about half the height; the adult floor of 1.2 left a visible gap above their heads.
            return Math.max(0.5F, entity.getBbHeight() - 0.05F);
        }
        // Humanoid mobs are a little taller than players (zombies 1.95, skeletons 1.99).
        return Math.max(1.2F, entity.getBbHeight() - 0.11F);
    }

    public static boolean isBewitchEffect(Holder<MobEffect> effect) {
        return effect.value() == ModEffects.BEWITCHMENT.get()
                || effect.value() == ModEffects.BEWITCHMENT_CASTING.get();
    }

    public static boolean isPlainBewitchment(Holder<MobEffect> effect) {
        return effect.value() == ModEffects.BEWITCHMENT.get();
    }

    public static int bewitchTicks(LivingEntity caster, int base) {
        return wearsHat(caster) ? base + BEWITCH_BONUS_TICKS : base;
    }

    /** Ticks banked inside the hat (0 when it never absorbed anything). */
    public static int absorbed(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? 0 : data.copyTag().getInt(ABSORB_KEY);
    }

    public static void addAbsorbed(ItemStack stack, int ticks) {
        if (ticks <= 0) {
            return;
        }
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(ABSORB_KEY, tag.getInt(ABSORB_KEY) + ticks));
    }

    public static void clearAbsorbed(ItemStack stack) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.remove(ABSORB_KEY));
    }

    /** Moves the banked duration out of the hat and into {@code target}. */
    public static int releaseTo(ItemStack hat, LivingEntity target) {
        int ticks = absorbed(hat);
        if (ticks > 0) {
            clearAbsorbed(hat);
            target.addEffect(new MobEffectInstance(ModEffects.BEWITCHMENT, ticks, 0, false, true, true));
        }
        return ticks;
    }

    /** Wears one durability point off the hat worn by {@code entity}. */
    public static void damageWornHat(LivingEntity entity, int amount) {
        if (entity == null || amount <= 0) {
            return;
        }
        ItemStack hat = entity.getItemBySlot(EquipmentSlot.HEAD);
        if (hat.is(ModItems.PEA_INTED_HAT.get())) {
            hat.hurtAndBreak(amount, entity, EquipmentSlot.HEAD);
        }
    }

    /** Wears durability off a hat that is not currently worn (a dropped hat). */
    public static void damageLooseHat(ItemStack hat, ServerLevel level, LivingEntity breaker, int amount) {
        if (hat.is(ModItems.PEA_INTED_HAT.get()) && amount > 0) {
            hat.hurtAndBreak(amount, level, breaker, item -> {
            });
        }
    }

    private HatUtil() {
    }
}
