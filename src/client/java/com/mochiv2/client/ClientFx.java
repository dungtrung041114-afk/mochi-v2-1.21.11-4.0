package com.mochiv2.client;

import com.mochiv2.network.ClientFxPayload;
import java.util.Random;

/** Hiệu ứng màn hình do server yêu cầu: rung camera, Impact Frame (chớp trắng-đen-xanh), nới FOV. */
public final class ClientFx {
    private ClientFx() {}

    private static final Random RNG = new Random();

    private static float shakeAmp;
    private static int shakeTicks;
    private static int shakeTotal = 1;

    public static int impactTicks;

    private static float fovTarget = 1f;
    private static int fovTicks;
    private static int fovTotal = 1;

    public static void apply(ClientFxPayload p) {
        switch (p.kind()) {
            case ClientFxPayload.SHAKE -> {
                // Rung mạnh hơn thì ghi đè rung yếu đang chạy
                float current = shakeTicks > 0 ? shakeAmp * shakeTicks / shakeTotal : 0f;
                if (p.value() >= current) {
                    shakeAmp = p.value();
                    shakeTicks = Math.max(1, p.ticks());
                    shakeTotal = shakeTicks;
                }
            }
            case ClientFxPayload.IMPACT_FRAME -> impactTicks = Math.max(1, p.ticks());
            case ClientFxPayload.FOV -> {
                fovTarget = p.value();
                fovTicks = Math.max(1, p.ticks());
                fovTotal = fovTicks;
            }
            default -> { }
        }
    }

    public static void tick() {
        if (shakeTicks > 0) shakeTicks--;
        if (impactTicks > 0) impactTicks--;
        if (fovTicks > 0) fovTicks--;
    }

    /** Độ lệch yaw (độ) của camera ở khung hình này. */
    public static float shakeYaw() {
        return shakeTicks > 0 ? (RNG.nextFloat() - 0.5f) * 2f * shakeAmp * shakeTicks / shakeTotal : 0f;
    }

    public static float shakePitch() {
        return shakeTicks > 0 ? (RNG.nextFloat() - 0.5f) * 2f * shakeAmp * shakeTicks / shakeTotal : 0f;
    }

    /** Hệ số nhân FOV: tăng dần 6 tick đầu, giữ, rồi hạ dần 6 tick cuối. */
    public static float fovScale() {
        if (fovTicks <= 0) return 1f;
        float elapsed = fovTotal - fovTicks;
        float envelope = Math.min(1f, Math.min(elapsed / 6f, fovTicks / 6f));
        return 1f + (fovTarget - 1f) * Math.max(0f, envelope);
    }

    public static void reset() {
        shakeTicks = 0;
        impactTicks = 0;
        fovTicks = 0;
    }
}
