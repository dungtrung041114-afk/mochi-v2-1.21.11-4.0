package com.mochiv2.skill;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

/** Gây sát thương / đẩy lùi dùng chung cho mọi chiêu. */
public final class Combat {
    private Combat() {}

    public static boolean canHit(ServerPlayerEntity attacker, Entity e) {
        if (!(e instanceof LivingEntity living) || !living.isAlive() || e == attacker || e.isSpectator()) return false;
        if (e instanceof ArmorStandEntity) return false;
        return !(e instanceof PlayerEntity p && p.isCreative());
    }

    /** Xóa thời gian miễn sát thương để các cú đánh liên hoàn (combo, mưa nắm đấm) ăn đủ từng hit. */
    public static boolean hit(ServerWorld world, ServerPlayerEntity attacker, LivingEntity target, float amount) {
        target.timeUntilRegen = 0;
        return target.damage(world, world.getDamageSources().playerAttack(attacker), amount);
    }

    /** Đẩy {@code target} ra xa khỏi điểm {@code from} theo phương ngang. */
    public static void knockAway(Vec3d from, LivingEntity target, double strength) {
        // takeKnockback nhận vector hướng VỀ phía người đánh rồi đẩy ngược lại
        target.takeKnockback(strength, from.x - target.getX(), from.z - target.getZ());
    }

    public static void setVelocity(Entity e, Vec3d velocity) {
        e.setVelocity(velocity);
        if (e instanceof ServerPlayerEntity sp) {
            sp.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(sp)); // người chơi tự mô phỏng chuyển động nên cần gói tin
        }
    }

    public static void lift(Entity e, double up) {
        setVelocity(e, e.getVelocity().add(0, up, 0));
    }
}
