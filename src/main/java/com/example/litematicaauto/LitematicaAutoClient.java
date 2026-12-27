package com.example.litematicaauto;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class LitematicaAutoClient implements ClientModInitializer {
    public static boolean autoPlaceEnabled = false;
    public static boolean autoMineEnabled = false;
    public static int reach = 4;
    public static int placeDelayTicks = 2;

    private static KeyBinding togglePlaceKey;
    private static KeyBinding toggleMineKey;

    private int tickCounter = 0;

    @Override
    public void onInitializeClient() {
        togglePlaceKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.litematica_auto.toggle_place",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_P,
                "category.litematica_auto"
        ));

        toggleMineKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.litematica_auto.toggle_mine",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_M,
                "category.litematica_auto"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
    }

    private void onTick(MinecraftClient client) {
        if (client.player == null || client.world == null || client.interactionManager == null) return;

        while (togglePlaceKey.wasPressed()) {
            autoPlaceEnabled = !autoPlaceEnabled;
            client.player.sendMessage(
                    Text.literal("[LitematicaAuto] Auto Place: " + (autoPlaceEnabled ? "§aBẬT" : "§cTẮT")),
                    true
            );
        }

        while (toggleMineKey.wasPressed()) {
            autoMineEnabled = !autoMineEnabled;
            client.player.sendMessage(
                    Text.literal("[LitematicaAuto] Auto Mine: " + (autoMineEnabled ? "§aBẬT" : "§cTẮT")),
                    true
            );
        }

        tickCounter++;
        if (autoMineEnabled) {
            AutoMineHandler.tick(client, reach);
        }
        if (autoPlaceEnabled && tickCounter >= placeDelayTicks) {
            tickCounter = 0;
            AutoPlaceHandler.tick(client, reach);
        }
    }
}
