package com.mochiv2.network;

import com.mochiv2.MochiConstants;
import com.mochiv2.MochiMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

/** Server -> Client: trạng thái năng lực để HUD hiển thị (hồi chiêu, thanh né, thanh tụ lực). */
public record StateSyncPayload(boolean active, int[] cooldowns, float dodge, int holdSkill, int holdTicks)
        implements CustomPayload {
    public static final CustomPayload.Id<StateSyncPayload> ID = new CustomPayload.Id<>(MochiMod.id("state_sync"));
    public static final PacketCodec<RegistryByteBuf, StateSyncPayload> CODEC =
            PacketCodec.of(StateSyncPayload::write, StateSyncPayload::read);

    private void write(RegistryByteBuf buf) {
        buf.writeBoolean(active);
        for (int i = 0; i < MochiConstants.SKILL_COUNT; i++) {
            buf.writeVarInt(cooldowns[i]);
        }
        buf.writeFloat(dodge);
        buf.writeVarInt(holdSkill + 1); // +1 để -1 (không giữ) thành 0, tiết kiệm byte
        buf.writeVarInt(holdTicks);
    }

    private static StateSyncPayload read(RegistryByteBuf buf) {
        boolean active = buf.readBoolean();
        int[] cd = new int[MochiConstants.SKILL_COUNT];
        for (int i = 0; i < cd.length; i++) {
            cd[i] = buf.readVarInt();
        }
        float dodge = buf.readFloat();
        int holdSkill = buf.readVarInt() - 1;
        int holdTicks = buf.readVarInt();
        return new StateSyncPayload(active, cd, dodge, holdSkill, holdTicks);
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
