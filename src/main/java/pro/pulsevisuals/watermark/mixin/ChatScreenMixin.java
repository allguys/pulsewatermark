package pro.pulsevisuals.watermark.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.screen.ChatScreen;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pro.pulsevisuals.watermark.gui.WatermarkConfigScreen;
import pro.pulsevisuals.watermark.render.WatermarkRenderer;

@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin {
    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void pulsewatermark$onClick(Click click, boolean doubled, CallbackInfoReturnable<Boolean> cir) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.options.hudHidden || !WatermarkRenderer.isHovered(click.x(), click.y())) return;

        if (click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            WatermarkRenderer.startDrag(click.x(), click.y());
            cir.setReturnValue(true);
        } else if (click.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            client.setScreen(new WatermarkConfigScreen());
            cir.setReturnValue(true);
        }
    }
}
