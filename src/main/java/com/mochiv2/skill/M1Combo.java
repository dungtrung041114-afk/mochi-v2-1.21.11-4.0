package com.mochiv2.skill;

import com.mochiv2.entity.MochiFxEntity;
import com.mochiv2.util.MochiUtil;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

/**
 * [M1] Unstoppable Donuts: combo 3 nhịp.
 * Nhịp 1 donut bên phải, nhịp 2 bên trái, nhịp 3 (finisher) cả hai bên + sóng áp lực.
 * Mỗi donut phóng một cánh tay Haki dài tới điểm ngắm (tối đa ~15 block).
 */
public final class M1Combo {
    private M1Combo() {}

    private static final float[] DAMAGE = {4f, 4f, 7f};
    private static final double[] KNOCKBACK = {0.35, 0.35, 1.6};
    private static final int[] DELAY = {8, 8, 14};   // tick chờ trước khi đánh nhịp tiếp
    private static final int COMBO_WINDOW = 30;      // quá 1.5s không đánh thì về nhịp 1
    private static final double RANGE = 14.5;

    public static void perform(ServerPlayerEntity player, MochiState state) {
        if (state.holdSkill >= 0 || state.m1Cooldown > 0 || state.invulnerable || state.casting) return;
        if (!player.getMainHandStack().isEmpty()) return; // M1 chỉ dùng khi tay không

        int step = state.comboResetTicks > 0 ? state.comboStep : 0;
        boolean finisher = step == 2;
        ServerWorld world = MochiUtil.world(player);
        ThreadLocalRandom rnd = ThreadLocalRandom.current();

        AimUtil.Aim aim = AimUtil.trace(player, RANGE);
        Vec3d eye = player.getEyePos();
        Vec3d look = player.getRotationVec(1.0f);
        Vec3d right = AimUtil.right(look);
        float[] sides = finisher ? new float[] {1f, -1f} : new float[] {step == 0 ? 1f : -1f};

        for (float side : sides) {
            Vec3d donut = eye.add(look.multiply(0.9)).add(right.multiply(1.25 * side)).add(0, -0.3, 0);
            Vec3d toAim = aim.point().subtract(donut);
            double dist = toAim.length();
            Vec3d dir = dist < 1.0e-3 ? look : toAim.multiply(1.0 / dist);
            float armLength = (float) Math.max(4.0, Math.min(15.5, dist + 0.6));
            Fx.spawn(world, MochiFxEntity.DONUT_PUNCH, donut, AimUtil.yawOf(dir), AimUtil.pitchOf(dir),
                    armLength, finisher ? 1f : 0f, 14);

            // 2-3 vũng bột trắng dẹt rơi xuống đất dưới donut
            int puddles = finisher ? 2 : 3;
            for (int i = 0; i < puddles; i++) {
                Vec3d spot = donut.add(rnd.nextDouble(-0.9, 0.9), 0, rnd.nextDouble(-0.9, 0.9));
                Vec3d g = AimUtil.groundBelow(world, player, spot, 6.0);
                if (g != null) {
                    Fx.spawn(world, MochiFxEntity.PUDDLE, g.add(0, 0.02, 0), 0, 0, 0.3f + rnd.nextFloat() * 0.3f, 4f, 36);
                }
            }
        }

        // Sát thương lên mục tiêu ở tâm ngắm
        LivingEntity target = aim.target();
        if (target != null) {
            Vec3d from = new Vec3d(player.getX(), player.getY(), player.getZ());
            Combat.hit(world, player, target, DAMAGE[step]);
            Combat.knockAway(from, target, KNOCKBACK[step]);
            if (finisher) Combat.lift(target, 0.4);
        }

        Vec3d p = aim.point();
        world.spawnParticles(ParticleTypes.CLOUD, p.x, p.y, p.z, finisher ? 30 : 10, 0.4, 0.4, 0.4, 0.06);
        world.spawnParticles(ParticleTypes.CRIT, p.x, p.y, p.z, finisher ? 25 : 8, 0.4, 0.4, 0.4, 0.3);
        if (finisher) {
            Vec3d g = AimUtil.groundBelow(world, player, p, 6.0);
            Vec3d ringPos = (g != null ? g : p).add(0, 0.05, 0);
            Fx.spawn(world, MochiFxEntity.SHOCK_RING, ringPos, 0, 0, 3.2f, 0f, 10);
            world.spawnParticles(ParticleTypes.EXPLOSION, p.x, p.y, p.z, 3, 0.4, 0.3, 0.4, 0);
            MochiUtil.sound(world, p.x, p.y, p.z, SoundEvents.ENTITY_GENERIC_EXPLODE, 0.8f, 1.4f);
        }
        MochiUtil.sound(world, player.getX(), player.getY(), player.getZ(), SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, 1.0f, 0.9f + 0.1f * step);
        MochiUtil.sound(world, player.getX(), player.getY(), player.getZ(), SoundEvents.ENTITY_SLIME_SQUISH, 1.0f, 1.2f);

        player.swingHand(Hand.MAIN_HAND);
        state.comboStep = (step + 1) % 3;
        state.comboResetTicks = COMBO_WINDOW;
        state.m1Cooldown = DELAY[step];
    }
}
