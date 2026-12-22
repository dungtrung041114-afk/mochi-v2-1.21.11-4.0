package com.mochiv2.mixin.client;

import com.mochiv2.client.ClientRollState;
import com.mochiv2.client.render.WheelModel;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EntityRenderManager;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin biến hình: khi một người chơi đang lăn (chiêu F), bỏ qua việc vẽ model người (cả giáp, đồ cầm tay)
 * và vẽ bánh xe donut gai thay thế. Chặn ở EntityRenderManager.render nên áp dụng cho mọi người chơi,
 * kể cả người khác nhìn thấy.
 */
@Mixin(EntityRenderManager.class)
public abstract class EntityRenderManagerMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void mochi$renderRollingWheel(EntityRenderState state, CameraRenderState camera,
                                          double offsetX, double offsetY, double offsetZ,
                                          MatrixStack matrices, OrderedRenderCommandQueue queue, CallbackInfo ci) {
        if (state instanceof PlayerEntityRenderState player && ClientRollState.isRolling(player.id)) {
            matrices.push();
            matrices.translate(offsetX, offsetY, offsetZ);
            WheelModel.submit(matrices, queue, player.bodyYaw + player.relativeHeadYaw,
                    player.age * WheelModel.SPIN_PER_TICK, player.age);
            matrices.pop();
            ci.cancel();
        }
    }
}
