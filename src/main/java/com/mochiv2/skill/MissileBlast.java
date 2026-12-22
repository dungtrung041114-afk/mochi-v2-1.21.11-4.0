package com.mochiv2.skill;

import com.mochiv2.entity.MochiFxEntity;
import com.mochiv2.util.MochiUtil;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** Vụ nổ của Missile Jab: sát thương vùng + cháy ngắn + hất văng, KHÔNG phá block thật. */
public final class MissileBlast {
    private MissileBlast() {}

    public static void explode(ServerWorld world, ServerPlayerEntity owner, Entity context, Vec3d pos,
                               float damage, float radius, LivingEntity directHit) {
        ThreadLocalRandom rnd = ThreadLocalRandom.current();

        if (owner != null) {
            Box area = new Box(pos, pos).expand(radius);
            for (Entity e : world.getOtherEntities(owner, area)) {
                if (!Combat.canHit(owner, e)) continue;
                LivingEntity target = (LivingEntity) e;
                double dist = new Vec3d(target.getX(), target.getBodyY(0.5), target.getZ()).distanceTo(pos);
                if (dist > radius && target != directHit) continue;
                float falloff = target == directHit ? 1f : (float) (1.0 - 0.5 * Math.min(1.0, dist / radius));
                Combat.hit(world, owner, target, damage * falloff);
                Combat.knockAway(pos, target, 1.3 * falloff + 0.3);
                Combat.lift(target, 0.45 * falloff);
                target.setOnFireFor(3f);
            }
        }

        // Cầu lửa 3D + hạt vanilla
        Fx.spawn(world, MochiFxEntity.FIREBALL, pos, 0, 0, radius * 1.1f, 0f, 12);
        world.spawnParticles(ParticleTypes.EXPLOSION, pos.x, pos.y, pos.z, 6, radius * 0.4, radius * 0.3, radius * 0.4, 0);
        world.spawnParticles(ParticleTypes.FLAME, pos.x, pos.y, pos.z, 70, radius * 0.5, radius * 0.4, radius * 0.5, 0.15);
        world.spawnParticles(ParticleTypes.LARGE_SMOKE, pos.x, pos.y, pos.z, 25, radius * 0.5, radius * 0.4, radius * 0.5, 0.04);
        // Cột khói dày bốc lên: count = 0 nghĩa là (0,1,0) là hướng bay nhân với speed
        for (int i = 0; i < 12; i++) {
            world.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.x + rnd.nextDouble(-0.4, 0.4), pos.y + i * 0.35,
                    pos.z + rnd.nextDouble(-0.4, 0.4), 0, 0, 1, 0, 0.05 + rnd.nextDouble() * 0.05);
        }
        BlockState ground = world.getBlockState(BlockPos.ofFloored(pos.x, pos.y - 0.3, pos.z));
        if (!ground.isAir()) {
            world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, ground),
                    pos.x, pos.y + 0.2, pos.z, 50, radius * 0.5, 0.3, radius * 0.5, 0.25);
        }

        // Vũng bột văng rải rác quanh điểm nổ
        int splats = 5 + (int) radius;
        for (int i = 0; i < splats; i++) {
            double a = rnd.nextDouble(Math.PI * 2);
            double d = 0.6 + rnd.nextDouble() * radius * 1.4;
            Vec3d g = AimUtil.groundBelow(world, context, pos.add(Math.cos(a) * d, 0.5, Math.sin(a) * d), 6.0);
            if (g != null) {
                Fx.spawn(world, MochiFxEntity.PUDDLE, g.add(0, 0.02, 0), 0, 0, 0.45f + rnd.nextFloat() * 0.8f, 3f, 70);
            }
        }

        MochiUtil.sound(world, pos.x, pos.y, pos.z, SoundEvents.ENTITY_GENERIC_EXPLODE, 2.0f, 0.8f);
        MochiUtil.sound(world, pos.x, pos.y, pos.z, SoundEvents.ENTITY_SLIME_SQUISH, 1.5f, 0.6f);
    }
}
