package com.mochiv2.network;

import com.mochiv2.MochiMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** Client -> Server: người chơi nhấn (pressed=true) hoặc thả (false) phím chiêu số {@code skill} (0..4 = Z,X,C,V,F). */
public record SkillInputPayload(int skill, boolean pressed) implements CustomPayload {
    public static final CustomPayload.Id<SkillInputPayload> ID = new CustomPayload.Id<>(MochiMod.id("skill_input"));
    public static final PacketCodec<RegistryByteBuf, SkillInputPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, SkillInputPayload::skill,
            PacketCodecs.BOOLEAN, SkillInputPayload::pressed,
            SkillInputPayload::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
