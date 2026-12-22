package com.mochiv2.skill;

import com.mochiv2.util.MochiUtil;
import java.util.Optional;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/** Raycast tâm ngắm, vị trí tay, mặt đất, đổi hướng <-> yaw/pitch. */
public final class AimUtil {
    private AimUtil() {}

    /** point = điểm trúng (thân mục tiêu nếu có), target có thể null, distance tính từ mắt. */
    public record Aim(Vec3d point, LivingEntity target, double distance) {}

    public static Aim trace(ServerPlayerEntity player, double range) {
        ServerWorld world = MochiUtil.world(player);
        Vec3d eye = player.getEyePos();
        Vec3d look = player.getRotationVec(1.0f);
        Vec3d end = eye.add(look.multiply(range));

        BlockHitResult blockHit = world.raycast(new RaycastContext(
                eye, end, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
        double maxDist = blockHit.getType() == HitResult.Type.MISS ? range : blockHit.getPos().distanceTo(eye);
        Vec3d limit = eye.add(look.multiply(maxDist));

        LivingEntity best = null;
        double bestDist = maxDist;
        Box box = player.getBoundingBox().stretch(look.multiply(maxDist)).expand(1.5);
        for (Entity e : world.getOtherEntities(player, box)) {
            if (!Combat.canHit(player, e)) continue;
            Box eb = e.getBoundingBox().expand(e.getTargetingMargin() + 0.25);
            double d;
            if (eb.contains(eye)) {
                d = 0;
            } else {
                Optional<Vec3d> hit = eb.raycast(eye, limit);
                if (hit.isEmpty()) continue;
                d = hit.get().distanceTo(eye);
            }
            if (d < bestDist) {
                bestDist = d;
                best = (LivingEntity) e;
            }
        }
        if (best != null) {
            return new Aim(new Vec3d(best.getX(), best.getBodyY(0.55), best.getZ()), best, bestDist);
        }
        return new Aim(limit, null, maxDist);
    }

    /** Vec3d "bên phải" nằm ngang so với hướng nhìn (đứng quay mặt về +Z thì tay phải ở phía -X). */
    public static Vec3d right(Vec3d look) {
        Vec3d r = new Vec3d(-look.z, 0, look.x);
        return r.lengthSquared() < 1.0e-6 ? new Vec3d(1, 0, 0) : r.normalize();
    }

    /** Vị trí gần bàn tay phải (dùng cho khối cầu tụ lực và điểm xuất phát của đạn). */
    public static Vec3d handPos(ServerPlayerEntity player) {
        Vec3d look = player.getRotationVec(1.0f);
        return player.getEyePos().add(look.multiply(0.75)).add(right(look).multiply(0.5)).add(0, -0.4, 0);
    }

    /** Điểm chạm mặt đất ngay dưới {@code from} (tối đa {@code drop} block), null nếu không có. */
    public static Vec3d groundBelow(ServerWorld world, Entity context, Vec3d from, double drop) {
        Vec3d a = from.add(0, 0.6, 0);
        Vec3d b = from.add(0, -drop, 0);
        BlockHitResult r = world.raycast(new RaycastContext(
                a, b, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, context));
        return r.getType() == HitResult.Type.MISS ? null : r.getPos();
    }

    // Quy ước Minecraft: hướng nhìn = (-sin(yaw)cos(pitch), -sin(pitch), cos(yaw)cos(pitch))
    public static float yawOf(Vec3d d) {
        return (float) (MathHelper.atan2(-d.x, d.z) * 180.0 / Math.PI);
    }

    public static float pitchOf(Vec3d d) {
        return (float) (-MathHelper.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * 180.0 / Math.PI);
    }
}
