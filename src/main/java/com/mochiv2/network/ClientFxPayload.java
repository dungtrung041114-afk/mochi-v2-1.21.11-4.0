package com.mochiv2.network;

import com.mochiv2.MochiMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** Server -> Client: hiệu ứng màn hình. kind 0 = rung camera (value = biên độ), 1 = Impact Frame, 2 = nới FOV (value = hệ số). */
public record ClientFxPayload(int kind, float value, int ticks) implements CustomPayload {
    public static final int SHAKE = 0;
    public static final int IMPACT_FRAME = 1;
    public static final int FOV = 2;

    public static final CustomPayload.Id<ClientFxPayload> ID = new CustomPayload.Id<>(MochiMod.id("client_fx"));
    public static final PacketCodec<RegistryByteBuf, ClientFxPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, ClientFxPayload::kind,
            PacketCodecs.FLOAT, ClientFxPayload::value,
            PacketCodecs.VAR_INT, ClientFxPayload::ticks,
            ClientFxPayload::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
