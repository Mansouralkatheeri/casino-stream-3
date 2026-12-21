package com.streamcasino.gui;

import com.streamcasino.config.ConfigManager;
import com.streamcasino.payment.PaymentTracker;
import com.streamcasino.raffle.RaffleManager;
import com.streamcasino.render.PhysicsFX;
import com.streamcasino.render.SkinAvatarCache;
import com.streamcasino.render.SoundFX;
import com.streamcasino.render.UiGraphics;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.List;

public class RaffleScreen extends Screen {
    private static final int[] SLICE_COLS = {
        0xFFEF4444, 0xFF3B82F6, 0xFF22C55E, 0xFFFACC15, 0xFFA855F7,
        0xFFEC4899, 0xFF14B8A6, 0xFFF97316, 0xFF6366F1, 0xFF84CC16
    };
    private TextFieldWidget addUserField;
    private RaffleManager.RaffleGame selectedGame = RaffleManager.getCurrentGame();
    private final PhysicsFX.Spring flapper = new PhysicsFX.Spring();
    private int lastSlice = -1;
    private boolean winnerBurstDone = false;
    private long lastFrameNs = System.nanoTime();

    public RaffleScreen() { super(Text.literal("Raffle Arena")); }

    @Override
    protected void init() {
        int left = 14;
        addUserField = new TextFieldWidget(textRenderer, left, 38, 122, 18, Text.literal("Username"));
        addUserField.setPlaceholder(Text.literal("MC username..."));
        addDrawableChild(addUserField);
        addDrawableChild(ButtonWidget.builder(Text.literal("§a+"), b -> {
            String n = addUserField.getText().trim();
            if (!n.isEmpty()) { RaffleManager.tryJoin(n, "Host", "Manual"); addUserField.setText(""); }
        }).dimensions(left + 126, 37, 24, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Clear"), b -> { RaffleManager.clear(); winnerBurstDone = false; })
            .dimensions(left + 154, 37, 46, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Mode: " + selectedGame.displayName), b -> {
            var vals = RaffleManager.RaffleGame.values();
            selectedGame = vals[(selectedGame.ordinal() + 1) % vals.length];
            RaffleManager.setCurrentGame(selectedGame);
            b.setMessage(Text.literal("Mode: " + selectedGame.displayName));
        }).dimensions(left, 62, 134, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("§a§l▶ SPIN"), b -> {
            winnerBurstDone = false;
            RaffleManager.startGame(selectedGame);
        }).dimensions(left + 138, 62, 62, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Back"), b -> client.setScreen(new DashboardScreen()))
            .dimensions(this.width - 68, 10, 56, 18).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        long nowNs = System.nanoTime();
        float dt = Math.min(0.05f, (nowNs - lastFrameNs) / 1_000_000_000f);
        lastFrameNs = nowNs;

        ctx.fillGradient(0, 0, this.width, this.height, 0xF0090D1A, 0xF01C1232);
        PhysicsFX.drawAmbientGlow(ctx, this.width, this.height, System.currentTimeMillis());

        int sx = PhysicsFX.shakeX(), sy = PhysicsFX.shakeY();
        UiGraphics.drawGlowPanel(ctx, 12, 8, this.width - 24, 24, 0xCC111827, 0xFF38BDF8);
        ctx.drawTextWithShadow(textRenderer,
            "§b§l✦ RAFFLE ARENA  §f" + RaffleManager.getEntries().size() + "/" + ConfigManager.get().raffleTargetPlayers
            + "  §8|  §ePrize: §a" + PaymentTracker.formatMoney(ConfigManager.get().rafflePrizeAmount),
            20, 16, 0xFFFFFF);

        List<RaffleManager.Entry> entries = RaffleManager.getEntries();
        UiGraphics.drawGlowPanel(ctx, 12, 88, 148, this.height - 102, 0xBB101628, 0xFF6366F1);
        ctx.drawTextWithShadow(textRenderer, "§bPlayers (" + entries.size() + ")", 20, 96, 0xFFFFFF);
        for (int i = 0; i < Math.min(8, entries.size()); i++) {
            int ry = 112 + i * 22;
            SkinAvatarCache.drawPlayerHeadBordered(ctx, entries.get(i).mcUsername(), 20, ry, 16, SLICE_COLS[i % SLICE_COLS.length]);
            ctx.drawTextWithShadow(textRenderer, "§f" + entries.get(i).mcUsername(), 42, ry + 4, 0xFFFFFF);
        }

        int ax = 168 + sx, ay = 88 + sy, aw = this.width - 180, ah = this.height - 102;
        UiGraphics.drawGlowPanel(ctx, ax, ay, aw, ah, 0xCC0D1322, 0xFF38BDF8);

        long elapsed = Math.max(0L, System.currentTimeMillis() - RaffleManager.getGameStartMs());
        double animMs = Math.max(1000.0, ConfigManager.get().raffleAnimationSeconds * 1000.0);
        double t = Math.min(1.0, elapsed / animMs);
        double ease = 1.0 - Math.pow(1.0 - t, 3.2);

        if (entries.isEmpty()) {
            ctx.drawCenteredTextWithShadow(textRenderer, "§7Type §e!join <mc_username>§7 in stream chat or press §a+§7!", ax + aw / 2, ay + ah / 2 - 4, 0xCCCCCC);
        } else {
            switch (selectedGame) {
                case SPIN_WHEEL -> renderWheel(ctx, entries, ax, ay, aw, ah, ease, dt);
                case RACE -> renderRace(ctx, entries, ax, ay, aw, ah, ease);
                case BRACKET -> renderBracket(ctx, entries, ax, ay, aw, ah);
                case MYSTERY_BOXES -> renderBoxes(ctx, entries, ax, ay, aw, ah, t >= 1.0);
                case DICE_WAR -> renderDiceWar(ctx, entries, ax, ay, aw, ah, t);
            }
        }

        if (RaffleManager.isActive() && t >= 1.0 && RaffleManager.getLastWinner() != null && !winnerBurstDone) {
            winnerBurstDone = true;
            PhysicsFX.burstConfetti(ax + aw / 2f, ay + ah / 2f, 90);
            PhysicsFX.addShake(7f);
        }
        PhysicsFX.updateAndRender(ctx, dt);
        super.render(ctx, mouseX, mouseY, delta);
    }

    private void renderWheel(DrawContext ctx, List<RaffleManager.Entry> entries, int ax, int ay, int aw, int ah, double ease, float dt) {
        int cx = ax + aw / 2, cy = ay + ah / 2 + 4;
        int r = Math.max(36, Math.min(aw, ah) / 2 - 22);
        double rot = RaffleManager.isActive() ? ease * RaffleManager.getWheelTargetAngle() : System.currentTimeMillis() / 4500.0;

        int n = entries.size();
        int curSlice = Math.floorMod((int) ((-rot) / (Math.PI * 2.0 / n)), n);
        if (RaffleManager.isActive() && ease < 0.99 && curSlice != lastSlice) {
            lastSlice = curSlice;
            flapper.kick(14f);
            SoundFX.tick(1.0f + (float) ease * 0.5f);
        }
        flapper.update(dt, 180f, 0.78f);

        UiGraphics.drawFilledCircle(ctx, cx, cy, r + 6, 0xFFFACC15);
        UiGraphics.drawFilledCircle(ctx, cx, cy, r + 3, 0xFF0A0F1C);
        for (int i = 0; i < n; i++) {
            double a0 = rot + (i * Math.PI * 2.0) / n;
            double a1 = rot + ((i + 1) * Math.PI * 2.0) / n;
            double am = (a0 + a1) / 2.0;
            int col = SLICE_COLS[i % SLICE_COLS.length];
            for (int step = 0; step < 8; step++) {
                double a = a0 + (a1 - a0) * (step / 8.0);
                for (int rad = 14; rad <= r; rad += 6) {
                    int px = cx + (int) (Math.cos(a) * rad);
                    int py = cy + (int) (Math.sin(a) * rad);
                    ctx.fill(px - 3, py - 3, px + 3, py + 3, col);
                }
            }
            int hx = cx + (int) (Math.cos(am) * (r * 0.68)) - 10;
            int hy = cy + (int) (Math.sin(am) * (r * 0.68)) - 10;
            SkinAvatarCache.drawPlayerHeadBordered(ctx, entries.get(i).mcUsername(), hx, hy, 20, 0xFFFFFFFF);
        }
        UiGraphics.drawFilledCircle(ctx, cx, cy, 11, 0xFFFFFFFF);
        // Jiggling pointer flapper!
        int tipX = cx + (int) (Math.sin(flapper.value * 0.14f) * 14f);
        UiGraphics.drawLine(ctx, cx, cy - r - 18, tipX, cy - r + 2, 0xFFEF4444, 6);
    }

    private void renderRace(DrawContext ctx, List<RaffleManager.Entry> entries, int ax, int ay, int aw, int ah, double ease) {
        int startX = ax + 24, finishX = ax + aw - 38;
        for (int fy = ay + 14; fy < ay + ah - 14; fy += 8) {
            ctx.fill(finishX, fy, finishX + 6, fy + 4, 0xFFFFFFFF);
            ctx.fill(finishX, fy + 4, finishX + 6, fy + 8, 0xFF0F172A);
        }
        RaffleManager.Entry winner = RaffleManager.getLastWinner();
        int lh = Math.max(22, Math.min(30, (ah - 24) / Math.max(1, entries.size())));
        for (int i = 0; i < Math.min(8, entries.size()); i++) {
            RaffleManager.Entry e = entries.get(i);
            int ly = ay + 14 + i * lh;
            ctx.fill(startX, ly + lh / 2, finishX, ly + lh / 2 + 2, 0xFF334155);
            double prog = RaffleManager.isActive()
                ? ((winner != null && e.mcUsername().equalsIgnoreCase(winner.mcUsername())) ? ease : ease * (0.4 + (e.seedRoll() % 50) / 100.0)) : 0.0;
            int px = startX + (int) ((finishX - startX - 20) * prog);
            int hop = RaffleManager.isActive() ? (int) (Math.abs(Math.sin(System.currentTimeMillis() / 90.0 + i)) * 5) : 0;
            SkinAvatarCache.drawPlayerHeadBordered(ctx, e.mcUsername(), px, ly - hop, 18, SLICE_COLS[i % SLICE_COLS.length]);
        }
    }

    private void renderBracket(DrawContext ctx, List<RaffleManager.Entry> entries, int ax, int ay, int aw, int ah) {
        int pairW = Math.min(180, (aw - 36) / 2);
        for (int i = 0; i < Math.min(8, entries.size()); i += 2) {
            int px = ax + 14 + ((i / 2) % 2) * (pairW + 12);
            int py = ay + 18 + ((i / 2) / 2) * 54;
            UiGraphics.drawGlowPanel(ctx, px, py, pairW, 42, 0xFF1E293B, 0xFF38BDF8);
            SkinAvatarCache.drawPlayerHead(ctx, entries.get(i).mcUsername(), px + 8, py + 10, 22);
            ctx.drawCenteredTextWithShadow(textRenderer, "§e§lVS", px + pairW / 2, py + 17, 0xFFD93D);
            if (i + 1 < entries.size()) SkinAvatarCache.drawPlayerHead(ctx, entries.get(i + 1).mcUsername(), px + pairW - 30, py + 10, 22);
        }
    }

    private void renderBoxes(DrawContext ctx, List<RaffleManager.Entry> entries, int ax, int ay, int aw, int ah, boolean rev) {
        RaffleManager.Entry w = RaffleManager.getLastWinner();
        int cols = Math.max(1, Math.min(5, entries.size()));
        int cw = (aw - 24) / cols;
        for (int i = 0; i < Math.min(10, entries.size()); i++) {
            RaffleManager.Entry e = entries.get(i);
            int bx = ax + 14 + (i % cols) * cw, by = ay + 18 + (i / cols) * 74;
            boolean win = rev && w != null && e.mcUsername().equalsIgnoreCase(w.mcUsername());
            UiGraphics.drawGlowPanel(ctx, bx + 6, by + 24, 34, 30, win ? 0xFFFACC15 : 0xFF92400E, win ? 0xFFFFFFFF : 0xFFF59E0B);
            ctx.drawCenteredTextWithShadow(textRenderer, win ? "§0★" : "§e?", bx + 23, by + 35, 0xFFFFFF);
            SkinAvatarCache.drawPlayerHead(ctx, e.mcUsername(), bx + 12, by, 22);
        }
    }

    private void renderDiceWar(DrawContext ctx, List<RaffleManager.Entry> entries, int ax, int ay, int aw, int ah, double t) {
        for (int i = 0; i < Math.min(6, entries.size()); i++) {
            RaffleManager.Entry e = entries.get(i);
            int rx = ax + 14 + (i % 2) * (aw / 2 - 12), ry = ay + 18 + (i / 2) * 48;
            UiGraphics.drawGlowPanel(ctx, rx, ry, aw / 2 - 22, 38, 0xFF1E293B, SLICE_COLS[i % SLICE_COLS.length]);
            SkinAvatarCache.drawPlayerHead(ctx, e.mcUsername(), rx + 6, ry + 8, 22);
            ctx.drawTextWithShadow(textRenderer, "§f" + e.mcUsername(), rx + 34, ry + 15, 0xFFFFFF);
            int d1 = 1 + ((int) (e.seedRoll() + (RaffleManager.isActive() && t < 1.0 ? System.currentTimeMillis() / 70 : 0)) % 6);
            int d2 = 1 + ((int) (e.seedRoll() * 3 + (RaffleManager.isActive() && t < 1.0 ? System.currentTimeMillis() / 55 : 0)) % 6);
            UiGraphics.drawDie(ctx, rx + aw / 2 - 74, ry + 8, 22, d1);
            UiGraphics.drawDie(ctx, rx + aw / 2 - 48, ry + 8, 22, d2);
        }
    }
}
