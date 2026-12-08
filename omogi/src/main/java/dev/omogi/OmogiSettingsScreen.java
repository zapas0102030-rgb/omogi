package dev.omogi;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;
import java.util.function.IntConsumer;

public class OmogiSettingsScreen extends Screen {
    private static final int CARD_W = 380;
    private static final int ROW_H = 26;

    private final Screen parent;

    public OmogiSettingsScreen(Screen parent) {
        super(Text.literal("Omogi: настройки чата"));
        this.parent = parent;
    }

    private int cardH() {
        return Config.get().categories.size() * ROW_H + 202;
    }

    private int cardX() {
        return (width - CARD_W) / 2;
    }

    private int cardY() {
        return (height - cardH()) / 2;
    }

    @Override
    protected void init() {
        Config cfg = Config.get();
        int cx = cardX();
        int cy = cardY();

        List<Config.Category> cats = cfg.categories;
        for (int i = 0; i < cats.size(); i++) {
            Config.Category c = cats.get(i);
            int y = cy + 36 + i * ROW_H;
            addDrawableChild(ButtonWidget.builder(toggleText(c), btn -> {
                c.panel = !c.panel;
                btn.setMessage(toggleText(c));
                Config.save();
            }).dimensions(cx + CARD_W - 16 - 168, y, 168, 20).build());
        }

        int layoutY = cy + 36 + cats.size() * ROW_H + 6;
        addDrawableChild(ButtonWidget.builder(Text.literal("Настроить расположение панели"),
            b -> client.setScreen(new OmogiLayoutEditScreen(this)))
            .dimensions(cx + 16, layoutY, CARD_W - 32, 20).build());

        int sy = layoutY + 26;
        addDrawableChild(new OmogiSlider(cx + 16, sy, CARD_W - 32, 20,
            "Размер текста панели", 50, 200, 5, cfg.textScale,
            v -> cfg.textScale = v));
        sy += 24;
        addDrawableChild(new OmogiSlider(cx + 16, sy, CARD_W - 32, 20,
            "Прозрачность фона", 0, 100, 5, cfg.bgTransparency,
            v -> cfg.bgTransparency = v));
        sy += 24;
        addDrawableChild(new OmogiSlider(cx + 16, sy, CARD_W - 32, 20,
            "Непрозрачность панели", 10, 100, 5, cfg.panelOpacity,
            v -> cfg.panelOpacity = v));

        int fadeY = sy + 26;
        addDrawableChild(ButtonWidget.builder(fadeText(cfg.fadeOld), btn -> {
            cfg.fadeOld = !cfg.fadeOld;
            btn.setMessage(fadeText(cfg.fadeOld));
            Config.save();
        }).dimensions(cx + 16, fadeY, CARD_W - 32, 20).build());

        int by = fadeY + 28;
        addDrawableChild(ButtonWidget.builder(Text.literal("Сбросить расположение панели"), b -> {
            Config.get().panel = Config.defaultPanel();
            Config.save();
        }).dimensions(cx + 16, by, 200, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Готово"), b -> close())
            .dimensions(cx + CARD_W - 16 - 100, by, 100, 20).build());
    }

    @Override
    public void renderBackground(DrawContext context) {
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0xA0000000);

        PanelDrag.poll(client, true);
        PanelRenderer.draw(context, client, Config.get().panel, true);

        int cx = cardX();
        int cy = cardY();
        int ch = cardH();
        context.fill(cx, cy, cx + CARD_W, cy + ch, 0xE0181818);

        int border = 0x60FFFFFF;
        context.fill(cx, cy, cx + CARD_W, cy + 1, border);
        context.fill(cx, cy + ch - 1, cx + CARD_W, cy + ch, border);
        context.fill(cx, cy, cx + 1, cy + ch, border);
        context.fill(cx + CARD_W - 1, cy, cx + CARD_W, cy + ch, border);

        super.render(context, mouseX, mouseY, delta);

        context.drawCenteredTextWithShadow(textRenderer, Text.literal("Omogi: настройки чата"),
            width / 2, cy + 12, 0xFFFFFF);

        List<Config.Category> cats = Config.get().categories;
        for (int i = 0; i < cats.size(); i++) {
            context.drawTextWithShadow(textRenderer, Text.literal(cats.get(i).name),
                cx + 16, cy + 36 + i * ROW_H + 6, 0xE0E0E0);
        }
    }

    @Override
    public void close() {
        Config.save();
        client.setScreen(parent);
    }

    private static Text toggleText(Config.Category c) {
        return c.panel
            ? Text.literal("В панели модерации").formatted(Formatting.GREEN)
            : Text.literal("В обычном чате").formatted(Formatting.GRAY);
    }

    private static Text fadeText(boolean on) {
        return on
            ? Text.literal("Плавное скрытие старых сообщений: Вкл").formatted(Formatting.GREEN)
            : Text.literal("Плавное скрытие старых сообщений: Выкл").formatted(Formatting.GRAY);
    }

    private static final class OmogiSlider extends SliderWidget {
        private final String label;
        private final int min;
        private final int max;
        private final int step;
        private final IntConsumer onChange;

        OmogiSlider(int x, int y, int width, int height, String label,
                    int min, int max, int step, int initial, IntConsumer onChange) {
            super(x, y, width, height, Text.empty(), fraction(initial, min, max));
            this.label = label;
            this.min = min;
            this.max = max;
            this.step = step;
            this.onChange = onChange;
            updateMessage();
        }

        private static double fraction(int v, int min, int max) {
            if (max == min) return 0;
            return (double) (v - min) / (max - min);
        }

        private int percent() {
            int raw = min + (int) Math.round(this.value * (max - min));
            int stepped = min + Math.round((raw - min) / (float) step) * step;
            return Math.max(min, Math.min(max, stepped));
        }

        @Override
        protected void applyValue() {
            onChange.accept(percent());
        }

        @Override
        protected void updateMessage() {
            setMessage(Text.literal(label + ": " + percent() + "%"));
        }
    }
}
