package com.goodpeach.net;

import com.goodpeach.GoodPeachMod;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * Tells the client which entity its bewitchment is bound to, so the camera can be pulled
 * towards it. An all-zero UUID clears the binding.
 */
public record BewitchPullPayload(UUID caster) implements CustomPacketPayload {
    public static final UUID NONE = new UUID(0L, 0L);

    public static final CustomPacketPayload.Type<BewitchPullPayload> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(GoodPeachMod.MODID, "bewitch_pull"));

    public static final StreamCodec<FriendlyByteBuf, BewitchPullPayload> STREAM_CODEC =
            StreamCodec.composite(UUIDUtil.STREAM_CODEC, BewitchPullPayload::caster, BewitchPullPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
