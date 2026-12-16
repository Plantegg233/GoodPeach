package com.goodpeach.entity;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;

public class FollowOwnerNoTeleportGoal extends Goal {
    private final TamableAnimal tamable;
    private final double speedModifier;
    private final float startDistance;
    private final float stopDistance;
    private LivingEntity owner;
    private int timeToRecalcPath;

    public FollowOwnerNoTeleportGoal(TamableAnimal tamable, double speedModifier, float startDistance, float stopDistance) {
        this.tamable = tamable;
        this.speedModifier = speedModifier;
        this.startDistance = startDistance;
        this.stopDistance = stopDistance;
    }

    @Override
    public boolean canUse() {
        if (this.tamable.isOrderedToSit()) {
            return false;
        }
        this.owner = this.tamable.getOwner();
        if (this.owner == null || !this.owner.isAlive()) {
            return false;
        }
        return this.tamable.distanceToSqr(this.owner) > (double) (this.startDistance * this.startDistance);
    }

    @Override
    public boolean canContinueToUse() {
        if (this.tamable.isOrderedToSit() || this.owner == null || !this.owner.isAlive()) {
            return false;
        }
        return this.tamable.distanceToSqr(this.owner) > (double) (this.stopDistance * this.stopDistance);
    }

    @Override
    public void start() {
        this.timeToRecalcPath = 0;
    }

    @Override
    public void stop() {
        this.owner = null;
        this.tamable.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (this.tamable.distanceToSqr(this.owner) > 2500.0D && this.owner.onGround()
                && !this.owner.isInWater() && !this.owner.isInLava()) {
            double before = this.tamable.distanceToSqr(this.owner);
            this.tamable.tryToTeleportToOwner();
            if (this.tamable.distanceToSqr(this.owner) < before - 4.0D) {
                this.tamable.getNavigation().stop();
                this.timeToRecalcPath = 10;
                return;
            }
        }
        if (--this.timeToRecalcPath > 0) {
            return;
        }
        this.timeToRecalcPath = 10;
        this.tamable.getNavigation().moveTo(this.owner, this.speedModifier);
    }
}
