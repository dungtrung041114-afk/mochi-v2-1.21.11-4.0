package com.mochiv2.client;

import com.mochiv2.MochiConstants;
import com.mochiv2.MochiMod;
import com.mochiv2.network.SkillInputPayload;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/**
 * 5 phím chiêu Z, X, C, V, F (đổi được trong Controls > Mochi V2).
 * Client chỉ báo "nhấn/thả" lên server; server quyết định chiêu có chạy hay không.
 * Lưu ý: phím F mặc định trùng "Hoán đổi tay" của vanilla, hãy đổi một trong hai trong Controls.
 */
public final class MochiKeys {
    private MochiKeys() {}

    private static final String[] LETTERS = {"z", "x", "c", "v", "f"};
    private static final int[] DEFAULT_CODES = {
            GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_X, GLFW.GLFW_KEY_C, GLFW.GLFW_KEY_V, GLFW.GLFW_KEY_F
    };

    private static final KeyBinding.Category CATEGORY = KeyBinding.Category.create(MochiMod.id("main"));
    private static final KeyBinding[] KEYS = new KeyBinding[MochiConstants.SKILL_COUNT];
    private static final boolean[] DOWN = new boolean[MochiConstants.SKILL_COUNT];

    public static void register() {
        for (int i = 0; i < KEYS.length; i++) {
            KEYS[i] = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                    "key.mochi.skill_" + LETTERS[i], InputUtil.Type.KEYSYM, DEFAULT_CODES[i], CATEGORY, i));
        }
    }

    public static void tick(MinecraftClient client) {
        if (client.player == null || client.getNetworkHandler() == null) {
            java.util.Arrays.fill(DOWN, false);
            return;
        }
        for (int i = 0; i < KEYS.length; i++) {
            // wasPressed() đếm cả cú bấm nhanh (nhấn + thả trong cùng 1 tick)
            boolean pressedEvent = false;
            while (KEYS[i].wasPressed()) {
                pressedEvent = true;
            }
            boolean down = KEYS[i].isPressed();

            if (pressedEvent && !DOWN[i] && ClientMochiState.active) {
                DOWN[i] = true;
                ClientPlayNetworking.send(new SkillInputPayload(i, true));
            }
            if (DOWN[i] && !down) {
                DOWN[i] = false;
                ClientPlayNetworking.send(new SkillInputPayload(i, false));
            }
        }
    }
}
