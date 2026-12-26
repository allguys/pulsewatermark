package pro.pulsevisuals.watermark;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import pro.pulsevisuals.watermark.config.ConfigManager;
import pro.pulsevisuals.watermark.render.WatermarkRenderer;

public final class PulseWatermarkClient implements ClientModInitializer {
    public static final String MOD_ID = "pulsewatermark";

    @Override
    public void onInitializeClient() {
        ConfigManager.load();

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of(MOD_ID, "general"));
        KeyBinding toggle = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.pulsewatermark.toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggle.wasPressed()) {
                ConfigManager.get().enabled = !ConfigManager.get().enabled;
                ConfigManager.save();
            }
        });

        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                Identifier.of(MOD_ID, "watermark"), WatermarkRenderer::renderHud);
    }
}
