package com.mochiv2.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Điều khiển chuyển động khi đang lăn (chiêu F). Người chơi do client tự mô phỏng vị trí nên phải đặt vận tốc ở đây:
 * lăn theo hướng nhìn, bỏ qua WASD; trên mặt nước thì bám mặt nước để chạy không chìm.
 * Gọi ở START_CLIENT_TICK để vận tốc này được dùng ngay cho bước di chuyển của tick đó.
 */
public final class MochiRollClient {
    private MochiRollClient() {}

    private static final double SPEED = 0.95; // block/tick (~19 block/giây)

    public static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null || !ClientRollState.isRolling(player.getId())) return;

        Vec3d look = player.getRotationVec(1.0f);
        double len = Math.sqrt(look.x * look.x + look.z * look.z);
        if (len < 1.0e-4) return;
        double vx = look.x / len * SPEED;
        double vz = look.z / len * SPEED;
        double vy = player.getVelocity().y;

        BlockPos at = BlockPos.ofFloored(player.getX(), player.getY() - 0.1, player.getZ());
        FluidState fluid = client.world.getFluidState(at);
        if (fluid.isIn(FluidTags.WATER)) {
            // Kéo nhẹ về đúng độ cao mặt nước
            double surface = at.getY() + fluid.getHeight(client.world, at);
            vy = MathHelper.clamp((surface - player.getY()) * 0.6, -0.15, 0.35);
            player.fallDistance = 0;
        }
        player.setVelocity(vx, vy, vz);
    }
}
