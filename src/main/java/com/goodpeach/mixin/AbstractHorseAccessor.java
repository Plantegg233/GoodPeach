package com.goodpeach.mixin;

import net.minecraft.world.entity.animal.horse.AbstractHorse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * {@code playerJumpPendingScale} and {@code allowStandSliding} are declared on {@link AbstractHorse},
 * so a mixin whose target is a subclass (Camel) cannot {@code @Shadow} them. This accessor works on
 * the class that actually declares them.
 */
@Mixin(AbstractHorse.class)
public interface AbstractHorseAccessor {
    @Accessor("playerJumpPendingScale")
    void goodpeach$setJumpPendingScale(float value);

    @Accessor("allowStandSliding")
    void goodpeach$setAllowStandSliding(boolean value);
}
