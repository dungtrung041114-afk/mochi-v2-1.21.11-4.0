package com.mochiv2.skill;

import com.mochiv2.entity.MochiFxEntity;
import com.mochiv2.util.MochiUtil;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * [Z] Missile Jab: giữ phím để tụ lực (tối đa ~1.2s, thả sớm được), thả để phóng cú đấm bọc bột + lửa.
 * Tụ càng lâu: sát thương và bán kính nổ càng lớn.
 */
public final class MissileJabSkill extends Skill {
    public MissileJabSkill() {
        super(0, "Z", 120, 24);
    }

    @Override
    public void onPress(ServerPlayerEntity player, MochiState state) {
        ServerWorld world = MochiUtil.world(player);
        // Khối cầu bột bám tay (tự biến mất khi thả phím, xem MochiFxEntity.tickChargeSphere)
        MochiFxEntity sphere = Fx.spawn(world, MochiFxEntity.CHARGE_SPHERE, AimUtil.handPos(player), 0, 0, 1f, 0f, 200);
        sphere.setOwner(player.getUuid());
        MochiUtil.sound(world, player.getX(), player.getY(), player.getZ(), SoundEvents.ENTITY_SLIME_SQUISH, 1.0f, 0.5f);
    }

    @Override
    public void tick(ServerPlayerEntity player, MochiState state) {
        if (state.holdSkill != index) return;
        ServerWorld world = MochiUtil.world(player);
        float frac = Math.min(1f, state.holdTicks / (float) maxHoldTicks);
        Vec3d hand = AimUtil.handPos(player);
        ThreadLocalRandom rnd = ThreadLocalRandom.current();

        // Hạt khí hút vào tâm khối cầu: count = 0 -> (dx,dy,dz) là hướng bay
        for (int i = 0; i < 3; i++) {
            Vec3d dir = new Vec3d(rnd.nextGaussian(), rnd.nextGaussian(), rnd.nextGaussian());
            dir = dir.lengthSquared() < 1.0e-6 ? new Vec3d(0, 1, 0) : dir.normalize();
            double radius = 0.9 + 0.5 * frac;
            world.spawnParticles(ParticleTypes.CLOUD,
                    hand.x + dir.x * radius, hand.y + dir.y * radius, hand.z + dir.z * radius,
                    0, -dir.x, -dir.y, -dir.z, 0.1 + 0.1 * frac);
        }
        if (state.holdTicks % 5 == 0) {
            MochiUtil.sound(world, hand.x, hand.y, hand.z, SoundEvents.ENTITY_SLIME_SQUISH, 0.6f, 0.6f + frac);
        }
    }

    @Override
    public void onRelease(ServerPlayerEntity player, MochiState state, int heldTicks) {
        ServerWorld world = MochiUtil.world(player);
        float frac = MathHelper.clamp(heldTicks / (float) maxHoldTicks, 0.2f, 1f);

        Vec3d start = AimUtil.handPos(player);
        AimUtil.Aim aim = AimUtil.trace(player, 40.0);
        Vec3d toAim = aim.point().subtract(start);
        Vec3d dir = toAim.lengthSquared() < 0.25 ? player.getRotationVec(1.0f) : toAim.normalize();

        MochiFxEntity missile = Fx.spawn(world, MochiFxEntity.MISSILE, start,
                AimUtil.yawOf(dir), AimUtil.pitchOf(dir), 1f + 0.6f * frac, frac, 400);
        missile.setOwner(player.getUuid());
        // vận tốc 2.2 block/tick, sát thương 5..14, bán kính nổ 2.2..4, tầm tối đa 42 block
        missile.launch(dir.multiply(2.2), 5f + 9f * frac, 2.2f + 1.8f * frac, 42.0);

        MochiAbility.startCooldown(state, index);
        player.swingHand(Hand.MAIN_HAND);
        MochiUtil.sound(world, start.x, start.y, start.z, SoundEvents.ENTITY_BLAZE_SHOOT, 1.2f, 0.8f);
        MochiUtil.sound(world, start.x, start.y, start.z, SoundEvents.ENTITY_FIREWORK_ROCKET_LAUNCH, 1.0f, 0.7f);
    }
}
