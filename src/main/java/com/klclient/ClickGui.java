package com.klclient;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.platform.InputConstants;

public class ClickGui extends Screen {
    private static final int W = 100, HEAD = 16, ROW = 12;

    private static final class Win {
        final String name;
        final List<Modules.Mod> mods = new ArrayList<>();
        int x, y;
        boolean collapsed;
        Win(String name, int x, int y) {
            this.name = name;
            this.collapsed = Config.get("c." + name, 0) == 1;
            this.x = Config.get("x." + name, x);
            this.y = Config.get("y." + name, y);
            for (Modules.Mod m : Modules.ALL) if (m.category.equals(name)) mods.add(m);
        }
        int height() { return HEAD + (collapsed ? 0 : mods.size() * ROW) + 4; }
    }

    private final List<Win> windows = new ArrayList<>();
    private final long opened = System.currentTimeMillis();
    private Win dragging;
    private String query = "";
    private String selected;
    private Settings.Setting sliding;
    private static final int PW = 170;
    private int dx, dy;

    public ClickGui() {
        super(Component.literal("KL Client"));
        int[][] pos = {{8, 8}, {8, 112}, {320, 8}, {112, 8}, {112, 96}, {216, 8}, {216, 80}};
        for (int i = 0; i < pos.length; i++)
            windows.add(new Win(Modules.CATEGORIES[i], pos[i][0], pos[i][1]));
    }

    @Override
    protected void init() {
        var search = new EditBox(font, width - 116, height - 22, 108, 16, Component.literal("Buscar"));
        search.setValue(query);
        search.setResponder(s -> query = s.toLowerCase());
        addRenderableWidget(search);
    }

    private String[] buttons() {
        return new String[]{"Radar: " + (Systems.radar() ? "ON" : "OFF"), "Tema", "Perfil " + Config.profile, "Editar HUD"};
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        float t = Math.min(1f, (System.currentTimeMillis() - opened) / 200f);
        int slide = Math.round((1 - t) * (1 - t) * 14);
        for (Win w : windows) {
            int y = w.y + slide;
            Draw.glass(g, w.x, y, W, w.height());
            g.centeredText(font, w.name, w.x + W / 2, y + 5, Draw.TEXT);
            g.fillGradient(w.x + 8, y + HEAD - 1, w.x + W - 8, y + HEAD, Draw.ACCENT, Draw.ACCENT);
            int row = y + HEAD + 2;
            for (Modules.Mod m : w.collapsed ? List.<Modules.Mod>of() : w.mods) {
                if (mx >= w.x && mx < w.x + W && my >= row && my < row + ROW)
                    g.fill(w.x + 3, row, w.x + W - 3, row + ROW, 0x22FFFFFF);
                if (m.on) g.fill(w.x + 3, row + 2, w.x + 5, row + ROW - 2, Draw.ACCENT);
                if (!query.isEmpty() && (m.name + " " + m.category).toLowerCase().contains(query))
                    g.fill(w.x + 3, row, w.x + W - 3, row + ROW, 0x55FFD166);
                g.text(font, m.name, w.x + 8, row + 2, m.on ? Draw.ACCENT : m.ready ? Draw.TEXT : Draw.DIM, false);
                if (!Settings.of(m.name).isEmpty()) g.text(font, "+", w.x + W - 9, row + 2, Draw.DIM, false);
                row += ROW;
            }
        }
        if (selected != null) panel(g);
        String[] labels = buttons();
        for (int i = 0; i < labels.length; i++) {
            Draw.glass(g, 8 + i * 74, height - 22, 70, 16);
            g.centeredText(font, labels[i], 43 + i * 74, height - 18, Draw.TEXT);
        }
        super.extractRenderState(g, mx, my, delta);
    }

    private void panel(GuiGraphicsExtractor g) {
        var list = Settings.of(selected);
        int x = (width - PW) / 2, y = 30;
        Draw.glass(g, x, y, PW, 22 + list.size() * 22);
        Draw.rounded(g, x, y, PW, 22 + list.size() * 22, 0xB0101420);
        g.centeredText(font, selected, x + PW / 2, y + 6, Draw.ACCENT);
        int row = y + 20;
        for (var s : list) {
            boolean color = s.label().startsWith("Color");
            g.text(font, s.label() + (color ? "" : ": " + s.value()), x + 8, row, Draw.TEXT, false);
            if (color) g.fill(x + PW - 24, row, x + PW - 8, row + 8, Settings.COLORS[s.value()]);
            g.fill(x + 8, row + 12, x + PW - 8, row + 15, 0x50FFFFFF);
            g.fill(x + 8, row + 12, x + 8 + (PW - 16) * (s.value() - s.min()) / (s.max() - s.min()), row + 15, Draw.ACCENT);
            row += 22;
        }
    }

    private void slide(double mouseX) {
        double part = Math.clamp((mouseX - (width - PW) / 2 - 8) / (PW - 16), 0, 1);
        sliding.set(sliding.min() + (int) Math.round(part * (sliding.max() - sliding.min())));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        boolean right = e.button() == InputConstants.MOUSE_BUTTON_RIGHT;
        if (!right && e.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
        if (right && e.y() >= height - 22 && e.x() >= 82 && e.x() < 152) { selected = "Interfaz"; return true; }
        if (selected != null) {
            var list = Settings.of(selected);
            int x = (width - PW) / 2;
            if (e.x() >= x && e.x() < x + PW && e.y() >= 30 && e.y() < 52 + list.size() * 22) {
                int i = ((int) e.y() - 50) / 22;
                if (e.y() >= 50 && i < list.size()) { sliding = list.get(i); slide(e.x()); }
            } else selected = null;
            return true;
        }
        if (right && e.y() >= height - 22 && e.x() >= 8 && e.x() < 78) { selected = "Radar"; return true; }
        if (super.mouseClicked(e, doubleClick)) return true;
        if (e.y() >= height - 22 && e.x() >= 8 && e.x() < 304) {
            int button = ((int) e.x() - 8) / 74;
            if (button == 0) { Config.set("radar", Systems.radar() ? 0 : 1); Config.save(); }
            if (button == 1) Systems.nextTheme();
            if (button == 2) { removed(); Config.nextProfile(); windows.clear(); minecraft.gui.setScreen(new ClickGui()); }
            if (button == 3) minecraft.gui.setScreen(new Widgets());
            return true;
        }
        for (int i = windows.size() - 1; i >= 0; i--) {
            Win w = windows.get(i);
            if (e.x() < w.x || e.x() >= w.x + W || e.y() < w.y || e.y() >= w.y + w.height()) continue;
            windows.remove(i);
            windows.add(w);
            if (right && e.y() < w.y + HEAD) {
                w.collapsed = !w.collapsed;
                Config.set("c." + w.name, w.collapsed ? 1 : 0);
            } else if (e.y() < w.y + HEAD) {
                dragging = w;
                dx = (int) e.x() - w.x;
                dy = (int) e.y() - w.y;
            } else {
                int index = ((int) e.y() - w.y - HEAD - 2) / ROW;
                if (index >= 0 && index < w.mods.size()) {
                    var mod = w.mods.get(index);
                    if (!right) mod.toggle();
                    else if (!Settings.of(mod.name).isEmpty()) selected = mod.name;
                }
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double mx, double my) {
        if (sliding != null) { slide(e.x()); return true; }
        if (dragging == null) return false;
        dragging.x = Math.clamp((int) e.x() - dx, 0, Math.max(0, width - W));
        dragging.y = Math.clamp((int) e.y() - dy, 0, Math.max(0, height - HEAD));
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        dragging = null;
        if (sliding != null) Config.save();
        sliding = null;
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (KLClient.guiKey.matches(e)) { onClose(); return true; }
        return super.keyPressed(e);
    }

    @Override
    public void removed() {
        for (Win w : windows) { Config.set("x." + w.name, w.x); Config.set("y." + w.name, w.y); }
        Config.save();
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
