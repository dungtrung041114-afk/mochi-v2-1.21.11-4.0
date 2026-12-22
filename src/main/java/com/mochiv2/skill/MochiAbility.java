package com.mochiv2.skill;

import com.mochiv2.MochiConstants;
import com.mochiv2.network.DodgePayload;
import com.mochiv2.network.StateSyncPayload;
import com.mochiv2.util.MochiUtil;
import java.util.Iterator;
import java.util.Locale;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

/** Logic phía server: thức tỉnh, nhận phím, hồi chiêu, tụ lực, né đòn, đồng bộ HUD. */
public final class MochiAbility {
    private MochiAbility() {}

    // ---------- Thức tỉnh ----------

    public static void awaken(ServerPlayerEntity player) {
        MochiState state = MochiState.get(player);
        state.setActive(player, true);

        ServerWorld world = MochiUtil.world(player);
        double x = player.getX(), y = player.getBodyY(0.5), z = player.getZ();
        // Vòng bột trắng nổ tỏa ra: count = 0 nghĩa là (dx,dy,dz) là hướng bay, nhân với speed
        for (int i = 0; i < 36; i++) {
            double a = i / 36.0 * Math.PI * 2;
            double cx = Math.cos(a), cz = Math.sin(a);
            world.spawnParticles(ParticleTypes.CLOUD, x + cx * 0.6, y - 0.4, z + cz * 0.6, 0, cx, 0.05, cz, 0.35);
        }
        world.spawnParticles(new DustParticleEffect(0xFFFFFF, 1.8f), x, y, z, 40, 0.5, 0.8, 0.5, 0.03);
        MochiUtil.sound(world, x, y, z, SoundEvents.BLOCK_HONEY_BLOCK_PLACE, 1.0f, 0.7f);
        MochiUtil.sound(world, x, y, z, SoundEvents.ENTITY_PLAYER_LEVELUP, 0.7f, 1.2f);
        MochiUtil.actionBar(player, Text.translatable("message.mochi.awakened"));
    }

    // ---------- Phím chiêu ----------

    /** Nhận phím từ client. Không tin client: kiểm tra chỉ số, trạng thái và hồi chiêu ở đây. */
    public static void handleInput(ServerPlayerEntity player, int index, boolean pressed) {
        if (!SkillRegistry.isValid(index)) return;
        MochiState state = MochiState.get(player);
        if (!state.active) return;
        Skill skill = SkillRegistry.get(index);

        if (pressed) {
            if (state.casting) return; // đang tung chiêu dài
            if (state.cooldown[index] > 0) {
                String secs = String.format(Locale.ROOT, "%.1f", state.cooldown[index] / 20f);
                MochiUtil.actionBar(player, Text.translatable("message.mochi.on_cooldown", skill.letter, secs));
                return;
            }
            if (state.holdSkill >= 0) return; // đang tụ lực chiêu khác
            if (skill.isHoldable()) {
                state.holdSkill = index;
                state.holdTicks = 0;
                state.dirty = true;
            }
            skill.onPress(player, state);
        } else if (state.holdSkill == index) {
            releaseHold(player, state);
        }
    }

    /** Nhận M1 (chuột trái) từ client. */
    public static void handleM1(ServerPlayerEntity player) {
        MochiState state = MochiState.get(player);
        if (!state.active) return;
        M1Combo.perform(player, state);
    }

    private static void releaseHold(ServerPlayerEntity player, MochiState state) {
        int index = state.holdSkill;
        int held = state.holdTicks;
        state.holdSkill = -1;
        state.holdTicks = 0;
        state.dirty = true;
        SkillRegistry.get(index).onRelease(player, state, held);
    }

    public static void startCooldown(MochiState state, int index) {
        state.cooldown[index] = SkillRegistry.get(index).cooldownTicks;
        state.dirty = true;
    }

    // ---------- Tick ----------

    public static void tick(ServerPlayerEntity player) {
        MochiState state = MochiState.get(player);
        // Tự chữa: đang lăn mà không còn giữ phím F / mất năng lực thì dừng ngay
        if (state.rolling && (!state.active || (state.holdSkill != 4 && !state.casting))) {
            ScorchingDonutSkill.stop(player, state);
        }
        if (state.lockApplied && !state.casting) {
            Lock.release(player, state);
        }
        if (!state.active) {
            if (state.dirty) sync(player, state);
            return;
        }

        for (int i = 0; i < MochiConstants.SKILL_COUNT; i++) {
            if (state.cooldown[i] > 0) state.cooldown[i]--;
        }

        if (state.m1Cooldown > 0) state.m1Cooldown--;
        if (state.comboResetTicks > 0) state.comboResetTicks--;

        if (state.dodgeLock > 0) state.dodgeLock--;
        if (state.dodgeRegenDelay > 0) {
            state.dodgeRegenDelay--;
        } else if (state.dodgeGauge < MochiConstants.DODGE_MAX) {
            state.dodgeGauge = Math.min(MochiConstants.DODGE_MAX, state.dodgeGauge + MochiConstants.DODGE_REGEN_PER_TICK);
        }

        if (state.holdSkill >= 0) {
            state.holdTicks++;
            if (state.holdTicks >= SkillRegistry.get(state.holdSkill).maxHoldTicks) {
                releaseHold(player, state); // tự thả khi đạt tụ lực tối đa
            }
        }

        for (Skill skill : SkillRegistry.all()) {
            skill.tick(player, state);
        }

        for (Iterator<ActiveTask> it = state.tasks.iterator(); it.hasNext(); ) {
            if (it.next().tick(MochiUtil.world(player), player)) it.remove();
        }

        // Gửi ngay khi có thay đổi, nếu không thì cứ 5 tick sửa sai lệch một lần (client tự đếm lùi giữa các lần)
        if (state.dirty || player.age % 5 == 0) {
            sync(player, state);
        }
    }

    public static void sync(ServerPlayerEntity player, MochiState state) {
        state.dirty = false;
        ServerPlayNetworking.send(player, new StateSyncPayload(
                state.active, state.cooldown.clone(), state.dodgeGauge, state.holdSkill, state.holdTicks));
    }

    public static void onDeath(ServerPlayerEntity player) {
        MochiState state = MochiState.get(player);
        state.casting = false;
        Lock.release(player, state);
        ScorchingDonutSkill.stop(player, state);
        state.holdSkill = -1;
        state.holdTicks = 0;
        state.invulnerable = false;
        state.dirty = true;
    }

    // ---------- Passive: Elemental Reflex ----------

    /** Trả về true nếu sát thương phải bị HỦY (miễn sát thương hoặc né thành công). */
    public static boolean shouldBlockDamage(ServerPlayerEntity player, DamageSource source) {
        MochiState state = MochiState.get(player);
        if (!state.active) return false;
        if (source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false; // /kill, void...

        if (state.invulnerable) return true;
        if (!isMelee(source)) return false;
        if (state.dodgeLock > 0 || state.dodgeGauge < MochiConstants.DODGE_COST) return false;

        state.dodgeGauge -= MochiConstants.DODGE_COST;
        state.dodgeLock = MochiConstants.DODGE_INTERNAL_LOCK;
        state.dodgeRegenDelay = MochiConstants.DODGE_REGEN_DELAY;
        state.dirty = true;
        playDodgeEffects(player);
        return true;
    }

    private static boolean isMelee(DamageSource source) {
        return source.getAttacker() != null
                && (source.isOf(DamageTypes.PLAYER_ATTACK)
                || source.isOf(DamageTypes.MOB_ATTACK)
                || source.isOf(DamageTypes.MOB_ATTACK_NO_AGGRO));
    }

    private static void playDodgeEffects(ServerPlayerEntity player) {
        ServerWorld world = MochiUtil.world(player);
        double x = player.getX(), y = player.getBodyY(0.5), z = player.getZ();
        world.spawnParticles(ParticleTypes.CLOUD, x, y, z, 24, 0.4, 0.6, 0.4, 0.08);
        world.spawnParticles(new DustParticleEffect(0xFFFFFF, 1.6f), x, y, z, 30, 0.45, 0.7, 0.45, 0.02);
        world.spawnParticles(ParticleTypes.POOF, x, y, z, 8, 0.3, 0.5, 0.3, 0.02);
        MochiUtil.sound(world, x, y, z, SoundEvents.ENTITY_SLIME_SQUISH, 1.0f, 1.4f);
        MochiUtil.sound(world, x, y, z, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 0.6f, 1.8f);

        // Báo cho chính người né (nháy HUD) và mọi người đang nhìn thấy họ (giai đoạn 3 sẽ vẽ lớp bột quanh người)
        DodgePayload payload = new DodgePayload(player.getId());
        ServerPlayNetworking.send(player, payload);
        for (ServerPlayerEntity other : PlayerLookup.tracking(player)) {
            ServerPlayNetworking.send(other, payload);
        }
    }
}
