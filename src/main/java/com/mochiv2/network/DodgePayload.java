package com.mochiv2.network;

import com.mochiv2.MochiMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

/** Server -> Client: thực thể {@code entityId} vừa né đòn (giai đoạn 3 sẽ dùng để vẽ lớp bột mochi quanh người). */
public record DodgePayload(int entityId) implements CustomPayload {
    public static final CustomPayload.Id<DodgePayload> ID = new CustomPayload.Id<>(MochiMod.id("dodge"));
    public static final PacketCodec<RegistryByteBuf, DodgePayload> CODEC =
            PacketCodec.of(DodgePayload::write, DodgePayload::read);

    private void write(RegistryByteBuf buf) {
        buf.writeVarInt(entityId);
    }

    private static DodgePayload read(RegistryByteBuf buf) {
        return new DodgePayload(buf.readVarInt());
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
