package com.goodpeach.item;

import com.goodpeach.HatUtil;
import com.goodpeach.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.phys.AABB;

import java.util.Comparator;
import java.util.List;

/**
 * A dispenser pointed at a creature that can wear a hat puts the hat on it instead of throwing the
 * item out; the creature always drops the hat when it dies (the drop chance is forced to 100%).
 */
public class WizardHatDispenseBehavior extends DefaultDispenseItemBehavior {
    @Override
    protected ItemStack execute(BlockSource source, ItemStack stack) {
        ServerLevel level = source.level();
        Direction facing = source.state().getValue(DispenserBlock.FACING);
        BlockPos target = source.pos().relative(facing);
        LivingEntity wearer = findWearer(level, target);
        if (wearer != null) {
            ItemStack one = stack.split(1);
            wearer.setItemSlot(EquipmentSlot.HEAD, one);
            if (wearer instanceof Mob mob) {
                // 2.0 also keeps vanilla from rolling the hat to a random near-broken damage value.
                mob.setDropChance(EquipmentSlot.HEAD, 2.0F);
            }
            level.playSound(null, target, SoundEvents.ARMOR_EQUIP_GENERIC.value(), SoundSource.BLOCKS, 1.0F, 1.0F);
            return stack;
        }
        return super.execute(source, stack);
    }

    private static LivingEntity findWearer(ServerLevel level, BlockPos target) {
        AABB box = new AABB(target).inflate(0.35D);
        List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class, box, living -> {
            if (!living.isAlive() || !living.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
                return false;
            }
            if (!HatUtil.canWearHat(living)) {
                return false;
            }
            return !(living instanceof Mob mob) || mob.canPickUpLoot() || allowsEvenWhenLazy(mob);
        });
        return candidates.stream()
                .min(Comparator.comparingDouble(living -> living.distanceToSqr(target.getX() + 0.5D, target.getY() + 0.5D, target.getZ() + 0.5D)))
                .orElse(null);
    }

    /**
     * Villagers, illagers and piglins are listed by the request as valid targets even though their
     * {@code canPickUpLoot} flag may be off; zombies and skeletons only qualify while they can pick
     * up loot (which is how vanilla marks the "can pick up items" variants).
     */
    private static boolean allowsEvenWhenLazy(Mob mob) {
        return mob instanceof net.minecraft.world.entity.npc.AbstractVillager
                || mob instanceof net.minecraft.world.entity.raid.Raider
                || mob instanceof net.minecraft.world.entity.monster.piglin.Piglin
                || mob instanceof net.minecraft.world.entity.monster.piglin.PiglinBrute;
    }

    public static void register() {
        DispenserBlock.registerBehavior(ModItems.PEA_INTED_HAT.get(), new WizardHatDispenseBehavior());
    }
}
