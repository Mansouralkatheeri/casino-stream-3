package com.streamcasino.hud;

import com.streamcasino.chat.StreamChatManager;
import com.streamcasino.config.ConfigManager;
import com.streamcasino.config.ModConfig;
import com.streamcasino.payment.PaymentTracker;
import com.streamcasino.raffle.RaffleManager;
import com.streamcasino.render.HudToastManager;
import com.streamcasino.render.UiGraphics;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

public class OverlayHud {
    public static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.player == null) return;
        int sw = mc.getWindow().getScaledWidth();
        int sh = mc.getWindow().getScaledHeight();

        // Always render on-screen animated win/pay banners right in front of your face!
        HudToastManager.render(ctx, sw, sh);

        ModConfig cfg = ConfigManager.get();
        if (!cfg.showHudOverlay || mc.currentScreen != null) return;
        TextRenderer tr = mc.textRenderer;
        int x = cfg.hudX, y = cfg.hudY;
        UiGraphics.drawGlowPanel(ctx, x, y, 168, 48, 0xCC0D1220, cfg.dryRunMode ? 0xFFFACC15 : 0xFF4ADE80);
        ctx.drawTextWithShadow(tr, "§6§lCASINO ULTRA §8" + (cfg.dryRunMode ? "[DRY]" : "[LIVE]"), x + 8, y + 6, 0xFFFFFF);
        String st = (StreamChatManager.twitch().isConnected() ? "§a●TW " : "§8●TW ")
            + (StreamChatManager.youtube().isConnected() ? "§a●YT " : "§8●YT ")
            + (StreamChatManager.tiktok().isConnected() ? "§a●TT" : "§8●TT");
        ctx.drawTextWithShadow(tr, st, x + 8, y + 19, 0xFFFFFF);
        ctx.drawTextWithShadow(tr, "§bRaffle: §f" + RaffleManager.getEntries().size() + "/" + cfg.raffleTargetPlayers
            + "  §ePay: §f" + PaymentTracker.getPending().size(), x + 8, y + 32, 0xFFFFFF);
    }
}
