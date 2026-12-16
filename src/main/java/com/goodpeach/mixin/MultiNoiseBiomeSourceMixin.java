package com.goodpeach.mixin;

import com.goodpeach.worldgen.PeachColonyWorldgen;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * NeoForge 1.21.1 has no API for adding biomes to the overworld, and the overworld climate point list is built from
 * hardcoded Java ({@code OverworldBiomeBuilder}) that is also replayed while the vanilla registry snapshot is created,
 * so patching that builder poisons the vanilla data bootstrap.
 * <p>
 * Instead the biome is swapped at lookup time: {@link PeachColonyWorldgen#colonyOrNull(int, int)} decides from the
 * world seed whether a column belongs to a warm deep-ocean island, and only then is the colony biome returned. No point
 * list is rewritten, and every other column (including all cave and underground biomes) keeps vanilla behaviour.
 */
@Mixin(MultiNoiseBiomeSource.class)
public class MultiNoiseBiomeSourceMixin {
    @Inject(
            method = "getNoiseBiome(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;",
            at = @At("RETURN"),
            cancellable = true
    )
    private void goodpeach$peachColony(int quartX, int quartY, int quartZ, Climate.Sampler sampler,
                                       CallbackInfoReturnable<Holder<Biome>> cir) {
        Holder<Biome> vanilla = cir.getReturnValue();
        if (vanilla == null) {
            return;
        }
        int blockY = QuartPos.toBlock(quartY);
        // Keep the underground vanilla so caves keep their own biomes, but cover everything above the sea floor region.
        // The upper bound must not stop at the island: vanilla picks the biome for chunk-generation animal spawning at
        // getMaxBuildHeight() - 1 (y=319), so a narrow window there would hand the spawner the plain ocean biome and no
        // colony animal would ever spawn at chunk generation.
        if (blockY < PeachColonyWorldgen.SEA_LEVEL - 24) {
            return;
        }
        // The geometry test below already requires the cell to sit in warm deep water, so the vanilla result is not
        // used as a filter: above sea level the vanilla lookup reports a shallow ocean or a shore, and keeping those
        // would leave the island surface (and a few blocks around it) in the vanilla biome.
        // Biomes are stored per 4x4x4 quart cell, so decide from the centre of that cell instead of its corner to
        // keep the border symmetric in every direction.
        Holder<Biome> colony = PeachColonyWorldgen.colonyOrNull(QuartPos.toBlock(quartX) + 2, QuartPos.toBlock(quartZ) + 2);
        if (colony != null) {
            cir.setReturnValue(colony);
        }
    }

    /**
     * The chunk generator drops every biome that is not reported by {@code possibleBiomes()} before it runs decoration
     * steps, so a biome that only exists at lookup time would never receive its features.
     */
    @Inject(method = "collectPossibleBiomes", at = @At("RETURN"), cancellable = true)
    private void goodpeach$reportColonyBiome(CallbackInfoReturnable<java.util.stream.Stream<Holder<Biome>>> cir) {
        Holder<Biome> colony = PeachColonyWorldgen.colonyHolder();
        if (colony == null) {
            return;
        }
        cir.setReturnValue(java.util.stream.Stream.concat(cir.getReturnValue(), java.util.stream.Stream.of(colony)));
    }
}
