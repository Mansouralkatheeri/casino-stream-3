package com.streamcasino.games;

import com.streamcasino.config.ConfigManager;
import com.streamcasino.config.ModConfig;
import java.util.List;
import java.util.Random;

public class OtherGames {
    private static final Random RNG = new Random();
    public static final String[] SLOT_SYMBOLS = {"7", "💎", "★", "🔔", "🍒", "🍋"};

    public static double generateCrashPoint() {
        ModConfig cfg = ConfigManager.get();
        double edge = Math.max(0.01, cfg.houseEdgePercent / 100.0);
        double crash = (1.0 - edge) / Math.max(0.005, 1.0 - RNG.nextDouble());
        return Math.max(1.05, Math.min(cfg.crashMaxMultiplier, Math.round(crash * 100.0) / 100.0));
    }

    public static double minesMultiplier(int safe, int mines) {
        double p = 1.0;
        for (int i = 0; i < safe; i++) p *= (double) (25 - mines - i) / (25 - i);
        double edge = 1.0 - (ConfigManager.get().houseEdgePercent / 100.0);
        return Math.round((edge / Math.max(0.0001, p)) * 100.0) / 100.0;
    }

    public static double wheelMult(int idx) {
        List<Double> segs = ConfigManager.get().wheelSegments;
        if (segs.isEmpty()) return 0.0;
        return segs.get(Math.floorMod(idx, segs.size()));
    }

    public static String randomSlotSymbol() {
        return SLOT_SYMBOLS[RNG.nextInt(SLOT_SYMBOLS.length)];
    }

    public static double evalSlots(String a, String b, String c, double stake) {
        ModConfig cfg = ConfigManager.get();
        if (a.equals(b) && b.equals(c)) return stake * (a.equals("7") ? cfg.slotsJackpotMult : cfg.slotsThreeMatchMult);
        if (a.equals(b) || b.equals(c) || a.equals(c)) return stake * cfg.slotsTwoMatchMult;
        return 0.0;
    }
}
