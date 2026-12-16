package com.goodpeach.registry;

import com.goodpeach.GoodPeachMod;
import com.goodpeach.worldgen.PeachSpawnModifier;
import com.mojang.serialization.MapCodec;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Serializers for the mod's own biome modifiers. */
public final class ModBiomeModifiers {
    public static final DeferredRegister<MapCodec<? extends BiomeModifier>> BIOME_MODIFIER_SERIALIZERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS, GoodPeachMod.MODID);

    public static final DeferredHolder<MapCodec<? extends BiomeModifier>, MapCodec<PeachSpawnModifier>> PEACH_SPAWNS =
            BIOME_MODIFIER_SERIALIZERS.register("peach_spawns", () -> PeachSpawnModifier.CODEC);

    private ModBiomeModifiers() {
    }
}
