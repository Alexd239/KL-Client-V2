package com.klclient;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class Draw {
    static int ACCENT = 0xFF8FD3FF;
    static final int TEXT = 0xFFF5F7FA, DIM = 0xFF8C93A3;

    /** Panel de cristal: sombra, fondo translucido, brillo superior y borde fino. */
    static void glass(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        rounded(g, x + 2, y + 3, w, h, 0x40000000);
        rounded(g, x, y, w, h, (Settings.get("Interfaz", "Opacidad %") * 255 / 100) << 24 | 0x151A26);
        g.fillGradient(x + 1, y + 1, x + w - 1, y + Math.min(h - 1, 24), 0x30FFFFFF, 0x00FFFFFF);
        g.fill(x + 4, y, x + w - 4, y + 1, 0x70FFFFFF);
        g.fill(x + 4, y + h - 1, x + w - 4, y + h, 0x28FFFFFF);
        g.fill(x, y + 4, x + 1, y + h - 4, 0x40FFFFFF);
        g.fill(x + w - 1, y + 4, x + w, y + h - 4, 0x40FFFFFF);
    }

    static void rounded(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x + 4, y, x + w - 4, y + 1, color);
        g.fill(x + 2, y + 1, x + w - 2, y + 2, color);
        g.fill(x + 1, y + 2, x + w - 1, y + 4, color);
        g.fill(x, y + 4, x + w, y + h - 4, color);
        g.fill(x + 1, y + h - 4, x + w - 1, y + h - 2, color);
        g.fill(x + 2, y + h - 2, x + w - 2, y + h - 1, color);
        g.fill(x + 4, y + h - 1, x + w - 4, y + h, color);
    }
}
