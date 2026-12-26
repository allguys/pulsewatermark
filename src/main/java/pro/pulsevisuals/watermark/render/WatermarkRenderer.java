package pro.pulsevisuals.watermark.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.joml.Matrix3x2fStack;
import org.lwjgl.glfw.GLFW;
import pro.pulsevisuals.watermark.config.ConfigManager;
import pro.pulsevisuals.watermark.config.WatermarkConfig;
import pro.pulsevisuals.watermark.gui.WatermarkConfigScreen;

public final class WatermarkRenderer {
    public static final int HEIGHT = 28;
    private static final int TEXT_X = 36;
    private static final int PADDING_RIGHT = 10;
    private static final int STATS_GAP = 14;
    private static final int RADIUS = 7;

    private static final StyleSpriteSource TITLE_FONT = font("title");
    private static final StyleSpriteSource SUBTITLE_FONT = font("subtitle");
    private static final StyleSpriteSource STATS_FONT = font("stats");

    private static boolean dragging;
    private static double grabX, grabY;

    private WatermarkRenderer() {}

    private static StyleSpriteSource font(String name) {
        return new StyleSpriteSource.Font(Identifier.of("pulsewatermark", name));
    }

    private static Text styled(String value, StyleSpriteSource font) {
        return Text.literal(value).styled(style -> style.withFont(font));
    }

    // ---------- Геометрия и хитбокс ----------

    public static int width() {
        WatermarkConfig cfg = ConfigManager.get();
        TextRenderer tr = MinecraftClient.getInstance().textRenderer;
        int textWidth = Math.max(tr.getWidth(styled("Pulse Visuals", TITLE_FONT)),
                tr.getWidth(styled(cfg.subtitle, SUBTITLE_FONT)));
        int statsWidth = 0;
        if (cfg.showPing) statsWidth = tr.getWidth(styled(pingText(), STATS_FONT));
        if (cfg.showFps) {
            // Резерв под 4 цифры, чтобы плашка не «дёргалась» при смене FPS.
            statsWidth = Math.max(statsWidth, tr.getWidth(styled("0000 fps", STATS_FONT)));
            statsWidth = Math.max(statsWidth, tr.getWidth(styled(fpsText(), STATS_FONT)));
        }
        return TEXT_X + textWidth + (statsWidth > 0 ? STATS_GAP + statsWidth : 0) + PADDING_RIGHT;
    }

    private static double clampAxis(double value, double screen, double size) {
        return Math.max(0, Math.min(value, Math.max(0, screen - size)));
    }

    private static double displayX() {
        var window = MinecraftClient.getInstance().getWindow();
        return clampAxis(ConfigManager.get().x, window.getScaledWidth(), width() * ConfigManager.get().scale);
    }

    private static double displayY() {
        var window = MinecraftClient.getInstance().getWindow();
        return clampAxis(ConfigManager.get().y, window.getScaledHeight(), HEIGHT * ConfigManager.get().scale);
    }

    public static boolean isHovered(double mouseX, double mouseY) {
        WatermarkConfig cfg = ConfigManager.get();
        if (!cfg.enabled) return false;
        double x = displayX(), y = displayY();
        return mouseX >= x && mouseX < x + width() * cfg.scale
                && mouseY >= y && mouseY < y + HEIGHT * cfg.scale;
    }

    // ---------- Перетаскивание ----------

    public static void startDrag(double mouseX, double mouseY) {
        dragging = true;
        grabX = mouseX - displayX();
        grabY = mouseY - displayY();
    }

    public static void drag(double mouseX, double mouseY) {
        if (!dragging) return;
        var window = MinecraftClient.getInstance().getWindow();
        WatermarkConfig cfg = ConfigManager.get();
        cfg.x = clampAxis(mouseX - grabX, window.getScaledWidth(), width() * cfg.scale);
        cfg.y = clampAxis(mouseY - grabY, window.getScaledHeight(), HEIGHT * cfg.scale);
    }

    public static boolean endDrag() {
        if (!dragging) return false;
        dragging = false;
        ConfigManager.save();
        return true;
    }

    // ---------- Отрисовка ----------

    public static void renderHud(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        // В окне настроек вотермарку рисует сам экран (поверх фона).
        if (client.currentScreen instanceof WatermarkConfigScreen) return;

        if (dragging) {
            boolean held = GLFW.glfwGetMouseButton(client.getWindow().getHandle(),
                    GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
            if (held && client.currentScreen instanceof ChatScreen) {
                drag(client.mouse.getScaledX(client.getWindow()), client.mouse.getScaledY(client.getWindow()));
            } else {
                endDrag();
            }
        }

        if (ConfigManager.get().enabled && !client.options.hudHidden) render(context);
    }

    public static void render(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        TextRenderer tr = client.textRenderer;
        WatermarkConfig cfg = ConfigManager.get();

        int guiScale = (int) client.getWindow().getScaleFactor();
        double res = guiScale * cfg.scale; // физических пикселей в одной единице плашки
        int width = width();

        // Привязка к сетке физических пикселей убирает «мыло».
        float x = (float) (Math.round(displayX() * guiScale) / (double) guiScale);
        float y = (float) (Math.round(displayY() * guiScale) / (double) guiScale);

        Matrix3x2fStack matrices = context.getMatrices();
        matrices.pushMatrix();
        matrices.translate(x, y);
        matrices.scale(cfg.scale, cfg.scale);

        // Фон
        int background = Math.round(cfg.opacity * 255) << 24 | cfg.backgroundColor;
        matrices.pushMatrix();
        matrices.scale((float) (1 / res), (float) (1 / res));
        Shapes.roundedRect(context::fill, (int) Math.round(width * res), (int) Math.round(HEIGHT * res),
                (int) Math.round(RADIUS * res), background);
        matrices.popMatrix();

        // Иконка
        matrices.pushMatrix();
        matrices.translate(8, 5);
        matrices.scale((float) (1 / res), (float) (1 / res));
        Shapes.pin(context::fill, res, cfg.accentColor);
        matrices.popMatrix();

        // Текст; на светлом фоне переключаемся на тёмный
        int bg = cfg.backgroundColor;
        boolean light = ((bg >> 16 & 255) * 299 + (bg >> 8 & 255) * 587 + (bg & 255) * 114) / 1000 > 150
                && cfg.opacity > 0.4f;
        context.drawText(tr, styled("Pulse Visuals", TITLE_FONT), TEXT_X, 6, light ? 0xFF161616 : 0xFFFFFFFF, false);
        context.drawText(tr, styled(cfg.subtitle, SUBTITLE_FONT), TEXT_X, 15, light ? 0xFF555555 : 0xFFAAAAAA, false);

        // Статистика по правому краю
        int right = width - PADDING_RIGHT;
        boolean both = cfg.showPing && cfg.showFps;
        if (cfg.showPing) {
            Text ping = styled(pingText(), STATS_FONT);
            context.drawText(tr, ping, right - tr.getWidth(ping), both ? 7 : 10, 0xFF32CD32, false);
        }
        if (cfg.showFps) {
            Text fps = styled(fpsText(), STATS_FONT);
            context.drawText(tr, fps, right - tr.getWidth(fps), both ? 15 : 10, 0xFF000000 | cfg.accentColor, false);
        }

        matrices.popMatrix();
    }

    private static String fpsText() {
        return MinecraftClient.getInstance().getCurrentFps() + " fps";
    }

    private static String pingText() {
        MinecraftClient client = MinecraftClient.getInstance();
        int latency = 0;
        if (client.player != null && client.getNetworkHandler() != null) {
            PlayerListEntry entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
            if (entry != null) latency = Math.max(0, entry.getLatency());
        }
        return latency + " ms";
    }
}
