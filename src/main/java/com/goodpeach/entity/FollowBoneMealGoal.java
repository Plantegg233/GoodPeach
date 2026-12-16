package com.goodpeach.entity;

import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;

import java.util.Comparator;
import java.util.List;

public class FollowBoneMealGoal extends Goal {
    private final TamableAnimal tamable;
    private final double speedModifier;
    private Player target;
    private int timeToRecalcPath;

    public FollowBoneMealGoal(TamableAnimal tamable, double speedModifier) {
        this.tamable = tamable;
        this.speedModifier = speedModifier;
    }

    private static boolean holdsBoneMeal(Player player) {
        return player.getMainHandItem().is(Items.BONE_MEAL) || player.getOffhandItem().is(Items.BONE_MEAL);
    }

    private Player findTarget() {
        List<Player> players = this.tamable.level().getEntitiesOfClass(Player.class,
                this.tamable.getBoundingBox().inflate(8.0D), FollowBoneMealGoal::holdsBoneMeal);
        return players.stream()
                .min(Comparator.comparingDouble(this.tamable::distanceToSqr))
                .orElse(null);
    }

    @Override
    public boolean canUse() {
        if (this.tamable.isTame()) {
            return false;
        }
        this.target = this.findTarget();
        return this.target != null;
    }

    @Override
    public boolean canContinueToUse() {
        return !this.tamable.isTame() && this.target != null && this.target.isAlive()
                && holdsBoneMeal(this.target)
                && this.tamable.distanceToSqr(this.target) < 64.0D;
    }

    @Override
    public void start() {
        this.timeToRecalcPath = 0;
    }

    @Override
    public void stop() {
        this.target = null;
        this.tamable.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (--this.timeToRecalcPath > 0) {
            return;
        }
        this.timeToRecalcPath = 10;
        this.tamable.getNavigation().moveTo(this.target, this.speedModifier);
    }
}
