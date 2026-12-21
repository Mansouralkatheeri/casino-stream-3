package com.streamcasino.games;

public enum CasinoGameType {
    ROULETTE("Roulette", 0xFFEF4444),
    BLACKJACK("Blackjack", 0xFF22C55E),
    SLOTS("Slots 3x3", 0xFFFACC15),
    CRASH("Crash Live", 0xFF38BDF8),
    COINFLIP("Coinflip 3D", 0xFFF59E0B),
    DICE("Dice 3D", 0xFFA78BFA),
    PLINKO("Plinko Physics", 0xFFF472B6),
    MINES("Mines 5x5", 0xFF14B8A6),
    WHEEL_OF_FORTUNE("Wheel Spin", 0xFFEC4899),
    HIGHER_LOWER("Hi-Lo Cards", 0xFF6366F1),
    TOWER("Tower 6x3", 0xFF10B981),
    CUPS("Cups 3D", 0xFFFB923C);

    public final String title;
    public final int color;
    CasinoGameType(String title, int color) {
        this.title = title;
        this.color = color;
    }
}
