package com.mochiv2.skill;

import com.mochiv2.MochiConstants;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * Trạng thái năng lực của một người chơi TRÊN SERVER.
 * Cờ "đã thức tỉnh" lưu bền vững qua Attachment; phần còn lại (hồi chiêu, thanh né...) chỉ sống trong RAM.
 */
public final class MochiState {
    private static final Map<UUID, MochiState> STATES = new ConcurrentHashMap<>();

    public boolean active;
    public final int[] cooldown = new int[MochiConstants.SKILL_COUNT]; // tick còn lại của từng chiêu

    // Passive Elemental Reflex
    public float dodgeGauge = MochiConstants.DODGE_MAX;
    public int dodgeLock;
    public int dodgeRegenDelay;

    // Chiêu giữ phím (Z, V): đang giữ chiêu nào và bao nhiêu tick
    public int holdSkill = -1;
    public int holdTicks;

    // Chiêu F: đang biến thành bánh xe và nhịp tính sát thương cán qua
    public boolean rolling;
    public int rollHitTimer;

    /** Đang tung chiêu dài (C, V): chặn bấm chiêu khác và M1. */
    public boolean casting;
    /** Đang gắn modifier khóa di chuyển (để tự gỡ nếu chiêu bị ngắt giữa chừng). */
    public boolean lockApplied;

    /** Miễn sát thương hoàn toàn (giai đoạn 4: chiêu C bật cờ này trong lúc tóm). */
    public boolean invulnerable;

    // M1: nhịp combo hiện tại, tick chờ giữa hai cú đánh, tick còn lại trước khi combo bị reset
    public int comboStep;
    public int m1Cooldown;
    public int comboResetTicks;

    /** Các chuỗi sự kiện đang chạy (Pastry River...). */
    public final List<ActiveTask> tasks = new ArrayList<>();

    /** Cần gửi lại trạng thái cho client ở tick tới. */
    public boolean dirty = true;

    public static MochiState get(ServerPlayerEntity player) {
        return STATES.computeIfAbsent(player.getUuid(), id -> {
            MochiState state = new MochiState();
            state.active = player.getAttachedOrElse(MochiAttachments.AWAKENED, false);
            return state;
        });
    }

    public static void remove(UUID id) {
        STATES.remove(id);
    }

    public void setActive(ServerPlayerEntity player, boolean value) {
        active = value;
        player.setAttached(MochiAttachments.AWAKENED, value);
        resetRuntime();
    }

    public void resetRuntime() {
        Arrays.fill(cooldown, 0);
        dodgeGauge = MochiConstants.DODGE_MAX;
        dodgeLock = 0;
        dodgeRegenDelay = 0;
        holdSkill = -1;
        holdTicks = 0;
        invulnerable = false;
        comboStep = 0;
        m1Cooldown = 0;
        comboResetTicks = 0;
        tasks.clear();
        rolling = false;
        rollHitTimer = 0;
        casting = false;
        dirty = true;
    }
}
