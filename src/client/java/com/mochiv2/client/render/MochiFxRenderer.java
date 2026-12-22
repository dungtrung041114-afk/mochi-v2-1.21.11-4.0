package com.mochiv2.client.render;

import com.mochiv2.MochiMod;
import com.mochiv2.entity.MochiFxEntity;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

public class MochiFxRenderer extends EntityRenderer<MochiFxEntity, MochiFxRenderState> {
    // Texture trắng 16x16: màu thật nằm ở màu đỉnh (vertex color) do mesh tự tính
    private static final Identifier WHITE = MochiMod.id("textures/entity/white.png");

    public MochiFxRenderer(EntityRendererFactory.Context context) {
        super(context);
    }

    @Override
    public MochiFxRenderState createRenderState() {
        return new MochiFxRenderState();
    }

    @Override
    public void updateRenderState(MochiFxEntity entity, MochiFxRenderState state, float tickProgress) {
        super.updateRenderState(entity, state, tickProgress);
        state.kind = entity.getKind();
        state.yaw = entity.getFxYaw();
        state.pitch = entity.getFxPitch();
        state.size = entity.getSize();
        state.extra = entity.getExtra();
        state.maxAge = entity.getMaxAge();
        state.ageF = entity.getLife() + tickProgress;
        state.block = entity.getDebrisState();
    }

    /** Hiệu ứng có thể to hơn hộp va chạm rất nhiều, nên không cắt theo frustum. */
    @Override
    public boolean shouldRender(MochiFxEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(MochiFxRenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue,
                       CameraRenderState cameraState) {
        FxModels.submit(state, matrices, queue, WHITE);
    }
}
