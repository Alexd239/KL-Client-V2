package com.klclient;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.RandomAccessFile;
import java.net.URI;
import java.net.UnixDomainSocketAddress;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class Online {
    private static AutoCloseable discord;
    private static HttpClient http;

    static void init() {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) translate(message.getString());
        });
        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, time) -> translate(message.getString()));
    }

    /** Usa un servidor compatible con LibreTranslate, configurado en klclient.json. */
    private static void translate(String text) {
        String url = Config.text("translator_url");
        if (!Modules.on("Chat Translator") || url.isEmpty()) return;
        JsonObject body = new JsonObject();
        body.addProperty("q", text);
        body.addProperty("source", "auto");
        body.addProperty("target", "es");
        body.addProperty("api_key", Config.text("translator_key"));
        try {
            if (http == null) http = HttpClient.newHttpClient();
            var request = HttpRequest.newBuilder(URI.create(url)).header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body.toString())).build();
            http.sendAsync(request, HttpResponse.BodyHandlers.ofString()).thenAccept(response -> {
                String out = JsonParser.parseString(response.body()).getAsJsonObject().get("translatedText").getAsString();
                Minecraft mc = Minecraft.getInstance();
                mc.execute(() -> {
                    if (mc.player != null && !out.equals(text))
                        mc.player.sendSystemMessage(Component.literal("[KL] " + out));
                });
            });
        } catch (Exception e) {
            System.err.println("[KL Client] Traductor: " + e);
        }
    }

    static void discordStart() {
        String id = Config.text("discord_app_id");
        if (id.isEmpty()) return;
        Thread thread = new Thread(() -> {
            try {
                String hello = "{\"v\":1,\"client_id\":\"" + id + "\"}";
                String activity = "{\"cmd\":\"SET_ACTIVITY\",\"nonce\":\"1\",\"args\":{\"pid\":"
                        + ProcessHandle.current().pid() + ",\"activity\":{\"details\":\"Jugando con KL Client\"}}}";
                if (System.getProperty("os.name").startsWith("Windows")) {
                    var pipe = new RandomAccessFile("\\\\.\\pipe\\discord-ipc-0", "rw");
                    discord = pipe;
                    pipe.write(frame(0, hello).array());
                    pipe.write(frame(1, activity).array());
                } else {
                    String dir = System.getenv().getOrDefault("XDG_RUNTIME_DIR",
                            System.getenv().getOrDefault("TMPDIR", "/tmp"));
                    var socket = SocketChannel.open(UnixDomainSocketAddress.of(dir + "/discord-ipc-0"));
                    discord = socket;
                    socket.write(frame(0, hello));
                    socket.write(frame(1, activity));
                }
            } catch (Exception e) {
                System.err.println("[KL Client] Discord no disponible: " + e);
            }
        });
        thread.setDaemon(true);
        thread.start();
    }

    private static ByteBuffer frame(int op, String json) {
        byte[] data = json.getBytes(StandardCharsets.UTF_8);
        return ByteBuffer.allocate(8 + data.length).order(ByteOrder.LITTLE_ENDIAN)
                .putInt(op).putInt(data.length).put(data).flip();
    }

    static void discordStop() {
        try {
            if (discord != null) discord.close();
        } catch (Exception ignored) {
        }
        discord = null;
    }
}
