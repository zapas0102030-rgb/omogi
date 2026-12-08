package dev.omogi;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public final class PanelRenderer {
    public static final int MIN_WIDTH = 80;
    public static final int MIN_HEIGHT = 40;

    private static final long FADE_MS = 10_000L;

    private static List<ChatPanels.Entry> placeholder;

    private PanelRenderer() {}

    public static void draw(DrawContext ctx, MinecraftClient client, Config.Panel p, boolean frame) {
        drawPanel(ctx, client, p, frame, false, 0);
    }

    /** Режим редактирования: яркая рамка и заглушка, если сообщений нет. */
    public static void drawEdit(DrawContext ctx, MinecraftClient client, Config.Panel p) {
        drawPanel(ctx, client, p, true, true, 0xFFD8A72A);
    }

    private static void drawPanel(DrawContext ctx, MinecraftClient client, Config.Panel p,
                                  boolean frame, boolean placeholderIfEmpty, int accent) {
        Config cfg = Config.get();
        double scale = clamp(cfg == null ? 1.0 : cfg.textScale / 100.0, 0.5, 2.0);
        float panelAlpha = (float) clamp((cfg == null ? 100 : cfg.panelOpacity) / 100.0, 0.1, 1.0);
        float bgAlpha = (float) clamp((100 - (cfg == null ? 50 : cfg.bgTransparency)) / 100.0, 0.0, 1.0) * panelAlpha;

        List<ChatPanels.Entry> list = ChatPanels.entries();
        if (!frame) {
            if (cfg != null && cfg.fadeOld) {
                long now = Util.getMeasuringTimeMs();
                List<ChatPanels.Entry> fresh = new ArrayList<>();
                for (ChatPanels.Entry e : list) {
                    if (now - e.time <= FADE_MS) fresh.add(e);
                }
                list = fresh;
            }
            if (list.isEmpty()) return;
        }

        boolean bright = accent != 0;
        int x = p.x;
        int y = p.y;
        int w = p.width;
        int h = p.height;

        if (frame) drawChrome(ctx, p, panelAlpha, bright, accent);

        int innerWidth = w - 8;
        if (innerWidth < 20) return;

        int textTop = y + 2;
        int bottom = y + h - 2;
        double spacing = client.options.getChatLineSpacing().getValue();
        int baseLine = (int) (9.0 * (spacing + 1.0));
        float lineH = (float) (baseLine * scale);
        int maxLines = (int) ((bottom - textTop) / lineH);
        if (maxLines <= 0) return;

        List<ChatPanels.Entry> content = list;
        if (content.isEmpty()) {
            if (placeholderIfEmpty) {
                content = placeholderEntries();
            } else if (frame) {
                int alpha = (int) (0x90 * panelAlpha) & 0xFF;
                ctx.drawTextWithShadow(client.textRenderer,
                    Text.literal("Пусто — сообщения появятся в игре"),
                    x + 4, textTop, (alpha << 24) | 0x909090);
                return;
            } else {
                return;
            }
        }

        int wrapWidth = Math.max(10, (int) Math.floor(innerWidth / scale));

        Deque<List<OrderedText>> chunks = new ArrayDeque<>();
        int linesUsed = 0;
        for (int i = content.size() - 1; i >= 0 && linesUsed < maxLines; i--) {
            List<OrderedText> lines = content.get(i).wrapped(client.textRenderer, wrapWidth);
            if (lines.isEmpty()) continue;
            if (linesUsed + lines.size() > maxLines) {
                if (linesUsed == 0) {
                    chunks.addFirst(lines.subList(lines.size() - maxLines, lines.size()));
                    linesUsed = maxLines;
                }
                break;
            }
            chunks.addFirst(lines);
            linesUsed += lines.size();
        }

        int textAlpha = (int) (panelAlpha * 255) & 0xFF;
        int textColor = (textAlpha << 24) | 0xFFFFFF;
        int bgAlphaInt = (int) (bgAlpha * 255) & 0xFF;
        int bgColor = bgAlphaInt << 24;

        float ly = bottom - linesUsed * lineH;
        for (List<OrderedText> chunk : chunks) {
            for (OrderedText line : chunk) {
                int top = Math.round(ly);
                int bot = Math.max(top + 1, Math.round(ly + lineH));
                if (bgAlphaInt > 0) {
                    ctx.fill(x + 1, top, x + w - 1, bot, bgColor);
                }
                ctx.getMatrices().push();
                ctx.getMatrices().translate((float) (x + 4), ly, 0f);
                ctx.getMatrices().scale((float) scale, (float) scale, 1f);
                ctx.drawTextWithShadow(client.textRenderer, line, 0, 0, textColor);
                ctx.getMatrices().pop();
                ly += lineH;
            }
        }
    }

    private static void drawChrome(DrawContext ctx, Config.Panel p,
                                   float panelAlpha, boolean bright, int accent) {
        int x = p.x;
        int y = p.y;
        int w = p.width;
        int h = p.height;

        int border = mulAlpha(bright ? accent : 0x55FFFFFF, panelAlpha);
        ctx.fill(x, y, x + w, y + 1, border);
        ctx.fill(x, y + h - 1, x + w, y + h, border);
        ctx.fill(x, y, x + 1, y + h, border);
        ctx.fill(x + w - 1, y, x + w, y + h, border);
    }

    private static int mulAlpha(int color, float factor) {
        int a = (int) (((color >>> 24) & 0xFF) * factor) & 0xFF;
        return (a << 24) | (color & 0xFFFFFF);
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }

    private static List<ChatPanels.Entry> placeholderEntries() {
        if (placeholder == null) {
            placeholder = new ArrayList<>();
            placeholder.add(entry("[Тихий] Администратор Console кикнул игрока Steve"));
            placeholder.add(entry("[Тихий] Модератор Moderator забанил игрока Alex на 7 дней"));
            placeholder.add(entry("SC ¦ G ¦ lite-1 ¦ Проверка связи"));
            placeholder.add(entry("SC ¦ L ¦ Console ¦ Всем привет"));
        }
        return placeholder;
    }

    private static ChatPanels.Entry entry(String line) {
        return new ChatPanels.Entry(Text.literal(line), line);
    }
}
