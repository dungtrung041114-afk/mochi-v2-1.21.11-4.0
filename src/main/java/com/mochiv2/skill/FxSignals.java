package com.mochiv2.skill;

import com.mochiv2.network.ClientFxPayload;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

/** Gửi hiệu ứng màn hình (rung camera, Impact Frame, FOV) cho người chơi ở gần một điểm. */
public final class FxSignals {
    private FxSignals() {}

    public static void shake(ServerWorld world, Vec3d pos, double radius, float amplitude, int ticks) {
        send(world, pos, radius, new ClientFxPayload(ClientFxPayload.SHAKE, amplitude, ticks));
    }

    public static void impactFrame(ServerWorld world, Vec3d pos, double radius, int ticks) {
        send(world, pos, radius, new ClientFxPayload(ClientFxPayload.IMPACT_FRAME, 1f, ticks));
    }

    public static void fov(ServerPlayerEntity player, float scale, int ticks) {
        ServerPlayNetworking.send(player, new ClientFxPayload(ClientFxPayload.FOV, scale, ticks));
    }

    private static void send(ServerWorld world, Vec3d pos, double radius, ClientFxPayload payload) {
        for (ServerPlayerEntity p : PlayerLookup.around(world, pos, radius)) {
            ServerPlayNetworking.send(p, payload);
        }
    }
}
