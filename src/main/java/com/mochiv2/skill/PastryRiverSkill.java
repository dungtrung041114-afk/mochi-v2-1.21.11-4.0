package com.mochiv2.skill;

import com.mochiv2.entity.MochiFxEntity;
import com.mochiv2.util.MochiUtil;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/**
 * [X] Pastry River: MỘT cột gai bột cao hơn 10 block đâm vọt lên từ vũng mochi ngay tại điểm ngắm (hoặc dưới chân mục tiêu),
 * quanh thân mọc các gai nhỏ. Mọi thứ xảy ra tức thì: sát thương và hất tung ngay tick cast.
 */
public final class PastryRiverSkill extends Skill {
    private static final double RANGE = 24.0;
    private static final float TOWER_HEIGHT = 11.5f;
    private static final double HIT_RADIUS = 2.4;
    private static final float DAMAGE = 13f;

    public PastryRiverSkill() {
        super(1, "X", 200, 0);
    }

    @Override
    public void onPress(ServerPlayerEntity player, MochiState state) {
        ServerWorld world = MochiUtil.world(player);
        AimUtil.Aim aim = AimUtil.trace(player, RANGE);

        Vec3d base;
        if (aim.target() != null) {
            LivingEntity t = aim.target();
            base = new Vec3d(t.getX(), t.getY(), t.getZ());
        } else {
            Vec3d ground = AimUtil.groundBelow(world, player, aim.point(), 12.0);
            base = ground != null ? ground : aim.point();
        }

        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        // Vũng mochi bên dưới + cột gai + sóng áp lực: tất cả xuất hiện ngay lập tức
        Fx.spawn(world, MochiFxEntity.PUDDLE, base.add(0, 0.02, 0), 0, 0, 3.4f, 3f, 70);
        Fx.spawn(world, MochiFxEntity.TOWER, base.add(0, 0.02, 0), 0, 0, TOWER_HEIGHT, rnd.nextFloat() * 100f, 40);
        Fx.spawn(world, MochiFxEntity.SHOCK_RING, base.add(0, 0.05, 0), 0, 0, 4.2f, 0f, 10);

        // Sát thương + hất tung những ai đứng trên điểm đâm
        Box box = new Box(base.x - HIT_RADIUS, base.y - 1.0, base.z - HIT_RADIUS,
                base.x + HIT_RADIUS, base.y + 3.0, base.z + HIT_RADIUS);
        for (Entity e : world.getOtherEntities(player, box)) {
            if (!Combat.canHit(player, e)) continue;
            double dx = e.getX() - base.x;
            double dz = e.getZ() - base.z;
            if (dx * dx + dz * dz > HIT_RADIUS * HIT_RADIUS) continue;
            LivingEntity target = (LivingEntity) e;
            Combat.hit(world, player, target, DAMAGE);
            Vec3d v = target.getVelocity();
            Combat.setVelocity(target, new Vec3d(v.x * 0.2, 1.5, v.z * 0.2));
        }

        world.spawnParticles(ParticleTypes.EXPLOSION, base.x, base.y + 0.5, base.z, 4, 1.0, 0.3, 1.0, 0);
        world.spawnParticles(ParticleTypes.CLOUD, base.x, base.y + 0.3, base.z, 50, 1.6, 0.3, 1.6, 0.18);
        FxSignals.shake(world, base, 32, 0.8f, 8);

        MochiAbility.startCooldown(state, index);
        player.swingHand(Hand.MAIN_HAND);
        MochiUtil.sound(world, base.x, base.y, base.z, SoundEvents.ENTITY_GENERIC_EXPLODE, 1.6f, 1.3f);
        MochiUtil.sound(world, base.x, base.y, base.z, SoundEvents.BLOCK_SLIME_BLOCK_BREAK, 2.0f, 0.5f);
        MochiUtil.sound(world, player.getX(), player.getY(), player.getZ(), SoundEvents.ENTITY_SLIME_SQUISH, 1.2f, 0.6f);
    }
}
