package com.mochiv2.skill;

import java.util.Locale;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * Khung chung cho một chiêu. Giai đoạn sau chỉ cần thay StubSkill trong SkillRegistry bằng lớp chiêu thật
 * (override onPress / onRelease / tick), HUD và mạng đã chạy sẵn.
 */
public abstract class Skill {
    public final int index;            // 0..4 = Z,X,C,V,F
    public final String letter;
    public final String nameKey;       // khóa dịch tên chiêu
    public final int cooldownTicks;
    public final int maxHoldTicks;     // 0 = chiêu bấm một lần, >0 = chiêu giữ phím

    protected Skill(int index, String letter, int cooldownTicks, int maxHoldTicks) {
        this.index = index;
        this.letter = letter;
        this.nameKey = "skill.mochi." + letter.toLowerCase(Locale.ROOT);
        this.cooldownTicks = cooldownTicks;
        this.maxHoldTicks = maxHoldTicks;
    }

    /** Nhãn hiện trên thanh giữ phím của HUD. */
    public String holdLabelKey() {
        return "hud.mochi.charge";
    }

    public boolean isHoldable() {
        return maxHoldTicks > 0;
    }

    /** Gọi khi người chơi nhấn phím (đã qua kiểm tra: đã thức tỉnh, hết hồi chiêu). Chiêu tự gọi startCooldown khi cần. */
    public abstract void onPress(ServerPlayerEntity player, MochiState state);

    /** Gọi khi thả phím hoặc hết thời gian giữ tối đa (chỉ chiêu giữ phím). */
    public void onRelease(ServerPlayerEntity player, MochiState state, int heldTicks) {}

    /** Gọi mỗi tick server cho mọi người chơi đã thức tỉnh (dùng cho chiêu có hoạt ảnh kéo dài). */
    public void tick(ServerPlayerEntity player, MochiState state) {}
}
