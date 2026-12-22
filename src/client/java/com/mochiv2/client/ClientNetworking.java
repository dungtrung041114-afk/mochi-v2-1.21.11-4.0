package com.mochiv2.client;

import com.mochiv2.network.ClientFxPayload;
import com.mochiv2.network.DodgePayload;
import com.mochiv2.network.RollPayload;
import com.mochiv2.network.StateSyncPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.network.ClientPlayerEntity;

public final class ClientNetworking {
    private ClientNetworking() {}

    public static void register() {
        // Handler chạy trên luồng chính của client nên sửa trạng thái trực tiếp là an toàn
        ClientPlayNetworking.registerGlobalReceiver(StateSyncPayload.ID,
                (payload, context) -> ClientMochiState.apply(payload));

        ClientPlayNetworking.registerGlobalReceiver(DodgePayload.ID, (payload, context) -> {
            ClientPlayerEntity self = context.client().player;
            if (self != null && self.getId() == payload.entityId()) {
                ClientMochiState.flashTicks = ClientMochiState.FLASH_TICKS;
            }
            // Giai đoạn 3: lưu entityId của người khác vào danh sách để renderer vẽ lớp bột mochi
        });

        ClientPlayNetworking.registerGlobalReceiver(ClientFxPayload.ID,
                (payload, context) -> ClientFx.apply(payload));

        ClientPlayNetworking.registerGlobalReceiver(RollPayload.ID,
                (payload, context) -> ClientRollState.set(payload.entityId(), payload.rolling()));

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            ClientMochiState.reset();
            ClientRollState.clear();
            ClientFx.reset();
        });
    }
}
