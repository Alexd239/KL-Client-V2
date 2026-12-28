package com.klclient;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class Last {
    private static final List<BlockPos> ores = new ArrayList<>(), chosen = new ArrayList<>(), found = new ArrayList<>();
    private static Block espBlock, findBlock;
    private static int ticks;

    static void tick(Minecraft mc) {
        var player = mc.player;
        if (Modules.on("Weather")) {
            mc.level.setRainLevel(0);
            mc.level.setThunderLevel(0);
        }
        if (Modules.on("Camera Effects")) calmCamera(mc);
        if (Modules.on("Block ESP") && espBlock == null) espBlock = lookedAt(mc);
        if (Modules.on("Block Finder") && findBlock == null) findBlock = lookedAt(mc);
        if (ticks++ % 40 == 0) scan(mc);

        if (Modules.on("Hitboxes")) {
            for (var e : mc.level.entitiesForRendering()) {
                if (e == player || !(e instanceof LivingEntity)) continue;
                e.setBoundingBox(e.getDimensions(e.getPose()).makeBoundingBox(e.position()).inflate(Settings.get("Hitboxes", "Expansion (cm)") / 100.0, 0,
                        Settings.get("Hitboxes", "Expansion (cm)") / 100.0));
            }
        }

        try (var ignored = mc.collectPerTickGizmos()) {
            if (Modules.on("X-Ray")) for (BlockPos p : ores) box(new AABB(p), 0xFFFFE066);
            if (Modules.on("Block ESP")) for (BlockPos p : chosen) box(new AABB(p), 0xFF66FFCC);
            if (Modules.on("Block Finder") && !found.isEmpty()) {
                BlockPos near = found.get(0);
                for (BlockPos p : found) if (p.distSqr(player.blockPosition()) < near.distSqr(player.blockPosition())) near = p;
                box(new AABB(near), 0xFFFF66CC);
                Gizmos.line(player.getEyePosition().add(player.getViewVector(1f).scale(2)),
                        Vec3.atCenterOf(near), 0xFFFF66CC, 2f).setAlwaysOnTop();
            }
            entities(mc);
            if (Modules.on("Chunk Finder")) chunks(mc);
        }
    }

    private static void box(AABB area, int color) {
        Gizmos.cuboid(area, GizmoStyle.stroke(color, 2f)).setAlwaysOnTop();
    }

    private static void text(String s, Vec3 pos) {
        Gizmos.billboardText(s, pos, TextGizmo.Style.forColorAndCentered(0xFFFFFFFF)).setAlwaysOnTop();
    }

    private static void entities(Minecraft mc) {
        for (var e : mc.level.entitiesForRendering()) {
            if (e == mc.player) continue;
            if (Modules.on("Item ESP") && e instanceof ItemFrame frame && !frame.getItem().isEmpty()) {
                box(e.getBoundingBox(), 0xFF9AD0FF);
                text(frame.getItem().getHoverName().getString(), e.position().add(0, 0.6, 0));
            }
            if (Modules.on("Nametags") && e instanceof Player p)
                text(p.getName().getString() + " " + (int) p.getHealth() + " HP  " + (int) mc.player.distanceTo(p) + "m",
                        p.position().add(0, p.getBbHeight() + 0.8, 0));
            if (Modules.on("Skeleton ESP") && e instanceof Player p) skeleton(p);
        }
    }

    private static void skeleton(Player p) {
        double yaw = Math.toRadians(p.yBodyRot), h = p.getBbHeight();
        Vec3 base = p.position(), side = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
        Vec3 hip = base.add(0, h * 0.4, 0), neck = base.add(0, h * 0.78, 0);
        bone(hip, neck);
        bone(neck, base.add(0, h, 0));
        for (int s : new int[]{-1, 1}) {
            Vec3 shoulder = neck.add(side.scale(0.3 * s));
            bone(neck, shoulder);
            bone(shoulder, shoulder.add(0, -h * 0.36, 0));
            bone(hip, base.add(side.scale(0.15 * s)));
        }
    }

    private static void bone(Vec3 a, Vec3 b) {
        Gizmos.line(a, b, 0xFFFFFFFF, 2f).setAlwaysOnTop();
    }

    private static void chunks(Minecraft mc) {
        int cx = mc.player.getBlockX() >> 4, cz = mc.player.getBlockZ() >> 4;
        for (int x = cx - 5; x <= cx + 5; x++) {
            for (int z = cz - 5; z <= cz + 5; z++) {
                var chunk = mc.level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                long count = chunk.getBlockEntities().values().stream()
                        .filter(be -> be instanceof BaseContainerBlockEntity).count();
                if (count == 0) continue;
                double y = mc.player.getY();
                box(new AABB(x * 16, y - 1, z * 16, x * 16 + 16, y - 0.9, z * 16 + 16), 0xFFFF9F43);
                text(count + " contenedores", new Vec3(x * 16 + 8, y + 2, z * 16 + 8));
            }
        }
    }

    private static Block lookedAt(Minecraft mc) {
        if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK)
            return mc.level.getBlockState(hit.getBlockPos()).getBlock();
        return null;
    }

    private static void scan(Minecraft mc) {
        ores.clear();
        chosen.clear();
        found.clear();
        boolean xray = Modules.on("X-Ray"), esp = Modules.on("Block ESP"), find = Modules.on("Block Finder");
        if (!xray && !esp && !find) return;
        BlockPos center = mc.player.blockPosition();
        int r = Settings.get("X-Ray", "Radio");
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-r, -16, -r), center.offset(r, 16, r))) {
            var state = mc.level.getBlockState(p);
            if (state.isAir()) continue;
            Block b = state.getBlock();
            if (esp && b == espBlock && chosen.size() < 200) chosen.add(p.immutable());
            if (find && b == findBlock && found.size() < 200) found.add(p.immutable());
            if (xray && ores.size() < 300) {
                String id = BuiltInRegistries.BLOCK.getKey(b).getPath();
                if (id.endsWith("_ore") || id.equals("ancient_debris")) ores.add(p.immutable());
            }
        }
    }

    private static void calmCamera(Minecraft mc) {
        var o = mc.options;
        if (Config.get("cam.saved", 0) == 0) {
            Config.set("cam.saved", 1);
            Config.set("cam.tilt", (int) (o.damageTiltStrength().get() * 100));
            Config.set("cam.fx", (int) (o.screenEffectScale().get() * 100));
            Config.set("cam.dark", (int) (o.darknessEffectScale().get() * 100));
            Config.set("cam.bob", o.bobView().get() ? 1 : 0);
            Config.save();
        }
        o.damageTiltStrength().set(0.0);
        o.screenEffectScale().set(0.0);
        o.darknessEffectScale().set(0.0);
        o.bobView().set(false);
    }

    static void disabled(String name) {
        Minecraft mc = Minecraft.getInstance();
        if (name.equals("Block ESP")) espBlock = null;
        if (name.equals("Block Finder")) findBlock = null;
        ticks = 0;
        if (name.equals("Hitboxes") && mc.level != null)
            for (var e : mc.level.entitiesForRendering())
                e.setBoundingBox(e.getDimensions(e.getPose()).makeBoundingBox(e.position()));
        if (name.equals("Camera Effects") && Config.get("cam.saved", 0) == 1) {
            var o = mc.options;
            o.damageTiltStrength().set(Config.get("cam.tilt", 100) / 100.0);
            o.screenEffectScale().set(Config.get("cam.fx", 100) / 100.0);
            o.darknessEffectScale().set(Config.get("cam.dark", 100) / 100.0);
            o.bobView().set(Config.get("cam.bob", 1) == 1);
            Config.set("cam.saved", 0);
        }
    }
}
