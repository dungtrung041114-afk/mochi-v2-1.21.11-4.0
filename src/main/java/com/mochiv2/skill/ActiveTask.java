package com.mochiv2.skill;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

/** Một chuỗi sự kiện theo thời gian của chiêu (ví dụ Pastry River: hồ -> vòm -> gai). Trả true khi xong. */
public interface ActiveTask {
    boolean tick(ServerWorld world, ServerPlayerEntity owner);
}
