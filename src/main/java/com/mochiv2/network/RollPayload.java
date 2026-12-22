package com.mochiv2.network;

import com.mochiv2.MochiMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** Server -> Client: người chơi {@code entityId} bắt đầu / kết thúc biến thành bánh xe donut (chiêu F). */
public record RollPayload(int entityId, boolean rolling) implements CustomPayload {
    public static final CustomPayload.Id<RollPayload> ID = new CustomPayload.Id<>(MochiMod.id("roll"));
    public static final PacketCodec<RegistryByteBuf, RollPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, RollPayload::entityId,
            PacketCodecs.BOOLEAN, RollPayload::rolling,
            RollPayload::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
