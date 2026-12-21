package com.streamcasino;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.streamcasino.chat.StreamChatManager;
import com.streamcasino.config.ConfigManager;
import com.streamcasino.gui.*;
import com.streamcasino.hud.OverlayHud;
import com.streamcasino.payment.PaymentTracker;
import com.streamcasino.raffle.RaffleManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class StreamCasinoMod implements ClientModInitializer {
    private static final KeyBinding.Category CATEGORY =
        KeyBinding.Category.create(Identifier.of("streamcasino", "main"));
    private static KeyBinding dashboardKey, raffleKey, casinoKey, configKey;

    @Override
    public void onInitializeClient() {
        ConfigManager.load();
        dashboardKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.streamcasino.dashboard", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, CATEGORY));
        raffleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.streamcasino.raffle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY));
        casinoKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.streamcasino.casino", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, CATEGORY));
        configKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.streamcasino.config", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_O, CATEGORY));

        ClientTickEvents.END_CLIENT_TICK.register(c -> {
            if (c.player == null) return;
            while (dashboardKey.wasPressed()) c.setScreen(new DashboardScreen());
            while (raffleKey.wasPressed()) c.setScreen(new RaffleScreen());
            while (casinoKey.wasPressed()) c.setScreen(new CasinoGameScreen(null));
            while (configKey.wasPressed()) c.setScreen(new ConfigScreen(null));
        });

        ClientReceiveMessageEvents.GAME.register((msg, overlay) -> {
            if (!overlay) PaymentTracker.onServerChatMessage(msg.getString());
        });

        HudRenderCallback.EVENT.register((ctx, tick) -> OverlayHud.render(ctx));

        ClientCommandRegistrationCallback.EVENT.register((d, reg) ->
            d.register(ClientCommandManager.literal("sc")
                .then(ClientCommandManager.literal("open").executes(c -> { c.getSource().getClient().execute(() -> c.getSource().getClient().setScreen(new DashboardScreen())); return 1; }))
                .then(ClientCommandManager.literal("raffle").executes(c -> { c.getSource().getClient().execute(() -> c.getSource().getClient().setScreen(new RaffleScreen())); return 1; }))
                .then(ClientCommandManager.literal("games").executes(c -> { c.getSource().getClient().execute(() -> c.getSource().getClient().setScreen(new CasinoGameScreen(null))); return 1; }))
                .then(ClientCommandManager.literal("config").executes(c -> { c.getSource().getClient().execute(() -> c.getSource().getClient().setScreen(new ConfigScreen(null))); return 1; }))
                .then(ClientCommandManager.literal("clearraffle").executes(c -> { RaffleManager.clear(); return 1; }))
                .then(ClientCommandManager.literal("join").then(ClientCommandManager.argument("username", StringArgumentType.word()).executes(c -> {
                    RaffleManager.tryJoin(StringArgumentType.getString(c, "username"), "Host", "Cmd"); return 1;
                })))
                .then(ClientCommandManager.literal("testpay").then(ClientCommandManager.argument("player", StringArgumentType.word())
                    .then(ClientCommandManager.argument("amount", DoubleArgumentType.doubleArg(1)).executes(c -> {
                        PaymentTracker.addPending(StringArgumentType.getString(c, "player"), DoubleArgumentType.getDouble(c, "amount")); return 1;
                    }))))
            )
        );
        StreamChatManager.autoConnectIfEnabled();
    }
}
