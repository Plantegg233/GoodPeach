package com.goodpeach.net;

import com.goodpeach.GoodPeachMod;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.UUID;

@EventBusSubscriber(modid = GoodPeachMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class ModNetwork {
    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(BewitchPullPayload.TYPE, BewitchPullPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> com.goodpeach.client.ClientBewitchPull.set(payload.caster())));
    }

    public static void sendPull(ServerPlayer player, UUID caster) {
        PacketDistributor.sendToPlayer(player, new BewitchPullPayload(caster == null ? BewitchPullPayload.NONE : caster));
    }

    private ModNetwork() {
    }
}
