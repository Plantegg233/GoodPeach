package com.goodpeach.mixin;

import com.goodpeach.HatUtil;
import com.goodpeach.registry.ModItems;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The hat is not an {@code ArmorItem}, so vanilla's equipment damage loop skips it; this makes it
 * wear down exactly like an iron helmet would (one point per four damage taken, only for damage
 * that armour can actually absorb).
 */
@Mixin(LivingEntity.class)
public class LivingEntityHatMixin {
    @Inject(method = "doHurtEquipment", at = @At("TAIL"))
    private void goodpeach$wearHat(DamageSource source, float amount, EquipmentSlot[] slots, CallbackInfo ci) {
        if (amount <= 0.0F) {
            return;
        }
        LivingEntity self = (LivingEntity) (Object) this;
        for (EquipmentSlot slot : slots) {
            if (slot != EquipmentSlot.HEAD) {
                continue;
            }
            ItemStack hat = self.getItemBySlot(EquipmentSlot.HEAD);
            if (hat.is(ModItems.PEA_INTED_HAT.get()) && hat.canBeHurtBy(source)) {
                hat.hurtAndBreak((int) Math.max(1.0F, amount / 4.0F), self, EquipmentSlot.HEAD);
            }
        }
    }
}
