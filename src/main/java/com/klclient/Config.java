package com.klclient;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

public final class Config {
    private static Path FILE = FabricLoader.getInstance().getConfigDir().resolve("klclient.json");
    private static JsonObject data = new JsonObject();

    static void load() {
        try {
            if (Files.exists(FILE)) data = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
            for (Modules.Mod m : Modules.ALL) m.on = m.ready && !m.name.equals("Freecam") && get("mod." + m.name, 0) == 1;
            if (Modules.on("Discord RPC")) Online.discordStart();
        } catch (Exception e) {
            System.err.println("[KL Client] Config ilegible: " + e);
        }
    }

    static int get(String key, int fallback) {
        return data.has(key) ? data.get(key).getAsInt() : fallback;
    }

    static String text(String key) {
        return data.has(key) ? data.get(key).getAsString() : "";
    }

    static void set(String key, int value) { data.addProperty(key, value); }

    private static boolean switching;
    static int profile = 1;

    static void nextProfile() {
        save();
        switching = true;
        for (Modules.Mod m : Modules.ALL) if (m.on) m.toggle();
        profile = profile % 3 + 1;
        FILE = FILE.resolveSibling(profile == 1 ? "klclient.json" : "klclient-" + profile + ".json");
        data = new JsonObject();
        try {
            if (Files.exists(FILE)) data = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
        } catch (Exception e) {
            System.err.println("[KL Client] Perfil ilegible: " + e);
        }
        for (Modules.Mod m : Modules.ALL)
            if (get("mod." + m.name, 0) == 1 && !m.name.equals("Freecam")) m.toggle();
        switching = false;
        Systems.applyTheme();
        Systems.notify("Perfil " + profile);
    }

    static void save() {
        if (switching) return;
        for (Modules.Mod m : Modules.ALL) set("mod." + m.name, m.on ? 1 : 0);
        try {
            Files.writeString(FILE, data.toString());
        } catch (Exception e) {
            System.err.println("[KL Client] No se pudo guardar: " + e);
        }
    }
}
