package com.klclient;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public class KLClient implements ClientModInitializer {
    public static KeyMapping guiKey;

    @Override
    public void onInitializeClient() {
        var category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("klclient", "main"));
        guiKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.klclient.gui", InputConstants.Type.KEYBOARD, InputConstants.KEY_TAB, category));
        Config.load();
        Extra.init();
        More.init();
        Online.init();
        Systems.init(category);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (guiKey.consumeClick()) {
                if (mc.gui.screen() == null) mc.gui.setScreen(new ClickGui());
            }
            if (mc.player != null) Modules.tick(mc);
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("klclient", "hud"),
                (g, delta) -> Hud.draw(g));
    }
}
