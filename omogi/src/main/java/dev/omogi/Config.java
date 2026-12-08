package dev.omogi;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public final class Config {
    public String serverHost = "holyworld";
    public boolean debug = true;
    public Panel panel = new Panel();
    public List<Category> categories = defaultCategories();
    /** Размер текста панели, проценты (50..200). -1 = взять из ванильного chat scale. */
    public int textScale = -1;
    /** Прозрачность фона строк, проценты (0..100, 100 = полностью прозрачно). -1 = из ванильной опции. */
    public int bgTransparency = -1;
    /** Непрозрачность всей панели, проценты (10..100). */
    public int panelOpacity = 100;
    /** Плавно скрывать старые сообщения через 10 секунд, когда чат закрыт. */
    public boolean fadeOld = false;

    public static class Panel {
        public int x = 6;
        public int y = 6;
        public int width = 280;
        public int height = 220;
    }

    public static class Category {
        public String id = "";
        public String name = "";
        public String pattern = "";
        public boolean panel = false;
        public transient Pattern compiled;
    }

    private static Config instance;

    public static Config get() { return instance; }

    private static Gson gson() {
        return new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    }

    public static Panel defaultPanel() {
        return new Panel();
    }

    public static List<Category> defaultCategories() {
        List<Category> list = new ArrayList<>();
        list.add(category("local", "Локальный", "^(\\[ALL\\]\\s*)?[Lʟ]\\s*[|¦│]", false));
        list.add(category("global", "Глобальный", "^[Gɢ]\\s*[|¦│]", false));
        list.add(category("sc", "SC", "^SC\\s*[|¦│]", true));
        list.add(category("tihiy", "Тихий", "^\\[Тихий\\]", true));
        return list;
    }

    private static Category category(String id, String name, String pattern, boolean panel) {
        Category c = new Category();
        c.id = id;
        c.name = name;
        c.pattern = pattern;
        c.panel = panel;
        return c;
    }

    public static void load() {
        Path path = path();
        try {
            if (Files.exists(path)) {
                try (Reader r = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                    instance = gson().fromJson(r, Config.class);
                }
                if (instance == null) instance = new Config();
            } else {
                instance = new Config();
                save();
            }
        } catch (Exception e) {
            OmogiClient.LOGGER.error("[omogi] config load error, using defaults", e);
            instance = new Config();
        }

        if (instance.serverHost == null) instance.serverHost = "holyworld";
        if (instance.panel == null) instance.panel = new Panel();
        if (instance.categories == null) instance.categories = defaultCategories();

        Panel p = instance.panel;
        p.width = Math.max(PanelRenderer.MIN_WIDTH, p.width);
        p.height = Math.max(PanelRenderer.MIN_HEIGHT, p.height);
        p.x = Math.max(0, p.x);
        p.y = Math.max(0, p.y);

        if (instance.textScale < 0) instance.textScale = defaultTextScale();
        instance.textScale = clamp(instance.textScale, 50, 200);
        if (instance.bgTransparency < 0) instance.bgTransparency = defaultBgTransparency();
        instance.bgTransparency = clamp(instance.bgTransparency, 0, 100);
        instance.panelOpacity = clamp(instance.panelOpacity, 10, 100);

        for (Category c : instance.categories) compile(c);
    }

    private static int defaultTextScale() {
        try {
            double v = MinecraftClient.getInstance().options.getChatScale().getValue() * 100.0;
            return clamp((int) Math.round(v), 50, 200);
        } catch (Throwable t) {
            return 100;
        }
    }

    private static int defaultBgTransparency() {
        try {
            double opacity = MinecraftClient.getInstance().options.getTextBackgroundOpacity().getValue();
            return clamp((int) Math.round((1.0 - opacity) * 100.0), 0, 100);
        } catch (Throwable t) {
            return 50;
        }
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    private static void compile(Category c) {
        c.compiled = null;
        if (c.pattern == null || c.pattern.isEmpty()) return;
        try {
            c.compiled = Pattern.compile(c.pattern);
        } catch (Exception e) {
            OmogiClient.LOGGER.error("[omogi] bad regex for '{}': {}", c.name, c.pattern);
        }
    }

    public static void save() {
        if (instance == null) return;
        try {
            Files.writeString(path(), gson().toJson(instance), StandardCharsets.UTF_8);
        } catch (Exception e) {
            OmogiClient.LOGGER.error("[omogi] config save error", e);
        }
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("omogi.json");
    }
}
