package com.mochiv2.skill;

import com.mochiv2.entity.MochiFxEntity;
import com.mochiv2.util.MochiUtil;
import java.util.ArrayList;
import java.util.List;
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

/**
 * [V] Dough Fist Fusillade (~4 giây). Giữ phím để tâm đòn bám theo tâm ngắm (tối đa 4s), bấm nhanh thì chạy trọn chuỗi.
 *  - 0-16 tick: 8 vòng donut khổng lồ lần lượt mở thành mái vòm trên không, lỗ chĩa xuống tâm
 *  - 16: 5 cánh tay Haki giáng cùng lúc, sau đó mỗi 5 tick một vòng donut mới mọc ở góc khác và giáng một nắm đấm (tổng 15 hit)
 *  - hit thứ 16 (finisher): đấm từ góc thấp hất văng mục tiêu, bật miệng hố bằng khối đất giả
 * Mọi mục tiêu quanh tâm bị ghìm (Slowness VII + kéo nhẹ về tâm) cho tới hết chuỗi.
 */
public final class FusilladeSkill extends Skill {
    private static final int RING_COUNT = 8;
    private static final int OPEN_TICK = 16;
    private static final int OPEN_ARMS = 5;
    private static final int RAPID_HITS = 10;
    private static final int HIT_INTERVAL = 5;
    private static final float HIT_DAMAGE = 2.4f;
    private static final float FINISHER_DAMAGE = 8f;
    private static final double PIN_RADIUS = 3.2;

    public FusilladeSkill() {
        super(3, "V", 400, 80);
    }

    @Override
    public void onPress(ServerPlayerEntity player, MochiState state) {
        state.casting = true;
        Lock.apply(player, state, 0.9, false); // di chuyển cực chậm trong lúc tung chiêu
        state.tasks.add(new Task());
        MochiAbility.startCooldown(state, index);
        MochiUtil.sound(MochiUtil.world(player), player.getX(), player.getY(), player.getZ(), SoundEvents.ENTITY_SLIME_SQUISH, 1.4f, 0.5f);
    }

    private static final class Task implements ActiveTask {
        private int t;
        private int hits;
        private int nextHit = OPEN_TICK + HIT_INTERVAL;
        private int endTick = -1;
        private Vec3d center;

        @Override
        public boolean tick(ServerWorld world, ServerPlayerEntity owner) {
            MochiState state = MochiState.get(owner);
            if (!owner.isAlive() || !state.active) {
                finish(owner, state);
                return true;
            }
            // Còn giữ phím V: tâm đòn bám theo tâm ngắm (mượt dần); thả phím thì tâm đứng yên
            if (center == null || state.holdSkill == 3) {
                updateCenter(world, owner);
            }

            if (t < OPEN_TICK && t % 2 == 0 && t / 2 < RING_COUNT) {
                spawnDomeRing(world, t / 2);
            }
            if (t == OPEN_TICK) {
                ThreadLocalRandom rnd = ThreadLocalRandom.current();
                for (int i = 0; i < OPEN_ARMS; i++) {
                    double az = Math.toRadians(i * 72.0 + rnd.nextDouble(-12, 12));
                    punch(world, owner, az, Math.toRadians(50 + rnd.nextDouble(20)), 9.5 + rnd.nextDouble() * 1.5, HIT_DAMAGE);
                }
                hits = OPEN_ARMS;
            } else if (hits >= OPEN_ARMS && hits < OPEN_ARMS + RAPID_HITS && t == nextHit) {
                // Xoay vòng các góc: đỉnh, chéo trái, chéo phải, góc thấp ngang mặt
                ThreadLocalRandom rnd = ThreadLocalRandom.current();
                int pattern = (hits - OPEN_ARMS) % 4;
                double baseAz = rnd.nextDouble(Math.PI * 2);
                double el = switch (pattern) {
                    case 0 -> Math.toRadians(70);
                    case 1, 2 -> Math.toRadians(45);
                    default -> Math.toRadians(26);
                };
                double az = switch (pattern) {
                    case 1 -> baseAz;
                    case 2 -> baseAz + Math.PI;
                    default -> baseAz + rnd.nextDouble(-0.6, 0.6);
                };
                punch(world, owner, az, el, 9.5 + rnd.nextDouble() * 2.5, HIT_DAMAGE);
                hits++;
                nextHit += HIT_INTERVAL;
            } else if (hits == OPEN_ARMS + RAPID_HITS && t == nextHit) {
                finisher(world, owner);
                hits++;
                endTick = t + 8;
            }

            if (endTick > 0 && t >= endTick) { // finisher (hit 16) đã tung xong
                finish(owner, state);
                return true;
            }
            t++;
            return false;
        }

        private void updateCenter(ServerWorld world, ServerPlayerEntity owner) {
            AimUtil.Aim aim = AimUtil.trace(owner, 20.0);
            Vec3d desired;
            if (aim.target() != null) {
                desired = aim.point();
            } else {
                Vec3d g = AimUtil.groundBelow(world, owner, aim.point(), 12.0);
                desired = g != null ? g.add(0, 1.0, 0) : aim.point();
            }
            center = center == null ? desired : center.add(desired.subtract(center).multiply(0.35));
        }

        /** Vòng donut khổng lồ của mái vòm: đứng trên cao, lỗ chĩa xuống tâm, chưa phóng tay. */
        private void spawnDomeRing(ServerWorld world, int i) {
            ThreadLocalRandom rnd = ThreadLocalRandom.current();
            double az = Math.toRadians(i * 45.0 + rnd.nextDouble(-10, 10));
            double el = Math.toRadians(40 + rnd.nextDouble() * 35);
            double radius = 7.0 + rnd.nextDouble() * 2.0;
            Vec3d dir = new Vec3d(-Math.sin(az) * Math.cos(el), Math.sin(el), Math.cos(az) * Math.cos(el));
            Vec3d pos = center.add(dir.multiply(radius));
            Vec3d toCenter = dir.multiply(-1);
            Fx.spawn(world, MochiFxEntity.DONUT_PUNCH, pos, AimUtil.yawOf(toCenter), AimUtil.pitchOf(toCenter), 0f, 2f, 24);
            MochiUtil.sound(world, pos.x, pos.y, pos.z, SoundEvents.ENTITY_SLIME_SQUISH, 1.0f, 0.8f);
        }

        /** Mọc một vòng donut mới ở góc (az, el) cách tâm radius block rồi phóng cánh tay Haki giáng vào tâm. */
        private void punch(ServerWorld world, ServerPlayerEntity owner, double az, double el, double radius,
                           float damage) {
            Vec3d dir = new Vec3d(-Math.sin(az) * Math.cos(el), Math.sin(el), Math.cos(az) * Math.cos(el));
            Vec3d ring = center.add(dir.multiply(radius));
            Vec3d toCenter = dir.multiply(-1);
            float armLength = (float) (radius + 0.8);
            Fx.spawn(world, MochiFxEntity.DONUT_PUNCH, ring, AimUtil.yawOf(toCenter), AimUtil.pitchOf(toCenter), armLength, 2f, 16);
            impactAtCenter(world, owner, damage);
        }

        private void finisher(ServerWorld world, ServerPlayerEntity owner) {
            ThreadLocalRandom rnd = ThreadLocalRandom.current();
            double az = rnd.nextDouble(Math.PI * 2);
            Vec3d dir = new Vec3d(-Math.sin(az) * Math.cos(Math.toRadians(12)), Math.sin(Math.toRadians(12)), Math.cos(az) * Math.cos(Math.toRadians(12)));
            Vec3d ring = center.add(dir.multiply(11.0));
            Vec3d toCenter = dir.multiply(-1);
            Fx.spawn(world, MochiFxEntity.DONUT_PUNCH, ring, AimUtil.yawOf(toCenter), AimUtil.pitchOf(toCenter), 12.2f, 2f, 18);

            Vec3d ground = groundAt(world, owner);
            for (LivingEntity e : victims(world, owner)) {
                Combat.hit(world, owner, e, FINISHER_DAMAGE);
                Combat.knockAway(center, e, 2.4);   // hất văng ra xa
                Combat.lift(e, 0.45);
            }
            FakeDebris.crater(world, owner, ground, 3.8, 14);
            Fx.spawn(world, MochiFxEntity.SHOCK_RING, ground.add(0, 0.05, 0), 0, 0, 6f, 0f, 14);
            world.spawnParticles(ParticleTypes.EXPLOSION, center.x, center.y, center.z, 4, 1.0, 0.5, 1.0, 0);
            FxSignals.shake(world, ground, 40, 1.8f, 10);
            MochiUtil.sound(world, center.x, center.y, center.z, SoundEvents.ENTITY_GENERIC_EXPLODE, 2.0f, 0.7f);
        }

        /** Một cú đấm trúng tâm: sát thương, ghìm mục tiêu, sóng áp lực, tia lửa, bụi + mảnh đất, rung camera. */
        private void impactAtCenter(ServerWorld world, ServerPlayerEntity owner, float damage) {
            for (LivingEntity e : victims(world, owner)) {
                Combat.hit(world, owner, e, damage);
                Lock.freeze(e, 8); // ghìm chặt, không cho văng thoát giữa chừng
                double dx = center.x - e.getX();
                double dz = center.z - e.getZ();
                double len = Math.sqrt(dx * dx + dz * dz);
                double pull = len > 0.3 ? Math.min(len, 2.0) * 0.12 / len : 0;
                Combat.setVelocity(e, new Vec3d(dx * pull * 2.0, e.getVelocity().y * 0.5, dz * pull * 2.0));
            }
            Vec3d ground = groundAt(world, owner);
            Fx.spawn(world, MochiFxEntity.SHOCK_RING, ground.add(0, 0.05, 0), 0, 0, 2.8f, 0f, 8);
            world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y, center.z, 12, 0.5, 0.5, 0.5, 0.35);
            world.spawnParticles(ParticleTypes.CRIT, center.x, center.y, center.z, 10, 0.5, 0.5, 0.5, 0.4);
            BlockState gs = world.getBlockState(BlockPos.ofFloored(ground.x, ground.y - 0.3, ground.z));
            if (!gs.isAir()) {
                world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, gs), ground.x, ground.y + 0.2, ground.z, 14, 1.0, 0.2, 1.0, 0.2);
            }
            FakeDebris.burst(world, owner, ground, 2, 0.8);
            FxSignals.shake(world, ground, 32, 0.6f, 4);
            MochiUtil.sound(world, center.x, center.y, center.z, SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, 1.0f, 0.7f);
            MochiUtil.sound(world, center.x, center.y, center.z, SoundEvents.ENTITY_GENERIC_EXPLODE, 0.6f, 1.5f);
        }

        private Vec3d groundAt(ServerWorld world, ServerPlayerEntity owner) {
            Vec3d g = AimUtil.groundBelow(world, owner, center, 12.0);
            return g != null ? g : center;
        }

        private List<LivingEntity> victims(ServerWorld world, ServerPlayerEntity owner) {
            List<LivingEntity> list = new ArrayList<>();
            Box box = new Box(center.x - PIN_RADIUS, center.y - 3.0, center.z - PIN_RADIUS,
                    center.x + PIN_RADIUS, center.y + 3.0, center.z + PIN_RADIUS);
            for (Entity e : world.getOtherEntities(owner, box)) {
                if (!Combat.canHit(owner, e)) continue;
                double dx = e.getX() - center.x;
                double dz = e.getZ() - center.z;
                if (dx * dx + dz * dz <= PIN_RADIUS * PIN_RADIUS) list.add((LivingEntity) e);
            }
            return list;
        }

        private void finish(ServerPlayerEntity owner, MochiState state) {
            state.casting = false;
            Lock.release(owner, state);
        }
    }
}
