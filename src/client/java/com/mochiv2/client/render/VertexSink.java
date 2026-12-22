package com.mochiv2.client.render;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;

/** Cầu nối duy nhất giữa mesh thủ tục và VertexConsumer của Minecraft (đổi API thì chỉ sửa ở đây). */
final class VertexSink implements Meshes.Sink {
    private static final int FULL_BRIGHT = 0xF000F0; // sáng tối đa, hiệu ứng phát sáng không phụ thuộc ánh sáng thế giới
    private static final int NO_OVERLAY = 655360;    // OverlayTexture.DEFAULT_UV (không nháy đỏ)

    private final MatrixStack.Entry entry;
    private final VertexConsumer consumer;

    VertexSink(MatrixStack.Entry entry, VertexConsumer consumer) {
        this.entry = entry;
        this.consumer = consumer;
    }

    @Override
    public void vertex(float x, float y, float z, float nx, float ny, float nz, int argb) {
        consumer.vertex(entry, x, y, z)
                .color(argb)
                .texture(0f, 0f)
                .overlay(NO_OVERLAY)
                .light(FULL_BRIGHT)
                .normal(entry, nx, ny, nz);
    }
}
