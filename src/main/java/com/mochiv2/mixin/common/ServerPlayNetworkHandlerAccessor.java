package com.mochiv2.mixin.common;

import net.minecraft.server.network.ServerPlayNetworkHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Cho phép đặt lại bộ đếm "lơ lửng" của máy chủ (chống bị kick khi lăn trên mặt nước quá 4 giây). */
@Mixin(ServerPlayNetworkHandler.class)
public interface ServerPlayNetworkHandlerAccessor {
    @Accessor("floatingTicks")
    void mochi$setFloatingTicks(int ticks);
}
