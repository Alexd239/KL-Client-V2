package com.klclient;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;

public final class Modules {
    public static final class Mod {
        public final String name, category;
        public final boolean ready;
        public boolean on;
        Mod(String name, String category, boolean ready) {
            this.name = name; this.category = category; this.ready = ready;
        }
        public void toggle() {
            if (!ready) return;
            on = !on;
            if (!on && name.equals("Auto Walk")) Minecraft.getInstance().options.keyUp.setDown(false);
            if (!on) { Extra.disabled(name); More.disabled(name); Last.disabled(name); }
            if (name.equals("Freecam") && !on) Freecam.stop();
            if (name.equals("Discord RPC")) { if (on) Online.discordStart(); else Online.discordStop(); }
            Systems.notify(name + (on ? " activado" : " desactivado"));
            Config.save();
        }
    }

    private static final Set<String> READY = Set.of("Sprint", "Auto Walk", "Auto Respawn",
            "ArrayList", "FPS Counter", "Coordinates HUD", "Watermark",
            "Keystrokes", "CPS Counter", "CPS", "Combo Counter", "Target HUD", "Trigger Bot", "Toggle Sprint",
            "Fly", "No Fall", "Auto Tool", "Auto Eat", "Armor Warning", "Biome Display", "World Info", "Chat Cleaner",
            "ESP", "Mob ESP", "Entity ESP", "Dropped Item ESP", "Projectile ESP", "Tracers", "Chest ESP",
            "Storage ESP", "Fullbright", "Block Highlight", "Aim Assist", "Auto Clicker", "Speed", "Coordinates",
            "Auto GG", "Hitboxes", "Nametags", "Chunk Finder", "Item ESP", "X-Ray", "Freecam", "Weather",
            "Skeleton ESP", "Block ESP", "Camera Effects", "Block Finder", "Discord RPC", "Chat Translator");
    public static final String[] CATEGORIES = {"Combat", "Movement", "Render", "Player", "World", "Misc", "HUD"};
    public static final List<Mod> ALL = new ArrayList<>();

    static {
        add("Combat", "Aim Assist,Auto Clicker,Hitboxes,Trigger Bot,Target HUD,Combo Counter,CPS");
        add("Movement", "Sprint,Toggle Sprint,Speed,Fly,Auto Walk");
        add("Render", "Fullbright,ESP,Tracers,Nametags,Entity ESP,Chest ESP,Chunk Finder,Storage ESP,Item ESP,X-Ray,"
                + "Freecam,Weather,Skeleton ESP,Block ESP,Projectile ESP,Dropped Item ESP,Mob ESP,Block Highlight,Camera Effects");
        add("Player", "Auto Tool,Auto Eat,Auto Respawn,No Fall,Armor Warning");
        add("World", "Coordinates,Biome Display,World Info,Block Finder");
        add("Misc", "Discord RPC,Chat Translator,Auto GG,Chat Cleaner");
        add("HUD", "ArrayList,Keystrokes,FPS Counter,CPS Counter,Coordinates HUD,Watermark");
        if (ALL.size() != 50) throw new IllegalStateException("Se esperaban 50 modulos: " + ALL.size());
    }

    private static void add(String category, String names) {
        for (String n : names.split(",")) ALL.add(new Mod(n, category, READY.contains(n)));
    }

    public static boolean on(String name) {
        for (Mod m : ALL) if (m.name.equals(name)) return m.on;
        return false;
    }

    static void tick(Minecraft mc) {
        Systems.tick(mc);
        Extra.tick(mc);
        More.tick(mc);
        Last.tick(mc);
        Freecam.tick(mc);
        if (on("Sprint") && mc.player.input.hasForwardImpulse()) mc.player.setSprinting(true);
        if (on("Auto Walk") && mc.gui.screen() == null) mc.options.keyUp.setDown(true);
        if (on("Auto Respawn") && mc.player.isDeadOrDying()) mc.player.respawn();
    }
}
