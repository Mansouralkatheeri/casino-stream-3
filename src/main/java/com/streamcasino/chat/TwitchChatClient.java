package com.streamcasino.chat;

import com.streamcasino.config.ConfigManager;
import com.streamcasino.config.ModConfig;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Random;
import java.util.function.BiConsumer;

public class TwitchChatClient {
    private volatile boolean running = false, connected = false;
    private volatile String status = "Offline";
    private Socket socket;

    public boolean isConnected() { return connected; }
    public String getStatus() { return status; }

    public void connect(BiConsumer<String, String> onMessage) {
        disconnect();
        ModConfig cfg = ConfigManager.get();
        String ch = cfg.twitchChannel == null ? "" : cfg.twitchChannel.trim().toLowerCase().replace("#", "");
        if (ch.isEmpty()) { status = "Set channel"; return; }
        running = true; status = "Connecting...";
        Thread t = new Thread(() -> runLoop(ch, cfg.twitchOAuthToken, onMessage), "SC-Twitch");
        t.setDaemon(true); t.start();
    }

    private void runLoop(String ch, String oauth, BiConsumer<String, String> onMessage) {
        try {
            socket = new Socket("irc.chat.twitch.tv", 6667);
            BufferedWriter w = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
            BufferedReader r = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            String nick;
            if (oauth != null && !oauth.isBlank()) {
                w.write("PASS " + (oauth.startsWith("oauth:") ? oauth : "oauth:" + oauth) + "\r\n");
                nick = ch;
            } else {
                nick = "justinfan" + (10000 + new Random().nextInt(89999));
            }
            w.write("NICK " + nick + "\r\nJOIN #" + ch + "\r\n");
            w.flush();
            connected = true; status = "Live (#" + ch + ")";
            String line;
            while (running && (line = r.readLine()) != null) {
                if (line.startsWith("PING")) { w.write("PONG :tmi.twitch.tv\r\n"); w.flush(); continue; }
                int p = line.indexOf("PRIVMSG #");
                if (p > 0 && line.startsWith(":")) {
                    String user = line.substring(1, line.indexOf('!'));
                    int m = line.indexOf(" :", p);
                    if (m > 0) onMessage.accept(user, line.substring(m + 2));
                }
            }
        } catch (Exception e) {
            if (running) status = "Error";
        } finally {
            connected = false;
            if (!running) status = "Offline";
            try { if (socket != null) socket.close(); } catch (Exception ignored) {}
        }
    }

    public void disconnect() {
        running = false; connected = false; status = "Offline";
        try { if (socket != null) socket.close(); } catch (Exception ignored) {}
    }
}
