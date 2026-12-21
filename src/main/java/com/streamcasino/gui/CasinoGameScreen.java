package com.streamcasino.gui;

import com.streamcasino.games.*;
import com.streamcasino.payment.PaymentTracker;
import com.streamcasino.render.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.*;

public class CasinoGameScreen extends Screen {
    private static final Random RNG = new Random();
    private PaymentTracker.PaymentEntry activePayment;
    private String manualPlayer = "";
    private double manualBet = 10000.0;
    private TextFieldWidget playerField;
    private TextFieldWidget betField;

    private CasinoGameType selectedGame = CasinoGameType.ROULETTE;
    private String statusBanner = "Pick any game & play!";
    private long lastFrameNs = System.nanoTime();

    // Roulette state
    private double rouletteAngle = 0, rouletteTarget = 0;
    private long rouletteStartMs = 0;
    private boolean rouletteSpinning = false;
    private RouletteGame.SpinResult pendingRoulette = null;
    private final List<String> rouletteHist = new ArrayList<>();
    private final PhysicsFX.Spring rouletteFlapper = new PhysicsFX.Spring();

    // Blackjack
    private final BlackjackGame bj = new BlackjackGame();

    // Slots 3x3
    private final String[][] reels = {{"7", "💎", "★"}, {"★", "7", "💎"}, {"💎", "★", "7"}};
    private boolean slotsSpinning = false;
    private long slotsStartMs = 0;

    // Crash (real-time auto-climbing curve!)
    private boolean crashRunning = false;
    private double crashCurrent = 1.0, crashTarget = 2.0;
    private long crashStartMs = 0;

    // Coinflip 3D
    private boolean coinFlipping = false, coinPickHeads = true, coinResultHeads = true;
    private long coinStartMs = 0;

    // Dice 3D
    private double diceRx = 0.4, diceRy = 0.6, diceRz = 0.1;
    private int diceRoll = 50, diceTarget = 50;
    private boolean diceRolling = false;
    private long diceStartMs = 0;

    // Plinko physics ball
    private boolean plinkoActive = false;
    private float ballX, ballY, ballVx, ballVy;
    private int lastPlinkoBucket = 4;
    private String plinkoRisk = "MEDIUM";
    private final PhysicsFX.Spring pegJiggle = new PhysicsFX.Spring();

    // Mines clickable 5x5
    private boolean minesActive = false;
    private final boolean[] mineBombs = new boolean[25];
    private final int[] mineState = new int[25]; // 0=hidden, 1=gem, 2=bomb
    private int minesCount = 3, minesSafe = 0;

    // Wheel of Fortune
    private boolean wofSpinning = false;
    private double wofAngle = 0, wofTarget = 0;
    private long wofStartMs = 0;
    private int wofWinIdx = 0;
    private final PhysicsFX.Spring wofFlapper = new PhysicsFX.Spring();

    // Hi-Lo
    private int hiLoCard = 7, hiLoStreak = 0;
    private double hiLoMult = 1.0;

    // Tower 6x3
    private boolean towerActive = false;
    private int towerFloor = 0;
    private final int[] towerTrap = new int[6];

    // Cups 3D Shuffle
    private boolean cupsShuffling = false, cupsReady = false, cupsRevealed = false;
    private int cupBallIdx = 1, cupPicked = -1;
    private long cupStartMs = 0;

    public CasinoGameScreen(PaymentTracker.PaymentEntry payment) {
        super(Text.literal("Casino Lounge ULTRA"));
        this.activePayment = payment != null ? payment
            : (PaymentTracker.getPending().isEmpty() ? null : PaymentTracker.getPending().get(0));
    }

    private String currentPlayer() {
        if (activePayment != null) return activePayment.player();
        if (playerField != null && !playerField.getText().isBlank()) return playerField.getText().trim();
        if (!manualPlayer.isBlank()) return manualPlayer;
        if (PaymentTracker.getLastPayer() != null) return PaymentTracker.getLastPayer();
        MinecraftClient mc = MinecraftClient.getInstance();
        return (mc != null && mc.getSession() != null) ? mc.getSession().getUsername() : "Player";
    }

    private double currentBet() {
        if (activePayment != null) return activePayment.amount();
        if (betField != null) {
            double parsed = PaymentTracker.parseAmount(betField.getText().trim());
            if (parsed > 0) return parsed;
        }
        return manualBet;
    }

    @Override
    protected void init() {
        int left = 10;
        CasinoGameType[] games = CasinoGameType.values();
        for (int i = 0; i < games.length; i++) {
            final CasinoGameType g = games[i];
            addDrawableChild(ButtonWidget.builder(
                Text.literal((g == selectedGame ? "§e§l▶ " : "§7") + g.title),
                b -> { selectedGame = g; clearAndInit(); })
                .dimensions(left, 34 + i * 18, 122, 17).build());
        }

        // Player & Bet selector bar (NO MORE NOTCH!)
        playerField = new TextFieldWidget(textRenderer, 184, 12, 86, 16, Text.literal("Player"));
        playerField.setText(currentPlayer());
        playerField.setChangedListener(s -> manualPlayer = s);
        addDrawableChild(playerField);

        betField = new TextFieldWidget(textRenderer, 276, 12, 66, 16, Text.literal("Bet"));
        betField.setText(String.valueOf((long) currentBet()));
        betField.setChangedListener(s -> { double v = PaymentTracker.parseAmount(s); if (v > 0) manualBet = v; });
        addDrawableChild(betField);

        addDrawableChild(ButtonWidget.builder(Text.literal("§aNext Pay"), b -> {
            List<PaymentTracker.PaymentEntry> list = PaymentTracker.getPending();
            if (!list.isEmpty()) {
                int idx = activePayment == null ? 0 : (list.indexOf(activePayment) + 1) % list.size();
                activePayment = list.get(idx);
                clearAndInit();
            }
        }).dimensions(this.width - 134, 10, 68, 18).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Back"), b -> client.setScreen(new DashboardScreen()))
            .dimensions(this.width - 62, 10, 52, 18).build());

        int px = 144, by = this.height - 56;
        switch (selectedGame) {
            case ROULETTE -> {
                addDrawableChild(ButtonWidget.builder(Text.literal("§cRED 2x"), b -> startRoulette(RouletteGame.BetType.RED)).dimensions(px, by, 68, 20).build());
                addDrawableChild(ButtonWidget.builder(Text.literal("§8BLK 2x"), b -> startRoulette(RouletteGame.BetType.BLACK)).dimensions(px + 72, by, 68, 20).build());
                addDrawableChild(ButtonWidget.builder(Text.literal("§a0 (36x)"), b -> startRoulette(RouletteGame.BetType.GREEN)).dimensions(px + 144, by, 68, 20).build());
                addDrawableChild(ButtonWidget.builder(Text.literal("ODD"), b -> startRoulette(RouletteGame.BetType.ODD)).dimensions(px + 216, by, 54, 20).build());
                addDrawableChild(ButtonWidget.builder(Text.literal("EVEN"), b -> startRoulette(RouletteGame.BetType.EVEN)).dimensions(px + 274, by, 54, 20).build());
            }
            case BLACKJACK -> {
                addDrawableChild(ButtonWidget.builder(Text.literal("§aDeal"), b -> { bj.start(currentBet()); SoundFX.tick(1.2f); checkBj(); }).dimensions(px, by, 66, 20).build());
                addDrawableChild(ButtonWidget.builder(Text.literal("Hit"), b -> { bj.hit(); SoundFX.tick(1.0f); checkBj(); }).dimensions(px + 70, by, 54, 20).build());
                addDrawableChild(ButtonWidget.builder(Text.literal("Stand"), b -> { bj.stand(); checkBj(); }).dimensions(px + 128, by, 58, 20).build());
                addDrawableChild(ButtonWidget.builder(Text.literal("Double"), b -> { bj.doubleDown(); checkBj(); }).dimensions(px + 190, by, 62, 20).build());
            }
            case SLOTS -> addDrawableChild(ButtonWidget.builder(Text.literal("§6§lSPIN REELS!"), b -> {
                slotsSpinning = true; slotsStartMs = System.currentTimeMillis(); SoundFX.tick(1.3f);
            }).dimensions(px, by, 130, 22).build());
            case CRASH -> {
                addDrawableChild(ButtonWidget.builder(Text.literal("§bLAUNCH!"), b -> {
                    crashRunning = true; crashCurrent = 1.0; crashTarget = OtherGames.generateCrashPoint();
                    crashStartMs = System.currentTimeMillis(); SoundFX.pop(1.0f);
                }).dimensions(px, by, 96, 22).build());
                addDrawableChild(ButtonWidget.builder(Text.literal("§a§lCASH OUT!"), b -> {
                    if (!crashRunning) return;
                    crashRunning = false;
                    complete(currentBet() * crashCurrent, "Cashed " + String.format("%.2fx", crashCurrent));
                }).dimensions(px + 104, by, 118, 22).build());
            }
            case COINFLIP -> {
                addDrawableChild(ButtonWidget.builder(Text.literal("§eHEADS"), b -> startCoin(true)).dimensions(px, by, 96, 20).build());
                addDrawableChild(ButtonWidget.builder(Text.literal("§7TAILS"), b -> startCoin(false)).dimensions(px + 104, by, 96, 20).build());
            }
            case DICE -> {
                addDrawableChild(ButtonWidget.builder(Text.literal("§aOVER " + diceTarget), b -> startDice(true)).dimensions(px, by, 94, 20).build());
                addDrawableChild(ButtonWidget.builder(Text.literal("§cUNDER " + diceTarget), b -> startDice(false)).dimensions(px + 98, by, 94, 20).build());
                addDrawableChild(ButtonWidget.builder(Text.literal("-10"), b -> { diceTarget = Math.max(10, diceTarget - 10); clearAndInit(); }).dimensions(px + 198, by, 40, 20).build());
                addDrawableChild(ButtonWidget.builder(Text.literal("+10"), b -> { diceTarget = Math.min(90, diceTarget + 10); clearAndInit(); }).dimensions(px + 242, by, 40, 20).build());
            }
            case PLINKO -> {
                addDrawableChild(ButtonWidget.builder(Text.literal("DROP LOW"), b -> dropPlinko("LOW")).dimensions(px, by, 84, 20).build());
                addDrawableChild(ButtonWidget.builder(Text.literal("DROP MED"), b -> dropPlinko("MEDIUM")).dimensions(px + 88, by, 84, 20).build());
                addDrawableChild(ButtonWidget.builder(Text.literal("DROP HIGH"), b -> dropPlinko("HIGH")).dimensions(px + 176, by, 84, 20).build());
            }
            case MINES -> {
                int gx = 158, gy = 56, cs = 26;
                for (int i = 0; i < 25; i++) {
                    final int idx = i;
                    String lbl = mineState[idx] == 1 ? "§a💎" : (mineState[idx] == 2 ? "§c✖" : "§8■");
                    addDrawableChild(ButtonWidget.builder(Text.literal(lbl), b -> clickMine(idx))
                        .dimensions(gx + (i % 5) * cs, gy + (i / 5) * cs, cs - 2, cs - 2).build());
                }
                addDrawableChild(ButtonWidget.builder(Text.literal("New 5x5"), b -> resetMines()).dimensions(px, by, 88, 20).build());
                addDrawableChild(ButtonWidget.builder(Text.literal("§aCASH OUT"), b -> {
                    if (!minesActive || minesSafe == 0) return;
                    minesActive = false;
                    double m = OtherGames.minesMultiplier(minesSafe, minesCount);
                    complete(currentBet() * m, minesSafe + " gems (" + m + "x)");
                }).dimensions(px + 94, by, 96, 20).build());
            }
            case WHEEL_OF_FORTUNE -> addDrawableChild(ButtonWidget.builder(Text.literal("§d§lSPIN WHEEL!"), b -> {
                wofSpinning = true; wofStartMs = System.currentTimeMillis();
                wofWinIdx = RNG.nextInt(Math.max(1, 12));
                wofTarget = Math.PI * 10 + wofWinIdx * (Math.PI * 2.0 / 12.0);
            }).dimensions(px, by, 130, 22).build());
            case HIGHER_LOWER -> {
                addDrawableChild(ButtonWidget.builder(Text.literal("§aHIGHER"), b -> guessHiLo(true)).dimensions(px, by, 86, 20).build());
                addDrawableChild(ButtonWidget.builder(Text.literal("§cLOWER"), b -> guessHiLo(false)).dimensions(px + 90, by, 86, 20).build());
                addDrawableChild(ButtonWidget.builder(Text.literal("§eCASH " + String.format("%.2fx", hiLoMult)), b -> {
                    if (hiLoStreak == 0) return;
                    complete(currentBet() * hiLoMult, "Streak x" + hiLoStreak);
                    hiLoStreak = 0; hiLoMult = 1.0; clearAndInit();
                }).dimensions(px + 180, by, 96, 20).build());
            }
            case TOWER -> {
                int gx = 170, ty = this.height - 86;
                for (int fl = 0; fl < 6; fl++) {
                    for (int c = 0; c < 3; c++) {
                        final int f = fl, col = c;
                        addDrawableChild(ButtonWidget.builder(
                            Text.literal(fl == towerFloor && towerActive ? "§e?" : (fl < towerFloor ? "§a✓" : "§8□")),
                            b -> clickTower(f, col)).dimensions(gx + c * 52, ty - fl * 20, 48, 18).build());
                    }
                }
                addDrawableChild(ButtonWidget.builder(Text.literal("Start Tower"), b -> {
                    towerActive = true; towerFloor = 0;
                    for (int i = 0; i < 6; i++) towerTrap[i] = RNG.nextInt(3);
                    clearAndInit();
                }).dimensions(px, by, 90, 20).build());
                addDrawableChild(ButtonWidget.builder(Text.literal("§aCASH"), b -> {
                    if (!towerActive || towerFloor == 0) return;
                    towerActive = false;
                    complete(currentBet() * Math.pow(1.45, towerFloor), "Floor " + towerFloor);
                    clearAndInit();
                }).dimensions(px + 96, by, 72, 20).build());
            }
            case CUPS -> {
                addDrawableChild(ButtonWidget.builder(Text.literal("§eShuffle 3 Cups"), b -> {
                    cupsShuffling = true; cupsReady = false; cupsRevealed = false;
                    cupBallIdx = RNG.nextInt(3); cupPicked = -1; cupStartMs = System.currentTimeMillis();
                    SoundFX.tick(1.1f);
                }).dimensions(px, by, 106, 20).build());
                for (int i = 0; i < 3; i++) {
                    final int idx = i;
                    addDrawableChild(ButtonWidget.builder(Text.literal("Cup " + (i + 1)), b -> pickCup(idx))
                        .dimensions(px + 114 + i * 56, by, 52, 20).build());
                }
            }
        }
    }

    // ---- Game Actions ----
    private void startRoulette(RouletteGame.BetType bt) {
        if (rouletteSpinning) return;
        pendingRoulette = RouletteGame.spin(bt, currentBet());
        rouletteSpinning = true; rouletteStartMs = System.currentTimeMillis();
        rouletteTarget = Math.PI * 10 + RNG.nextDouble() * Math.PI * 2.0;
    }

    private void checkBj() {
        if (bj.getState() != BlackjackGame.State.PLAYING) {
            complete(bj.payout(), bj.getState().name());
        } else {
            statusBanner = "Your total: §e" + BlackjackGame.handValue(bj.getPlayerHand());
        }
    }

    private void startCoin(boolean heads) {
        coinPickHeads = heads; coinResultHeads = RNG.nextBoolean();
        coinFlipping = true; coinStartMs = System.currentTimeMillis();
        SoundFX.tick(1.4f);
    }

    private void startDice(boolean over) {
        diceRolling = true; diceStartMs = System.currentTimeMillis();
        diceRoll = 1 + RNG.nextInt(100);
        boolean won = over ? diceRoll > diceTarget : diceRoll < diceTarget;
        double chance = over ? (100 - diceTarget) / 100.0 : (diceTarget - 1) / 100.0;
        double mult = 0.97 / Math.max(0.05, chance);
        statusBanner = "Rolling 3D cube...";
        SoundFX.tick(1.2f);
        complete(won ? currentBet() * mult : 0, "Rolled " + diceRoll + (over ? " > " : " < ") + diceTarget);
    }

    private void dropPlinko(String risk) {
        plinkoRisk = risk; plinkoActive = true;
        ballX = 0f; ballY = 0f; ballVx = (RNG.nextFloat() - 0.5f) * 35f; ballVy = 0f;
        SoundFX.pop(1.3f);
    }

    private void resetMines() {
        minesActive = true; minesSafe = 0;
        Arrays.fill(mineBombs, false); Arrays.fill(mineState, 0);
        int placed = 0;
        while (placed < minesCount) {
            int idx = RNG.nextInt(25);
            if (!mineBombs[idx]) { mineBombs[idx] = true; placed++; }
        }
        clearAndInit();
    }

    private void clickMine(int idx) {
        if (!minesActive) { resetMines(); return; }
        if (mineState[idx] != 0) return;
        if (mineBombs[idx]) {
            mineState[idx] = 2; minesActive = false;
            SoundFX.boom(); PhysicsFX.addShake(10f);
            PhysicsFX.burstExplosion(this.width / 2f, this.height / 2f, 45);
            complete(0, "BOOM! Mine hit");
        } else {
            mineState[idx] = 1; minesSafe++;
            SoundFX.pop(1.0f + minesSafe * 0.08f);
            statusBanner = "§aGem #" + minesSafe + " §8| §e" + OtherGames.minesMultiplier(minesSafe, minesCount) + "x";
        }
        clearAndInit();
    }

    private void guessHiLo(boolean higher) {
        int next = 1 + RNG.nextInt(13);
        boolean won = higher ? next >= hiLoCard : next <= hiLoCard;
        hiLoCard = next;
        if (won) { hiLoStreak++; hiLoMult = Math.round(hiLoMult * 1.42 * 100.0) / 100.0; SoundFX.pop(1.2f); statusBanner = "§aCorrect! Card: " + next + " | " + hiLoMult + "x"; }
        else { hiLoStreak = 0; hiLoMult = 1.0; complete(0, "Missed! Drew " + next); }
        clearAndInit();
    }

    private void clickTower(int fl, int col) {
        if (!towerActive || fl != towerFloor) return;
        if (col == towerTrap[fl]) {
            towerActive = false; SoundFX.boom(); PhysicsFX.addShake(8f);
            complete(0, "Trap on Floor " + (fl + 1));
        } else {
            towerFloor++; SoundFX.pop(1.0f + towerFloor * 0.1f);
            statusBanner = "§aFloor " + towerFloor + " cleared!";
        }
        clearAndInit();
    }

    private void pickCup(int idx) {
        if (!cupsReady) return;
        cupsReady = false; cupsRevealed = true; cupPicked = idx;
        boolean won = (idx == cupBallIdx);
        complete(won ? currentBet() * 2.85 : 0, won ? "Found the gold ball!" : "Wrong cup!");
    }

    private void complete(double payout, String summary) {
        double stake = currentBet();
        String p = currentPlayer();
        statusBanner = (payout > 0 ? "§a§lWIN " : "§c§lLOSE ") + "§f" + summary + " §8-> §e" + PaymentTracker.formatMoney(payout);
        if (payout > stake) {
            PhysicsFX.burstConfetti(this.width / 2f, this.height / 2f, 55);
            PhysicsFX.addShake(4f);
        }
        PaymentTracker.recordResult(p, selectedGame.title, stake, payout, summary);
        if (activePayment != null) {
            PaymentTracker.removePending(activePayment.id());
            activePayment = PaymentTracker.getPending().isEmpty() ? null : PaymentTracker.getPending().get(0);
        }
    }

    // ---- Rendering Loop ----
    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        long nowNs = System.nanoTime();
        float dt = Math.min(0.05f, (nowNs - lastFrameNs) / 1_000_000_000f);
        lastFrameNs = nowNs;

        ctx.fillGradient(0, 0, this.width, this.height, 0xF0090D18, 0xF01C1130);
        PhysicsFX.drawAmbientGlow(ctx, this.width, this.height, System.currentTimeMillis());

        int sx = PhysicsFX.shakeX(), sy = PhysicsFX.shakeY();

        // Top player skin header
        SkinAvatarCache.drawPlayerHeadBordered(ctx, currentPlayer(), 144, 6, 26, selectedGame.color);

        // Main glossy table arena
        int ax = 140 + sx, ay = 36 + sy, aw = this.width - 152, ah = this.height - 98;
        UiGraphics.drawGlowPanel(ctx, ax, ay, aw, ah, 0xDD0D1626, selectedGame.color);

        updateAndDrawGames(ctx, ax, ay, aw, ah, dt);

        ctx.drawTextWithShadow(textRenderer, statusBanner, 144, this.height - 22, 0xFFFFFF);
        PhysicsFX.updateAndRender(ctx, dt);
        super.render(ctx, mouseX, mouseY, delta);
    }

    private void updateAndDrawGames(DrawContext ctx, int ax, int ay, int aw, int ah, float dt) {
        int cx = ax + aw / 2, cy = ay + ah / 2;
        long now = System.currentTimeMillis();

        switch (selectedGame) {
            case ROULETTE -> {
                if (rouletteSpinning) {
                    double t = Math.min(1.0, (now - rouletteStartMs) / 2600.0);
                    double ease = 1.0 - Math.pow(1.0 - t, 3.0);
                    rouletteAngle = ease * rouletteTarget;
                    if (t >= 1.0) {
                        rouletteSpinning = false;
                        if (pendingRoulette != null) {
                            rouletteHist.add(0, pendingRoulette.color() + ":" + pendingRoulette.number());
                            if (rouletteHist.size() > 7) rouletteHist.remove(rouletteHist.size() - 1);
                            complete(pendingRoulette.payout(), pendingRoulette.number() + " " + pendingRoulette.color());
                        }
                    }
                }
                int r = Math.max(30, Math.min(aw, ah) / 2 - 16);
                UiGraphics.drawFilledCircle(ctx, cx - 20, cy, r + 4, 0xFFFACC15);
                UiGraphics.drawFilledCircle(ctx, cx - 20, cy, r, 0xFF0F172A);
                for (int i = 0; i < 12; i++) {
                    double a = rouletteAngle + i * (Math.PI * 2.0 / 12.0);
                    int col = i == 0 ? 0xFF16A34A : (i % 2 == 0 ? 0xFFDC2626 : 0xFF1E293B);
                    UiGraphics.drawFilledCircle(ctx, cx - 20 + (int) (Math.cos(a) * (r * 0.72)), cy + (int) (Math.sin(a) * (r * 0.72)), 7, col);
                }
                rouletteFlapper.update(dt, 140f, 0.8f);
                ctx.fill(cx - 23, cy - r - 8, cx - 17, cy - r + 2, 0xFFEF4444);
                for (int i = 0; i < rouletteHist.size(); i++) {
                    String[] p = rouletteHist.get(i).split(":");
                    int col = p[0].equals("RED") ? 0xFFDC2626 : (p[0].equals("GREEN") ? 0xFF16A34A : 0xFF111827);
                    UiGraphics.drawPanel(ctx, ax + aw - 38, ay + 8 + i * 16, 28, 13, col, 0xFF94A3B8);
                    ctx.drawCenteredTextWithShadow(textRenderer, p[1], ax + aw - 24, ay + 11 + i * 16, 0xFFFFFF);
                }
            }
            case BLACKJACK -> {
                ctx.drawTextWithShadow(textRenderer, "§7DEALER", ax + 12, ay + 12, 0xCCCCCC);
                var d = bj.getDealerHand();
                for (int i = 0; i < d.size(); i++) {
                    boolean hide = i == 1 && bj.getState() == BlackjackGame.State.PLAYING;
                    UiGraphics.drawPlayingCard(ctx, textRenderer, ax + 66 + i * 40, ay + 8, 34, 48, d.get(i).rank(), d.get(i).suit(), hide);
                }
                ctx.drawTextWithShadow(textRenderer, "§ePLAYER", ax + 12, ay + ah - 42, 0xFFFFFF);
                var p = bj.getPlayerHand();
                for (int i = 0; i < p.size(); i++) {
                    UiGraphics.drawPlayingCard(ctx, textRenderer, ax + 66 + i * 40, ay + ah - 58, 34, 48, p.get(i).rank(), p.get(i).suit(), false);
                }
            }
            case SLOTS -> {
                if (slotsSpinning) {
                    long el = now - slotsStartMs;
                    for (int c = 0; c < 3; c++) {
                        if (el < 700 + c * 450) {
                            for (int r = 0; r < 3; r++) reels[r][c] = OtherGames.randomSlotSymbol();
                        }
                    }
                    if (el > 1900) {
                        slotsSpinning = false;
                        complete(OtherGames.evalSlots(reels[1][0], reels[1][1], reels[1][2], currentBet()),
                            "[" + reels[1][0] + "|" + reels[1][1] + "|" + reels[1][2] + "]");
                    }
                }
                UiGraphics.drawGlowPanel(ctx, cx - 78, cy - 42, 156, 84, 0xFF1E1B4B, 0xFFFACC15);
                for (int r = 0; r < 3; r++) for (int c = 0; c < 3; c++) {
                    UiGraphics.drawPanel(ctx, cx - 68 + c * 48, cy - 34 + r * 24, 40, 20, r == 1 ? 0xFF312E81 : 0xFF111827, r == 1 ? 0xFFFACC15 : 0xFF475569);
                    ctx.drawCenteredTextWithShadow(textRenderer, reels[r][c], cx - 48 + c * 48, cy - 28 + r * 24, 0xFFFFFF);
                }
            }
            case CRASH -> {
                if (crashRunning) {
                    double sec = (now - crashStartMs) / 1000.0;
                    crashCurrent = Math.round(Math.pow(1.0 + sec * 0.42, 1.85) * 100.0) / 100.0;
                    if (crashCurrent >= crashTarget) {
                        crashRunning = false; SoundFX.boom(); PhysicsFX.addShake(11f);
                        PhysicsFX.burstExplosion(cx, cy, 50);
                        complete(0, "CRASHED at " + crashTarget + "x");
                    }
                }
                double frac = Math.min(1.0, (crashCurrent - 1.0) / 4.0);
                for (int i = 0; i < 30; i++) {
                    double p = (i / 30.0) * frac;
                    int gx = ax + 24 + (int) (p * (aw - 48));
                    int gy = ay + ah - 18 - (int) (Math.pow(p, 1.6) * (ah - 38));
                    ctx.fill(gx, gy, gx + 4, gy + 4, crashRunning ? 0xFF38BDF8 : 0xFFEF4444);
                }
                ctx.drawCenteredTextWithShadow(textRenderer, (crashRunning ? "§b§l" : "§c§l") + String.format("%.2fx", crashCurrent), cx, cy - 6, 0xFFFFFF);
            }
            case COINFLIP -> {
                double ang = now / 500.0;
                if (coinFlipping) {
                    double t = Math.min(1.0, (now - coinStartMs) / 1800.0);
                    ang = (1.0 - Math.pow(1.0 - t, 3.0)) * Math.PI * 10;
                    if (t >= 1.0) {
                        coinFlipping = false;
                        boolean won = coinPickHeads == coinResultHeads;
                        complete(won ? currentBet() * 1.94 : 0, coinResultHeads ? "HEADS" : "TAILS");
                    }
                }
                UiGraphics.draw3DCoin(ctx, textRenderer, cx, cy, 32, ang, coinResultHeads);
            }
            case DICE -> {
                if (diceRolling && now - diceStartMs > 900) diceRolling = false;
                double spd = diceRolling ? 8.0 : 0.8;
                diceRx += dt * spd; diceRy += dt * spd * 1.3; diceRz += dt * spd * 0.4;
                UiGraphics.draw3DCube(ctx, textRenderer, cx, cy - 10, 26f, diceRx, diceRy, diceRz, diceRoll, 0xFFA78BFA);
                int bx = ax + 24, bw = aw - 48, by = ay + ah - 22;
                int split = bx + (int) ((diceTarget / 100.0) * bw);
                ctx.fill(bx, by, split, by + 6, 0xFFEF4444);
                ctx.fill(split, by, bx + bw, by + 6, 0xFF22C55E);
                int pin = bx + (int) ((diceRoll / 100.0) * bw);
                ctx.fill(pin - 2, by - 5, pin + 2, by + 11, 0xFFFFFFFF);
            }
            case PLINKO -> {
                pegJiggle.update(dt, 180f, 0.78f);
                if (plinkoActive) {
                    ballVy += 260f * dt; ballX += ballVx * dt; ballY += ballVy * dt;
                    if (ballY > ah - 28) {
                        plinkoActive = false;
                        lastPlinkoBucket = Math.max(0, Math.min(8, (int) ((ballX + 90f) / 20f)));
                        double[] mults = plinkoRisk.equals("HIGH") ? new double[]{16,4,1.5,0.5,0.2,0.5,1.5,4,16}
                            : (plinkoRisk.equals("MEDIUM") ? new double[]{6,2,1.2,0.8,0.5,0.8,1.2,2,6} : new double[]{2.5,1.5,1.1,1,0.7,1,1.1,1.5,2.5});
                        complete(currentBet() * mults[lastPlinkoBucket], "Bucket " + mults[lastPlinkoBucket] + "x");
                    } else if (((int) ballY) % 18 == 0) {
                        ballVx += (RNG.nextBoolean() ? 22f : -22f); pegJiggle.kick(4f);
                    }
                }
                for (int r = 0; r < 6; r++) for (int c = 0; c <= r; c++) {
                    UiGraphics.drawFilledCircle(ctx, cx - (r * 16) / 2 + c * 16, ay + 14 + r * 14, 2, 0xFFE2E8F0);
                }
                for (int i = 0; i < 9; i++) {
                    UiGraphics.drawPanel(ctx, cx - 90 + i * 20, ay + ah - 22, 18, 14, i == lastPlinkoBucket ? 0xFF4ADE80 : 0xFF334155, 0xFF94A3B8);
                }
                if (plinkoActive) UiGraphics.drawFilledCircle(ctx, cx + (int) ballX, ay + 10 + (int) ballY, 5, 0xFFF472B6);
            }
            case MINES -> ctx.drawTextWithShadow(textRenderer, "§aSafe: §f" + minesSafe + "  §cMines: §f" + minesCount, ax + 166, ay + 18, 0xFFFFFF);
            case WHEEL_OF_FORTUNE -> {
                if (wofSpinning) {
                    double t = Math.min(1.0, (now - wofStartMs) / 2600.0);
                    wofAngle = (1.0 - Math.pow(1.0 - t, 3.0)) * wofTarget;
                    if (t >= 1.0) { wofSpinning = false; double m = OtherGames.wheelMult(wofWinIdx); complete(currentBet() * m, "Wheel " + m + "x"); }
                }
                int r = Math.max(28, Math.min(aw, ah) / 2 - 14);
                UiGraphics.drawFilledCircle(ctx, cx, cy, r + 4, 0xFFFACC15);
                for (int i = 0; i < 12; i++) {
                    double a = wofAngle + i * (Math.PI * 2.0 / 12.0);
                    int col = i % 3 == 0 ? 0xFFEC4899 : (i % 3 == 1 ? 0xFF38BDF8 : 0xFF22C55E);
                    UiGraphics.drawFilledCircle(ctx, cx + (int) (Math.cos(a) * (r * 0.65)), cy + (int) (Math.sin(a) * (r * 0.65)), 7, col);
                }
                ctx.fill(cx - 3, cy - r - 8, cx + 3, cy - r + 4, 0xFFEF4444);
            }
            case HIGHER_LOWER -> UiGraphics.drawPlayingCard(ctx, textRenderer, cx - 22, cy - 30, 44, 60, String.valueOf(hiLoCard), "♠", false);
            case TOWER -> ctx.drawTextWithShadow(textRenderer, "§eFloor: §f" + towerFloor + "/6", ax + 188, ay + 16, 0xFFFFFF);
            case CUPS -> {
                if (cupsShuffling && now - cupStartMs > 1800) { cupsShuffling = false; cupsReady = true; statusBanner = "Pick Cup 1, 2, or 3!"; }
                for (int i = 0; i < 3; i++) {
                    int base = cx - 80 + i * 80;
                    int wob = cupsShuffling ? (int) (Math.sin((now / 120.0) + i * 2.1) * 32) : 0;
                    int lift = (cupsRevealed && (i == cupBallIdx || i == cupPicked)) ? -20 : 0;
                    if (cupsRevealed && i == cupBallIdx) UiGraphics.drawFilledCircle(ctx, base + wob, cy + 16, 8, 0xFFFACC15);
                    UiGraphics.drawGlowPanel(ctx, base - 20 + wob, cy - 12 + lift, 40, 32, 0xFFEA580C, 0xFFFED7AA);
                }
            }
        }
    }
}
