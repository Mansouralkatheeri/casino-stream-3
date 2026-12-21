package com.streamcasino.raffle;

import com.streamcasino.config.ConfigManager;
import com.streamcasino.config.ModConfig;
import com.streamcasino.payment.PaymentTracker;
import com.streamcasino.render.HudToastManager;
import com.streamcasino.render.SoundFX;

import java.util.*;
import java.util.regex.Pattern;

public class RaffleManager {
    public record Entry(String mcUsername, String viewerName, String platform, int seedRoll) {}

    public enum RaffleGame {
        SPIN_WHEEL("Spinning Wheel"),
        RACE("Skin Race"),
        BRACKET("1v1 Bracket"),
        MYSTERY_BOXES("Mystery Boxes"),
        DICE_WAR("Dice War");

        public final String displayName;
        RaffleGame(String displayName) { this.displayName = displayName; }
    }

    private static final Pattern MC_NAME = Pattern.compile("^[a-zA-Z0-9_]{3,16}$");
    private static final Random RNG = new Random();
    private static final List<Entry> ENTRIES = new ArrayList<>();
    private static final List<String> ROUND_LOG = new ArrayList<>();

    private static boolean active = false;
    private static Entry lastWinner = null;
    private static RaffleGame currentGame = RaffleGame.SPIN_WHEEL;
    private static long gameStartMs = 0L;
    private static double wheelTargetAngle = 0.0;

    public static List<Entry> getEntries() { return Collections.unmodifiableList(ENTRIES); }
    public static List<String> getRoundLog() { return Collections.unmodifiableList(ROUND_LOG); }
    public static boolean isActive() { return active; }
    public static Entry getLastWinner() { return lastWinner; }
    public static RaffleGame getCurrentGame() { return currentGame; }
    public static long getGameStartMs() { return gameStartMs; }
    public static double getWheelTargetAngle() { return wheelTargetAngle; }
    public static void setCurrentGame(RaffleGame g) { currentGame = g; }

    public static boolean tryJoin(String mcUsername, String viewer, String platform) {
        ModConfig cfg = ConfigManager.get();
        if (!MC_NAME.matcher(mcUsername).matches()) return false;
        if (ENTRIES.size() >= cfg.raffleMaxPlayers) return false;
        if (!cfg.raffleAllowDuplicateEntries && ENTRIES.stream().anyMatch(e -> e.mcUsername.equalsIgnoreCase(mcUsername))) {
            return false;
        }
        ENTRIES.add(new Entry(mcUsername, viewer, platform, 1 + RNG.nextInt(100)));
        SoundFX.pop(1.0f + Math.min(0.8f, ENTRIES.size() * 0.05f));
        HudToastManager.showToast(
            "§b§l+ RAFFLE JOIN",
            "§f" + mcUsername + " §8(" + platform + " " + ENTRIES.size() + "/" + cfg.raffleTargetPlayers + ")",
            mcUsername,
            0xFF38BDF8,
            2600
        );
        if (ENTRIES.size() == cfg.raffleTargetPlayers && cfg.raffleAutoStartWhenFull) {
            startGame(currentGame);
        }
        return true;
    }

    public static void clear() {
        ENTRIES.clear();
        ROUND_LOG.clear();
        active = false;
        lastWinner = null;
    }

    public static Entry startGame(RaffleGame game) {
        if (ENTRIES.isEmpty()) return null;
        currentGame = game;
        active = true;
        gameStartMs = System.currentTimeMillis();
        ROUND_LOG.clear();

        int idx = RNG.nextInt(ENTRIES.size());
        Entry winner = ENTRIES.get(idx);
        double slice = (Math.PI * 2.0) / ENTRIES.size();
        // Rotate so winner slice lands under the top pointer (-PI/2)
        wheelTargetAngle = (Math.PI * 12.0) - (idx * slice) - (slice / 2.0) - (Math.PI / 2.0);
        ROUND_LOG.add(game.displayName + " -> WINNER: " + winner.mcUsername);

        lastWinner = winner;
        double prize = ConfigManager.get().rafflePrizeAmount;
        SoundFX.jackpot();
        HudToastManager.showSpotlight(
            "§6§l★ RAFFLE WINNER!",
            "§f" + winner.mcUsername + " §a+" + PaymentTracker.formatMoney(prize),
            winner.mcUsername,
            0xFFFACC15,
            5000
        );
        return winner;
    }
}
