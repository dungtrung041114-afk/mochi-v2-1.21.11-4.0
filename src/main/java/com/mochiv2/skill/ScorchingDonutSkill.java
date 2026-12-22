package com.mochiv2.skill;

import com.mochiv2.MochiMod;
import com.mochiv2.entity.MochiFxEntity;
import com.mochiv2.mixin.common.ServerPlayNetworkHandlerAccessor;
import com.mochiv2.network.RollPayload;
import com.mochiv2.util.MochiUtil;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.fluid.FluidState;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * [F] Scorching Donut: giữ phím để biến thành bánh xe donut gai và lăn theo hướng nhìn (tối đa 5s).
 * - Chuyển động do CLIENT điều khiển (MochiRollClient) vì Minecraft để client quyết định vị trí người chơi.
 * - Server lo: bật/tắt trạng thái, leo bậc 1 block (thuộc tính step_height), sát thương cán qua, hiệu ứng, đồng bộ cho người khác.
 * - Model người chơi được thay bằng bánh xe ở phía client (mixin EntityRenderManagerMixin).
 */
public final class ScorchingDonutSkill extends Skill {
    private static final Identifier STEP_MODIFIER = MochiMod.id("roll_step");
    private static final float CONTACT_DAMAGE = 2f;
    private static final int CONTACT_INTERVAL = 5;

    public ScorchingDonutSkill() {
        super(4, "F", 100, 100);
    }

    @Override
    public String holdLabelKey() {
        return "hud.mochi.rolling";
    }

    @Override
    public void onPress(ServerPlayerEntity player, MochiState state) {
        begin(player, state);
    }

    /** Bắt đầu lăn (dùng chung cho F và pha lao tới của C). */
    public static void begin(ServerPlayerEntity player, MochiState state) {
        state.rolling = true;
        state.rollHitTimer = 0;
        EntityAttributeInstance step = player.getAttributeInstance(EntityAttributes.STEP_HEIGHT);
        if (step != null) {
            step.removeModifier(STEP_MODIFIER);
            // 0.6 + 0.5 = 1.1 -> leo mượt bậc cao 1 block
            step.addTemporaryModifier(new EntityAttributeModifier(STEP_MODIFIER, 0.5, EntityAttributeModifier.Operation.ADD_VALUE));
        }
        broadcast(player, true);

        // Vòng tia lửa vàng-cam lóe dưới chân lúc biến hình
        ServerWorld world = MochiUtil.world(player);
        for (int i = 0; i < 24; i++) {
            double a = i / 24.0 * Math.PI * 2;
            double cx = Math.cos(a), cz = Math.sin(a);
            world.spawnParticles(ParticleTypes.FLAME, player.getX() + cx * 0.5, player.getY() + 0.1, player.getZ() + cz * 0.5,
                    0, cx, 0.05, cz, 0.25);
        }
        MochiUtil.sound(world, player.getX(), player.getY(), player.getZ(), SoundEvents.ENTITY_BLAZE_SHOOT, 0.8f, 1.4f);
        MochiUtil.sound(world, player.getX(), player.getY(), player.getZ(), SoundEvents.ENTITY_SLIME_SQUISH, 1.0f, 0.7f);
    }

    @Override
    public void tick(ServerPlayerEntity player, MochiState state) {
        if (!state.rolling || state.holdSkill != index) return;
        ServerWorld world = MochiUtil.world(player);
        ThreadLocalRandom rnd = ThreadLocalRandom.current();

        player.fallDistance = 0;
        // Lăn trên mặt nước tính là "lơ lửng": reset bộ đếm để máy chủ không đá vì bay (giới hạn 80 tick)
        ((ServerPlayNetworkHandlerAccessor) (Object) player.networkHandler).mochi$setFloatingTicks(0);
        Vec3d look = player.getRotationVec(1.0f);
        double len = Math.sqrt(look.x * look.x + look.z * look.z);
        Vec3d dir = len < 1.0e-4 ? new Vec3d(0, 0, 1) : new Vec3d(look.x / len, 0, look.z / len);
        Vec3d side = new Vec3d(-dir.z, 0, dir.x);
        double x = player.getX(), y = player.getY(), z = player.getZ();

        // VFX thích ứng mặt địa hình: nước hay đất/cỏ
        BlockPos below = BlockPos.ofFloored(x, y - 0.1, z);
        FluidState fluid = world.getFluidState(below);
        boolean onWater = fluid.isIn(FluidTags.WATER);
        if (onWater) {
            double surface = below.getY() + fluid.getHeight(world, below);
            world.spawnParticles(ParticleTypes.SPLASH, x, surface + 0.1, z, 10, 0.5, 0.1, 0.5, 0.2);
            world.spawnParticles(ParticleTypes.BUBBLE_POP, x - dir.x * 0.8, surface + 0.05, z - dir.z * 0.8, 4, 0.4, 0.05, 0.4, 0.02);
            if (player.age % 2 == 0) {
                // Hai dải sóng bọt trắng hai bên + vệt bọt dài phía sau: các vũng bột dẹt nằm trên mặt nước
                float foam = 0.55f + rnd.nextFloat() * 0.25f;
                for (int s = -1; s <= 1; s += 2) {
                    Vec3d p = new Vec3d(x + side.x * 1.2 * s - dir.x * 0.4, surface + 0.03, z + side.z * 1.2 * s - dir.z * 0.4);
                    Fx.spawn(world, MochiFxEntity.PUDDLE, p, 0, 0, foam, 2f, 14);
                }
                Fx.spawn(world, MochiFxEntity.PUDDLE, new Vec3d(x - dir.x * 1.1, surface + 0.03, z - dir.z * 1.1), 0, 0, foam * 1.2f, 2f, 18);
            }
        } else {
            BlockState ground = world.getBlockState(BlockPos.ofFloored(x, y - 0.2, z));
            if (!ground.isAir()) {
                // Khói bụi đổi màu đúng theo block bên dưới (đất, cỏ, cát...)
                world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, ground),
                        x - dir.x * 0.5, y + 0.1, z - dir.z * 0.5, 8, 0.4, 0.1, 0.4, 0.15);
                world.spawnParticles(ParticleTypes.CLOUD, x - dir.x * 0.7, y + 0.15, z - dir.z * 0.7, 2, 0.3, 0.05, 0.3, 0.02);
            }
        }
        if (player.age % 4 == 0) {
            MochiUtil.sound(world, x, y, z, SoundEvents.ENTITY_SLIME_SQUISH, 0.5f, 1.5f);
        }

        // Cán qua mob / người chơi: sát thương nhẹ liên tục, hất sang hai bên
        if (state.rollHitTimer > 0) {
            state.rollHitTimer--;
        } else {
            boolean hitAny = false;
            for (Entity e : world.getOtherEntities(player, player.getBoundingBox().expand(0.9, 0.1, 0.9))) {
                if (!Combat.canHit(player, e)) continue;
                LivingEntity target = (LivingEntity) e;
                Combat.hit(world, player, target, CONTACT_DAMAGE);
                double dot = (target.getX() - x) * side.x + (target.getZ() - z) * side.z;
                double sign = dot >= 0 ? 1.0 : -1.0;
                Combat.setVelocity(target, new Vec3d(side.x * sign * 0.9 + dir.x * 0.3, 0.25, side.z * sign * 0.9 + dir.z * 0.3));
                hitAny = true;
            }
            if (hitAny) state.rollHitTimer = CONTACT_INTERVAL;
        }
    }

    @Override
    public void onRelease(ServerPlayerEntity player, MochiState state, int heldTicks) {
        stop(player, state);
        MochiAbility.startCooldown(state, index);
    }

    /** Dừng lăn (không đụng tới hồi chiêu). Gọi được nhiều lần, an toàn khi chết / bị xóa năng lực. */
    public static void stop(ServerPlayerEntity player, MochiState state) {
        if (!state.rolling) return;
        state.rolling = false;
        EntityAttributeInstance step = player.getAttributeInstance(EntityAttributes.STEP_HEIGHT);
        if (step != null) {
            step.removeModifier(STEP_MODIFIER);
        }
        broadcast(player, false);
    }

    /** Báo cho chính người lăn và mọi người đang nhìn thấy họ. */
    public static void broadcast(ServerPlayerEntity player, boolean rolling) {
        RollPayload payload = new RollPayload(player.getId(), rolling);
        ServerPlayNetworking.send(player, payload);
        for (ServerPlayerEntity other : PlayerLookup.tracking(player)) {
            ServerPlayNetworking.send(other, payload);
        }
    }
}
