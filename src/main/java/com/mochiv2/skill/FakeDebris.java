package com.mochiv2.skill;

import com.mochiv2.entity.MochiEntities;
import com.mochiv2.entity.MochiFxEntity;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Mảnh địa hình 3D giả: lấy đúng BlockState mặt đất, bay lên xoay lộn rồi chìm đi. KHÔNG đụng tới block thật. */
public final class FakeDebris {
    private FakeDebris() {}

    /** Bắn tung {@code count} mảnh từ tâm va chạm. */
    public static void burst(ServerWorld world, Entity context, Vec3d center, int count, double power) {
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        Vec3d ground = AimUtil.groundBelow(world, context, center, 8.0);
        double groundY = ground != null ? ground.y : center.y;
        BlockState state = groundState(world, center.x, groundY, center.z);
        for (int i = 0; i < count; i++) {
            double a = rnd.nextDouble(Math.PI * 2);
            double h = (0.15 + rnd.nextDouble() * 0.45) * power;
            Vec3d vel = new Vec3d(Math.cos(a) * h, (0.45 + rnd.nextDouble() * 0.6) * power, Math.sin(a) * h);
            MochiFxEntity d = spawn(world, center.add(Math.cos(a) * 0.4, 0.2, Math.sin(a) * 0.4), state,
                    0.35f + rnd.nextFloat() * 0.3f, 0f, 70);
            d.launchDebris(vel, groundY);
        }
    }

    /** Vòng miệng hố: các khối nhô lên quanh tâm rồi từ từ chìm xuống. */
    public static void crater(ServerWorld world, Entity context, Vec3d center, double radius, int count) {
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        for (int i = 0; i < count; i++) {
            double a = i * Math.PI * 2 / count + rnd.nextDouble() * 0.2;
            double r = radius + rnd.nextDouble() * 0.8;
            Vec3d spot = new Vec3d(center.x + Math.cos(a) * r, center.y, center.z + Math.sin(a) * r);
            Vec3d ground = AimUtil.groundBelow(world, context, spot.add(0, 2, 0), 6.0);
            double gy = ground != null ? ground.y : center.y;
            BlockState state = groundState(world, spot.x, gy, spot.z);
            spawn(world, new Vec3d(spot.x, gy, spot.z), state, 0.7f + rnd.nextFloat() * 0.5f, 1f, 56);
        }
    }

    private static MochiFxEntity spawn(ServerWorld world, Vec3d pos, BlockState state, float scale, float mode, int life) {
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        MochiFxEntity e = new MochiFxEntity(MochiEntities.FX, world);
        e.setPosition(pos);
        // yaw/pitch lưu hạt giống quay lộn nhào
        e.setup(MochiFxEntity.DEBRIS, rnd.nextFloat() * 100f, rnd.nextFloat() * 100f, scale, mode, life);
        e.setDebrisState(state);
        world.spawnEntity(e);
        return e;
    }

    private static BlockState groundState(ServerWorld world, double x, double groundY, double z) {
        BlockState state = world.getBlockState(BlockPos.ofFloored(x, groundY - 0.3, z));
        return state.isAir() || !state.getFluidState().isEmpty() ? Blocks.DIRT.getDefaultState() : state;
    }
}
