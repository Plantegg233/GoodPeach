package com.goodpeach.mixin;

import com.goodpeach.registry.ModEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public abstract class MobTargetMixin {
    @Inject(method = "setTarget", at = @At("HEAD"), cancellable = true)
    private void goodpeach$blockFriendlyTarget(LivingEntity target, CallbackInfo ci) {
        Mob self = (Mob) (Object) this;
        // A yandere is allowed to turn on the player once there is nothing else left to kill.
        if (self.hasEffect(ModEffects.YANDERE) && target instanceof Player) {
            // Killing everything else comes first; only turn on the player when alone.
            boolean othersNearby = !self.level().getEntitiesOfClass(Mob.class, self.getBoundingBox().inflate(16.0D),
                    other -> other != self && other.isAlive()
                            && !(other instanceof TamableAnimal tamed && tamed.isTame())
                            && !(other instanceof AbstractVillager)
                            && !other.hasEffect(ModEffects.BEWITCHMENT)
                            && !other.hasEffect(ModEffects.YANDERE)).isEmpty();
            if (othersNearby) {
                ci.cancel();
            }
            return;
        }
        if (self.hasEffect(ModEffects.BEWITCHMENT)
                && (target instanceof Player
                || target instanceof TamableAnimal
                || target instanceof AbstractVillager
                || target instanceof AbstractGolem
                || (target instanceof Mob other && other.hasEffect(ModEffects.BEWITCHMENT)))) {
            ci.cancel();
        }
    }
}
