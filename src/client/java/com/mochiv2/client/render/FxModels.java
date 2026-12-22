package com.mochiv2.client.render;

import com.mochiv2.entity.MochiFxEntity;
import com.mochiv2.skill.ClotheslineMath;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;

/**
 * Dựng mesh 3D cho từng loại hiệu ứng (OrganicTorusMesh, HakiFistMesh, cầu lửa, vòm bột, gai...).
 * Mọi mesh nằm trong hệ tọa độ cục bộ với trục chính là +Z; hàm submit() xoay vào đúng hướng rồi nộp lên hàng đợi vẽ.
 */
public final class FxModels {
    private FxModels() {}

    // Bảng màu
    private static final int MOCHI = 0xFFF8F0E0;       // trắng bột mochi
    private static final int HAKI_DARK = 0xFF0F2547;
    private static final int HAKI_LIGHT = 0xFF1E4B8F;
    private static final int HAKI_GLOSS = 0xFFBFDDFF;
    private static final int FIRE_RED = 0xFFFF3A00;
    private static final int FIRE_ORANGE = 0xFFFF8A00;
    private static final int FIRE_YELLOW = 0xFFFFE066;

    public static void submit(MochiFxRenderState s, MatrixStack matrices, OrderedRenderCommandQueue queue, Identifier texture) {
        if (s.kind == MochiFxEntity.DEBRIS) {
            debris(s, matrices, queue);
            return;
        }
        matrices.push();
        switch (s.kind) {
            // Mesh dẹt nằm trên mặt đất: xoay để trục +Z của mesh hướng lên trời
            case MochiFxEntity.PUDDLE, MochiFxEntity.DOME, MochiFxEntity.SHOCK_RING, MochiFxEntity.SPIRE,
                 MochiFxEntity.TOWER, MochiFxEntity.BOLTS ->
                    matrices.multiply(new Quaternionf().rotationX((float) Math.toRadians(-90.0)));
            // Mesh có hướng: yaw quanh Y rồi pitch quanh X (đúng quy ước hướng nhìn của Minecraft)
            case MochiFxEntity.DONUT_PUNCH, MochiFxEntity.MISSILE, MochiFxEntity.SPIKE -> {
                matrices.multiply(new Quaternionf().rotationY((float) Math.toRadians(-s.yaw)));
                matrices.multiply(new Quaternionf().rotationX((float) Math.toRadians(s.pitch)));
            }
            default -> { }
        }
        queue.submitCustom(matrices, RenderLayers.entityTranslucent(texture),
                (entry, consumer) -> build(s, new VertexSink(entry, consumer)));
        matrices.pop();
    }

    private static void build(MochiFxRenderState s, Meshes.Sink sink) {
        switch (s.kind) {
            case MochiFxEntity.DONUT_PUNCH -> donutPunch(s, sink);
            case MochiFxEntity.CHARGE_SPHERE -> chargeSphere(s, sink);
            case MochiFxEntity.MISSILE -> missile(s, sink);
            case MochiFxEntity.FIREBALL -> fireball(s, sink);
            case MochiFxEntity.PUDDLE -> puddle(s, sink);
            case MochiFxEntity.DOME -> dome(s, sink);
            case MochiFxEntity.SPIKE -> spike(s, sink);
            case MochiFxEntity.SHOCK_RING -> shockRing(s, sink);
            case MochiFxEntity.SPIRE -> spire(s, sink);
            case MochiFxEntity.TOWER -> tower(s, sink);
            case MochiFxEntity.CLOTHESLINE -> clothesline(s, sink);
            case MochiFxEntity.BOLTS -> bolts(s, sink);
            default -> { }
        }
    }

    // ---------------------------------------------------------------- M1: donut + cánh tay Haki

    private static void donutPunch(MochiFxRenderState s, Meshes.Sink sink) {
        float t = s.ageF;
        float life = s.maxAge;

        // Donut bật ra (0-3 tick) rồi co lại cuối đời
        float scale = easeOutBack(clamp01(t / 3f)) * (1f - smooth(clamp01((t - (life - 4f)) / 4f)));
        if (scale > 0.01f) {
            // OrganicTorusMesh: hình xuyến mượt, đổ bóng 3 tông, bề mặt gợn nhẹ như bột nhào
            float sc = s.extra >= 2f ? 2.2f : 1f; // extra >= 2: donut khổng lồ của chiêu V
            float bigR = 0.75f * scale * sc;
            float tube = 0.27f * scale * sc;
            Meshes.torus(sink, bigR, tube, tube, 28, 12,
                    (nx, ny, nz, u, v) -> Meshes.scale(MOCHI, Meshes.toon(nx, ny, nz)),
                    (ang, v) -> 1f + 0.05f * (float) Math.sin(3f * ang + t * 0.5f));
        }

        // Cánh tay: bật ra nhanh (tick 2-6), giữ, rồi rút lại (tick 9-13)
        float ext;
        if (t < 2f) ext = 0f;
        else if (t < 6f) ext = easeOutCubic((t - 2f) / 4f);
        else if (t < 9f) ext = 1f;
        else ext = 1f - easeInCubic(clamp01((t - 9f) / 4f));

        float length = s.size * ext;
        if (length > 0.7f) {
            hakiArm(sink, length, s.extra >= 1f, s.extra >= 2f ? 2.2f : 1f, t);
        }
    }

    /** HakiFistMesh: gốc trắng mochi -> thân tay xanh dương đậm bóng loáng -> nắm đấm; kèm 3 vòng nón sóng áp lực trắng. */
    private static void hakiArm(Meshes.Sink sink, float length, boolean big, float sc, float t) {
        float fistR = (big ? 0.62f : 0.5f) * sc;
        float zc = length - fistR * 0.9f;               // tâm nắm đấm
        float zShaft = Math.max(0.3f, zc - fistR * 0.6f); // điểm kết thúc thân tay

        int shaftPts = 6;
        int fistPts = 11;
        float[] pr = new float[shaftPts + fistPts];
        float[] pz = new float[shaftPts + fistPts];
        for (int k = 0; k < shaftPts; k++) {
            float f = k / (float) (shaftPts - 1);
            pz[k] = zShaft * f;
            pr[k] = (0.28f + 0.07f * f) * sc;
        }
        for (int k = 0; k < fistPts; k++) {
            double phi = Math.toRadians(-50.0 + 14.0 * k);
            pr[shaftPts + k] = fistR * (float) Math.cos(phi);
            pz[shaftPts + k] = zc + fistR * 1.15f * (float) Math.sin(phi);
        }

        Meshes.lathe(sink, pr, pz, 20, (nx, ny, nz, u, v) -> {
            float mix = smooth(clamp01((v - 0.04f) / 0.2f)); // 0 = trắng mochi ở gốc, 1 = Haki
            int mochi = Meshes.scale(MOCHI, Meshes.toon(nx, ny, nz));
            int haki = Meshes.lerp(HAKI_DARK, HAKI_LIGHT, 0.5f + 0.5f * ny);
            float spec = Math.max(0f, nx * -0.4f + ny * 0.8f + nz * 0.45f); // dải phản sáng
            spec = spec * spec * spec * spec * spec * spec;
            haki = Meshes.lerp(haki, HAKI_GLOSS, Math.min(1f, spec * 0.9f));
            return Meshes.lerp(mochi, haki, mix);
        }, Meshes.NO_MOD);

        // Vòng nón sóng áp lực trắng trượt dọc thân tay
        for (int k = 0; k < 3; k++) {
            float ph = (t * 0.12f + k / 3f) % 1f;
            float zk = 0.3f + ph * zShaft;
            float alpha = 0.55f * (1f - ph);
            // đi từ đáy rộng về đỉnh hẹp để pháp tuyến hướng ra ngoài
            float[] cr = {0.95f * sc, 0.36f * sc};
            float[] cz = {zk - 0.7f * sc, zk};
            Meshes.lathe(sink, cr, cz, 16,
                    (nx, ny, nz, u, v) -> Meshes.withAlpha(0xFFFFFFFF, alpha), Meshes.NO_MOD);
        }
    }

    // ---------------------------------------------------------------- Z: khối cầu tụ lực + đạn + cầu lửa

    private static void chargeSphere(MochiFxRenderState s, Meshes.Sink sink) {
        float frac = s.extra;
        float t = s.ageF;
        float radius = 0.25f + 0.6f * frac;

        // Lớp vỏ bột nửa trong suốt, bề mặt gợn sóng
        Meshes.sphere(sink, radius, radius, 20,
                (nx, ny, nz, u, v) -> Meshes.withAlpha(Meshes.scale(MOCHI, 0.9f + 0.1f * ny), 0.5f),
                (ang, v) -> 1f + 0.06f * (float) Math.sin(5f * ang + t * 0.7f) * (float) Math.sin(v * 9.42f + t * 0.5f));
        // Lõi sáng bên trong
        float core = radius * 0.6f;
        Meshes.sphere(sink, core, core, 14,
                (nx, ny, nz, u, v) -> Meshes.withAlpha(0xFFFFFFFF, 0.85f), Meshes.NO_MOD);
    }

    private static void missile(MochiFxRenderState s, Meshes.Sink sink) {
        float t = s.ageF;
        float k = s.size;

        // Nắm đấm bọc bột
        Meshes.sphere(sink, 0.4f * k, 0.5f * k, 16,
                (nx, ny, nz, u, v) -> Meshes.scale(MOCHI, Meshes.toon(nx, ny, nz)), Meshes.NO_MOD);

        // Đuôi lửa: hai lớp nón (cam ngoài, vàng trong) bập bùng
        float[] tailR = {0.0f, 0.55f * k};
        float[] tailZ = {-2.6f * k, -0.1f * k};
        Meshes.lathe(sink, tailR, tailZ, 14, (nx, ny, nz, u, v) -> {
            int c = Meshes.lerp(FIRE_RED, FIRE_ORANGE, v);
            return Meshes.withAlpha(c, 0.25f + 0.6f * v);
        }, (ang, v) -> 1f + 0.15f * (float) Math.sin(7f * ang + t * 2.5f));

        float[] coreR = {0.0f, 0.32f * k};
        float[] coreZ = {-1.7f * k, -0.05f * k};
        Meshes.lathe(sink, coreR, coreZ, 12, (nx, ny, nz, u, v) -> {
            int c = Meshes.lerp(FIRE_ORANGE, FIRE_YELLOW, v);
            return Meshes.withAlpha(c, 0.3f + 0.65f * v);
        }, (ang, v) -> 1f + 0.12f * (float) Math.sin(5f * ang - t * 3f));
    }

    private static void fireball(MochiFxRenderState s, Meshes.Sink sink) {
        float p = clamp01(s.ageF / Math.max(1, s.maxAge));
        float radius = s.size * (0.35f + 0.65f * easeOutCubic(p));
        float fade = 1f - p;
        float t = s.ageF;

        Meshes.Mod wobble = (ang, v) -> 1f + 0.08f * (float) Math.sin(6f * ang + t) * (float) Math.sin(v * 6.28f + t * 0.7f);
        layer(sink, radius, FIRE_RED, 0.55f * fade, wobble);
        layer(sink, radius * 0.8f, FIRE_ORANGE, 0.75f * (1f - 0.8f * p), wobble);
        layer(sink, radius * 0.55f, FIRE_YELLOW, 0.9f * (1f - 0.6f * p), wobble);
    }

    private static void layer(Meshes.Sink sink, float radius, int color, float alpha, Meshes.Mod mod) {
        if (alpha <= 0.01f) return;
        Meshes.sphere(sink, radius, radius, 18,
                (nx, ny, nz, u, v) -> Meshes.withAlpha(Meshes.lerp(color, 0xFFFFFFFF, 0.2f * Math.max(0f, ny)), alpha), mod);
    }

    // ---------------------------------------------------------------- Vũng / vòm / gai / sóng áp lực

    private static void puddle(MochiFxRenderState s, Meshes.Sink sink) {
        float t = s.ageF;
        float life = s.maxAge;
        float grow = Math.max(1f, s.extra);
        float radius = Math.max(0.02f, s.size * easeOutCubic(clamp01(t / grow)));
        float fade = 1f - smooth(clamp01((t - life * 0.7f) / (life * 0.3f)));
        if (fade <= 0.01f) return;
        float seed = s.size * 7.3f;

        // Từ mép vào tâm, hơi phồng ở giữa như vũng bột dẻo
        float[] pr = {radius, radius * 0.7f, radius * 0.35f, 0f};
        float[] pz = {0f, 0.03f, 0.05f, 0.06f};
        Meshes.lathe(sink, pr, pz, 24,
                (nx, ny, nz, u, v) -> Meshes.withAlpha(Meshes.scale(MOCHI, Meshes.toon(nx, ny, nz)), 0.92f * fade),
                (ang, v) -> 1f + 0.10f * (float) Math.sin(5f * ang + seed) + 0.06f * (float) Math.sin(9f * ang + 2f * seed));
    }

    private static void dome(MochiFxRenderState s, Meshes.Sink sink) {
        float t = s.ageF;
        float life = s.maxAge;
        float rise = easeOutBack(clamp01(t / 8f)) * (1f - smooth(clamp01((t - (life - 6f)) / 6f)));
        if (rise <= 0.01f) return;

        shell(sink, s.size, s.size * 0.8f * rise, 0.42f, t);
        shell(sink, s.size * 0.88f, s.size * 0.7f * rise, 0.3f, t + 3f);
    }

    /** Vỏ bán cầu bột trắng nửa trong suốt, mép gợn sóng. */
    private static void shell(Meshes.Sink sink, float radius, float height, float alpha, float t) {
        int n = 10;
        float[] pr = new float[n];
        float[] pz = new float[n];
        for (int k = 0; k < n; k++) {
            double phi = Math.toRadians(90.0 * k / (n - 1));
            pr[k] = radius * (float) Math.cos(phi);
            pz[k] = height * (float) Math.sin(phi);
        }
        Meshes.lathe(sink, pr, pz, 28,
                (nx, ny, nz, u, v) -> Meshes.withAlpha(Meshes.scale(MOCHI, Meshes.toon(nx, ny, nz)), alpha),
                (ang, v) -> 1f + 0.05f * (float) Math.sin(8f * ang + t * 0.6f) * (1f - v));
    }

    private static void spike(MochiFxRenderState s, Meshes.Sink sink) {
        float t = s.ageF;
        float life = s.maxAge;
        float grow = easeOutBack(clamp01(t / 5f));
        float retract = smooth(clamp01((t - (life - 6f)) / 6f));
        float f = grow * (1f - retract);
        if (f <= 0.02f) return;

        float height = s.size * f;
        float base = s.extra * (1f - 0.3f * retract);
        float[] pr = {base, base * 0.55f, 0f};
        float[] pz = {0f, height * 0.5f, height};
        Meshes.lathe(sink, pr, pz, 12,
                (nx, ny, nz, u, v) -> Meshes.lerp(Meshes.scale(MOCHI, Meshes.toon(nx, ny, nz)), 0xFFFFFFFF, v * 0.5f),
                Meshes.NO_MOD);
    }

    // ---------------------------------------------------------------- X: cụm gai bột đâm từ vũng mochi

    private static final int DARK_TIP = 0xFF23232B;

    /** Trắng bột đổ bóng 3 tông, mũi gai chuyển dần sang xám đen. */
    private static final Meshes.ColorFn PRONG_COLOR = (nx, ny, nz, u, v) -> {
        int base = Meshes.scale(MOCHI, Meshes.toon(nx, ny, nz));
        return Meshes.lerp(base, DARK_TIP, smooth(clamp01((v - 0.74f) / 0.14f)));
    };

    private record Offset(Meshes.Sink inner, float dx, float dy, float dz) implements Meshes.Sink {
        @Override
        public void vertex(float x, float y, float z, float nx, float ny, float nz, int argb) {
            inner.vertex(x + dx, y + dy, z + dz, nx, ny, nz, argb);
        }
    }

    /** Số giả ngẫu nhiên ổn định theo seed (mọi frame cho cùng kết quả, không cần lưu trạng thái). */
    private static float rnd(float seed, int i) {
        double x = Math.sin(seed * 12.9898 + i * 78.233) * 43758.5453;
        return (float) (x - Math.floor(x));
    }

    /** size = chiều cao gai giữa, extra = seed ngẫu nhiên. Mesh nằm trên mặt phẳng XY, gai chĩa theo +Z (lên trời). */
    private static void spire(MochiFxRenderState s, Meshes.Sink sink) {
        float t = s.ageF;
        float life = s.maxAge;
        float retract = smooth(clamp01((t - (life - 8f)) / 8f));
        float f = easeOutBack(clamp01(t / 6f)) * (1f - retract);
        float seed = s.extra;
        float height = s.size;
        float k = height / 4.5f; // hệ số tỉ lệ so với cụm gai chuẩn cao 4.5 block

        if (f > 0.02f) {
            // Vũng bột dẻo ở chân cụm gai, nở nhanh
            float blob = height * 0.32f * easeOutCubic(clamp01(t / 4f)) * (1f - 0.6f * retract);
            Meshes.lathe(sink, new float[] {blob, blob * 0.7f, blob * 0.35f, 0f}, new float[] {0f, 0.06f, 0.11f, 0.13f}, 20,
                    (nx, ny, nz, u, v) -> Meshes.scale(MOCHI, Meshes.toon(nx, ny, nz)),
                    (ang, v) -> 1f + 0.12f * (float) Math.sin(5f * ang + seed) + 0.07f * (float) Math.sin(9f * ang + 2f * seed));

            // Gai giữa: to, cao, hơi nghiêng
            Meshes.bentCone(sink, 0f, 0f, 0.55f * k, height * f,
                    (rnd(seed, 0) - 0.5f) * 0.8f * k, (rnd(seed, 1) - 0.5f) * 0.8f * k, 12, 9, PRONG_COLOR);

            // 6 gai vừa cong tỏa ra xung quanh
            for (int i = 0; i < 6; i++) {
                float a = (float) (i * Math.PI / 3.0) + rnd(seed, 10 + i) * 0.6f;
                float len = height * (0.5f + 0.35f * rnd(seed, 20 + i)) * f;
                float lean = len * 0.4f;
                Meshes.bentCone(sink, (float) Math.cos(a) * 0.5f * k, (float) Math.sin(a) * 0.5f * k,
                        (0.3f + 0.08f * rnd(seed, 30 + i)) * k, len,
                        (float) Math.cos(a) * lean, (float) Math.sin(a) * lean, 10, 8, PRONG_COLOR);
            }
            // 3 gai thấp ở rìa cho đầy cụm
            for (int i = 0; i < 3; i++) {
                float a = (float) (i * Math.PI * 2.0 / 3.0) + 0.5f + rnd(seed, 40 + i);
                float len = height * 0.28f * f;
                Meshes.bentCone(sink, (float) Math.cos(a) * 0.95f * k, (float) Math.sin(a) * 0.95f * k,
                        0.2f * k, len, (float) Math.cos(a) * len * 0.5f, (float) Math.sin(a) * len * 0.5f, 8, 6, PRONG_COLOR);
            }
        }

        // Mảnh bột văng tung tóe theo đường parabol rồi rơi xuống
        for (int i = 0; i < 14; i++) {
            float a = rnd(seed, 50 + i) * 6.2832f;
            float vh = (0.1f + 0.2f * rnd(seed, 70 + i)) * k;
            float vy = (0.35f + 0.3f * rnd(seed, 90 + i)) * k;
            float d = 0.5f * k + vh * t;
            float z = vy * t - 0.04f * k * t * t;
            if (z < 0f) continue;
            float r = (0.07f + 0.09f * rnd(seed, 110 + i)) * k;
            Meshes.sphere(new Offset(sink, (float) Math.cos(a) * d, (float) Math.sin(a) * d, z), r, r, 8,
                    (nx, ny, nz, u, v) -> Meshes.scale(MOCHI, Meshes.toon(nx, ny, nz)), Meshes.NO_MOD);
        }
    }

    private static void shockRing(MochiFxRenderState s, Meshes.Sink sink) {
        float p = clamp01(s.ageF / Math.max(1, s.maxAge));
        float radius = s.size * (0.25f + 0.75f * easeOutCubic(p));
        float width = 0.28f * (1f - 0.5f * p);
        float alpha = 1f - smooth(clamp01((p - 0.4f) / 0.6f));
        if (alpha <= 0.01f) return;
        if (s.extra >= 1f) {
            // Sóng áp lực Haki: viền đen ngoài, lõi trắng, đường vàng mảnh
            Meshes.torus(sink, radius, width * 1.7f, 0.10f, 44, 8,
                    (nx, ny, nz, u, v) -> Meshes.withAlpha(0xFF111116, 0.8f * alpha), Meshes.NO_MOD);
            Meshes.torus(sink, radius, width, 0.14f, 44, 8,
                    (nx, ny, nz, u, v) -> Meshes.withAlpha(0xFFFFFFFF, 0.9f * alpha), Meshes.NO_MOD);
            Meshes.torus(sink, radius + width * 1.2f, 0.07f, 0.08f, 44, 6,
                    (nx, ny, nz, u, v) -> Meshes.withAlpha(0xFFFFC857, alpha), Meshes.NO_MOD);
        } else {
            Meshes.torus(sink, radius, width, 0.07f, 40, 8,
                    (nx, ny, nz, u, v) -> Meshes.withAlpha(0xFFFFFFFF, 0.85f * alpha), Meshes.NO_MOD);
        }
    }

    // ---------------------------------------------------------------- X: MỘT cột gai cao hơn 10 block

    private static final Meshes.ColorFn TOWER_COLOR = (nx, ny, nz, u, v) -> {
        int base = Meshes.scale(MOCHI, Meshes.toon(nx, ny, nz));
        return Meshes.lerp(base, DARK_TIP, smooth(clamp01((v - 0.9f) / 0.07f))); // chỉ mũi trên cùng sẫm màu
    };

    /** size = chiều cao, extra = seed. Đâm lên gần như tức thì (3 tick), quanh thân mọc gai nhỏ. */
    private static void tower(MochiFxRenderState s, Meshes.Sink sink) {
        float t = s.ageF;
        float life = s.maxAge;
        float grow = easeOutCubic(clamp01(t / 3f));
        float retract = smooth(clamp01((t - (life - 10f)) / 10f));
        float f = grow * (1f - retract);
        float seed = s.extra;
        float baseR = 1.15f * (1f - 0.25f * retract);

        // Vũng bột + mảnh bột văng ở chân cột
        float blob = 2.4f * easeOutCubic(clamp01(t / 3f)) * (1f - 0.5f * retract);
        Meshes.lathe(sink, new float[] {blob, blob * 0.7f, blob * 0.35f, 0f}, new float[] {0f, 0.08f, 0.14f, 0.17f}, 24,
                (nx, ny, nz, u, v) -> Meshes.scale(MOCHI, Meshes.toon(nx, ny, nz)),
                (ang, v) -> 1f + 0.10f * (float) Math.sin(5f * ang + seed) + 0.06f * (float) Math.sin(9f * ang + 2f * seed));
        droplets(sink, seed, 2.4f, t, 20);

        if (f <= 0.02f) return;
        float h = s.size * f;
        float bendX = (rnd(seed, 0) - 0.5f) * 1.4f * f;
        float bendY = (rnd(seed, 1) - 0.5f) * 1.4f * f;
        Meshes.bentCone(sink, 0f, 0f, baseR, h, bendX, bendY, 22, 20, TOWER_COLOR);

        // Gai nhỏ mọc quanh thân, chĩa ra ngoài và lên trên
        int n = 32;
        for (int i = 0; i < n; i++) {
            float pos = 0.05f + 0.85f * (i / (float) (n - 1));      // vị trí dọc thân 0..1
            float a = i * 2.39996f + rnd(seed, 100 + i) * 0.5f;
            float r = baseR * (float) Math.pow(1f - pos, 0.85) * 0.92f;
            float ca = (float) Math.cos(a);
            float sa = (float) Math.sin(a);
            float bx = bendX * pos * pos + ca * r;
            float by = bendY * pos * pos + sa * r;
            float bz = h * pos;
            float len = (0.55f + 0.55f * rnd(seed, 200 + i)) * (1f - 0.5f * pos);
            Meshes.bentCone(Meshes.aligned(sink, bx, by, bz, ca * 0.85f, sa * 0.85f, 0.55f), 0f, 0f,
                    0.17f * (1f - 0.5f * pos), len, 0f, 0f, 8, 3, PRONG_COLOR);
        }
    }

    // ---------------------------------------------------------------- C: dây bột + MỘT chùy gai quay quanh

    private static final Meshes.ColorFn SPIKE_COLOR = (nx, ny, nz, u, v) ->
            Meshes.lerp(Meshes.scale(0xFF4A4A54, Meshes.toon(nx, ny, nz)), 0xFF16161C, v);

    /**
     * Entity đặt ở điểm trụ (vai người dùng). yaw = phương vị bắt đầu (rad), pitch = độ trễ (tick),
     * extra = 0 pha xoay ngang, 1 pha cung quật. Vị trí đầu chùy tính bằng cùng công thức với server (ClotheslineMath).
     */
    private static void clothesline(MochiFxRenderState s, Meshes.Sink sink) {
        boolean arc = s.extra >= 0.5f;
        float t = Math.max(0f, s.ageF - (arc ? 0f : s.pitch));
        Vec3d head = arc ? ClotheslineMath.arcPos(s.yaw, t) : ClotheslineMath.spinPos(s.yaw, t);
        float hx = (float) head.x;
        float hy = (float) head.y;
        float hz = (float) head.z;
        float len = (float) Math.sqrt(hx * hx + hy * hy + hz * hz);
        if (len < 0.2f) return;

        // Sợi dây bột mochi dẻo từ vai tới đầu chùy
        Meshes.Sink rope = Meshes.aligned(sink, 0f, 0f, 0f, hx / len, hy / len, hz / len);
        Meshes.lathe(rope, new float[] {0.16f, 0.12f, 0.10f}, new float[] {0f, len * 0.5f, len}, 10,
                (nx, ny, nz, u, v) -> Meshes.scale(MOCHI, Meshes.toon(nx, ny, nz)),
                (ang, v) -> 1f + 0.07f * (float) Math.sin(6f * ang + v * 12f + t * 0.8f));

        // Chùy gai duy nhất: cầu bột trắng gắn gai đen-xám, tự xoay quanh mình
        Meshes.Sink mace = new Offset(sink, hx, hy, hz);
        Meshes.sphere(mace, 0.62f, 0.62f, 14,
                (nx, ny, nz, u, v) -> Meshes.scale(MOCHI, Meshes.toon(nx, ny, nz)), Meshes.NO_MOD);
        int n = 18;
        for (int i = 0; i < n; i++) {
            float y = 1f - 2f * (i + 0.5f) / n;
            float rr = (float) Math.sqrt(Math.max(0f, 1f - y * y));
            float phi = i * 2.39996f + t * 0.35f;
            float dx = rr * (float) Math.cos(phi);
            float dy = rr * (float) Math.sin(phi);
            Meshes.bentCone(Meshes.aligned(mace, dx * 0.55f, dy * 0.55f, y * 0.55f, dx, dy, y), 0f, 0f,
                    0.14f, 0.5f, 0f, 0f, 8, 3, SPIKE_COLOR);
        }
    }

    // ---------------------------------------------------------------- C: sét Haki trên mặt đất

    private static void bolts(MochiFxRenderState s, Meshes.Sink sink) {
        float p = clamp01(s.ageF / Math.max(1, s.maxAge));
        float alpha = 1f - smooth(clamp01((p - 0.35f) / 0.65f));
        if (alpha <= 0.01f) return;
        float reach = s.size * easeOutCubic(clamp01(s.ageF / 3f)); // bung ra cực nhanh
        float seed = s.extra;
        int bolts = 12 + (int) (rnd(seed, 99) * 7f); // 12-18 tia tỏa hướng tâm

        for (int i = 0; i < bolts; i++) {
            int pts = 9;
            float[] xs = new float[pts];
            float[] ys = new float[pts];
            float[] wOuter = new float[pts];
            float[] wInner = new float[pts];
            float ang = i * 6.2832f / bolts + (rnd(seed, i) - 0.5f) * 0.35f;
            float r = 0.5f;
            for (int k = 0; k < pts; k++) {
                xs[k] = r * (float) Math.cos(ang);
                ys[k] = r * (float) Math.sin(ang);
                float taper = 1f - k / (float) pts;
                wInner[k] = 0.05f + 0.13f * taper;
                wOuter[k] = wInner[k] * 1.9f;
                r += reach / pts * (0.8f + 0.4f * rnd(seed, 300 + i * 10 + k));
                ang += (rnd(seed, 500 + i * 10 + k) - 0.5f) * 0.5f; // gấp khúc ngẫu nhiên
            }
            Meshes.strip(sink, xs, ys, wOuter, 0.06f, Meshes.withAlpha(0xFFFFFFFF, 0.9f * alpha));
            Meshes.strip(sink, xs, ys, wInner, 0.075f, Meshes.withAlpha(0xFF0B0B10, alpha));
        }
    }

    // ---------------------------------------------------------------- Khối đất/đá 3D giả (BlockState thật)

    private static void debris(MochiFxRenderState s, MatrixStack matrices, OrderedRenderCommandQueue queue) {
        float t = s.ageF;
        float life = s.maxAge;
        boolean crater = s.extra >= 1f; // vòng miệng hố: nhô lên rồi chìm; ngược lại: mảnh văng xoay lộn nhào
        float sunk = smooth(clamp01((t - (life - 14f)) / 14f));
        float scale = s.size;
        float yOff;
        if (crater) {
            yOff = -0.8f + 1.4f * easeOutCubic(clamp01(t / 5f)) - 1.3f * sunk + scale * 0.5f;
        } else {
            yOff = -0.9f * sunk;
            scale = scale * (1f - 0.5f * sunk);
        }
        float spin = crater ? 0f : Math.min(t, 22f);

        matrices.push();
        matrices.translate(0f, yOff, 0f);
        matrices.multiply(new Quaternionf().rotationXYZ(
                spin * (0.12f + 0.2f * rnd(s.yaw, 1)),
                spin * (0.15f + 0.2f * rnd(s.yaw, 2)),
                spin * (0.10f + 0.2f * rnd(s.pitch, 3))));
        matrices.scale(scale, scale, scale);
        matrices.translate(-0.5f, -0.5f, -0.5f);
        // Dùng chính model/texture của block mặt đất (light hơi dịu hơn full-bright)
        queue.submitBlock(matrices, s.block, 0xC000C0, 655360, 0);
        matrices.pop();
    }

    /** Mảnh bột văng theo đường parabol rồi rơi xuống (hiệu ứng trang trí quanh cột gai). */
    private static void droplets(Meshes.Sink sink, float seed, float k, float t, int count) {
        for (int i = 0; i < count; i++) {
            float a = rnd(seed, 50 + i) * 6.2832f;
            float vh = (0.1f + 0.2f * rnd(seed, 70 + i)) * k;
            float vy = (0.35f + 0.3f * rnd(seed, 90 + i)) * k;
            float d = 0.5f * k + vh * t;
            float z = vy * t - 0.04f * k * t * t;
            if (z < 0f) continue;
            float r = (0.07f + 0.09f * rnd(seed, 110 + i)) * k;
            Meshes.sphere(new Offset(sink, (float) Math.cos(a) * d, (float) Math.sin(a) * d, z), r, r, 8,
                    (nx, ny, nz, u, v) -> Meshes.scale(MOCHI, Meshes.toon(nx, ny, nz)), Meshes.NO_MOD);
        }
    }

    // ---------------------------------------------------------------- Hàm làm mượt

    private static float clamp01(float x) {
        return x < 0f ? 0f : Math.min(x, 1f);
    }

    private static float smooth(float x) {
        return x * x * (3f - 2f * x);
    }

    private static float easeOutCubic(float x) {
        float a = 1f - x;
        return 1f - a * a * a;
    }

    private static float easeInCubic(float x) {
        return x * x * x;
    }

    private static float easeOutBack(float x) {
        float c1 = 1.70158f;
        float c3 = c1 + 1f;
        float a = x - 1f;
        return 1f + c3 * a * a * a + c1 * a * a;
    }
}
