package com.streamcasino.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Displays juicy, animated on-screen banners right in front of the player's face
 * instead of spamming Minecraft chat!
 */
public class HudToastManager {
    public record Toast(String title, String subtitle, String playerSkin, int accentColor, long createdMs, long durationMs) {}

    private static final List<Toast> TOASTS = new ArrayList<>();
    private static Toast spotlight = null;

    public static void showToast(String title, String subtitle, String playerSkin, int accentColor, long durationMs) {
        synchronized (TOASTS) {
            TOASTS.add(0, new Toast(title, subtitle, playerSkin, accentColor, System.currentTimeMillis(), durationMs));
            while (TOASTS.size() > 4) TOASTS.remove(TOASTS.size() - 1);
        }
    }

    public static void showSpotlight(String title, String subtitle, String playerSkin, int accentColor, long durationMs) {
        spotlight = new Toast(title, subtitle, playerSkin, accentColor, System.currentTimeMillis(), durationMs);
    }

    public static void render(DrawContext ctx, int width, int height) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null) return;
        TextRenderer tr = mc.textRenderer;
        long now = System.currentTimeMillis();

        // Top-right sliding animated toasts
        synchronized (TOASTS) {
            Iterator<Toast> it = TOASTS.iterator();
            int idx = 0;
            while (it.hasNext()) {
                Toast t = it.next();
                long age = now - t.createdMs;
                if (age > t.durationMs) { it.remove(); continue; }

                float enter = Math.min(1f, age / 220f);
                float exit = Math.min(1f, (t.durationMs - age) / 280f);
                float slide = 1f - (float) Math.pow(1f - Math.min(enter, exit), 3f);

                int bw = 210, bh = 38;
                int bx = (int) (width - bw - 12 + (1f - slide) * 240);
                int by = 14 + idx * (bh + 8);
                UiGraphics.drawGlowPanel(ctx, bx, by, bw, bh, 0xEE0D1220, t.accentColor);
                SkinAvatarCache.drawPlayerHeadBordered(ctx, t.playerSkin, bx + 6, by + 6, 26, t.accentColor);
                ctx.drawTextWithShadow(tr, t.title, bx + 39, by + 7, 0xFFFFFFFF);
                ctx.drawTextWithShadow(tr, t.subtitle, bx + 39, by + 20, 0xFFE2E8F0);
                idx++;
            }
        }

        // Giant Center Spotlight Banner (on wins / raffle winners!)
        if (spotlight != null) {
            long age = now - spotlight.createdMs;
            if (age > spotlight.durationMs) {
                spotlight = null;
            } else {
                float bounce = (age < 320) ? (float) (1.0 + Math.sin(age / 45.0) * 0.08 * (1.0 - age / 320.0)) : 1.0f;
                int bw = (int) (290 * bounce);
                int bh = (int) (68 * bounce);
                int bx = (width - bw) / 2;
                int by = Math.max(24, height / 6);
                UiGraphics.drawGlowPanel(ctx, bx, by, bw, bh, 0xF00B1020, spotlight.accentColor);
                SkinAvatarCache.drawPlayerHeadBordered(ctx, spotlight.playerSkin, bx + 12, by + 12, 42, spotlight.accentColor);
                ctx.drawTextWithShadow(tr, spotlight.title, bx + 64, by + 15, spotlight.accentColor);
                ctx.drawTextWithShadow(tr, spotlight.subtitle, bx + 64, by + 32, 0xFFFFFFFF);
            }
        }
    }
}
