package com.mochiv2.mixin.client;

import com.mochiv2.client.ClientFx;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nới FOV khi server yêu cầu (chiêu C: mở rộng góc nhìn để thấy trọn vòng xoay). */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void mochi$fov(Camera camera, float tickProgress, boolean changingFov, CallbackInfoReturnable<Float> cir) {
        float scale = ClientFx.fovScale();
        if (scale != 1f) {
            cir.setReturnValue(cir.getReturnValue() * scale);
        }
    }
}
