package com.mochiv2.client;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.MinecraftClient;

/** Tập id các người chơi đang biến thành bánh xe (chiêu F) mà client này biết. */
public final class ClientRollState {
    private ClientRollState() {}

    private static final Set<Integer> ROLLING = ConcurrentHashMap.newKeySet();

    public static void set(int entityId, boolean rolling) {
        if (rolling) ROLLING.add(entityId);
        else ROLLING.remove(entityId);
    }

    public static boolean isRolling(int entityId) {
        return ROLLING.contains(entityId);
    }

    public static void clear() {
        ROLLING.clear();
    }

    /** Dọn id của người chơi đã rời khỏi tầm nhìn / thế giới (tránh id bị tái sử dụng nhầm). */
    public static void tick(MinecraftClient client) {
        if (client.world == null) {
            ROLLING.clear();
            return;
        }
        ROLLING.removeIf(id -> client.world.getEntityById(id) == null);
    }
}
