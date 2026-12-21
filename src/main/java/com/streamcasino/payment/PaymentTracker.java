package com.streamcasino.payment;

import com.streamcasino.config.ConfigManager;
import com.streamcasino.config.ModConfig;
import com.streamcasino.render.HudToastManager;
import com.streamcasino.render.SoundFX;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

import java.text.NumberFormat;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PaymentTracker {
    public record PaymentEntry(long id, String player, double amount, long timestampMs) {}
    public record GameHistoryEntry(String player, String game, double wager, double payout, String result, long timestampMs) {}

    private static long nextId = 1;
    private static final List<PaymentEntry> PENDING = new ArrayList<>();
    private static final List<GameHistoryEntry> HISTORY = new ArrayList<>();
    private static final List<String> RECENT_PAYERS = new ArrayList<>();
    private static final Deque<String> DEDUP = new ArrayDeque<>();
    private static final NumberFormat NF = NumberFormat.getNumberInstance(Locale.US);

    private static String lastPayer = null;
    private static double lastAmount = 10000.0;

    public static List<PaymentEntry> getPending() { return Collections.unmodifiableList(PENDING); }
    public static List<GameHistoryEntry> getHistory() { return Collections.unmodifiableList(HISTORY); }
    public static List<String> getRecentPayers() { return Collections.unmodifiableList(RECENT_PAYERS); }
    public static String getLastPayer() { return lastPayer; }
    public static double getLastAmount() { return lastAmount; }

    public static void onServerChatMessage(String plainText) {
        ModConfig cfg = ConfigManager.get();
        String cleaned = plainText.replaceAll("§[0-9a-fk-orA-FK-OR]", "").trim();
        if (cleaned.isEmpty()) return;

        for (String regex : cfg.paymentRegexPatterns) {
            try {
                Matcher m = Pattern.compile(regex).matcher(cleaned);
                if (m.find() && m.groupCount() >= 2) {
                    String g1 = m.group(1);
                    String g2 = m.group(2);
                    String player;
                    String amtStr;
                    if (looksLikeAmount(g1)) {
                        amtStr = g1;
                        player = g2;
                    } else {
                        player = g1;
                        amtStr = g2;
                    }
                    double amount = parseAmount(amtStr);
                    if (amount >= cfg.minBet && amount <= cfg.maxBet && !player.isBlank()) {
                        String sig = player.toLowerCase() + "|" + amount + "|" + (System.currentTimeMillis() / 1800L);
                        if (!DEDUP.contains(sig)) {
                            DEDUP.addLast(sig);
                            if (DEDUP.size() > 40) DEDUP.removeFirst();
                            addPending(player, amount);
                        }
                    }
                    return;
                }
            } catch (Exception ignored) {}
        }
    }

    public static void addPending(String player, double amount) {
        PENDING.add(0, new PaymentEntry(nextId++, player, amount, System.currentTimeMillis()));
        lastPayer = player;
        lastAmount = amount;
        RECENT_PAYERS.removeIf(p -> p.equalsIgnoreCase(player));
        RECENT_PAYERS.add(0, player);
        if (RECENT_PAYERS.size() > 12) RECENT_PAYERS.remove(RECENT_PAYERS.size() - 1);

        SoundFX.pop(1.2f);
        HudToastManager.showToast(
            "§a§l$ PAYMENT IN!",
            "§f" + player + " §7paid §e" + formatMoney(amount),
            player,
            0xFF4ADE80,
            5000
        );
    }

    public static void removePending(long id) {
        PENDING.removeIf(e -> e.id == id);
    }

    public static void recordResult(String player, String game, double wager, double payout, String summary) {
        HISTORY.add(0, new GameHistoryEntry(player, game, wager, payout, summary, System.currentTimeMillis()));
        if (HISTORY.size() > 200) HISTORY.remove(HISTORY.size() - 1);

        if (payout > wager) {
            if (payout >= wager * 5.0) SoundFX.jackpot(); else SoundFX.win();
            HudToastManager.showSpotlight(
                "§a§l★ " + player.toUpperCase() + " WON!",
                "§e+" + formatMoney(payout) + " §7on §b" + game,
                player,
                0xFF4ADE80,
                3800
            );
        } else if (payout == wager) {
            SoundFX.pop(0.9f);
            HudToastManager.showToast("§ePUSH — REFUNDED", "§f" + player + " §8(" + game + ")", player, 0xFFFACC15, 3000);
        } else {
            SoundFX.lose();
            HudToastManager.showToast("§c§lLOST", "§f" + player + " §7lost §e" + formatMoney(wager) + " §8(" + game + ")", player, 0xFFEF4444, 3200);
        }

        ModConfig cfg = ConfigManager.get();
        if (payout > 0 && !cfg.dryRunMode && !cfg.requireManualPayoutClick) {
            String cmd = cfg.payCommandTemplate
                .replace("{player}", player)
                .replace("{amount}", String.valueOf((long) Math.floor(payout)));
            MinecraftClient c = MinecraftClient.getInstance();
            if (c != null && c.getNetworkHandler() != null) {
                c.getNetworkHandler().sendChatCommand(cmd.startsWith("/") ? cmd.substring(1) : cmd);
            }
        }
        if (cfg.sendChatNotifications) {
            notifyLocal((payout > wager ? "§a[WIN] " : "§c[LOSE] ") + player + " " + formatMoney(payout) + " (" + game + ")");
        }
    }

    public static void notifyLocal(String msg) {
        if (!ConfigManager.get().sendChatNotifications) return;
        MinecraftClient c = MinecraftClient.getInstance();
        if (c != null && c.player != null) {
            c.execute(() -> c.player.sendMessage(Text.literal(msg), false));
        }
    }

    public static String formatMoney(double val) {
        return ConfigManager.get().currencySymbol + NF.format(Math.floor(val));
    }

    private static boolean looksLikeAmount(String s) {
        return s.matches("\\$?[0-9,]+(\\.[0-9]+)?[kKmMbBtT]?");
    }

    public static double parseAmount(String raw) {
        String s = raw.replace("$", "").replace(",", "").trim().toLowerCase();
        double mult = 1.0;
        if (s.endsWith("k")) { mult = 1_000.0; s = s.substring(0, s.length() - 1); }
        else if (s.endsWith("m")) { mult = 1_000_000.0; s = s.substring(0, s.length() - 1); }
        else if (s.endsWith("b")) { mult = 1_000_000_000.0; s = s.substring(0, s.length() - 1); }
        else if (s.endsWith("t")) { mult = 1_000_000_000_000.0; s = s.substring(0, s.length() - 1); }
        try { return Double.parseDouble(s) * mult; } catch (Exception e) { return 0.0; }
    }
}
