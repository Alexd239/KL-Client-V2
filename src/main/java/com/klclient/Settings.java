package com.klclient;

import java.util.ArrayList;
import java.util.List;

public final class Settings {
    static final int[] COLORS = {0xFFFF6B6B, 0xFFFFB347, 0xFFFFD166, 0xFF7CFC9A, 0xFF6BE0FF, 0xFFD58CFF, 0xFFFFFFFF};
    record Setting(String owner, String label, int min, int max, int def) {
        int value() { return Math.clamp(Config.get("set." + owner + "." + label, def), min, max); }
        void set(int v) { Config.set("set." + owner + "." + label, Math.clamp(v, min, max)); }
    }
    private static final List<Setting> ALL = new ArrayList<>();

    static {
        add("Speed", "Velocidad %", 100, 180, 130);
        add("Auto Clicker", "CPS", 1, 20, 10);
        add("Aim Assist", "Rango", 2, 6, 4);
        add("Aim Assist", "FOV", 5, 90, 30);
        add("Aim Assist", "Suavidad %", 5, 100, 25);
        add("Hitboxes", "Expansion (cm)", 0, 50, 15);
        add("Auto Eat", "Hambre", 4, 18, 14);
        add("No Fall", "Altura", 2, 10, 3);
        add("Armor Warning", "Durabilidad %", 5, 50, 15);
        add("Freecam", "Velocidad", 1, 30, 6);
        add("X-Ray", "Radio", 8, 40, 24);
        String[] esp = {"ESP", "Mob ESP", "Entity ESP", "Dropped Item ESP", "Projectile ESP"};
        int[] colors = {0, 1, 6, 3, 5};
        for (int i = 0; i < esp.length; i++) {
            add(esp[i], "Distancia", 8, 256, 128);
            add(esp[i], "Color", 0, 6, colors[i]);
        }
        add("Chest ESP", "Distancia", 8, 64, 64);
        add("Chest ESP", "Color", 0, 6, 2);
        add("Chest ESP", "Lineas (0/1)", 0, 1, 1);
        add("Chest ESP", "Nombres (0/1)", 0, 1, 1);
        add("Storage ESP", "Color", 0, 6, 4);
        add("Interfaz", "Opacidad %", 20, 90, 54);
        add("Interfaz", "Avisos (0/1)", 0, 1, 1);
        add("Interfaz", "Aviso (s)", 1, 6, 2);
        add("Radar", "Radio", 25, 70, 40);
        add("Radar", "Alcance", 24, 128, 72);
        add("Radar", "Marcador", 1, 4, 1);
        add("Radar", "Color jugadores", 0, 6, 0);
        add("Radar", "Color stashes", 0, 6, 1);
    }

    private static void add(String owner, String label, int min, int max, int def) {
        ALL.add(new Setting(owner, label, min, max, def));
    }

    static List<Setting> of(String owner) {
        return ALL.stream().filter(s -> s.owner().equals(owner)).toList();
    }

    static int get(String owner, String label) {
        for (Setting s : of(owner)) if (s.label().equals(label)) return s.value();
        throw new IllegalArgumentException(owner + "." + label);
    }

    static int color(String owner, String label) { return COLORS[get(owner, label)]; }
}
