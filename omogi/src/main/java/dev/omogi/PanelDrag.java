package dev.omogi;

import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

/** Перетаскивание и ресайз панели опросом мыши в рендере. */
public final class PanelDrag {
    private static final int MOVE = 1;
    private static final int RESIZE = 2;

    private static final int LEFT = 1;
    private static final int RIGHT = 2;
    private static final int TOP = 4;
    private static final int BOTTOM = 8;

    private static final int CORNER = 8;
    private static final int EDGE = 6;

    private static int mode;
    private static int sides;
    private static boolean lastLeft;
    private static double grabX;
    private static double grabY;
    private static int right0;
    private static int bottom0;

    private PanelDrag() {}

    public static void poll(MinecraftClient client, boolean active) {
        Config cfg = Config.get();
        if (cfg == null) return;
        Config.Panel p = cfg.panel;

        boolean left = GLFW.glfwGetMouseButton(client.getWindow().getHandle(),
            GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        double mx = client.mouse.getX();
        double my = client.mouse.getY();

        if (left && !lastLeft) {
            if (active) start(p, mx, my);
        } else if (left) {
            if (mode != 0) apply(client, p, mx, my);
        } else if (lastLeft && mode != 0) {
            mode = 0;
            Config.save();
        }
        lastLeft = left;
    }

    private static void start(Config.Panel p, double mx, double my) {
        if (mx < p.x || my < p.y || mx >= p.x + p.width || my >= p.y + p.height) return;

        boolean nearLeft = mx <= p.x + CORNER;
        boolean nearRight = mx >= p.x + p.width - CORNER;
        boolean nearTop = my <= p.y + CORNER;
        boolean nearBottom = my >= p.y + p.height - CORNER;

        int s = 0;
        if (nearLeft && nearTop) s = LEFT | TOP;
        else if (nearRight && nearTop) s = RIGHT | TOP;
        else if (nearLeft && nearBottom) s = LEFT | BOTTOM;
        else if (nearRight && nearBottom) s = RIGHT | BOTTOM;
        else if (mx <= p.x + EDGE) s = LEFT;
        else if (mx >= p.x + p.width - EDGE) s = RIGHT;
        else if (my <= p.y + EDGE) s = TOP;
        else if (my >= p.y + p.height - EDGE) s = BOTTOM;

        if (s != 0) {
            mode = RESIZE;
            sides = s;
            right0 = p.x + p.width;
            bottom0 = p.y + p.height;
        } else {
            mode = MOVE;
            grabX = mx - p.x;
            grabY = my - p.y;
        }
    }

    private static void apply(MinecraftClient client, Config.Panel p, double mx, double my) {
        int sw = client.getWindow().getScaledWidth();
        int sh = client.getWindow().getScaledHeight();
        int ix = (int) Math.round(mx);
        int iy = (int) Math.round(my);

        if (mode == MOVE) {
            int nx = (int) Math.round(mx - grabX);
            int ny = (int) Math.round(my - grabY);
            p.x = clamp(nx, 0, sw - p.width);
            p.y = clamp(ny, 0, sh - p.height);
            return;
        }

        if ((sides & LEFT) != 0) {
            int nx = clamp(ix, 0, right0 - PanelRenderer.MIN_WIDTH);
            p.width = right0 - nx;
            p.x = nx;
        } else if ((sides & RIGHT) != 0) {
            p.width = clamp(ix - p.x, PanelRenderer.MIN_WIDTH, sw - p.x);
        }

        if ((sides & TOP) != 0) {
            int ny = clamp(iy, 0, bottom0 - PanelRenderer.MIN_HEIGHT);
            p.height = bottom0 - ny;
            p.y = ny;
        } else if ((sides & BOTTOM) != 0) {
            p.height = clamp(iy - p.y, PanelRenderer.MIN_HEIGHT, sh - p.y);
        }
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
