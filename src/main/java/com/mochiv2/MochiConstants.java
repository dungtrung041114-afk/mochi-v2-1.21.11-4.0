package com.mochiv2;

/** Các hằng số cân bằng game gom một chỗ để chỉnh nhanh. Đơn vị thời gian: tick (20 tick = 1 giây). */
public final class MochiConstants {
    private MochiConstants() {}

    public static final int SKILL_COUNT = 5; // Z, X, C, V, F

    // Passive: Elemental Reflex (né đòn cận chiến)
    public static final float DODGE_MAX = 100f;
    public static final float DODGE_COST = 34f;        // ~3 lần né khi đầy thanh
    public static final float DODGE_REGEN_PER_TICK = 0.5f;
    public static final int DODGE_REGEN_DELAY = 40;    // sau khi né, đợi 2s mới hồi thanh
    public static final int DODGE_INTERNAL_LOCK = 10;  // 0.5s giữa hai lần né liên tiếp
}
