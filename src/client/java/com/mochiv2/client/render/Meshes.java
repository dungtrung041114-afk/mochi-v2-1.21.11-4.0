package com.mochiv2.client.render;

/**
 * Bộ sinh mesh 3D thủ tục (procedural), KHÔNG phụ thuộc API render của Minecraft:
 * mọi hàm chỉ đẩy đỉnh ra {@link Sink}. Trục mặc định của mọi mesh là +Z.
 * Mỗi mặt được vẽ hai lần (mặt trước + mặt sau với pháp tuyến đảo) nên không lo sai chiều quay / culling.
 */
public final class Meshes {
    private Meshes() {}

    public interface Sink {
        void vertex(float x, float y, float z, float nx, float ny, float nz, int argb);
    }

    /** nx,ny,nz = pháp tuyến cục bộ; u = vị trí quanh trục [0,1]; v = vị trí dọc profile [0,1]. */
    public interface ColorFn {
        int at(float nx, float ny, float nz, float u, float v);
    }

    /** Hệ số nhân bán kính theo góc (rad) và vị trí dọc profile [0,1]; dùng để làm bề mặt gợn sóng "hữu cơ". */
    public interface Mod {
        float at(float angle, float v);
    }

    public static final Mod NO_MOD = (angle, v) -> 1f;
    private static final float TWO_PI = (float) (Math.PI * 2.0);

    private static final class V {
        float x, y, z, nx, ny, nz;
        int c;
    }

    /**
     * Mặt tròn xoay quanh trục Z. Profile là chuỗi điểm (r, z); pháp tuyến 2D = (dz, -dr),
     * nên hãy duyệt profile sao cho (dz,-dr) hướng ra ngoài (ví dụ cầu: từ cực dưới lên cực trên).
     */
    public static void lathe(Sink sink, float[] pr, float[] pz, int seg, ColorFn color, Mod mod) {
        int n = pr.length;
        V[][] g = new V[seg + 1][n];
        for (int i = 0; i <= seg; i++) {
            float u = i / (float) seg;
            float ang = u * TWO_PI;
            float ca = (float) Math.cos(ang);
            float sa = (float) Math.sin(ang);
            for (int k = 0; k < n; k++) {
                float v = n == 1 ? 0f : k / (float) (n - 1);
                int k0 = Math.max(0, k - 1);
                int k1 = Math.min(n - 1, k + 1);
                float dr = pr[k1] - pr[k0];
                float dz = pz[k1] - pz[k0];
                float len = (float) Math.sqrt(dr * dr + dz * dz);
                if (len < 1.0e-6f) len = 1f;
                float nr = dz / len;
                float nz = -dr / len;
                float r = pr[k] * mod.at(ang, v);
                V p = new V();
                p.x = r * ca;
                p.y = r * sa;
                p.z = pz[k];
                p.nx = nr * ca;
                p.ny = nr * sa;
                p.nz = nz;
                p.c = color.at(p.nx, p.ny, p.nz, u, v);
                g[i][k] = p;
            }
        }
        for (int i = 0; i < seg; i++) {
            for (int k = 0; k < n - 1; k++) {
                quad(sink, g[i][k], g[i + 1][k], g[i + 1][k + 1], g[i][k + 1]);
            }
        }
    }

    /** Hình xuyến (donut): bán kính lớn R, ống có bán kính ngang a và dọc b (a=b là donut tròn); trục Z. */
    public static void torus(Sink sink, float bigR, float a, float b, int segU, int segV, ColorFn color, Mod mod) {
        V[][] g = new V[segU + 1][segV + 1];
        for (int i = 0; i <= segU; i++) {
            float u = i / (float) segU;
            float ang = u * TWO_PI;
            float cu = (float) Math.cos(ang);
            float su = (float) Math.sin(ang);
            for (int j = 0; j <= segV; j++) {
                float v = j / (float) segV;
                float phi = v * TWO_PI;
                float cp = (float) Math.cos(phi);
                float sp = (float) Math.sin(phi);
                float m = mod.at(ang, v);
                float r = bigR + a * m * cp;
                float nr = cp * b;
                float nz = sp * a;
                float nl = (float) Math.sqrt(nr * nr + nz * nz);
                if (nl < 1.0e-6f) nl = 1f;
                nr /= nl;
                nz /= nl;
                V p = new V();
                p.x = r * cu;
                p.y = r * su;
                p.z = b * m * sp;
                p.nx = nr * cu;
                p.ny = nr * su;
                p.nz = nz;
                p.c = color.at(p.nx, p.ny, p.nz, u, v);
                g[i][j] = p;
            }
        }
        for (int i = 0; i < segU; i++) {
            for (int j = 0; j < segV; j++) {
                quad(sink, g[i][j], g[i + 1][j], g[i + 1][j + 1], g[i][j + 1]);
            }
        }
    }

    /**
     * Gai/nón cong: đáy tại (ox, oy, 0), dài len theo +Z, thân cong dần về phía (bendX, bendY) khi lên tới đỉnh.
     * v của ColorFn = vị trí dọc thân (0 = đáy, 1 = mũi nhọn).
     */
    public static void bentCone(Sink sink, float ox, float oy, float baseR, float len, float bendX, float bendY,
                                int seg, int rings, ColorFn color) {
        V[][] g = new V[seg + 1][rings + 1];
        float slope = baseR / Math.max(0.05f, len) * 0.9f;       // pháp tuyến nghiêng lên theo độ thon
        float nl = (float) Math.sqrt(1f + slope * slope);
        for (int i = 0; i <= seg; i++) {
            float u = i / (float) seg;
            float ang = u * TWO_PI;
            float ca = (float) Math.cos(ang);
            float sa = (float) Math.sin(ang);
            for (int j = 0; j <= rings; j++) {
                float s = j / (float) rings;
                float r = baseR * (float) Math.pow(1f - s, 0.85);
                V p = new V();
                p.x = ox + bendX * s * s + r * ca;
                p.y = oy + bendY * s * s + r * sa;
                p.z = len * s;
                p.nx = ca / nl;
                p.ny = sa / nl;
                p.nz = slope / nl;
                p.c = color.at(p.nx, p.ny, p.nz, u, s);
                g[i][j] = p;
            }
        }
        for (int i = 0; i < seg; i++) {
            for (int j = 0; j < rings; j++) {
                quad(sink, g[i][j], g[i + 1][j], g[i + 1][j + 1], g[i][j + 1]);
            }
        }
    }

    /**
     * Dải phẳng (ruy băng) nằm trên mặt phẳng z = const đi qua các điểm (xs, ys) với nửa bề rộng ws tại mỗi điểm.
     * Dùng cho tia sét Haki trên mặt đất.
     */
    public static void strip(Sink sink, float[] xs, float[] ys, float[] ws, float z, int argb) {
        int n = xs.length;
        V[] left = new V[n];
        V[] right = new V[n];
        for (int k = 0; k < n; k++) {
            int k0 = Math.max(0, k - 1);
            int k1 = Math.min(n - 1, k + 1);
            float tx = xs[k1] - xs[k0];
            float ty = ys[k1] - ys[k0];
            float tl = (float) Math.sqrt(tx * tx + ty * ty);
            if (tl < 1.0e-6f) tl = 1f;
            float px = -ty / tl;
            float py = tx / tl;
            left[k] = flat(xs[k] + px * ws[k], ys[k] + py * ws[k], z, argb);
            right[k] = flat(xs[k] - px * ws[k], ys[k] - py * ws[k], z, argb);
        }
        for (int k = 0; k < n - 1; k++) {
            quad(sink, left[k], right[k], right[k + 1], left[k + 1]);
        }
    }

    private static V flat(float x, float y, float z, int argb) {
        V p = new V();
        p.x = x;
        p.y = y;
        p.z = z;
        p.nz = 1f;
        p.c = argb;
        return p;
    }

    /** Bọc một Sink để mọi mesh dựng theo trục +Z được xoay sang hướng (dx,dy,dz) và đặt tại (ox,oy,oz). */
    public static Sink aligned(Sink inner, float ox, float oy, float oz, float dx, float dy, float dz) {
        float dl = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dl < 1.0e-6f) {
            dx = 0f; dy = 0f; dz = 1f; dl = 1f;
        }
        dx /= dl; dy /= dl; dz /= dl;
        float ax = Math.abs(dz) > 0.95f ? 1f : 0f;
        float az = ax == 0f ? 1f : 0f;
        float dot = ax * dx + az * dz;
        float xx = ax - dot * dx;
        float xy = -dot * dy;
        float xz = az - dot * dz;
        float xl = (float) Math.sqrt(xx * xx + xy * xy + xz * xz);
        xx /= xl; xy /= xl; xz /= xl;
        float yx = dy * xz - dz * xy;
        float yy = dz * xx - dx * xz;
        float yz = dx * xy - dy * xx;
        return new Aligned(inner, xx, xy, xz, yx, yy, yz, dx, dy, dz, ox, oy, oz);
    }

    private record Aligned(Sink inner, float xx, float xy, float xz, float yx, float yy, float yz,
                           float zx, float zy, float zz, float ox, float oy, float oz) implements Sink {
        @Override
        public void vertex(float x, float y, float z, float nx, float ny, float nz, int argb) {
            inner.vertex(
                    ox + x * xx + y * yx + z * zx, oy + x * xy + y * yy + z * zy, oz + x * xz + y * yz + z * zz,
                    nx * xx + ny * yx + nz * zx, nx * xy + ny * yy + nz * zy, nx * xz + ny * yz + nz * zz,
                    argb);
        }
    }

    /** Ellipsoid (rx theo X/Y, rz theo Z) tâm gốc tọa độ. */
    public static void sphere(Sink sink, float rx, float rz, int seg, ColorFn color, Mod mod) {
        int n = 13; // từ cực dưới tới cực trên mỗi 15 độ
        float[] pr = new float[n];
        float[] pz = new float[n];
        for (int k = 0; k < n; k++) {
            double phi = Math.toRadians(-90.0 + 15.0 * k);
            pr[k] = rx * (float) Math.cos(phi);
            pz[k] = rz * (float) Math.sin(phi);
        }
        lathe(sink, pr, pz, seg, color, mod);
    }

    // ---------- Màu ----------

    public static int argb(int a, int r, int g, int b) {
        return (a & 255) << 24 | (r & 255) << 16 | (g & 255) << 8 | (b & 255);
    }

    public static int lerp(int c0, int c1, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int a = (int) (((c0 >>> 24) & 255) * (1 - t) + ((c1 >>> 24) & 255) * t);
        int r = (int) (((c0 >> 16) & 255) * (1 - t) + ((c1 >> 16) & 255) * t);
        int g = (int) (((c0 >> 8) & 255) * (1 - t) + ((c1 >> 8) & 255) * t);
        int b = (int) ((c0 & 255) * (1 - t) + (c1 & 255) * t);
        return argb(a, r, g, b);
    }

    /** Nhân RGB với f (giữ alpha). */
    public static int scale(int c, float f) {
        int r = Math.min(255, (int) (((c >> 16) & 255) * f));
        int g = Math.min(255, (int) (((c >> 8) & 255) * f));
        int b = Math.min(255, (int) ((c & 255) * f));
        return argb((c >>> 24) & 255, r, g, b);
    }

    /** Nhân alpha hiện có với a (0..1). */
    public static int withAlpha(int c, float a) {
        int na = Math.max(0, Math.min(255, (int) (((c >>> 24) & 255) * a)));
        return (c & 0x00FFFFFF) | (na << 24);
    }

    /** Đổ bóng 3 tông (toon): sáng / vừa / tối theo hướng ánh sáng cố định (cục bộ). */
    public static float toon(float nx, float ny, float nz) {
        float d = nx * -0.35f + ny * 0.75f + nz * 0.55f;
        return d > 0.45f ? 1.0f : d > -0.2f ? 0.86f : 0.72f;
    }

    // ---------- Nội bộ ----------

    private static void quad(Sink s, V a, V b, V c, V d) {
        emit(s, a, 1f);
        emit(s, b, 1f);
        emit(s, c, 1f);
        emit(s, d, 1f);
        emit(s, d, -1f);
        emit(s, c, -1f);
        emit(s, b, -1f);
        emit(s, a, -1f);
    }

    private static void emit(Sink s, V v, float side) {
        s.vertex(v.x, v.y, v.z, v.nx * side, v.ny * side, v.nz * side, v.c);
    }
}
