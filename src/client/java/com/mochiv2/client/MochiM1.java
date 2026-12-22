package com.mochiv2.client;

import com.mochiv2.network.M1Payload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.minecraft.util.hit.HitResult;

/**
 * [M1] Chặn cú đánh vanilla khi đã thức tỉnh + tay không + không nhắm vào block (để vẫn đào được block),
 * thay bằng gói tin M1 gửi lên server. Server tự giới hạn tốc độ combo nên giữ chuột vẫn đánh liên tục.
 */
public final class MochiM1 {
    private MochiM1() {}

    public static void register() {
        ClientPreAttackCallback.EVENT.register((client, player, clickCount) -> {
            if (!ClientMochiState.active || !player.getMainHandStack().isEmpty()) return false;
            HitResult target = client.crosshairTarget;
            if (target != null && target.getType() == HitResult.Type.BLOCK) return false;

            // Sự kiện bắn cả khi nhấn lẫn khi giữ: nhấn thì gửi ngay, giữ thì gửi mỗi 4 tick
            if (clickCount > 0 || player.age % 4 == 0) {
                ClientPlayNetworking.send(new M1Payload());
            }
            return true; // hủy đòn đánh vanilla
        });
    }
}
