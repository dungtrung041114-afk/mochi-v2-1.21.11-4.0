package com.mochiv2.client.render;

import com.mochiv2.MochiMod;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.joml.Quaternionf;

/**
 * SpikyDonutWheelMesh: bánh xe donut mochi trắng đặt dọc, gắn kín gai nhọn hình chóp đen-xám.
 * Dùng thay cho model người chơi khi đang lăn (chiêu F, sau này cả pha lao tới của chiêu C).
 */
public final class WheelModel {
    private WheelModel() {}

    public static final Identifier WHITE = MochiMod.id("textures/entity/white.png");
    /** Số radian bánh xe quay mỗi tick: tốc độ lăn 0.95 block/tick chia cho bán kính ngoài ~0.9 block. */
    public static final float SPIN_PER_TICK = 1.05f;

    private static final int MOCHI = 0xFFF8F0E0;
    private static final int SPIKE_BASE = 0xFF4A4A54;
    private static final int SPIKE_TIP = 0xFF16161C;

    private static final float BIG_R = 0.5f;
    private static final float TUBE = 0.2f;
    private static final float SPIKE_LEN = 0.32f;

    /** Gọi với ma trận đang ở gốc chân nhân vật. yawDeg = hướng nhìn, spinRad = góc quay của bánh. */
    public static void submit(MatrixStack matrices, OrderedRenderCommandQueue queue, float yawDeg, float spinRad, float age) {
        matrices.push();
        matrices.translate(0f, BIG_R + TUBE + SPIKE_LEN * 0.9f, 0f); // tâm bánh: gai chạm đất
        matrices.multiply(new Quaternionf().rotationY((float) Math.toRadians(-yawDeg)));
        matrices.multiply(new Quaternionf().rotationX(spinRad));           // lăn quanh trục bánh (trục X)
        matrices.multiply(new Quaternionf().rotationY((float) (Math.PI / 2.0))); // trục torus Z -> X
        queue.submitCustom(matrices, RenderLayers.entityTranslucent(WHITE),
                (entry, consumer) -> build(new VertexSink(entry, consumer), age));
        matrices.pop();
    }

    private static void build(Meshes.Sink sink, float age) {
        Meshes.torus(sink, BIG_R, TUBE, TUBE, 28, 12,
                (nx, ny, nz, u, v) -> Meshes.scale(MOCHI, Meshes.toon(nx, ny, nz)),
                (ang, v) -> 1f + 0.03f * (float) Math.sin(4f * ang + age * 0.4f));

        // 3 hàng gai: một hàng quanh chu vi ngoài, hai hàng nghiêng ra hai mặt bên
        double[] rowAngle = {0.0, Math.toRadians(50.0), Math.toRadians(-50.0)};
        int perRow = 16;
        for (int row = 0; row < rowAngle.length; row++) {
            double phi = rowAngle[row];
            float cp = (float) Math.cos(phi);
            float sp = (float) Math.sin(phi);
            for (int i = 0; i < perRow; i++) {
                double theta = (i + (row == 0 ? 0.0 : 0.5)) * Math.PI * 2.0 / perRow;
                float rx = (float) Math.cos(theta);
                float ry = (float) Math.sin(theta);
                // hướng gai = hướng pháp tuyến bề mặt ống tại điểm đó
                float dx = cp * rx;
                float dy = cp * ry;
                float dz = sp;
                float bx = BIG_R * rx + TUBE * dx;
                float by = BIG_R * ry + TUBE * dy;
                float bz = TUBE * dz;
                spike(sink, bx, by, bz, dx, dy, dz);
            }
        }
    }

    /** Một gai hình chóp có đáy tại (bx,by,bz), mũi chĩa theo (dx,dy,dz) đã chuẩn hóa. */
    private static void spike(Meshes.Sink sink, float bx, float by, float bz, float dx, float dy, float dz) {
        // Dựng hệ trục (x', y', z'=dir) rồi xoay gai từ +Z sang hướng dir
        float ax = Math.abs(dz) > 0.95f ? 1f : 0f;
        float az = ax == 0f ? 1f : 0f;
        // x' = a - (a.d) d, chuẩn hóa
        float dot = ax * dx + az * dz;
        float xx = ax - dot * dx, xy = -dot * dy, xz = az - dot * dz;
        float xl = (float) Math.sqrt(xx * xx + xy * xy + xz * xz);
        xx /= xl; xy /= xl; xz /= xl;
        // y' = z' x x'
        float yx = dy * xz - dz * xy;
        float yy = dz * xx - dx * xz;
        float yz = dx * xy - dy * xx;
        Xform t = new Xform(sink, xx, xy, xz, yx, yy, yz, dx, dy, dz, bx, by, bz);
        Meshes.bentCone(t, 0f, 0f, 0.09f, SPIKE_LEN, 0f, 0f, 8, 3, (nx, ny, nz, u, v) ->
                Meshes.lerp(Meshes.scale(SPIKE_BASE, Meshes.toon(nx, ny, nz)), SPIKE_TIP, v));
    }

    /** Đổi hệ tọa độ: (x,y,z) cục bộ -> gốc + x*X' + y*Y' + z*Z'. Chỉ xoay + dịch, nên pháp tuyến chỉ cần xoay. */
    private record Xform(Meshes.Sink inner, float xx, float xy, float xz, float yx, float yy, float yz,
                         float zx, float zy, float zz, float ox, float oy, float oz) implements Meshes.Sink {
        @Override
        public void vertex(float x, float y, float z, float nx, float ny, float nz, int argb) {
            inner.vertex(
                    ox + x * xx + y * yx + z * zx, oy + x * xy + y * yy + z * zy, oz + x * xz + y * yz + z * zz,
                    nx * xx + ny * yx + nz * zx, nx * xy + ny * yy + nz * zy, nx * xz + ny * yz + nz * zz,
                    argb);
        }
    }
}
