package com.mochiv2.skill;

import com.mochiv2.MochiMod;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

/**
 * Khóa di chuyển. Người chơi tự mô phỏng chuyển động ở client nên server khóa bằng thuộc tính:
 * tốc độ di chuyển giảm (về 0 nếu reduction = 1) và sức nhảy về 0. Các modifier chỉ tồn tại tạm thời (không lưu file).
 */
public final class Lock {
    private Lock() {}

    private static final Identifier SPEED_ID = MochiMod.id("cast_lock_speed");
    private static final Identifier JUMP_ID = MochiMod.id("cast_lock_jump");

    /** reduction: 1.0 = đứng yên hoàn toàn, 0.9 = chỉ còn 10% tốc độ. */
    public static void apply(ServerPlayerEntity player, MochiState state, double reduction, boolean blockJump) {
        release(player, state);
        EntityAttributeInstance speed = player.getAttributeInstance(EntityAttributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.addTemporaryModifier(new EntityAttributeModifier(SPEED_ID, -reduction,
                    EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        if (blockJump) {
            EntityAttributeInstance jump = player.getAttributeInstance(EntityAttributes.JUMP_STRENGTH);
            if (jump != null) {
                jump.addTemporaryModifier(new EntityAttributeModifier(JUMP_ID, -1.0,
                        EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        }
        state.lockApplied = true;
    }

    public static void release(ServerPlayerEntity player, MochiState state) {
        EntityAttributeInstance speed = player.getAttributeInstance(EntityAttributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(SPEED_ID);
        EntityAttributeInstance jump = player.getAttributeInstance(EntityAttributes.JUMP_STRENGTH);
        if (jump != null) jump.removeModifier(JUMP_ID);
        state.lockApplied = false;
    }

    /** Làm mục tiêu đứng yên một khoảng ngắn bằng hiệu ứng Slowness VII (tự hết hạn nên không bao giờ bị kẹt). */
    public static void freeze(LivingEntity target, int ticks) {
        target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, ticks, 6, false, false));
    }
}
