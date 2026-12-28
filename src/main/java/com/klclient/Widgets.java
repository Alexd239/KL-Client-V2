package com.klclient;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.platform.InputConstants;

/** Editor de HUD: arrastrar para mover, clic derecho para ocultar o mostrar. */
public class Widgets extends Screen {
    private static final String[] IDS = {"info", "list", "keys", "radar", "coords", "target", "notes"};
    private static final String[] NAMES = {"Info", "ArrayList", "Teclas", "Radar", "Coordenadas", "Objetivo", "Avisos"};
    private String dragging;
    private double lastX, lastY;

    public Widgets() { super(Component.literal("KL Widget Editor")); }

    static void push(GuiGraphicsExtractor g, String id) {
        boolean hidden = Config.get("hud." + id + ".hide", 0) == 1;
        g.pose().pushMatrix();
        g.pose().translate(hidden ? 100000f : Config.get("hud." + id + ".x", 0), Config.get("hud." + id + ".y", 0));
    }

    static void pop(GuiGraphicsExtractor g) { g.pose().popMatrix(); }

    private int[] box(int i) {
        int[][] base = {{6, 6}, {width - 96, 100}, {6, height - 90}, {width - 88, 8}, {width / 2 - 45, 6},
                {width / 2 + 14, height / 2 + 10}, {width - 110, height - 60}};
        return new int[]{base[i][0] + Config.get("hud." + IDS[i] + ".x", 0),
                base[i][1] + Config.get("hud." + IDS[i] + ".y", 0), 80, 20};
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        for (int i = 0; i < IDS.length; i++) {
            int[] b = box(i);
            boolean hidden = Config.get("hud." + IDS[i] + ".hide", 0) == 1;
            Draw.glass(g, b[0], b[1], b[2], b[3]);
            g.centeredText(font, NAMES[i], b[0] + 40, b[1] + 6, hidden ? Draw.DIM : Draw.ACCENT);
        }
        Draw.glass(g, width / 2 - 40, height - 24, 80, 16);
        g.centeredText(font, "Restaurar", width / 2, height - 20, Draw.TEXT);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        if (e.y() >= height - 24 && Math.abs(e.x() - width / 2.0) <= 40) {
            for (String id : IDS) {
                Config.set("hud." + id + ".x", 0);
                Config.set("hud." + id + ".y", 0);
                Config.set("hud." + id + ".hide", 0);
            }
            return true;
        }
        for (int i = IDS.length - 1; i >= 0; i--) {
            int[] b = box(i);
            if (e.x() < b[0] || e.x() >= b[0] + b[2] || e.y() < b[1] || e.y() >= b[1] + b[3]) continue;
            if (e.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
                String key = "hud." + IDS[i] + ".hide";
                Config.set(key, 1 - Config.get(key, 0));
            } else {
                dragging = IDS[i];
                lastX = e.x();
                lastY = e.y();
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (dragging == null) return false;
        int mx = (int) (e.x() - lastX), my = (int) (e.y() - lastY);
        Config.set("hud." + dragging + ".x", Config.get("hud." + dragging + ".x", 0) + mx);
        Config.set("hud." + dragging + ".y", Config.get("hud." + dragging + ".y", 0) + my);
        lastX += mx;
        lastY += my;
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        dragging = null;
        return true;
    }

    @Override
    public void removed() { Config.save(); }

    @Override
    public boolean isPauseScreen() { return false; }
}
