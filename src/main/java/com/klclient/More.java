package com.klclient;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class More {
    private static int ticks;
    private static long lastGg;

    static void init() {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            Minecraft mc = Minecraft.getInstance();
            if (overlay || !Modules.on("Auto GG") || mc.player == null) return;
            String text = message.getString().toLowerCase();
            long now = System.currentTimeMillis();
            if (now - lastGg > 30000 && (text.contains("winner") || text.contains("game over")
                    || text.contains("victory") || text.contains("ganador"))) {
                lastGg = now;
                mc.player.connection.sendChat("gg");
            }
        });
    }

    static void tick(Minecraft mc) {
        var player = mc.player;
        boolean attacking = mc.gui.screen() == null && mc.options.keyAttack.isDown();
        ticks++;

        if (Modules.on("Fullbright"))
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 420, 0, false, false, false));

        if (Modules.on("Speed") && player.onGround() && player.input.hasForwardImpulse()) {
            Vec3 v = player.getDeltaMovement();
            player.setDeltaMovement(v.x * Settings.get("Speed", "Velocidad %") / 100.0, v.y,
                    v.z * Settings.get("Speed", "Velocidad %") / 100.0);
        }

        if (Modules.on("Auto Clicker") && attacking && ticks % Math.max(1, 20 / Settings.get("Auto Clicker", "CPS")) == 0
                && mc.crosshairPickEntity instanceof LivingEntity target && target.isAlive()) {
            mc.gameMode.attack(player, target);
            player.swing(InteractionHand.MAIN_HAND);
        }

        if (Modules.on("Aim Assist") && attacking) aim(mc);

        try (var ignored = mc.collectPerTickGizmos()) {
            entities(mc);
            if (Modules.on("Chest ESP") || Modules.on("Storage ESP")) containers(mc);
            if (Modules.on("Block Highlight") && mc.hitResult instanceof BlockHitResult hit
                    && hit.getType() == HitResult.Type.BLOCK)
                box(new AABB(hit.getBlockPos()), 0xFF8FD3FF);
        }
    }

    private static void box(AABB area, int color) {
        Gizmos.cuboid(area, GizmoStyle.stroke(color, 2f)).setAlwaysOnTop();
    }

    private static void line(Minecraft mc, Vec3 to, int color) {
        Vec3 from = mc.player.getEyePosition().add(mc.player.getViewVector(1f).scale(2));
        Gizmos.line(from, to, color, 1.5f).setAlwaysOnTop();
    }

    private static void entities(Minecraft mc) {
        for (var e : mc.level.entitiesForRendering()) {
            if (e == mc.player) continue;
            String module;
            int color;
            if (e instanceof Player) { module = "ESP"; color = 0xFFFF6B6B; }
            else if (e instanceof Mob) { module = "Mob ESP"; color = 0xFFFFB347; }
            else if (e instanceof ItemEntity) { module = "Dropped Item ESP"; color = 0xFF7CFC9A; }
            else if (e instanceof Projectile) { module = "Projectile ESP"; color = 0xFFD58CFF; }
            else { module = "Entity ESP"; color = 0xFFFFFFFF; }
            color = Settings.color(module, "Color");
            if (Modules.on(module) && mc.player.distanceTo(e) <= Settings.get(module, "Distancia"))
                box(e.getBoundingBox(), color);
            if (e instanceof Player && Modules.on("Tracers")) line(mc, e.getBoundingBox().getCenter(), color);
        }
    }

    private static void containers(Minecraft mc) {
        int cx = mc.player.getBlockX() >> 4, cz = mc.player.getBlockZ() >> 4;
        for (int x = cx - 4; x <= cx + 4; x++) {
            for (int z = cz - 4; z <= cz + 4; z++) {
                var chunk = mc.level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof ChestBlockEntity) {
                        if (!Modules.on("Chest ESP")) continue;
                        Vec3 at = Vec3.atCenterOf(be.getBlockPos());
                        double far = mc.player.position().distanceTo(at);
                        if (far > Settings.get("Chest ESP", "Distancia")) continue;
                        int c = Settings.color("Chest ESP", "Color");
                        box(new AABB(be.getBlockPos()), c);
                        if (Settings.get("Chest ESP", "Lineas (0/1)") == 1) line(mc, at, c);
                        if (Settings.get("Chest ESP", "Nombres (0/1)") == 1)
                            Gizmos.billboardText("Cofre " + (int) far + "m", at.add(0, 1, 0),
                                    TextGizmo.Style.forColorAndCentered(c)).setAlwaysOnTop();
                    } else if (Modules.on("Storage ESP") && (be instanceof BarrelBlockEntity
                            || be instanceof ShulkerBoxBlockEntity || be instanceof EnderChestBlockEntity
                            || be instanceof HopperBlockEntity || be instanceof AbstractFurnaceBlockEntity)) {
                        box(new AABB(be.getBlockPos()), Settings.color("Storage ESP", "Color"));
                    }
                }
            }
        }
    }

    private static void aim(Minecraft mc) {
        var player = mc.player;
        float best = Settings.get("Aim Assist", "FOV"), move = 0;
        for (var e : mc.level.entitiesForRendering()) {
            if (e == player || !(e instanceof LivingEntity t) || !t.isAlive() || player.distanceTo(t) > Settings.get("Aim Assist", "Rango")) continue;
            Vec3 d = t.getEyePosition().subtract(player.getEyePosition());
            float yaw = (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90;
            float diff = ((yaw - player.getYRot()) % 360 + 540) % 360 - 180;
            if (Math.abs(diff) < best) { best = Math.abs(diff); move = diff * Settings.get("Aim Assist", "Suavidad %") / 100f; }
        }
        player.setYRot(player.getYRot() + move);
    }

    static void hud(GuiGraphicsExtractor g, Minecraft mc) {
        if (!Modules.on("Coordinates")) return;
        boolean nether = mc.level.dimension() == Level.NETHER;
        double f = nether ? 8 : 0.125;
        String s = (nether ? "Overworld " : "Nether ") + (int) Math.floor(mc.player.getX() * f)
                + " " + (int) Math.floor(mc.player.getZ() * f);
        int x = g.guiWidth() / 2 - mc.font.width(s) / 2 - 5;
        Widgets.push(g, "coords");
        Draw.glass(g, x, 6, mc.font.width(s) + 10, 14);
        g.text(mc.font, s, x + 5, 9, Draw.TEXT, true);
        Widgets.pop(g);
    }

    static void disabled(String name) {
        Minecraft mc = Minecraft.getInstance();
        if (name.equals("Fullbright") && mc.player != null) mc.player.removeEffect(MobEffects.NIGHT_VISION);
    }
}
