package com.klclient;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import com.mojang.blaze3d.platform.InputConstants;

/** Keybinds, notificaciones, temas y KL Radar. */
public final class Systems {
    private static final Map<KeyMapping, Modules.Mod> KEYS = new LinkedHashMap<>();
    private static final int[] THEMES = {0xFF8FD3FF, 0xFFC7A6FF, 0xFF8CF2B4, 0xFFFF9EBB, 0xFFFFFFFF};
    private record Note(String text, long time) {}
    private static final List<Note> NOTES = new ArrayList<>();
    private static final List<int[]> STASHES = new ArrayList<>();
    private static int ticks;

    static void init(KeyMapping.Category category) {
        for (Modules.Mod m : Modules.ALL) {
            var key = new KeyMapping("key.klclient.mod." + m.name.toLowerCase().replace(' ', '_').replace('-', '_'),
                    InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), category);
            KEYS.put(KeyMappingHelper.registerKeyMapping(key), m);
        }
        applyTheme();
    }

    static void applyTheme() {
        Draw.ACCENT = THEMES[Math.floorMod(Config.get("theme", 0), THEMES.length)];
    }

    static void nextTheme() {
        int next = Math.floorMod(Config.get("theme", 0) + 1, THEMES.length);
        Config.set("theme", next);
        Draw.ACCENT = THEMES[next];
        Config.save();
    }

    static void notify(String text) {
        if (Settings.get("Interfaz", "Avisos (0/1)") == 0) return;
        NOTES.add(new Note(text, System.currentTimeMillis()));
        if (NOTES.size() > 4) NOTES.remove(0);
    }

    static boolean radar() { return Config.get("radar", 1) == 1; }

    static void tick(Minecraft mc) {
        KEYS.forEach((key, mod) -> {
            while (key.consumeClick()) mod.toggle();
        });
        if (!radar() || ticks++ % 20 != 0) return;
        STASHES.clear();
        int cx = mc.player.getBlockX() >> 4, cz = mc.player.getBlockZ() >> 4;
        for (int x = cx - 4; x <= cx + 4; x++) {
            for (int z = cz - 4; z <= cz + 4; z++) {
                var chunk = mc.level.getChunkSource().getChunkNow(x, z);
                if (chunk != null && chunk.getBlockEntities().values().stream()
                        .anyMatch(be -> be instanceof BaseContainerBlockEntity))
                    STASHES.add(new int[]{x * 16 + 8, z * 16 + 8});
            }
        }
    }

    static void draw(GuiGraphicsExtractor g, Minecraft mc) {
        long now = System.currentTimeMillis();
        NOTES.removeIf(n -> now - n.time() > Settings.get("Interfaz", "Aviso (s)") * 1000L);
        int y = g.guiHeight() - 60;
        Widgets.push(g, "notes");
        for (Note n : NOTES) {
            int w = mc.font.width(n.text()) + 12;
            Draw.glass(g, g.guiWidth() - w - 6, y, w, 16);
            g.text(mc.font, n.text(), g.guiWidth() - w, y + 4, Draw.TEXT, true);
            y -= 19;
        }
        Widgets.pop(g);
        if (!radar()) return;
        Widgets.push(g, "radar");
        int r = Settings.get("Radar", "Radio"), x = g.guiWidth() - r - 8, cy = r + 8;
        for (int dy = -r; dy <= r; dy++) {
            int half = (int) Math.sqrt(r * r - dy * dy);
            g.fill(x - half, cy + dy, x + half, cy + dy + 1, 0x90151A26);
            g.fill(x - half - 1, cy + dy, x - half, cy + dy + 1, 0x80FFFFFF);
            g.fill(x + half, cy + dy, x + half + 1, cy + dy + 1, 0x80FFFFFF);
        }
        dot(g, mc, x, cy, mc.player.getX(), mc.player.getZ(), Draw.TEXT);
        for (int[] s : STASHES) dot(g, mc, x, cy, s[0], s[1], Settings.color("Radar", "Color stashes"));
        for (var p : mc.level.players())
            if (p != mc.player) dot(g, mc, x, cy, p.getX(), p.getZ(), Settings.color("Radar", "Color jugadores"));
        Widgets.pop(g);
    }

    /** El radar gira con la vista: arriba es hacia donde miras. Alcance: 72 bloques. */
    private static void dot(GuiGraphicsExtractor g, Minecraft mc, int x, int y, double wx, double wz, int color) {
        double dx = wx - mc.player.getX(), dz = wz - mc.player.getZ();
        double yaw = Math.toRadians(mc.player.getYRot());
        double right = -dx * Math.cos(yaw) - dz * Math.sin(yaw);
        double front = -dx * Math.sin(yaw) + dz * Math.cos(yaw);
        int range = Settings.get("Radar", "Alcance"), size = Settings.get("Radar", "Marcador");
        if (Math.hypot(right, front) > range) return;
        double scale = (Settings.get("Radar", "Radio") - 4.0) / range;
        int px = x + (int) (right * scale), py = y - (int) (front * scale);
        g.fill(px - size, py - size, px + size + 1, py + size + 1, color);
    }
}
