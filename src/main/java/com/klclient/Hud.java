package com.klclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class Hud {
    static void draw(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gui.screen() instanceof ClickGui) return;
        ExtraHud.draw(g, mc);
        More.hud(g, mc);
        Systems.draw(g, mc);
        Freecam.look(mc);
        Widgets.push(g, "info");
        int y = 6;
        if (Modules.on("Watermark")) y = chip(g, mc, "KL Client 0.7", 6, y, Draw.ACCENT);
        if (Modules.on("FPS Counter")) y = chip(g, mc, "FPS " + mc.getFps(), 6, y, Draw.TEXT);
        if (Modules.on("Coordinates HUD"))
            chip(g, mc, "XYZ " + mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ(),
                    6, y, Draw.TEXT);
        Widgets.pop(g);
        Widgets.push(g, "list");
        if (Modules.on("ArrayList")) {
            int row = Systems.radar() ? Settings.get("Radar", "Radio") * 2 + 16 : 6;
            for (Modules.Mod m : Modules.ALL) {
                if (!m.on) continue;
                row = chip(g, mc, m.name, g.guiWidth() - mc.font.width(m.name) - 16, row, Draw.ACCENT);
            }
        }
        Widgets.pop(g);
    }

    private static int chip(GuiGraphicsExtractor g, Minecraft mc, String s, int x, int y, int color) {
        Draw.glass(g, x, y, mc.font.width(s) + 10, 14);
        g.text(mc.font, s, x + 5, y + 3, color, true);
        return y + 16;
    }
}
