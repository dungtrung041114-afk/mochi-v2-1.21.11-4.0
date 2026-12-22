package com.mochiv2.mixin.client;

import com.mochiv2.client.ClientFx;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Camera Shake: sau khi camera cập nhật xong, lệch nhẹ góc nhìn (chỉ thay đổi hình ảnh, không đổi hướng ngắm thật). */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Shadow
    public abstract float getYaw();

    @Shadow
    public abstract float getPitch();

    @Inject(method = "update", at = @At("TAIL"))
    private void mochi$shake(World world, Entity focusedEntity, boolean thirdPerson, boolean inverseView,
                             float tickProgress, CallbackInfo ci) {
        float dy = ClientFx.shakeYaw();
        float dp = ClientFx.shakePitch();
        if (dy != 0f || dp != 0f) {
            setRotation(getYaw() + dy, getPitch() + dp);
        }
    }
}
