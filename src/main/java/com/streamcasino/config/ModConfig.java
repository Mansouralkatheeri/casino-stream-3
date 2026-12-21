package com.streamcasino.config;

import java.util.ArrayList;
import java.util.List;

public class ModConfig {
    // Safety & Payments
    public boolean dryRunMode = true;
    public boolean requireManualPayoutClick = true;
    public boolean sendChatNotifications = false; // OFF by default — everything shows on-screen!
    public boolean enableSounds = true;
    public double minBet = 1.0;
    public double maxBet = 1_000_000_000.0;
    public String currencySymbol = "$";
    public String payCommandTemplate = "/pay {player} {amount}";

    // Wide-match regexes covering DonutSMP, EssentialsX, Vault, and custom SMP /pay formats
    public List<String> paymentRegexPatterns = new ArrayList<>(List.of(
        "(?i)(?:\\[[^\\]]+\\]\\s*)?([a-zA-Z0-9_]{3,16})\\s+paid\\s+you\\s+\\$?([0-9,]+(?:\\.[0-9]+)?[kKmMbBtT]?)",
        "(?i)you\\s+received\\s+\\$?([0-9,]+(?:\\.[0-9]+)?[kKmMbBtT]?)\\s+from\\s+(?:\\[[^\\]]+\\]\\s*)?([a-zA-Z0-9_]{3,16})",
        "(?i)(?:\\[[^\\]]+\\]\\s*)?([a-zA-Z0-9_]{3,16})\\s+sent\\s+you\\s+\\$?([0-9,]+(?:\\.[0-9]+)?[kKmMbBtT]?)",
        "(?i)received\\s+\\$?([0-9,]+(?:\\.[0-9]+)?[kKmMbBtT]?)\\s+from\\s+(?:\\[[^\\]]+\\]\\s*)?([a-zA-Z0-9_]{3,16})",
        "(?i)\\+\\s*\\$?([0-9,]+(?:\\.[0-9]+)?[kKmMbBtT]?)\\s+from\\s+(?:\\[[^\\]]+\\]\\s*)?([a-zA-Z0-9_]{3,16})",
        "(?i)(?:\\[[^\\]]+\\]\\s*)?([a-zA-Z0-9_]{3,16})\\s*->\\s*you[:\\s]+\\$?([0-9,]+(?:\\.[0-9]+)?[kKmMbBtT]?)",
        "(?i)\\$?([0-9,]+(?:\\.[0-9]+)?[kKmMbBtT]?)\\s+has\\s+been\\s+sent\\s+to\\s+you\\s+by\\s+([a-zA-Z0-9_]{3,16})",
        "(?i)payment\\s+from\\s+([a-zA-Z0-9_]{3,16})[:\\s]+\\$?([0-9,]+(?:\\.[0-9]+)?[kKmMbBtT]?)"
    ));

    // Stream Connections
    public String twitchChannel = "";
    public String twitchOAuthToken = "";
    public boolean twitchAutoConnect = false;

    public String youtubeApiKey = "";
    public String youtubeVideoId = "";
    public int youtubePollIntervalMs = 3500;
    public boolean youtubeAutoConnect = false;

    public String tiktokBridgeUrl = "http://127.0.0.1:8765/events";
    public int tiktokPollIntervalMs = 1500;
    public boolean tiktokAutoConnect = false;

    // Raffle Settings
    public String raffleCommand = "!join";
    public int raffleTargetPlayers = 10;
    public int raffleMaxPlayers = 50;
    public boolean raffleAutoStartWhenFull = false;
    public boolean raffleAllowDuplicateEntries = false;
    public double rafflePrizeAmount = 100000.0;
    public int raffleAnimationSeconds = 5;

    // Casino Rules & Payouts
    public double houseEdgePercent = 3.0;
    public double coinflipMultiplier = 1.94;
    public double blackjackPayoutMultiplier = 2.5;
    public boolean blackjackDealerHitsSoft17 = true;
    public double rouletteSingleNumberMult = 36.0;
    public double rouletteEvenMoneyMult = 2.0;
    public double rouletteDozenMult = 3.0;
    public double crashMaxMultiplier = 100.0;
    public double slotsThreeMatchMult = 10.0;
    public double slotsTwoMatchMult = 2.2;
    public double slotsJackpotMult = 50.0;
    public List<Double> wheelSegments = new ArrayList<>(List.of(
        0.0, 1.5, 0.0, 2.0, 0.5, 3.0, 0.0, 1.2, 5.0, 0.5, 2.5, 0.0
    ));

    // Visuals & HUD
    public boolean showHudOverlay = true;
    public boolean enableParticles = true;
    public boolean enableScreenShake = true;
    public int hudX = 10;
    public int hudY = 10;
}
