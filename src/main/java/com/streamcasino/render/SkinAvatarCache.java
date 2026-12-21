package com.streamcasino.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class SkinAvatarCache {
    private static final HttpClient HTTP = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(5)).build();
    private static final Map<String, Identifier> TEXTURES = new ConcurrentHashMap<>();
    private static final Set<String> LOADING = ConcurrentHashMap.newKeySet();

    public static void drawPlayerHead(DrawContext ctx, String username, int x, int y, int size) {
        drawPlayerHeadBordered(ctx, username, x, y, size, 0xFF38BDF8);
    }

    public static void drawPlayerHeadBordered(DrawContext ctx, String username, int x, int y, int size, int borderCol) {
        if (username == null || username.isBlank()) {
            drawFallbackHead(ctx, "?", x, y, size, borderCol);
            return;
        }
        String key = username.trim().toLowerCase();
        Identifier id = TEXTURES.get(key);
        if (id != null) {
            UiGraphics.drawPanel(ctx, x - 2, y - 2, size + 4, size + 4, 0xFF0A0D14, borderCol);
            ctx.drawTexture(RenderPipelines.GUI_TEXTURED, id, x, y, 0.0f, 0.0f, size, size, size, size);
            return;
        }
        if (LOADING.add(key)) {
            Thread t = new Thread(() -> fetchSkin(username.trim(), key), "SkinAvatar-" + key);
            t.setDaemon(true);
            t.start();
        }
        drawFallbackHead(ctx, username, x, y, size, borderCol);
    }

    private static void fetchSkin(String username, String key) {
        try {
            String url = "https://mc-heads.net/avatar/"
                + URLEncoder.encode(username, StandardCharsets.UTF_8) + "/64";
            HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(6))
                .header("User-Agent", "StreamCasinoMod/3.0")
                .GET().build();
            HttpResponse<InputStream> res = HTTP.send(req, HttpResponse.BodyHandlers.ofInputStream());
            if (res.statusCode() != 200) return;

            NativeImage img = NativeImage.read(res.body());
            MinecraftClient client = MinecraftClient.getInstance();
            if (client == null) { img.close(); return; }
            String safeKey = key.replaceAll("[^a-z0-9_]", "_");
            client.execute(() -> {
                try {
                    NativeImageBackedTexture tex = new NativeImageBackedTexture(() -> "streamcasino_" + safeKey, img);
                    Identifier id = Identifier.of("streamcasino", "skin_" + safeKey);
                    client.getTextureManager().registerTexture(id, tex);
                    TEXTURES.put(key, id);
                } catch (Exception e) {
                    img.close();
                }
            });
        } catch (Exception ignored) {}
    }

    private static void drawFallbackHead(DrawContext ctx, String name, int x, int y, int size, int borderCol) {
        int h = Math.abs(name.hashCode());
        int bg = 0xFF000000 | (0x45 + (h % 110)) << 16 | (0x35 + ((h >> 8) % 100)) << 8 | (0x70 + ((h >> 16) % 120));
        UiGraphics.drawPanel(ctx, x - 2, y - 2, size + 4, size + 4, 0xFF0A0D14, borderCol);
        ctx.fill(x, y, x + size, y + size, bg);
        int u = Math.max(1, size / 8);
        ctx.fill(x + u * 2, y + u * 3, x + u * 3, y + u * 4, 0xFFFFFFFF);
        ctx.fill(x + u * 5, y + u * 3, x + u * 6, y + u * 4, 0xFFFFFFFF);
        ctx.fill(x + u * 3, y + u * 6, x + u * 5, y + u * 7, 0xAA000000);
    }
}
