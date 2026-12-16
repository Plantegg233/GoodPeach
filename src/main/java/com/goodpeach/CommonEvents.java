package com.goodpeach;

import com.goodpeach.registry.ModEntities;
import com.goodpeach.registry.ModItems;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

@EventBusSubscriber(modid = GoodPeachMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class CommonEvents {
    @SubscribeEvent
    public static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(com.goodpeach.item.WizardHatDispenseBehavior::register);
    }

    @SubscribeEvent
    public static void createAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.WIZARD_PEACH.get(), Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 6.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .build());
    }

    @SubscribeEvent
    public static void registerSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(ModEntities.WIZARD_PEACH.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, spawnType, pos, random) -> {
                    for (int i = 1; i <= 3; i++) {
                        if (level.getBlockState(pos.above(i)).is(BlockTags.LEAVES)) {
                            return true;
                        }
                    }
                    return random.nextFloat() < 0.8F;
                },
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        // Allays normally only appear from an evoker or a spawn egg, so vanilla never gave them a spawn placement.
        // The colony biome lists them as a natural spawn, so they need a rule here or they would spawn mid-air.
        event.register(net.minecraft.world.entity.EntityType.ALLAY,
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, spawnType, pos, random) -> level.getBlockState(pos.below()).is(BlockTags.ANIMALS_SPAWNABLE_ON)
                        && level.getRawBrightness(pos, 0) > 8,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private CommonEvents() {
    }
}
