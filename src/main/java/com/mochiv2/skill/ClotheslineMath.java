package com.mochiv2.skill;

import net.minecraft.util.math.Vec3d;

/**
 * Quỹ đạo chiếc chùy gai của chiêu C. Server dùng để đặt mục tiêu, client dùng để vẽ dây + chùy,
 * nên cả hai luôn khớp nhau mà không cần gửi vị trí từng tick. Mọi vị trí tính tương đối so với điểm trụ (vai người dùng).
 * Quy ước phương vị giống yaw của Minecraft: hướng = (-sin a, 0, cos a).
 */
public final class ClotheslineMath {
    private ClotheslineMath() {}

    public static final int SPIN_TICKS = 32;       // 1.6s xoay vòng
    public static final int ARC_TICKS = 14;        // 0.7s kéo vút lên rồi quật xuống
    public static final double ROPE = 5.0;         // chiều dài dây
    public static final double TURNS = 3.5;        // số vòng xoay
    private static final double BETA0 = Math.toRadians(20.0);
    private static final double BETA1 = Math.toRadians(196.0);
    private static final double H_RADIUS = ROPE * Math.cos(BETA0); // bán kính ngang lúc xoay = lúc bắt đầu cung
    private static final double LIFT0 = 0.2;
    private static final double LIFT1 = ROPE * Math.sin(BETA0);

    private static double clamp01(double x) {
        return x < 0 ? 0 : Math.min(x, 1);
    }

    /** Góc quay tích lũy sau t tick: tăng tốc dần (3-4 vòng). */
    public static double spinTheta(double t) {
        double s = clamp01(t / SPIN_TICKS);
        return Math.PI * 2.0 * TURNS * s * s;
    }

    /** Vị trí đầu chùy khi đang xoay ngang, quanh trụ, bắt đầu từ phương vị az0. */
    public static Vec3d spinPos(double az0, double t) {
        double a = az0 + spinTheta(t);
        double s = clamp01(t / SPIN_TICKS);
        return new Vec3d(-Math.sin(a) * H_RADIUS, LIFT0 + (LIFT1 - LIFT0) * s, Math.cos(a) * H_RADIUS);
    }

    /** Phương vị lúc kết thúc xoay, cũng là phương vị của cung quật. */
    public static double endAzimuth(double az0) {
        return az0 + spinTheta(SPIN_TICKS);
    }

    /** Cung thẳng đứng: vút lên đỉnh đầu rồi quật xuống đất ở phía sau lưng. */
    public static Vec3d arcPos(double az, double t) {
        double s = clamp01(t / ARC_TICKS);
        double beta = BETA0 + (BETA1 - BETA0) * s * s; // tăng tốc dần: "kéo vút" rồi nện
        double h = ROPE * Math.cos(beta);
        return new Vec3d(-Math.sin(az) * h, ROPE * Math.sin(beta), Math.cos(az) * h);
    }
}
