package com.streamcasino.render;

import com.streamcasino.config.ConfigManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

public class SoundFX {
    public static void tick(float pitch) {
        play(SoundEvents.BLOCK_NOTE_BLOCK_HAT.value(), 0.45f, pitch);
    }

    public static void pop(float pitch) {
        play(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.55f, pitch);
    }

    public static void win() {
        play(SoundEvents.ENTITY_PLAYER_LEVELUP, 0.75f, 1.15f);
    }

    public static void jackpot() {
        play(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, 1.0f);
    }

    public static void lose() {
        play(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), 0.75f, 0.55f);
    }

    public static void boom() {
        play(SoundEvents.ENTITY_GENERIC_EXPLODE.value(), 0.65f, 1.05f);
    }

    private static void play(SoundEvent event, float volume, float pitch) {
        if (!ConfigManager.get().enableSounds) return;
        try {
            MinecraftClient c = MinecraftClient.getInstance();
            if (c != null && c.player != null) {
                c.player.playSound(event, volume, pitch);
            }
        } catch (Exception ignored) {}
    }
}
