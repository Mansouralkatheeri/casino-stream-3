package com.streamcasino.render;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

public class UiGraphics {
    public static void drawPanel(DrawContext ctx, int x, int y, int w, int h, int fill, int border) {
        ctx.fill(x, y, x + w, y + h, fill);
        ctx.fill(x, y, x + w, y + 1, border);
        ctx.fill(x, y + h - 1, x + w, y + h, border);
        ctx.fill(x, y, x + 1, y + h, border);
        ctx.fill(x + w - 1, y, x + w, y + h, border);
    }

    public static void drawGlowPanel(DrawContext ctx, int x, int y, int w, int h, int fill, int glow) {
        int outer = (0x44 << 24) | (glow & 0x00FFFFFF);
        ctx.fill(x - 3, y - 3, x + w + 3, y + h + 3, outer);
        drawPanel(ctx, x, y, w, h, fill, glow);
        // Subtle glossy top highlight
        ctx.fill(x + 2, y + 2, x + w - 2, y + 5, 0x22FFFFFF);
    }

    public static void drawFilledCircle(DrawContext ctx, int cx, int cy, int r, int color) {
        int r2 = r * r;
        for (int dy = -r; dy <= r; dy++) {
            int dx = (int) Math.sqrt(Math.max(0, r2 - dy * dy));
            ctx.fill(cx - dx, cy + dy, cx + dx, cy + dy + 1, color);
        }
    }

    public static void drawLine(DrawContext ctx, int x0, int y0, int x1, int y1, int color, int thickness) {
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        if (steps == 0) {
            ctx.fill(x0, y0, x0 + thickness, y0 + thickness, color);
            return;
        }
        for (int i = 0; i <= steps; i++) {
            int px = x0 + ((x1 - x0) * i) / steps;
            int py = y0 + ((y1 - y0) * i) / steps;
            ctx.fill(px - thickness / 2, py - thickness / 2, px + (thickness + 1) / 2, py + (thickness + 1) / 2, color);
        }
    }

    public static void drawPlayingCard(DrawContext ctx, TextRenderer tr, int x, int y, int w, int h,
                                       String rank, String suit, boolean faceDown) {
        // Card drop shadow
        ctx.fill(x + 2, y + 3, x + w + 2, y + h + 3, 0x66000000);
        if (faceDown) {
            drawPanel(ctx, x, y, w, h, 0xFF1D4ED8, 0xFF93C5FD);
            for (int iy = y + 4; iy < y + h - 4; iy += 6) {
                ctx.fill(x + 4, iy, x + w - 4, iy + 2, 0x66BFDBFE);
            }
            ctx.drawCenteredTextWithShadow(tr, "§f★", x + w / 2, y + h / 2 - 4, 0xFFFFFF);
            return;
        }
        drawPanel(ctx, x, y, w, h, 0xFFF8FAFC, 0xFF64748B);
        boolean red = suit.equals("♥") || suit.equals("♦");
        int col = red ? 0xFFDC2626 : 0xFF0F172A;
        ctx.drawText(tr, rank, x + 4, y + 4, col, false);
        ctx.drawCenteredTextWithShadow(tr, suit, x + w / 2, y + h / 2 - 4, col);
        ctx.drawText(tr, rank, x + w - tr.getWidth(rank) - 3, y + h - 11, col, false);
    }

    /** True 3D projected rotating wireframe/shaded cube for the 3D Dice game! */
    public static void draw3DCube(DrawContext ctx, TextRenderer tr, int cx, int cy, float size,
                                  double rx, double ry, double rz, int faceNumber, int edgeColor) {
        double[][] v = {
            {-1, -1, -1}, {1, -1, -1}, {1, 1, -1}, {-1, 1, -1},
            {-1, -1,  1}, {1, -1,  1}, {1, 1,  1}, {-1, 1,  1}
        };
        int[][] proj = new int[8][2];
        double cxr = Math.cos(rx), sxr = Math.sin(rx);
        double cyr = Math.cos(ry), syr = Math.sin(ry);
        double czr = Math.cos(rz), szr = Math.sin(rz);

        for (int i = 0; i < 8; i++) {
            double x = v[i][0], y = v[i][1], z = v[i][2];
            // Rotate X
            double y1 = y * cxr - z * sxr;
            double z1 = y * sxr + z * cxr;
            // Rotate Y
            double x2 = x * cyr + z1 * syr;
            double z2 = -x * syr + z1 * cyr;
            // Rotate Z
            double x3 = x2 * czr - y1 * szr;
            double y3 = x2 * szr + y1 * czr;
            double dist = 4.2 / (4.2 - z2);
            proj[i][0] = cx + (int) (x3 * size * dist);
            proj[i][1] = cy + (int) (y3 * size * dist);
        }

        // Glow core
        drawFilledCircle(ctx, cx, cy, (int) (size * 0.9), (0x33 << 24) | (edgeColor & 0x00FFFFFF));
        int[][] edges = {
            {0,1},{1,2},{2,3},{3,0},{4,5},{5,6},{6,7},{7,4},{0,4},{1,5},{2,6},{3,7}
        };
        for (int[] e : edges) {
            drawLine(ctx, proj[e[0]][0], proj[e[0]][1], proj[e[1]][0], proj[e[1]][1], edgeColor, 2);
        }
        ctx.drawCenteredTextWithShadow(tr, "§f§l" + faceNumber, cx, cy - 4, 0xFFFFFF);
    }

    /** True 3D perspective spinning coin (squashes horizontally with cosine + shows edge thickness). */
    public static void draw3DCoin(DrawContext ctx, TextRenderer tr, int cx, int cy, int r, double angleRad, boolean heads) {
        double cos = Math.cos(angleRad);
        int rw = Math.max(3, (int) (Math.abs(cos) * r));
        boolean showHeads = (cos >= 0) ? heads : !heads;
        int faceCol = showHeads ? 0xFFFACC15 : 0xFF94A3B8;
        int rimCol = showHeads ? 0xFFB45309 : 0xFF475569;

        // Ground shadow
        for (int dx = -r; dx <= r; dx++) {
            int dy = (int) (Math.sqrt(Math.max(0, r * r - dx * dx)) * 0.16);
            ctx.fill(cx + dx, cy + r + 8 - dy, cx + dx + 1, cy + r + 10 + dy, 0x44000000);
        }

        // 3D Coin edge thickness
        int thick = (int) ((1.0 - Math.abs(cos)) * 10) + 3;
        for (int dy = -r; dy <= r; dy++) {
            int dx = (int) (Math.sqrt(Math.max(0, r * r - dy * dy)) * (rw / (double) r));
            ctx.fill(cx - dx + thick, cy + dy, cx + dx + thick, cy + dy + 1, rimCol);
            ctx.fill(cx - dx, cy + dy, cx + dx, cy + dy + 1, faceCol);
        }
        if (rw > 10) {
            ctx.drawCenteredTextWithShadow(tr, showHeads ? "§0§lH" : "§0§lT", cx, cy - 4, 0x111827);
        }
    }

    public static void drawDie(DrawContext ctx, int x, int y, int size, int value) {
        drawPanel(ctx, x, y, size, size, 0xFFF8FAFC, 0xFF334155);
        int pip = Math.max(2, size / 6);
        int l = x + size / 4 - pip / 2, m = x + size / 2 - pip / 2, r = x + (size * 3) / 4 - pip / 2;
        int t = y + size / 4 - pip / 2, c = y + size / 2 - pip / 2, b = y + (size * 3) / 4 - pip / 2;
        int col = 0xFF0F172A;
        switch (Math.max(1, Math.min(6, value))) {
            case 1 -> pip(ctx, m, c, pip, col);
            case 2 -> { pip(ctx, l, t, pip, col); pip(ctx, r, b, pip, col); }
            case 3 -> { pip(ctx, l, t, pip, col); pip(ctx, m, c, pip, col); pip(ctx, r, b, pip, col); }
            case 4 -> { pip(ctx, l, t, pip, col); pip(ctx, r, t, pip, col); pip(ctx, l, b, pip, col); pip(ctx, r, b, pip, col); }
            case 5 -> { pip(ctx, l, t, pip, col); pip(ctx, r, t, pip, col); pip(ctx, m, c, pip, col); pip(ctx, l, b, pip, col); pip(ctx, r, b, pip, col); }
            default -> { pip(ctx, l, t, pip, col); pip(ctx, r, t, pip, col); pip(ctx, l, c, pip, col); pip(ctx, r, c, pip, col); pip(ctx, l, b, pip, col); pip(ctx, r, b, pip, col); }
        }
    }

    private static void pip(DrawContext ctx, int x, int y, int s, int col) {
        ctx.fill(x, y, x + s, y + s, col);
    }
}
