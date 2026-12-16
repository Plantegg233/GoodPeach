package com.goodpeach.mixin;

import com.goodpeach.HatUtil;
import com.goodpeach.registry.ModItems;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Creatures that cannot wear a hat (a horse, a spider, ...) silently ignore one, so
 * {@code /summon <mob> ~ ~ ~ {ArmorItems:[{},{},{},{id:"goodpeach:pea_inted_hat"}]}} follows the
 * vanilla helmet rules for the mobs that do have a head slot, and does nothing odd for the rest.
 */
@Mixin(Mob.class)
public class MobHatMixin {
    @Inject(method = "setItemSlot", at = @At("HEAD"), cancellable = true)
    private void goodpeach$ignoreUnwearableHat(EquipmentSlot slot, ItemStack stack, CallbackInfo ci) {
        if (slot != EquipmentSlot.HEAD || !stack.is(ModItems.PEA_INTED_HAT.get())) {
            return;
        }
        if (!HatUtil.canWearHat((Mob) (Object) this)) {
            ci.cancel();
        }
    }
}
