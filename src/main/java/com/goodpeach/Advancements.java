package com.goodpeach;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * Small helper for the mod's advancements.
 *
 * <p>Every advancement of the mod uses a single {@code minecraft:impossible} criterion and is
 * awarded from code, so all of the conditions live next to the code they describe instead of in
 * JSON trigger predicates.</p>
 */
public final class Advancements {
    public static final String ROOT = "peach/root";
    public static final String BEWITCHMENT = "peach/bewitchment";
    public static final String STAFF = "peach/staff";
    public static final String CHILL = "peach/chill";
    public static final String KID = "peach/kid";
    public static final String HAT = "peach/hat";
    public static final String TAME = "peach/tame";
    public static final String WHISTLE = "peach/whistle";
    public static final String COLONY = "peach/colony";
    public static final String BABY = "peach/baby";
    public static final String BOMBER = "peach/bomber";

    private static final String CRITERION = "code";

    private Advancements() {
    }

    public static void grant(ServerPlayer player, String path) {
        if (player == null || player.server == null) {
            return;
        }
        AdvancementHolder holder = player.server.getAdvancements()
                .get(ResourceLocation.fromNamespaceAndPath(GoodPeachMod.MODID, path));
        if (holder != null) {
            player.getAdvancements().award(holder, CRITERION);
        }
    }

    /**
     * Grants the root of the "Wizard Peach" tab together with the given child, so any single
     * action opens the tab even if the root itself never fired.
     */
    public static void grantChild(ServerPlayer player, String path) {
        grant(player, ROOT);
        grant(player, path);
    }

    /**
     * "Chill Out!": the first time one of the mobs that can be talked down - a wolf, panda, llama, golem,
     * polar bear or bee - is bewitched while it was still angry at the player.
     *
     * <p>A bee drops its anger as soon as it stings, so a bee that already stung the player no longer
     * counts: it has to still be angry (and still targeting this player) at the moment of bewitchment.</p>
     */
    public static void checkChill(net.minecraft.server.level.ServerPlayer player,
                                  net.minecraft.world.entity.LivingEntity target) {
        if (target instanceof net.minecraft.world.entity.animal.Bee bee) {
            if (!bee.isAngry() || !player.getUUID().equals(bee.getPersistentAngerTarget())) {
                return;
            }
            grantChild(player, CHILL);
            return;
        }
        boolean valid = target instanceof net.minecraft.world.entity.animal.Wolf
                || target instanceof net.minecraft.world.entity.animal.Panda
                || target instanceof net.minecraft.world.entity.animal.horse.Llama
                || target instanceof net.minecraft.world.entity.animal.AbstractGolem
                || target instanceof net.minecraft.world.entity.animal.PolarBear;
        if (valid) {
            grantChild(player, CHILL);
        }
    }
}
