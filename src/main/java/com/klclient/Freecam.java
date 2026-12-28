package com.klclient;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;

/** Camara libre: el jugador no recibe movimiento mientras la camara es otra entidad. */
public final class Freecam {
    private static ArmorStand camera;
    private static float yaw, pitch;

    static void tick(Minecraft mc) {
        if (!Modules.on("Freecam")) return;
        if (camera == null || camera.level() != mc.level) {
            var p = mc.player;
            camera = new ArmorStand(mc.level, p.getX(), p.getY(), p.getZ());
            camera.setInvisible(true);
            yaw = p.getYRot();
            pitch = p.getXRot();
            mc.setCameraEntity(camera);
        }
        camera.setOldPosAndRot();
        if (mc.gui.screen() != null) return;
        var o = mc.options;
        double rad = Math.toRadians(mc.player.getYRot());
        Vec3 forward = new Vec3(-Math.sin(rad), 0, Math.cos(rad));
        Vec3 right = new Vec3(-forward.z, 0, forward.x);
        Vec3 move = Vec3.ZERO;
        if (o.keyUp.isDown()) move = move.add(forward);
        if (o.keyDown.isDown()) move = move.subtract(forward);
        if (o.keyRight.isDown()) move = move.add(right);
        if (o.keyLeft.isDown()) move = move.subtract(right);
        if (o.keyJump.isDown()) move = move.add(0, 1, 0);
        if (o.keyShift.isDown()) move = move.add(0, -1, 0);
        camera.setPos(camera.position().add(move.scale(Settings.get("Freecam", "Velocidad") / 10.0)));
    }

    /** Cada fotograma: la camara sigue el raton. */
    static void look(Minecraft mc) {
        if (camera == null) return;
        camera.setYRot(mc.player.getYRot());
        camera.setXRot(mc.player.getXRot());
        camera.yRotO = camera.getYRot();
        camera.xRotO = camera.getXRot();
        camera.yHeadRot = camera.yHeadRotO = camera.getYRot();
    }

    static void stop() {
        Minecraft mc = Minecraft.getInstance();
        if (camera != null && mc.player != null) {
            mc.setCameraEntity(mc.player);
            mc.player.setYRot(yaw);
            mc.player.setXRot(pitch);
        }
        camera = null;
    }
}
