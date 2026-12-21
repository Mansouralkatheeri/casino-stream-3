package com.streamcasino.gui;

import com.streamcasino.chat.StreamChatManager;
import com.streamcasino.config.ConfigManager;
import com.streamcasino.config.ModConfig;
import com.streamcasino.payment.PaymentTracker;
import com.streamcasino.raffle.RaffleManager;
import com.streamcasino.render.PhysicsFX;
import com.streamcasino.render.SkinAvatarCache;
import com.streamcasino.render.UiGraphics;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.List;

public class DashboardScreen extends Screen {
    public DashboardScreen() { super(Text.literal("Stream Casino ULTRA")); }

    @Override
    protected void init() {
        int cx = this.width / 2;
        addDrawableChild(ButtonWidget.builder(Text.literal("§b§l✦ RAFFLE ARENA (R)"),
            b -> client.setScreen(new RaffleScreen())).dimensions(cx - 210, 56, 134, 24).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("§6§l★ 12 CASINO GAMES (C)"),
            b -> client.setScreen(new CasinoGameScreen(null))).dimensions(cx - 68, 56, 146, 24).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("§d⚙ SETTINGS (O)"),
            b -> client.setScreen(new ConfigScreen(this))).dimensions(cx + 86, 56, 124, 24).build());

        // Stream Connect row
        addDrawableChild(ButtonWidget.builder(Text.literal("Twitch: " + (StreamChatManager.twitch().isConnected() ? "§aLIVE" : "§7Connect")),
            b -> { if (StreamChatManager.twitch().isConnected()) StreamChatManager.twitch().disconnect(); else StreamChatManager.connectTwitch(); clearAndInit(); })
            .dimensions(cx - 210, 88, 134, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("YouTube: " + (StreamChatManager.youtube().isConnected() ? "§aLIVE" : "§7Connect")),
            b -> { if (StreamChatManager.youtube().isConnected()) StreamChatManager.youtube().disconnect(); else StreamChatManager.connectYouTube(); clearAndInit(); })
            .dimensions(cx - 68, 88, 146, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("TikTok: " + (StreamChatManager.tiktok().isConnected() ? "§aLIVE" : "§7Connect")),
            b -> { if (StreamChatManager.tiktok().isConnected()) StreamChatManager.tiktok().disconnect(); else StreamChatManager.connectTikTok(); clearAndInit(); })
            .dimensions(cx + 86, 88, 124, 20).build());

        // Bottom controls
        int bot = this.height - 34;
        addDrawableChild(ButtonWidget.builder(Text.literal("+ Test Raffle Player"),
            b -> RaffleManager.tryJoin("Player" + (RaffleManager.getEntries().size() + 1), "Test", "Local"))
            .dimensions(cx - 210, bot, 134, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("+ Test $50k Pay"),
            b -> PaymentTracker.addPending(client.getSession().getUsername(), 50000))
            .dimensions(cx - 68, bot, 130, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal(ConfigManager.get().dryRunMode ? "§eDRY-RUN MODE" : "§aLIVE PAYOUTS"),
            b -> { ModConfig cfg = ConfigManager.get(); cfg.dryRunMode = !cfg.dryRunMode; ConfigManager.save(); clearAndInit(); })
            .dimensions(cx + 70, bot, 140, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fillGradient(0, 0, this.width, this.height, 0xF00A0D18, 0xF01B1230);
        PhysicsFX.drawAmbientGlow(ctx, this.width, this.height, System.currentTimeMillis());

        UiGraphics.drawGlowPanel(ctx, this.width / 2 - 215, 14, 430, 32, 0xCC111827, 0xFF38BDF8);
        ctx.drawCenteredTextWithShadow(textRenderer, "§6§l★ STREAM RAFFLE & CASINO ULTRA v3 ★", this.width / 2, 26, 0xFFFFFF);

        int lx = 24, rx = this.width / 2 + 10, pw = this.width / 2 - 34, py = 122, ph = this.height - 168;
        UiGraphics.drawGlowPanel(ctx, lx, py, pw, ph, 0xCC0E1322, 0xFF6366F1);
        ctx.drawTextWithShadow(textRenderer, "§b§lLIVE STREAM CHAT", lx + 10, py + 8, 0xFFFFFF);
        List<String> msgs = StreamChatManager.getRecentMessages();
        for (int i = 0; i < Math.min(8, msgs.size()); i++) {
            ctx.drawTextWithShadow(textRenderer, "§7" + msgs.get(i), lx + 10, py + 24 + i * 12, 0xDDDDDD);
        }

        UiGraphics.drawGlowPanel(ctx, rx, py, pw, ph, 0xCC0E1322, 0xFF4ADE80);
        ctx.drawTextWithShadow(textRenderer, "§a§lPENDING PAYMENTS (" + PaymentTracker.getPending().size() + ")", rx + 10, py + 8, 0xFFFFFF);
        List<PaymentTracker.PaymentEntry> pays = PaymentTracker.getPending();
        for (int i = 0; i < Math.min(5, pays.size()); i++) {
            PaymentTracker.PaymentEntry p = pays.get(i);
            int rowY = py + 24 + i * 24;
            SkinAvatarCache.drawPlayerHeadBordered(ctx, p.player(), rx + 10, rowY, 18, 0xFF4ADE80);
            ctx.drawTextWithShadow(textRenderer, "§f" + p.player() + " §e" + PaymentTracker.formatMoney(p.amount()), rx + 34, rowY + 5, 0xFFFFFF);
        }

        super.render(ctx, mouseX, mouseY, delta);
    }
}
