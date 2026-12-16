package com.goodpeach;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Strider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;

/** Shared rules for the "ride anything while it is bewitched" behaviour. */
public final class RideUtil {
    /**
     * True when the rider holds the item that this mount actually understands: a carrot on a stick
     * for pigs, a warped fungus on a stick for striders. Holding the other one must not count,
     * otherwise the mount ends up with no controller at all and simply stands there.
     */
    public static boolean usesMountControl(Player player, Entity vehicle) {
        if (vehicle instanceof Pig) {
            return player.isHolding(Items.CARROT_ON_A_STICK);
        }
        if (vehicle instanceof Strider) {
            return player.isHolding(Items.WARPED_FUNGUS_ON_A_STICK);
        }
        return false;
    }

    private RideUtil() {
    }
}
