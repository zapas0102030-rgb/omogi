package dev.omogi;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OmogiClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("omogi");

    @Override
    public void onInitializeClient() {
        Config.load();

        KeyBinding settingsKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.omogi.settings", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "key.categories.omogi"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (settingsKey.wasPressed()) {
                client.setScreen(new OmogiSettingsScreen(client.currentScreen));
            }
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ChatPanels.reset());
        HudRenderCallback.EVENT.register(OmogiClient::onHudRender);
    }

    private static void onHudRender(DrawContext ctx, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return;
        if (client.options.hudHidden) return;
        if (!ChatPanels.enabled()) return;

        boolean settingsOpen = client.currentScreen instanceof OmogiSettingsScreen;
        boolean layoutOpen = client.currentScreen instanceof OmogiLayoutEditScreen;
        boolean frame = settingsOpen || client.currentScreen instanceof ChatScreen;

        PanelDrag.poll(client, frame);

        // при открытых экранах Omogi панель рисует сам экран (поверх затемнения)
        if (!settingsOpen && !layoutOpen) {
            PanelRenderer.draw(ctx, client, Config.get().panel, frame);
        }
    }
}
