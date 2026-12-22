package com.mochiv2.skill;

import com.mochiv2.entity.MochiEntities;
import com.mochiv2.entity.MochiFxEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

/** Tạo nhanh một thực thể hiệu ứng. Ý nghĩa size/extra phụ thuộc loại (xem FxModels phía client). */
public final class Fx {
    private Fx() {}

    public static MochiFxEntity spawn(ServerWorld world, int kind, Vec3d pos, float yaw, float pitch,
                                      float size, float extra, int maxAge) {
        MochiFxEntity fx = new MochiFxEntity(MochiEntities.FX, world);
        fx.setPosition(pos);
        fx.setup(kind, yaw, pitch, size, extra, maxAge);
        world.spawnEntity(fx);
        return fx;
    }
}
