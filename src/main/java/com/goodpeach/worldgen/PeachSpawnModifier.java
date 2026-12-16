package com.goodpeach.worldgen;

import com.goodpeach.registry.ModBiomeModifiers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.MobSpawnSettingsBuilder;
import net.neoforged.neoforge.common.world.ModifiableBiomeInfo;

import java.util.List;

/**
 * Scales the existing spawn weights of a biome and then adds entries of its own.
 * <p>
 * The stock {@code neoforge:add_spawns} modifier can only append entries, which cannot express "the wizard peach is
 * one eighth of all creatures": the vanilla weights of the biome have to grow by the same factor first. Doing that with
 * a remove + add pair does not work either, because the {@link Phase#ADD} phase runs before {@link Phase#REMOVE}, so
 * the freshly added entries would be removed again. Hence this modifier, which runs in the {@link Phase#MODIFY} phase
 * and multiplies the weights that are already there.
 */
public record PeachSpawnModifier(HolderSet<Biome> biomes, int scale, List<MobSpawnSettings.SpawnerData> spawners)
        implements BiomeModifier {
    public static final MapCodec<PeachSpawnModifier> CODEC = RecordCodecBuilder.mapCodec(builder -> builder.group(
            Biome.LIST_CODEC.fieldOf("biomes").forGetter(PeachSpawnModifier::biomes),
            Codec.intRange(1, 64).fieldOf("scale").forGetter(PeachSpawnModifier::scale),
            MobSpawnSettings.SpawnerData.CODEC.listOf().fieldOf("spawners").forGetter(PeachSpawnModifier::spawners)
    ).apply(builder, PeachSpawnModifier::new));

    @Override
    public void modify(Holder<Biome> biome, Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {
        if (phase != Phase.MODIFY || !this.biomes.contains(biome)) {
            return;
        }
        MobSpawnSettingsBuilder spawns = builder.getMobSpawnSettings();
        for (MobCategory category : MobCategory.values()) {
            List<MobSpawnSettings.SpawnerData> entries = spawns.getSpawner(category);
            if (entries.isEmpty()) {
                continue;
            }
            for (int i = 0; i < entries.size(); i++) {
                MobSpawnSettings.SpawnerData entry = entries.get(i);
                // The int constructor is (type, weight, minCount, maxCount); the accessors are the other way round.
                entries.set(i, new MobSpawnSettings.SpawnerData(entry.type, entry.getWeight().asInt() * this.scale,
                        entry.minCount, entry.maxCount));
            }
        }
        for (MobSpawnSettings.SpawnerData spawner : this.spawners) {
            spawns.addSpawn(MobCategory.CREATURE, spawner);
        }
    }

    @Override
    public MapCodec<? extends BiomeModifier> codec() {
        return ModBiomeModifiers.PEACH_SPAWNS.get();
    }
}
