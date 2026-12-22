package com.mochiv2.client;

import com.mochiv2.MochiConstants;
import com.mochiv2.network.StateSyncPayload;

/** Bản sao trạng thái năng lực phía client, chỉ để vẽ HUD. Server mới là nơi quyết định mọi thứ. */
public final class ClientMochiState {
    private ClientMochiState() {}

    public static final int FLASH_TICKS = 6;

    public static boolean active;
    public static final int[] cooldown = new int[MochiConstants.SKILL_COUNT];
    public static float dodgeGauge = MochiConstants.DODGE_MAX;
    public static int holdSkill = -1;
    public static int holdTicks;
    public static int flashTicks; // nháy trắng khi né thành công

    public static void apply(StateSyncPayload payload) {
        active = payload.active();
        System.arraycopy(payload.cooldowns(), 0, cooldown, 0, MochiConstants.SKILL_COUNT);
        dodgeGauge = payload.dodge();
        holdSkill = payload.holdSkill();
        holdTicks = payload.holdTicks();
    }

    /** Giữa hai lần đồng bộ, client tự đếm lùi để thanh hồi chiêu chạy mượt. */
    public static void tick() {
        for (int i = 0; i < cooldown.length; i++) {
            if (cooldown[i] > 0) cooldown[i]--;
        }
        if (holdSkill >= 0) holdTicks++;
        if (flashTicks > 0) flashTicks--;
    }

    public static void reset() {
        active = false;
        java.util.Arrays.fill(cooldown, 0);
        dodgeGauge = MochiConstants.DODGE_MAX;
        holdSkill = -1;
        holdTicks = 0;
        flashTicks = 0;
    }
}
