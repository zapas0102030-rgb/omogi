package dev.omogi;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;

public final class ChatPanels {
    static final class Entry {
        final Text text;
        final String plain;
        final long time;
        List<OrderedText> wrapped;
        int wrappedWidth = -1;

        Entry(Text text, String plain) {
            this.text = text;
            this.plain = plain;
            this.time = Util.getMeasuringTimeMs();
        }

        List<OrderedText> wrapped(TextRenderer renderer, int width) {
            if (wrappedWidth != width) {
                wrapped = renderer.wrapLines(text, width);
                wrappedWidth = width;
            }
            return wrapped;
        }
    }

    private static final int MAX_HISTORY = 1000;
    private static final List<Entry> history = new ArrayList<>();

    private ChatPanels() {}

    public static boolean enabled() {
        Config cfg = Config.get();
        if (cfg == null) return false;
        ServerInfo s = MinecraftClient.getInstance().getCurrentServerEntry();
        return s != null && s.address != null
            && s.address.toLowerCase().contains(cfg.serverHost.toLowerCase());
    }

    public static void reset() { history.clear(); }

    public static List<Entry> entries() { return history; }

    /** @return true if the message should stay in the vanilla chat */
    public static boolean onIncoming(Text text) {
        if (!enabled()) return true;

        String plain = text.getString();
        if (Config.get().debug) {
            OmogiClient.LOGGER.info("[omogi] raw: {}", escape(plain));
        }

        Config.Category category = match(plain);
        if (category == null || !category.panel) return true;

        history.add(new Entry(text, plain));
        if (history.size() > MAX_HISTORY) history.remove(0);
        return false;
    }

    private static Config.Category match(String plain) {
        for (Config.Category c : Config.get().categories) {
            if (c.compiled != null && c.compiled.matcher(plain).find()) return c;
        }
        return null;
    }

    private static String escape(String s) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c < 128) sb.append(c); else sb.append(String.format("\\u%04x", (int) c));
        }
        return sb.toString();
    }
}
