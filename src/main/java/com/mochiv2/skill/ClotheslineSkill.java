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
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * [C] Piercing Clothesline (Đại Chùy Gai). 5 pha:
 *  1. Biến bánh xe gai và lăn lao tới; trúng mục tiêu đầu tiên -> Hit 1
 *  2. Tóm: người dùng đứng yên + miễn sát thương, mục tiêu bị khóa cứng và bị buộc vào đầu dây
 *  3. Xoay: MỘT chiếc chùy gai ở đầu dây quay vòng quanh người dùng (3.5 vòng, tăng tốc, nâng dần)
 *  4. Kéo vút theo cung thẳng đứng rồi quật xuống đất
 *  5. Nện đất: Hit 2 cực lớn, Impact Frame, sóng áp lực, sét Haki, đá vỡ 3D giả, rung camera
 */
public final class ClotheslineSkill extends Skill {
    private static final int DASH_TICKS = 14;
    private static final int GRAB_TICKS = 6;
    private static final int HOLD_TICKS = 6;
    private static final float HIT1_DAMAGE = 5f;
    private static final float HIT2_DAMAGE = 14f;

    public ClotheslineSkill() {
        super(2, "C", 300, 0);
    }

    @Override
    public void onPress(ServerPlayerEntity player, MochiState state) {
        state.casting = true;
        ScorchingDonutSkill.begin(player, state); // biến thành bánh xe và lăn (client điều khiển theo hướng nhìn)
        state.tasks.add(new Task());
        MochiAbility.startCooldown(state, index);
    }

    private static final class Task implements ActiveTask {
        private int phase; // 0 lao, 1 tóm, 2 xoay, 3 quật, 4 giữ
        private int t;
        private LivingEntity target;
        private double az0;
        private double azEnd;
        private Vec3d pivot = Vec3d.ZERO;
        private double baseY;

        @Override
        public boolean tick(ServerWorld world, ServerPlayerEntity owner) {
            MochiState state = MochiState.get(owner);
            if (!owner.isAlive() || !state.active) {
                cleanup(owner, state);
                return true;
            }
            if (phase >= 1 && (target == null || !target.isAlive())) {
                cleanup(owner, state);
                return true;
            }

            switch (phase) {
                case 0 -> {
                    t++;
                    dashTrail(world, owner);
                    for (Entity e : world.getOtherEntities(owner, owner.getBoundingBox().expand(0.7, 0.1, 0.7))) {
                        if (Combat.canHit(owner, e)) {
                            target = (LivingEntity) e;
                            break;
                        }
                    }
                    if (target != null) {
                        startGrab(world, owner, state);
                    } else if (t >= DASH_TICKS) { // lăn hết quãng đường mà không chạm ai: tự giải biến hình
                        ScorchingDonutSkill.stop(owner, state);
                        cleanup(owner, state);
                        return true;
                    }
                }
                case 1 -> {
                    place(target, pivot.add(ClotheslineMath.spinPos(az0, 0)));
                    if (++t >= GRAB_TICKS) {
                        phase = 2;
                        t = 0;
                    }
                }
                case 2 -> {
                    t++;
                    Vec3d head = pivot.add(ClotheslineMath.spinPos(az0, t));
                    place(target, head);
                    if (t % 2 == 0) {
                        world.spawnParticles(ParticleTypes.CLOUD, head.x, head.y, head.z, 3, 0.3, 0.3, 0.3, 0.02);
                        world.spawnParticles(ParticleTypes.CRIT, head.x, head.y, head.z, 2, 0.3, 0.3, 0.3, 0.1);
                    }
                    if (t % 6 == 0) {
                        MochiUtil.sound(world, pivot.x, pivot.y, pivot.z, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1.0f, 0.5f + 0.03f * t);
                    }
                    if (t >= ClotheslineMath.SPIN_TICKS) {
                        azEnd = ClotheslineMath.endAzimuth(az0);
                        Fx.spawn(world, MochiFxEntity.CLOTHESLINE, pivot, (float) azEnd, 0f, 1f, 1f, ClotheslineMath.ARC_TICKS + 10);
                        MochiUtil.sound(world, pivot.x, pivot.y, pivot.z, SoundEvents.ENTITY_BLAZE_SHOOT, 1.2f, 0.6f);
                        phase = 3;
                        t = 0;
                    }
                }
                case 3 -> {
                    t++;
                    place(target, pivot.add(ClotheslineMath.arcPos(azEnd, t)));
                    if (t >= ClotheslineMath.ARC_TICKS) {
                        impact(world, owner);
                        phase = 4;
                        t = 0;
                    }
                }
                default -> {
                    place(target, pivot.add(ClotheslineMath.arcPos(azEnd, ClotheslineMath.ARC_TICKS)));
                    if (++t >= HOLD_TICKS) {
                        cleanup(owner, state);
                        return true;
                    }
                }
            }
            return false;
        }

        private void dashTrail(ServerWorld world, ServerPlayerEntity owner) {
            double x = owner.getX(), y = owner.getY(), z = owner.getZ();
            world.spawnParticles(ParticleTypes.CLOUD, x, y + 0.2, z, 4, 0.3, 0.1, 0.3, 0.03);
            BlockState ground = world.getBlockState(BlockPos.ofFloored(x, y - 0.2, z));
            if (!ground.isAir()) {
                world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, ground), x, y + 0.1, z, 8, 0.4, 0.1, 0.4, 0.15);
            }
        }

        private void startGrab(ServerWorld world, ServerPlayerEntity owner, MochiState state) {
            ScorchingDonutSkill.stop(owner, state);
            state.invulnerable = true;         // miễn sát thương suốt cả pha tóm và quật
            Lock.apply(owner, state, 1.0, true); // khóa cứng di chuyển / nhảy

            pivot = new Vec3d(owner.getX(), owner.getY() + 1.3, owner.getZ());
            baseY = owner.getY();
            double dx = target.getX() - owner.getX();
            double dz = target.getZ() - owner.getZ();
            az0 = MathHelper.atan2(-dx, dz);

            Combat.hit(world, owner, target, HIT1_DAMAGE);
            Vec3d tp = new Vec3d(target.getX(), target.getBodyY(0.5), target.getZ());
            world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, tp.x, tp.y, tp.z, 18, 0.4, 0.5, 0.4, 0.3);
            world.spawnParticles(ParticleTypes.CRIT, tp.x, tp.y, tp.z, 14, 0.4, 0.5, 0.4, 0.4);
            MochiUtil.sound(world, tp.x, tp.y, tp.z, SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, 1.2f, 0.7f);

            // Dây bột + chùy gai: bắt đầu xoay sau GRAB_TICKS (tham số pitch = độ trễ)
            Fx.spawn(world, MochiFxEntity.CLOTHESLINE, pivot, (float) az0, (float) GRAB_TICKS, 1f, 0f,
                    GRAB_TICKS + ClotheslineMath.SPIN_TICKS + 4);
            FxSignals.fov(owner, 1.3f, GRAB_TICKS + ClotheslineMath.SPIN_TICKS + 8); // nới FOV để thấy trọn vòng xoay
            phase = 1;
            t = 0;
        }

        /** Ép mục tiêu bám đầu chùy: chân cách đầu chùy ~0.9 block nhưng không chìm dưới đất. */
        private void place(LivingEntity e, Vec3d head) {
            double feet = Math.max(baseY, head.y - 0.9);
            e.requestTeleport(head.x, feet, head.z);
            e.setVelocity(Vec3d.ZERO);
            e.fallDistance = 0;
            Lock.freeze(e, 6);
        }

        private void impact(ServerWorld world, ServerPlayerEntity owner) {
            ThreadLocalRandom rnd = ThreadLocalRandom.current();
            Vec3d slam = pivot.add(ClotheslineMath.arcPos(azEnd, ClotheslineMath.ARC_TICKS));
            Vec3d ground = new Vec3d(slam.x, baseY, slam.z);

            Combat.hit(world, owner, target, HIT2_DAMAGE);
            for (Entity e : world.getOtherEntities(owner, new net.minecraft.util.math.Box(ground, ground).expand(3.5))) {
                if (e == target || !Combat.canHit(owner, e)) continue;
                Combat.hit(world, owner, (LivingEntity) e, 6f);
                Combat.knockAway(ground, (LivingEntity) e, 1.2);
                Combat.lift(e, 0.4);
            }

            Fx.spawn(world, MochiFxEntity.SHOCK_RING, ground.add(0, 0.05, 0), 0, 0, 8f, 1f, 16);
            Fx.spawn(world, MochiFxEntity.BOLTS, ground.add(0, 0.06, 0), 0, 0, 8f, rnd.nextFloat() * 100f, 16);
            FakeDebris.burst(world, owner, ground, 22, 1.3);

            world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, ground.x, ground.y + 0.5, ground.z, 1, 0, 0, 0, 0);
            world.spawnParticles(ParticleTypes.LARGE_SMOKE, ground.x, ground.y + 0.4, ground.z, 40, 1.5, 0.4, 1.5, 0.05);
            BlockState gs = world.getBlockState(BlockPos.ofFloored(ground.x, ground.y - 0.3, ground.z));
            if (!gs.isAir()) {
                world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, gs), ground.x, ground.y + 0.3, ground.z, 60, 1.8, 0.4, 1.8, 0.3);
            }
            FxSignals.impactFrame(world, ground, 48, 3);
            FxSignals.shake(world, ground, 48, 2.2f, 14);
            MochiUtil.sound(world, ground.x, ground.y, ground.z, SoundEvents.ENTITY_GENERIC_EXPLODE, 2.5f, 0.6f);
            MochiUtil.sound(world, ground.x, ground.y, ground.z, SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT, 2.0f, 0.9f);
        }

        /** Gỡ khóa, tắt miễn sát thương cho người dùng, thả mục tiêu (kèm choáng ngắn ~1 giây). */
        private void cleanup(ServerPlayerEntity owner, MochiState state) {
            state.casting = false;
            state.invulnerable = false;
            Lock.release(owner, state);
            ScorchingDonutSkill.stop(owner, state);
            if (target != null && target.isAlive()) {
                Lock.freeze(target, 20);
            }
        }
    }
}
