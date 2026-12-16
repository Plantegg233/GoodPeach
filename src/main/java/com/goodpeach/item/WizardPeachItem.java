package com.goodpeach.item;

import com.goodpeach.registry.ModEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The wizard peach. Eating one leaves a short whiff of bewilderment behind -- 5 seconds of Bewitchment, on top of the
 * usual food value.
 */
public class WizardPeachItem extends Item {
    /** 5 seconds. */
    private static final int SNACK_BEWITCH_TICKS = 5 * 20;

    public WizardPeachItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity livingEntity) {
        ItemStack result = super.finishUsingItem(stack, level, livingEntity);
        if (!level.isClientSide && livingEntity instanceof Player player) {
            player.addEffect(new MobEffectInstance(ModEffects.BEWITCHMENT, SNACK_BEWITCH_TICKS, 0, false, true, true));
        }
        return result;
    }
}
