package dev.omogi;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Режим редактирования расположения панели чата. */
public class OmogiLayoutEditScreen extends Screen {
    private static final int HANDLE = 8;
    private static final int MAGNET = 6;

    private static final int LEFT = 1;
    private static final int RIGHT = 2;
    private static final int TOP = 4;
    private static final int BOTTOM = 8;

    private static final int NONE = 0;
    private static final int MOVE = 1;
    private static final int RESIZE = 2;

    private final Screen parent;
    private final int savedX;
    private final int savedY;
    private final int savedW;
    private final int savedH;

    private int mode = NONE;
    private int sides;
    private double grabX;
    private double grabY;
    private int right0;
    private int bottom0;

    public OmogiLayoutEditScreen(Screen parent) {
        super(Text.literal("Omogi: расположение панели"));
        this.parent = parent;
        Config.Panel p = Config.get().panel;
        this.savedX = p.x;
        this.savedY = p.y;
        this.savedW = p.width;
        this.savedH = p.height;
    }

    @Override
    protected void init() {
        int total = 100 + 8 + 100 + 8 + 90;
        int x = width / 2 - total / 2;
        int y = height - 28;

        addDrawableChild(ButtonWidget.builder(Text.literal("Готово"), b -> {
            Config.save();
            client.setScreen(parent);
        }).dimensions(x, y, 100, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Сбросить"), b -> {
            Config.get().panel = Config.defaultPanel();
        }).dimensions(x + 108, y, 100, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Отмена"), b -> cancel())
            .dimensions(x + 216, y, 90, 20).build());
    }

    @Override
    public void renderBackground(DrawContext context) {
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x60000000);

        Config.Panel p = Config.get().panel;
        PanelRenderer.drawEdit(context, client, p);

        drawHandles(context, p, hitHandle(p, mouseX, mouseY));

        String info = "x:" + p.x + " y:" + p.y + "  " + p.width + "x" + p.height;
        int tw = textRenderer.getWidth(info);
        int lx = Math.max(2, Math.min(width - tw - 6, p.x));
        int ly = p.y + p.height + 4;
        if (ly + 12 > height - 32) ly = p.y - 14;
        if (ly < 2) ly = p.y + 2;
        context.fill(lx - 2, ly - 2, lx + tw + 2, ly + 10, 0xA0000000);
        context.drawTextWithShadow(textRenderer, Text.literal(info), lx, ly, 0xE6E6E6);

        super.render(context, mouseX, mouseY, delta);

        context.drawCenteredTextWithShadow(textRenderer,
            Text.literal("Тяни панель или её края и углы. Esc: отмена"), width / 2, 12, 0xE0E0E0);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) return false;

        Config.Panel p = Config.get().panel;

        int s = hitHandle(p, mouseX, mouseY);
        if (s != 0) {
            mode = RESIZE;
            sides = s;
            right0 = p.x + p.width;
            bottom0 = p.y + p.height;
            return true;
        }

        if (mouseX >= p.x && mouseY >= p.y && mouseX < p.x + p.width && mouseY < p.y + p.height) {
            mode = MOVE;
            grabX = mouseX - p.x;
            grabY = mouseY - p.y;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (mode != NONE) {
            applyDrag(mouseX, mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (mode != NONE) {
            mode = NONE;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void close() {
        cancel();
    }

    private void cancel() {
        Config.Panel p = Config.get().panel;
        p.x = savedX;
        p.y = savedY;
        p.width = savedW;
        p.height = savedH;
        client.setScreen(parent);
    }

    private void applyDrag(double mouseX, double mouseY) {
        Config.Panel p = Config.get().panel;
        int sw = width;
        int sh = height;
        boolean snap = !hasShiftDown();

        if (mode == MOVE) {
            int nx = clamp((int) Math.round(mouseX - grabX), 0, sw - p.width);
            int ny = clamp((int) Math.round(mouseY - grabY), 0, sh - p.height);
            if (snap) {
                if (nx <= MAGNET) nx = 0;
                else if (sw - (nx + p.width) <= MAGNET) nx = sw - p.width;
                if (ny <= MAGNET) ny = 0;
                else if (sh - (ny + p.height) <= MAGNET) ny = sh - p.height;
            }
            p.x = nx;
            p.y = ny;
            return;
        }

        int ix = (int) Math.round(mouseX);
        int iy = (int) Math.round(mouseY);

        if ((sides & LEFT) != 0) {
            int nx = clamp(ix, 0, right0 - PanelRenderer.MIN_WIDTH);
            if (snap && nx <= MAGNET) nx = 0;
            p.width = right0 - nx;
            p.x = nx;
        } else if ((sides & RIGHT) != 0) {
            int w = clamp(ix - p.x, PanelRenderer.MIN_WIDTH, sw - p.x);
            if (snap && sw - (p.x + w) <= MAGNET) w = sw - p.x;
            p.width = w;
        }

        if ((sides & TOP) != 0) {
            int ny = clamp(iy, 0, bottom0 - PanelRenderer.MIN_HEIGHT);
            if (snap && ny <= MAGNET) ny = 0;
            p.height = bottom0 - ny;
            p.y = ny;
        } else if ((sides & BOTTOM) != 0) {
            int h = clamp(iy - p.y, PanelRenderer.MIN_HEIGHT, sh - p.y);
            if (snap && sh - (p.y + h) <= MAGNET) h = sh - p.y;
            p.height = h;
        }
    }

    private void drawHandles(DrawContext ctx, Config.Panel p, int hover) {
        for (int[] h : handles(p)) {
            boolean hot = h[2] == hover || (mode == RESIZE && h[2] == sides);
            int color = hot ? 0xFFD8A72A : 0xFFE8E8E8;
            int x = h[0] - HANDLE / 2;
            int y = h[1] - HANDLE / 2;
            ctx.fill(x, y, x + HANDLE, y + HANDLE, color);
        }
    }

    private static int hitHandle(Config.Panel p, double mx, double my) {
        for (int[] h : handles(p)) {
            if (Math.abs(mx - h[0]) <= HANDLE / 2.0 && Math.abs(my - h[1]) <= HANDLE / 2.0) {
                return h[2];
            }
        }
        return 0;
    }

    private static int[][] handles(Config.Panel p) {
        int cx = p.x + p.width / 2;
        int cy = p.y + p.height / 2;
        int r = p.x + p.width;
        int b = p.y + p.height;
        return new int[][] {
            {p.x, p.y, LEFT | TOP},
            {r, p.y, RIGHT | TOP},
            {p.x, b, LEFT | BOTTOM},
            {r, b, RIGHT | BOTTOM},
            {cx, p.y, TOP},
            {cx, b, BOTTOM},
            {p.x, cy, LEFT},
            {r, cy, RIGHT}
        };
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
