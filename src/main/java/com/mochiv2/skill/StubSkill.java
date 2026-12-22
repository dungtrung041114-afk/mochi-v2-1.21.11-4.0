package com.mochiv2.skill;

import com.mochiv2.util.MochiUtil;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

/** Chiêu giữ chỗ của giai đoạn 1: chỉ báo "chưa cài đặt", không tốn hồi chiêu. Sẽ bị thay ở giai đoạn 2-5. */
public final class StubSkill extends Skill {
    public StubSkill(int index, String letter, int cooldownTicks, int maxHoldTicks) {
        super(index, letter, cooldownTicks, maxHoldTicks);
    }

    @Override
    public void onPress(ServerPlayerEntity player, MochiState state) {
        MochiUtil.actionBar(player, Text.translatable("message.mochi.skill_stub", letter));
    }
}
