package com.streamcasino.chat;

import com.google.gson.*;
import com.streamcasino.config.ConfigManager;
import com.streamcasino.config.ModConfig;

import java.net.URI;
import java.net.http.*;
import java.util.function.BiConsumer;

public class TikTokBridgeClient {
    private final HttpClient http = HttpClient.newHttpClient();
    private volatile boolean running = false, connected = false;
    private volatile String status = "Offline";
    private int lastId = 0;
    private Thread thread;

    public boolean isConnected() { return connected; }
    public String getStatus() { return status; }

    public void connect(BiConsumer<String, String> onMessage) {
        disconnect();
        ModConfig cfg = ConfigManager.get();
        if (cfg.tiktokBridgeUrl.isBlank()) { status = "No URL"; return; }
        running = true; status = "Connecting...";
        thread = new Thread(() -> runLoop(cfg.tiktokBridgeUrl.trim(), Math.max(600, cfg.tiktokPollIntervalMs), onMessage), "SC-TikTok");
        thread.setDaemon(true); thread.start();
    }

    private void runLoop(String url, int pollMs, BiConsumer<String, String> onMessage) {
        try {
            boolean first = true;
            while (running) {
                HttpResponse<String> r = http.send(HttpRequest.newBuilder(URI.create(url)).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
                if (r.statusCode() == 200) {
                    connected = true; status = "Live (Bridge)";
                    for (JsonElement el : JsonParser.parseString(r.body()).getAsJsonArray()) {
                        JsonObject o = el.getAsJsonObject();
                        int id = o.get("id").getAsInt();
                        if (id <= lastId) continue;
                        lastId = id;
                        if (!first) onMessage.accept(o.get("user").getAsString(), o.get("text").getAsString());
                    }
                    first = false;
                } else { connected = false; status = "HTTP " + r.statusCode(); }
                Thread.sleep(pollMs);
            }
        } catch (Exception e) { connected = false; if (running) status = "Bridge off"; }
        finally { connected = false; if (!running) status = "Offline"; }
    }

    public void disconnect() {
        running = false; connected = false; status = "Offline";
        if (thread != null) thread.interrupt();
    }
}
