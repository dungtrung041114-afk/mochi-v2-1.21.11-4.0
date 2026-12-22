package com.mochiv2.network;

import com.mochiv2.MochiMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

/** Client -> Server: người chơi bấm chuột trái (M1). Không có dữ liệu kèm theo. */
public record M1Payload() implements CustomPayload {
    public static final CustomPayload.Id<M1Payload> ID = new CustomPayload.Id<>(MochiMod.id("m1"));
    public static final PacketCodec<RegistryByteBuf, M1Payload> CODEC = PacketCodec.unit(new M1Payload());

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
