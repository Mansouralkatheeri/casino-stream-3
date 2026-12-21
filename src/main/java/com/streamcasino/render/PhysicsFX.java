package com.streamcasino.render;

import com.streamcasino.config.ConfigManager;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Spring/jiggle physics, particle bursts (confetti, sparks, explosions),
 * ambient floating orbs, and screen shake.
 */
public class PhysicsFX {
    public static class Particle {
        public float x, y, vx, vy, size;
        public int color;
        public float life, maxLife;
        public boolean gravity;
    }

    public static class Spring {
        public float value, target, velocity;
        public void kick(float impulse) { velocity += impulse; }
        public void update(float dt, float stiffness, float damping) {
            float force = (target - value) * stiffness;
            velocity = (velocity + force * dt) * (float) Math.pow(damping, dt * 60f);
            value += velocity * dt;
        }
    }

    private static final Random RNG = new Random();
    private static final List<Particle> PARTICLES = new ArrayList<>();
    private static final int[] NEON_PALETTE = {
        0xFFFFD93D, 0xFF4ADE80, 0xFF38BDF8, 0xFFF472B6, 0xFFA78BFA, 0xFFFB923C, 0xFF2DD4BF
    };
    private static float shakeIntensity = 0f;

    public static void addShake(float amount) {
        if (ConfigManager.get().enableScreenShake) {
            shakeIntensity = Math.min(14f, shakeIntensity + amount);
        }
    }

    public static int shakeX() {
        return shakeIntensity > 0.2f ? (int) ((RNG.nextFloat() - 0.5f) * 2f * shakeIntensity) : 0;
    }

    public static int shakeY() {
        return shakeIntensity > 0.2f ? (int) ((RNG.nextFloat() - 0.5f) * 2f * shakeIntensity) : 0;
    }

    public static void burstConfetti(float x, float y, int count) {
        if (!ConfigManager.get().enableParticles) return;
        for (int i = 0; i < count; i++) {
            Particle p = new Particle();
            double ang = RNG.nextDouble() * Math.PI * 2.0;
            float spd = 60f + RNG.nextFloat() * 190f;
            p.x = x; p.y = y;
            p.vx = (float) Math.cos(ang) * spd;
            p.vy = (float) Math.sin(ang) * spd - 90f;
            p.size = 3f + RNG.nextFloat() * 4f;
            p.color = NEON_PALETTE[RNG.nextInt(NEON_PALETTE.length)];
            p.life = 0f;
            p.maxLife = 0.9f + RNG.nextFloat() * 1.1f;
            p.gravity = true;
            PARTICLES.add(p);
        }
    }

    public static void burstExplosion(float x, float y, int count) {
        if (!ConfigManager.get().enableParticles) return;
        int[] fire = {0xFFFF4D4D, 0xFFFF9F1C, 0xFFFFD93D, 0xFFFFFFFF};
        for (int i = 0; i < count; i++) {
            Particle p = new Particle();
            double ang = RNG.nextDouble() * Math.PI * 2.0;
            float spd = 50f + RNG.nextFloat() * 240f;
            p.x = x; p.y = y;
            p.vx = (float) Math.cos(ang) * spd;
            p.vy = (float) Math.sin(ang) * spd;
            p.size = 2f + RNG.nextFloat() * 5f;
            p.color = fire[RNG.nextInt(fire.length)];
            p.life = 0f;
            p.maxLife = 0.45f + RNG.nextFloat() * 0.55f;
            p.gravity = false;
            PARTICLES.add(p);
        }
    }

    public static void updateAndRender(DrawContext ctx, float dt) {
        shakeIntensity *= (float) Math.pow(0.84, dt * 60f);
        if (shakeIntensity < 0.1f) shakeIntensity = 0f;

        Iterator<Particle> it = PARTICLES.iterator();
        while (it.hasNext()) {
            Particle p = it.next();
            p.life += dt;
            if (p.life >= p.maxLife) {
                it.remove();
                continue;
            }
            if (p.gravity) p.vy += 320f * dt;
            p.vx *= 0.985f;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            float alpha = 1f - (p.life / p.maxLife);
            int a = Math.max(0, Math.min(255, (int) (alpha * 255f)));
            int col = (a << 24) | (p.color & 0x00FFFFFF);
            int s = Math.max(1, (int) p.size);
            ctx.fill((int) p.x - s / 2, (int) p.y - s / 2, (int) p.x + s / 2 + 1, (int) p.y + s / 2 + 1, col);
        }
    }

    /** Subtle animated glowing orbs floating behind the casino UI. */
    public static void drawAmbientGlow(DrawContext ctx, int width, int height, long timeMs) {
        int[] cols = {0x1E8B5CF6, 0x1E06B6D4, 0x1AEC4899, 0x1EF59E0B};
        for (int i = 0; i < 4; i++) {
            double t = (timeMs / (2400.0 + i * 700.0)) + i * 1.6;
            int ox = (int) (width * (0.2 + i * 0.2) + Math.sin(t) * 45);
            int oy = (int) (height * 0.5 + Math.cos(t * 0.8) * (height * 0.28));
            UiGraphics.drawFilledCircle(ctx, ox, oy, 48 + i * 8, cols[i]);
        }
    }
}
