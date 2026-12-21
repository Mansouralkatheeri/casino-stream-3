package com.streamcasino.games;

import com.streamcasino.config.ConfigManager;
import com.streamcasino.config.ModConfig;
import java.util.Random;
import java.util.Set;

public class RouletteGame {
    public enum BetType { RED, BLACK, GREEN, ODD, EVEN, LOW, HIGH, DOZEN_1, DOZEN_2, DOZEN_3 }
    public record SpinResult(int number, String color, boolean won, double payout) {}
    private static final Set<Integer> REDS = Set.of(1,3,5,7,9,12,14,16,18,19,21,23,25,27,30,32,34,36);
    private static final Random RNG = new Random();

    public static String colorOf(int n) {
        if (n == 0) return "GREEN";
        return REDS.contains(n) ? "RED" : "BLACK";
    }

    public static SpinResult spin(BetType bet, double stake) {
        ModConfig cfg = ConfigManager.get();
        int n = RNG.nextInt(37);
        String col = colorOf(n);
        boolean won = switch (bet) {
            case RED -> col.equals("RED");
            case BLACK -> col.equals("BLACK");
            case GREEN -> n == 0;
            case ODD -> n != 0 && n % 2 == 1;
            case EVEN -> n != 0 && n % 2 == 0;
            case LOW -> n >= 1 && n <= 18;
            case HIGH -> n >= 19 && n <= 36;
            case DOZEN_1 -> n >= 1 && n <= 12;
            case DOZEN_2 -> n >= 13 && n <= 24;
            case DOZEN_3 -> n >= 25 && n <= 36;
        };
        double mult = switch (bet) {
            case GREEN -> cfg.rouletteSingleNumberMult;
            case DOZEN_1, DOZEN_2, DOZEN_3 -> cfg.rouletteDozenMult;
            default -> cfg.rouletteEvenMoneyMult;
        };
        return new SpinResult(n, col, won, won ? stake * mult : 0.0);
    }
}
