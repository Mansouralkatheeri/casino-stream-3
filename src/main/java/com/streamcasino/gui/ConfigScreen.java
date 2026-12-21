package com.streamcasino.gui;

import com.streamcasino.config.ConfigManager;
import com.streamcasino.config.ModConfig;
import com.streamcasino.render.PhysicsFX;
import com.streamcasino.render.UiGraphics;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public class ConfigScreen extends Screen {
    private final Screen parent;
    private TextFieldWidget twField, ytKeyField, ytVidField, ttField, prizeField, targetField;

    public ConfigScreen(Screen parent) { super(Text.literal("Settings")); this.parent = parent; }

    @Override
    protected void init() {
        ModConfig cfg = ConfigManager.get();
        int x = 150, w = 220, y = 40;
        twField = field(x, y, w, cfg.twitchChannel); y += 24;
        ytKeyField = field(x, y, w, cfg.youtubeApiKey); y += 24;
        ytVidField = field(x, y, w, cfg.youtubeVideoId); y += 24;
        ttField = field(x, y, w, cfg.tiktokBridgeUrl); y += 24;
        targetField = field(x, y, w, String.valueOf(cfg.raffleTargetPlayers)); y += 24;
        prizeField = field(x, y, w, String.valueOf((long) cfg.rafflePrizeAmount)); y += 28;

        addDrawableChild(ButtonWidget.builder(Text.literal("Dry-Run: " + (cfg.dryRunMode ? "§eON" : "§aOFF")), b -> {
            cfg.dryRunMode = !cfg.dryRunMode; b.setMessage(Text.literal("Dry-Run: " + (cfg.dryRunMode ? "§eON" : "§aOFF")));
        }).dimensions(x, y, 106, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Chat Spam: " + (cfg.sendChatNotifications ? "§cON" : "§aOFF")), b -> {
            cfg.sendChatNotifications = !cfg.sendChatNotifications; b.setMessage(Text.literal("Chat Spam: " + (cfg.sendChatNotifications ? "§cON" : "§aOFF")));
        }).dimensions(x + 114, y, 106, 20).build());

        y += 24;
        addDrawableChild(ButtonWidget.builder(Text.literal("Sounds: " + (cfg.enableSounds ? "§aON" : "§7OFF")), b -> {
            cfg.enableSounds = !cfg.enableSounds; b.setMessage(Text.literal("Sounds: " + (cfg.enableSounds ? "§aON" : "§7OFF")));
        }).dimensions(x, y, 106, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Particles: " + (cfg.enableParticles ? "§aON" : "§7OFF")), b -> {
            cfg.enableParticles = !cfg.enableParticles; b.setMessage(Text.literal("Particles: " + (cfg.enableParticles ? "§aON" : "§7OFF")));
        }).dimensions(x + 114, y, 106, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("§a§lSave & Close"), b -> {
            cfg.twitchChannel = twField.getText().trim();
            cfg.youtubeApiKey = ytKeyField.getText().trim();
            cfg.youtubeVideoId = ytVidField.getText().trim();
            cfg.tiktokBridgeUrl = ttField.getText().trim();
            try { cfg.raffleTargetPlayers = Math.max(2, Integer.parseInt(targetField.getText().trim())); } catch (Exception ignored) {}
            try { cfg.rafflePrizeAmount = Math.max(0, Double.parseDouble(prizeField.getText().trim())); } catch (Exception ignored) {}
            ConfigManager.save();
            client.setScreen(parent);
        }).dimensions(x, this.height - 32, 110, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Cancel"), b -> client.setScreen(parent))
            .dimensions(x + 118, this.height - 32, 102, 20).build());
    }

    private TextFieldWidget field(int x, int y, int w, String v) {
        TextFieldWidget f = new TextFieldWidget(textRenderer, x, y, w, 18, Text.literal(""));
        f.setMaxLength(256); f.setText(v == null ? "" : v);
        addDrawableChild(f); return f;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fillGradient(0, 0, this.width, this.height, 0xF0090D18, 0xF01C1130);
        PhysicsFX.drawAmbientGlow(ctx, this.width, this.height, System.currentTimeMillis());
        UiGraphics.drawGlowPanel(ctx, 18, 12, this.width - 36, this.height - 54, 0xCC0D1322, 0xFFA78BFA);
        ctx.drawCenteredTextWithShadow(textRenderer, "§d§l⚙ STREAM CASINO ULTRA SETTINGS", this.width / 2, 20, 0xFFFFFF);
        String[] labels = {"Twitch Channel:", "YouTube API Key:", "YouTube Video ID:", "TikTok Bridge URL:", "Raffle Target:", "Raffle Prize:"};
        for (int i = 0; i < labels.length; i++) ctx.drawTextWithShadow(textRenderer, labels[i], 36, 45 + i * 24, 0xE2E8F0);
        super.render(ctx, mouseX, mouseY, delta);
    }
}
