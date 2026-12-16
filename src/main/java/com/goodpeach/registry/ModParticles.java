package com.goodpeach.registry;

import com.goodpeach.GoodPeachMod;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Particle types added by the mod. */
public final class ModParticles {

    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, GoodPeachMod.MODID);

    /** Tiny white spark that hangs in the air around an enchanted wizard hat. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> HAT_SPARK =
            PARTICLES.register("hat_spark", () -> new SimpleParticleType(false));

    private ModParticles() {
    }
}
