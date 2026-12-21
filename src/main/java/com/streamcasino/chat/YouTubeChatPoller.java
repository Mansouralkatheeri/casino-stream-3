package com.streamcasino.chat;

import com.google.gson.*;
import com.streamcasino.config.ConfigManager;
import com.streamcasino.config.ModConfig;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.function.BiConsumer;

public class YouTubeChatPoller {
    private final HttpClient http = HttpClient.newHttpClient();
    private final Set<String> seen = new HashSet<>();
    private volatile boolean running = false, connected = false;
    private volatile String status = "Offline";
    private Thread thread;

    public boolean isConnected() { return connected; }
    public String getStatus() { return status; }

    public void connect(BiConsumer<String, String> onMessage) {
        disconnect();
        ModConfig cfg = ConfigManager.get();
        if (cfg.youtubeApiKey.isBlank() || cfg.youtubeVideoId.isBlank()) { status = "Set key/ID"; return; }
        running = true; status = "Connecting...";
        thread = new Thread(() -> runLoop(cfg.youtubeApiKey.trim(), cfg.youtubeVideoId.trim(),
            Math.max(1500, cfg.youtubePollIntervalMs), onMessage), "SC-YouTube");
        thread.setDaemon(true); thread.start();
    }

    private void runLoop(String key, String vid, int pollMs, BiConsumer<String, String> onMessage) {
        try {
            String vUrl = "https://www.googleapis.com/youtube/v3/videos?part=liveStreamingDetails&id="
                + URLEncoder.encode(vid, StandardCharsets.UTF_8) + "&key=" + URLEncoder.encode(key, StandardCharsets.UTF_8);
            JsonObject vj = JsonParser.parseString(http.send(HttpRequest.newBuilder(URI.create(vUrl)).GET().build(),
                HttpResponse.BodyHandlers.ofString()).body()).getAsJsonObject();
            JsonArray items = vj.getAsJsonArray("items");
            if (items == null || items.isEmpty()) { status = "No video"; return; }
            JsonObject details = items.get(0).getAsJsonObject().getAsJsonObject("liveStreamingDetails");
            if (details == null || !details.has("activeLiveChatId")) { status = "No live chat"; return; }
            String chatId = details.get("activeLiveChatId").getAsString();
            String token = ""; boolean first = true;
            connected = true; status = "Live";
            while (running) {
                String cUrl = "https://www.googleapis.com/youtube/v3/liveChat/messages?liveChatId="
                    + URLEncoder.encode(chatId, StandardCharsets.UTF_8) + "&part=snippet,authorDetails&key="
                    + URLEncoder.encode(key, StandardCharsets.UTF_8)
                    + (token.isEmpty() ? "" : "&pageToken=" + URLEncoder.encode(token, StandardCharsets.UTF_8));
                JsonObject cj = JsonParser.parseString(http.send(HttpRequest.newBuilder(URI.create(cUrl)).GET().build(),
                    HttpResponse.BodyHandlers.ofString()).body()).getAsJsonObject();
                if (cj.has("nextPageToken")) token = cj.get("nextPageToken").getAsString();
                JsonArray msgs = cj.getAsJsonArray("items");
                if (msgs != null) {
                    for (JsonElement el : msgs) {
                        JsonObject o = el.getAsJsonObject();
                        if (!seen.add(o.get("id").getAsString()) || first) continue;
                        onMessage.accept(o.getAsJsonObject("authorDetails").get("displayName").getAsString(),
                            o.getAsJsonObject("snippet").get("displayMessage").getAsString());
                    }
                }
                first = false; Thread.sleep(pollMs);
            }
        } catch (Exception e) { if (running) status = "Error"; }
        finally { connected = false; if (!running) status = "Offline"; }
    }

    public void disconnect() {
        running = false; connected = false; status = "Offline";
        if (thread != null) thread.interrupt();
    }
}
