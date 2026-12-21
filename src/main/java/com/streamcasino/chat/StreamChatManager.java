package com.streamcasino.chat;

import com.streamcasino.config.ConfigManager;
import com.streamcasino.raffle.RaffleManager;
import net.minecraft.client.MinecraftClient;

import java.util.*;

public class StreamChatManager {
    private static final TwitchChatClient TWITCH = new TwitchChatClient();
    private static final YouTubeChatPoller YOUTUBE = new YouTubeChatPoller();
    private static final TikTokBridgeClient TIKTOK = new TikTokBridgeClient();
    private static final List<String> RECENT = Collections.synchronizedList(new ArrayList<>());

    public static TwitchChatClient twitch() { return TWITCH; }
    public static YouTubeChatPoller youtube() { return YOUTUBE; }
    public static TikTokBridgeClient tiktok() { return TIKTOK; }
    public static List<String> getRecentMessages() { synchronized (RECENT) { return new ArrayList<>(RECENT); } }

    public static void autoConnectIfEnabled() {
        if (ConfigManager.get().twitchAutoConnect) connectTwitch();
        if (ConfigManager.get().youtubeAutoConnect) connectYouTube();
        if (ConfigManager.get().tiktokAutoConnect) connectTikTok();
    }

    public static void connectTwitch() { TWITCH.connect((u, m) -> handleIncoming("Twitch", u, m)); }
    public static void connectYouTube() { YOUTUBE.connect((u, m) -> handleIncoming("YouTube", u, m)); }
    public static void connectTikTok() { TIKTOK.connect((u, m) -> handleIncoming("TikTok", u, m)); }

    public static void handleIncoming(String platform, String viewer, String msg) {
        RECENT.add(0, "[" + platform + "] " + viewer + ": " + msg);
        while (RECENT.size() > 60) RECENT.remove(RECENT.size() - 1);
        String cmd = ConfigManager.get().raffleCommand.trim().toLowerCase();
        String trimmed = msg.trim();
        if (trimmed.toLowerCase().startsWith(cmd + " ")) {
            String mcUser = trimmed.substring(cmd.length()).trim().split("\\s+")[0];
            MinecraftClient c = MinecraftClient.getInstance();
            if (c != null) c.execute(() -> RaffleManager.tryJoin(mcUser, viewer, platform));
        }
    }
}
