package com.goodpeach.client;

import com.goodpeach.GoodPeachMod;
import com.goodpeach.registry.ModParticles;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/** Client-side particle providers. */
@EventBusSubscriber(modid = GoodPeachMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientParticles {

    @SubscribeEvent
    public static void onRegisterProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.HAT_SPARK.get(), HatSparkParticle.Provider::new);
    }

    private ClientParticles() {
    }
}
