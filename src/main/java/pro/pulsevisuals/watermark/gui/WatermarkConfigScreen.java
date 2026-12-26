package pro.pulsevisuals.watermark.gui;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import pro.pulsevisuals.watermark.config.ConfigManager;
import pro.pulsevisuals.watermark.config.WatermarkConfig;
import pro.pulsevisuals.watermark.render.Shapes;
import pro.pulsevisuals.watermark.render.WatermarkRenderer;

import java.util.Locale;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.IntConsumer;

public final class WatermarkConfigScreen extends Screen {
    private static final int PANEL_W = 260;
    private static final int PANEL_H = 200;
    private static final int[] ACCENTS = {0x2B8AE2, 0x9B59FF, 0xE5484D, 0x32CD32, 0xFFFFFF};
    private static final int[] BACKGROUNDS = {0x1E1E1E, 0x0B0B0F, 0x252A38, 0x3A3A3A, 0xEDEDED};

    private int left, top;

    public WatermarkConfigScreen() {
        super(Text.literal("Настройки вотермарки"));
    }

    @Override
    protected void init() {
        WatermarkConfig cfg = ConfigManager.get();
        left = (width - PANEL_W) / 2;
        top = (height - PANEL_H) / 2;
        int x = left + 10;
        int w = PANEL_W - 20;
        int half = (w - 4) / 2;

        TextFieldWidget subtitle = new TextFieldWidget(textRenderer, x + 56, top + 22, w - 56, 18, Text.literal("Подпись"));
        subtitle.setMaxLength(48);
        subtitle.setText(cfg.subtitle);
        subtitle.setChangedListener(value -> ConfigManager.get().subtitle = value);
        addDrawableChild(subtitle);

        addDrawableChild(new Slider(x, top + 44, w, (cfg.scale - 0.5) / 2.0,
                v -> String.format(Locale.ROOT, "Размер: %.2fx", 0.5 + v * 2.0),
                v -> ConfigManager.get().scale = (float) (0.5 + v * 2.0)));

        addDrawableChild(new Slider(x, top + 66, w, cfg.opacity,
                v -> "Непрозрачность фона: " + Math.round(v * 100) + "%",
                v -> ConfigManager.get().opacity = (float) v));

        addDrawableChild(ButtonWidget.builder(toggleText("FPS", cfg.showFps), button -> {
            ConfigManager.get().showFps = !ConfigManager.get().showFps;
            button.setMessage(toggleText("FPS", ConfigManager.get().showFps));
        }).dimensions(x, top + 88, half, 20).build());

        addDrawableChild(ButtonWidget.builder(toggleText("Пинг", cfg.showPing), button -> {
            ConfigManager.get().showPing = !ConfigManager.get().showPing;
            button.setMessage(toggleText("Пинг", ConfigManager.get().showPing));
        }).dimensions(x + half + 4, top + 88, half, 20).build());

        colorRow(top + 114, cfg.accentColor, ACCENTS, color -> ConfigManager.get().accentColor = color);
        colorRow(top + 138, cfg.backgroundColor, BACKGROUNDS, color -> ConfigManager.get().backgroundColor = color);

        addDrawableChild(ButtonWidget.builder(Text.literal("Сбросить по умолчанию"), button -> {
            ConfigManager.reset();
            ConfigManager.save();
            clearAndInit();
        }).dimensions(x, top + 170, half, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Сохранить и закрыть"), button -> close())
                .dimensions(x + half + 4, top + 170, half, 20).build());
    }

    private static Text toggleText(String name, boolean on) {
        return Text.literal(name + ": " + (on ? "Вкл" : "Выкл"));
    }

    private void colorRow(int y, int current, int[] presets, IntConsumer setter) {
        TextFieldWidget hex = new TextFieldWidget(textRenderer, left + 66, y, 62, 18, Text.literal("HEX"));
        hex.setMaxLength(7);
        hex.setTextPredicate(s -> s.matches("#?[0-9a-fA-F]{0,6}"));
        hex.setText(String.format("#%06X", current));
        hex.setChangedListener(s -> {
            String digits = s.startsWith("#") ? s.substring(1) : s;
            if (digits.length() == 6) setter.accept(Integer.parseInt(digits, 16));
        });
        addDrawableChild(hex);

        for (int i = 0; i < presets.length; i++) {
            int color = presets[i];
            Text swatch = Text.literal("■").styled(style -> style.withColor(color));
            addDrawableChild(ButtonWidget.builder(swatch, button -> hex.setText(String.format("#%06X", color)))
                    .dimensions(left + 132 + i * 24, y - 1, 22, 20).build());
        }
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // Без размытия: изменения вотермарки должны быть видны сразу.
        context.fill(0, 0, width, height, 0x60000000);
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(left, top);
        Shapes.roundedRect(context::fill, PANEL_W, PANEL_H, 8, 0xF0141418);
        context.getMatrices().popMatrix();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, top + 8, 0xFFFFFFFF);
        context.drawTextWithShadow(textRenderer, "Подпись", left + 10, top + 27, 0xFFAAAAAA);
        context.drawTextWithShadow(textRenderer, "Акцент", left + 10, top + 119, 0xFFAAAAAA);
        context.drawTextWithShadow(textRenderer, "Фон", left + 10, top + 143, 0xFFAAAAAA);
        if (ConfigManager.get().enabled) WatermarkRenderer.render(context);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        // Вотермарка рисуется поверх окна, поэтому получает клик первой.
        if (click.button() == 0 && WatermarkRenderer.isHovered(click.x(), click.y())) {
            WatermarkRenderer.startDrag(click.x(), click.y());
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        WatermarkRenderer.drag(click.x(), click.y());
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (WatermarkRenderer.endDrag()) return true;
        return super.mouseReleased(click);
    }

    @Override
    public void removed() {
        WatermarkRenderer.endDrag();
        ConfigManager.get().sanitize();
        ConfigManager.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private static final class Slider extends SliderWidget {
        private final DoubleFunction<String> label;
        private final DoubleConsumer setter;

        Slider(int x, int y, int width, double value, DoubleFunction<String> label, DoubleConsumer setter) {
            super(x, y, width, 20, Text.empty(), value);
            this.label = label;
            this.setter = setter;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Text.literal(label.apply(value)));
        }

        @Override
        protected void applyValue() {
            setter.accept(value);
        }
    }
}
