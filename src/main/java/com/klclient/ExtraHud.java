package com.klclient;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

public final class ExtraHud {
    static void draw(GuiGraphicsExtractor g, Minecraft mc) {
        Extra.pollClicks(mc);
        int y = 60;
        if (Modules.on("CPS Counter")) y = line(g, mc, "Clics " + Extra.clickCps() + " CPS", y, Draw.TEXT);
        if (Modules.on("CPS")) y = line(g, mc, "Golpes " + Extra.hitCps() + " CPS", y, Draw.TEXT);
        if (Modules.on("Combo Counter")) y = line(g, mc, "Combo " + Extra.combo, y, Draw.ACCENT);
        if (Modules.on("Biome Display"))
            y = line(g, mc, "Bioma " + mc.level.getBiome(mc.player.blockPosition()).getRegisteredName()
                    .replace("minecraft:", ""), y, Draw.TEXT);
        if (Modules.on("World Info"))
            y = line(g, mc, "Dia " + mc.level.getGameTime() / 24000 + " | " + mc.level.getDifficulty().name(), y, Draw.TEXT);
        if (Modules.on("Armor Warning")) {
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                    EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                var item = mc.player.getItemBySlot(slot);
                if (item.isDamageableItem() && item.getMaxDamage() - item.getDamageValue() < item.getMaxDamage() * Settings.get("Armor Warning", "Durabilidad %") / 100)
                    y = line(g, mc, "Armadura gastada: " + item.getHoverName().getString(), y, 0xFFFF7A7A);
            }
        }
        if (Modules.on("Target HUD") && mc.crosshairPickEntity instanceof LivingEntity t) {
            Widgets.push(g, "target");
            int x = g.guiWidth() / 2 + 14, ty = g.guiHeight() / 2 + 10;
            Draw.glass(g, x, ty, 110, 30);
            g.text(mc.font, t.getName().getString(), x + 6, ty + 5, Draw.TEXT, true);
            g.fill(x + 6, ty + 19, x + 104, ty + 23, 0x50FFFFFF);
            int bar = (int) (98 * Math.clamp(t.getHealth() / t.getMaxHealth(), 0f, 1f));
            g.fill(x + 6, ty + 19, x + 6 + bar, ty + 23, Draw.ACCENT);
            Widgets.pop(g);
        }
        if (Modules.on("Keystrokes")) {
            Widgets.push(g, "keys");
            var o = mc.options;
            int x = 6, k = g.guiHeight() - 90;
            key(g, mc, o.keyUp, "W", x + 22, k, 20);
            key(g, mc, o.keyLeft, "A", x, k + 22, 20);
            key(g, mc, o.keyDown, "S", x + 22, k + 22, 20);
            key(g, mc, o.keyRight, "D", x + 44, k + 22, 20);
            key(g, mc, o.keyAttack, "LMB", x, k + 44, 31);
            key(g, mc, o.keyUse, "RMB", x + 33, k + 44, 31);
            key(g, mc, o.keyJump, "---", x, k + 66, 64);
            Widgets.pop(g);
        }
    }

    private static void key(GuiGraphicsExtractor g, Minecraft mc, KeyMapping key, String label, int x, int y, int w) {
        Draw.glass(g, x, y, w, 20);
        if (key.isDown()) Draw.rounded(g, x, y, w, 20, 0x668FD3FF);
        g.centeredText(mc.font, label, x + w / 2, y + 6, Draw.TEXT);
    }

    private static int line(GuiGraphicsExtractor g, Minecraft mc, String s, int y, int color) {
        Widgets.push(g, "info");
        Draw.glass(g, 6, y, mc.font.width(s) + 10, 14);
        g.text(mc.font, s, 11, y + 3, color, true);
        Widgets.pop(g);
        return y + 16;
    }
}
