package com.mochiv2.util;

import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;

/**
 * Các hàm tiện ích hay đụng tới API dễ đổi tên giữa các bản Minecraft.
 * Gom vào một chỗ: nếu Yarn đổi tên, chỉ cần sửa ở đây.
 */
public final class MochiUtil {
    private MochiUtil() {}

    public static ServerWorld world(ServerPlayerEntity player) {
        return (ServerWorld) player.getEntityWorld();
    }

    // Hai bản overload vì một số SoundEvents là SoundEvent, số khác là RegistryEntry<SoundEvent>
    public static void sound(ServerWorld world, double x, double y, double z, SoundEvent sound, float volume, float pitch) {
        world.playSound(null, x, y, z, sound, SoundCategory.PLAYERS, volume, pitch);
    }

    public static void sound(ServerWorld world, double x, double y, double z, RegistryEntry<SoundEvent> sound, float volume, float pitch) {
        world.playSound(null, x, y, z, sound, SoundCategory.PLAYERS, volume, pitch);
    }

    public static void actionBar(ServerPlayerEntity player, Text text) {
        player.sendMessage(text, true);
    }
}
