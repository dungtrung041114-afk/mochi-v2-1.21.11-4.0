package com.mochiv2.network;

import com.mochiv2.skill.MochiAbility;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class MochiNetworking {
    private MochiNetworking() {}

    /** Phải gọi ở cả server lẫn client (nằm trong main init nên luôn đúng). */
    public static void registerPayloads() {
        PayloadTypeRegistry.playC2S().register(SkillInputPayload.ID, SkillInputPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(M1Payload.ID, M1Payload.CODEC);
        PayloadTypeRegistry.playS2C().register(StateSyncPayload.ID, StateSyncPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(DodgePayload.ID, DodgePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(RollPayload.ID, RollPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(ClientFxPayload.ID, ClientFxPayload.CODEC);
    }

    public static void registerServerReceivers() {
        // Handler chạy trên luồng server; MochiAbility.handleInput tự kiểm tra hợp lệ (chống gói tin giả)
        ServerPlayNetworking.registerGlobalReceiver(SkillInputPayload.ID,
                (payload, context) -> MochiAbility.handleInput(context.player(), payload.skill(), payload.pressed()));

        ServerPlayNetworking.registerGlobalReceiver(M1Payload.ID,
                (payload, context) -> MochiAbility.handleM1(context.player()));
    }
}
