package com.mochiv2.client;

import com.mochiv2.MochiConstants;
import com.mochiv2.MochiMod;
import com.mochiv2.skill.Skill;
import com.mochiv2.skill.SkillRegistry;
import java.util.Locale;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.Text;

/** HUD góc phải: bảng 5 chiêu (hồi chiêu), thanh né (Elemental Reflex) và thanh tụ lực khi giữ phím. */
public final class MochiHud {
    private MochiHud() {}

    private static final int PANEL_W = 150;
    private static final int ROW_H = 22;
    private static final int MARGIN = 4;

    public static void register() {
        HudElementRegistry.addLast(MochiMod.id("skills"), MochiHud::render);
        HudElementRegistry.addLast(MochiMod.id("impact_frame"), MochiHud::renderImpactFrame);
    }

    /** Anime Impact Frame: chớp tương phản cực mạnh trắng -> đen -> xanh trong 2-3 tick. */
    private static void renderImpactFrame(DrawContext ctx, RenderTickCounter tickCounter) {
        int ticks = ClientFx.impactTicks;
        if (ticks <= 0) return;
        int color = switch (ticks % 3) {
            case 0 -> 0xF0FFFFFF;
            case 1 -> 0xF0000000;
            default -> 0xE01B4FBF;
        };
        ctx.fill(0, 0, ctx.getScaledWindowWidth(), ctx.getScaledWindowHeight(), color);
    }

    private static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden || !ClientMochiState.active) return;

        TextRenderer tr = mc.textRenderer;
        int sw = ctx.getScaledWindowWidth();
        int sh = ctx.getScaledWindowHeight();

        // Chớp trắng nhẹ khi né thành công
        if (ClientMochiState.flashTicks > 0) {
            int alpha = (int) (0x40 * (ClientMochiState.flashTicks / (float) ClientMochiState.FLASH_TICKS));
            ctx.fill(0, 0, sw, sh, (alpha << 24) | 0xFFFFFF);
        }

        int panelH = MochiConstants.SKILL_COUNT * ROW_H + 6;
        int x = sw - PANEL_W - MARGIN;
        int y = (sh - panelH) / 2;
        ctx.fill(x, y, x + PANEL_W, y + panelH, 0x90101820);

        for (int i = 0; i < MochiConstants.SKILL_COUNT; i++) {
            drawSkillRow(ctx, tr, x, y + 3 + i * ROW_H, i);
        }

        int by = y + panelH + 4;
        drawDodgeBar(ctx, tr, x, by);
        if (ClientMochiState.holdSkill >= 0) {
            drawChargeBar(ctx, tr, x, by + 22);
        }
    }

    private static void drawSkillRow(DrawContext ctx, TextRenderer tr, int x, int y, int index) {
        Skill skill = SkillRegistry.get(index);
        int cd = ClientMochiState.cooldown[index];
        boolean ready = cd <= 0;
        boolean holding = ClientMochiState.holdSkill == index;

        // Ô phím
        int kx = x + 4;
        ctx.fill(kx - 1, y - 1, kx + 17, y + 17, holding ? 0xFFFFC857 : 0xFF000000);
        ctx.fill(kx, y, kx + 16, y + 16, ready ? 0xFFEFE6D2 : 0xFF4A4A55);
        ctx.drawTextWithShadow(tr, skill.letter, kx + 8 - tr.getWidth(skill.letter) / 2, y + 4,
                ready ? 0xFF1E2A44 : 0xFFAAAAAA);

        // Tên chiêu + số giây hồi
        int tx = kx + 22;
        ctx.drawTextWithShadow(tr, Text.translatable(skill.nameKey), tx, y + 1, ready ? 0xFFFFFFFF : 0xFFAAAAAA);
        if (!ready) {
            String secs = String.format(Locale.ROOT, "%.1fs", cd / 20f);
            ctx.drawTextWithShadow(tr, secs, x + PANEL_W - 4 - tr.getWidth(secs), y + 1, 0xFFFFC857);
        }

        // Thanh hồi chiêu
        int barX = tx;
        int barW = x + PANEL_W - 4 - tx;
        int barY = y + 12;
        float progress = ready ? 1f : 1f - cd / (float) Math.max(1, skill.cooldownTicks);
        ctx.fill(barX, barY, barX + barW, barY + 4, 0xFF2A2F3A);
        ctx.fill(barX, barY, barX + (int) (barW * progress), barY + 4, ready ? 0xFFF6EBD6 : 0xFF6FA8DC);
    }

    private static void drawDodgeBar(DrawContext ctx, TextRenderer tr, int x, int y) {
        ctx.drawTextWithShadow(tr, Text.translatable("hud.mochi.dodge"), x, y, 0xFFFFFFFF);
        float pct = ClientMochiState.dodgeGauge / MochiConstants.DODGE_MAX;
        ctx.fill(x, y + 11, x + PANEL_W, y + 15, 0xFF2A2F3A);
        ctx.fill(x, y + 11, x + (int) (PANEL_W * pct), y + 15, 0xFFF6EBD6);
        // Vạch chia theo số lần né còn lại
        for (float c = MochiConstants.DODGE_COST; c < MochiConstants.DODGE_MAX; c += MochiConstants.DODGE_COST) {
            int mx = x + (int) (PANEL_W * (c / MochiConstants.DODGE_MAX));
            ctx.fill(mx, y + 11, mx + 1, y + 15, 0xFF000000);
        }
    }

    private static void drawChargeBar(DrawContext ctx, TextRenderer tr, int x, int y) {
        Skill skill = SkillRegistry.get(ClientMochiState.holdSkill);
        float pct = Math.min(1f, ClientMochiState.holdTicks / (float) Math.max(1, skill.maxHoldTicks));
        ctx.drawTextWithShadow(tr, Text.translatable(skill.holdLabelKey()), x, y, 0xFFFFC857);
        ctx.fill(x, y + 11, x + PANEL_W, y + 15, 0xFF2A2F3A);
        ctx.fill(x, y + 11, x + (int) (PANEL_W * pct), y + 15, 0xFFFF9F43);
    }
}
