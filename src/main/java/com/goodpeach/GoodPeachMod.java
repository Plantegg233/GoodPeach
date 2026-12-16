package com.goodpeach;

import com.goodpeach.registry.ModBiomeModifiers;
import com.goodpeach.registry.ModCreativeTabs;
import com.goodpeach.registry.ModEffects;
import com.goodpeach.registry.ModEntities;
import com.goodpeach.registry.ModFeatures;
import com.goodpeach.registry.ModItems;
import com.goodpeach.registry.ModParticles;
import com.goodpeach.registry.ModSoundEvents;
import com.goodpeach.registry.ModStructures;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(GoodPeachMod.MODID)
public class GoodPeachMod {
    public static final String MODID = "goodpeach";

    public GoodPeachMod(IEventBus modEventBus, ModContainer modContainer) {
        ModEntities.ENTITY_TYPES.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModParticles.PARTICLES.register(modEventBus);
        ModEffects.EFFECTS.register(modEventBus);
        ModFeatures.FEATURES.register(modEventBus);
        ModSoundEvents.SOUND_EVENTS.register(modEventBus);
        ModStructures.STRUCTURE_TYPES.register(modEventBus);
        ModStructures.STRUCTURE_PIECE_TYPES.register(modEventBus);
        ModCreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);
        ModBiomeModifiers.BIOME_MODIFIER_SERIALIZERS.register(modEventBus);
    }
}
