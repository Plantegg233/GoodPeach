package com.goodpeach.registry;

import com.goodpeach.GoodPeachMod;
import com.goodpeach.entity.GoodPeachEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, GoodPeachMod.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<GoodPeachEntity>> WIZARD_PEACH =
            ENTITY_TYPES.register("wizard_peach", () -> EntityType.Builder
                    .of(GoodPeachEntity::new, MobCategory.CREATURE)
                    .sized(0.9F, 1.0F)
                    .eyeHeight(0.25F)
                    .clientTrackingRange(10)
                    .build("wizard_peach"));

    private ModEntities() {
    }
}
