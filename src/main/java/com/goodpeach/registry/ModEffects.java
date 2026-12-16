package com.goodpeach.registry;

import com.goodpeach.GoodPeachMod;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(BuiltInRegistries.MOB_EFFECT, GoodPeachMod.MODID);

    public static final DeferredHolder<MobEffect, MobEffect> BEWITCHMENT =
            EFFECTS.register("bewitchment", () -> new MobEffect(MobEffectCategory.NEUTRAL, 0xE070C0) {
            });

    public static final DeferredHolder<MobEffect, MobEffect> BEWITCHMENT_CASTING =
            EFFECTS.register("bewitchment_casting", () -> new MobEffect(MobEffectCategory.NEUTRAL, 0xE070C0) {
            });

    /** Yandere (痴狂): stronger and faster, and it turns on the player once nothing else is left. */
    public static final DeferredHolder<MobEffect, MobEffect> YANDERE =
            EFFECTS.register("yandere", () -> new MobEffect(MobEffectCategory.NEUTRAL, 0xC2185B) {
                {
                    this.addAttributeModifier(Attributes.ATTACK_DAMAGE,
                            ResourceLocation.fromNamespaceAndPath(GoodPeachMod.MODID, "yandere_attack"),
                            0.5D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
                    this.addAttributeModifier(Attributes.MOVEMENT_SPEED,
                            ResourceLocation.fromNamespaceAndPath(GoodPeachMod.MODID, "yandere_speed"),
                            0.5D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
                }
            });

    private ModEffects() {
    }
}
