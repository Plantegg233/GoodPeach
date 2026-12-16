package com.goodpeach.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/**
 * A small white spark with no gravity at all: it stays where it spawned and only wanders slowly, which is what the
 * enchantment look around a worn hat needs. Vanilla firework sparks carry a gravity of 0.1 and always fall.
 */
public class HatSparkParticle extends TextureSheetParticle {

    private final SpriteSet sprites;

    protected HatSparkParticle(ClientLevel level, double x, double y, double z,
                               double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z, vx, vy, vz);
        this.sprites = sprites;
        this.gravity = 0.0F;
        this.friction = 0.94F;
        this.hasPhysics = false;
        this.lifetime = 30 + this.random.nextInt(18);
        this.quadSize = 0.055F;
        this.setColor(1.0F, 1.0F, 1.0F);
        // A particle whose definition JSON is missing still gets a sprite set, but its frame list stays null until the
        // texture atlas is stitched. Never let that take the client down.
        this.pickSpriteSafely();
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    private void pickSpriteSafely() {
        try {
            this.setSpriteFromAge(this.sprites);
        } catch (RuntimeException ignored) {
            // atlas not stitched yet -- the next tick will try again
        }
    }

    @Override
    public void tick() {
        super.tick();
        this.pickSpriteSafely();
    }

    /** Always fully lit, otherwise the sparks vanish in shadow. */
    @Override
    public int getLightColor(float partialTick) {
        return 0xF000F0;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {

        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double vx, double vy, double vz) {
            return new HatSparkParticle(level, x, y, z, vx, vy, vz, this.sprites);
        }
    }
}
