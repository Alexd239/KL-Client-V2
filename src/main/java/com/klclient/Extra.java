package com.klclient;

import java.util.ArrayDeque;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public final class Extra {
    static int combo;
    private static long lastHit;
    private static boolean sprintToggled, sprintWasDown, attackWasDown, eating;
    private static String lastMessage = "";
    private static final ArrayDeque<Long> CLICKS = new ArrayDeque<>(), HITS = new ArrayDeque<>();

    static void init() {
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide()) registerHit();
            return InteractionResult.PASS;
        });
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
            if (overlay || !Modules.on("Chat Cleaner")) return true;
            String text = message.getString();
            boolean repeated = text.equals(lastMessage);
            lastMessage = text;
            return !repeated;
        });
    }

    private static void registerHit() {
        combo++;
        lastHit = System.currentTimeMillis();
        HITS.add(lastHit);
    }

    /** Se llama cada fotograma para no perder clics rapidos. */
    static void pollClicks(Minecraft mc) {
        boolean down = mc.options.keyAttack.isDown();
        if (down && !attackWasDown && mc.gui.screen() == null) CLICKS.add(System.currentTimeMillis());
        attackWasDown = down;
    }

    private static int lastSecond(ArrayDeque<Long> times) {
        long limit = System.currentTimeMillis() - 1000;
        while (!times.isEmpty() && times.peek() < limit) times.poll();
        return times.size();
    }

    static int clickCps() { return lastSecond(CLICKS); }
    static int hitCps() { return lastSecond(HITS); }

    static void tick(Minecraft mc) {
        var player = mc.player;
        boolean free = mc.gui.screen() == null;
        if (System.currentTimeMillis() - lastHit > 3000) combo = 0;

        boolean sprintDown = mc.options.keySprint.isDown();
        if (!Modules.on("Toggle Sprint")) sprintToggled = false;
        else if (sprintDown && !sprintWasDown) sprintToggled = !sprintToggled;
        sprintWasDown = sprintDown;
        if (Modules.on("Toggle Sprint") && sprintToggled && player.input.hasForwardImpulse())
            player.setSprinting(true);

        if (Modules.on("Fly")) player.getAbilities().mayfly = true;

        if (Modules.on("No Fall") && player.fallDistance >= Settings.get("No Fall", "Altura"))
            player.connection.send(new ServerboundMovePlayerPacket.StatusOnly(true, player.horizontalCollision));

        if (Modules.on("Trigger Bot") && free && mc.crosshairPickEntity instanceof LivingEntity target
                && target.isAlive() && player.getAttackStrengthScale(0) >= 1f) {
            mc.gameMode.attack(player, target);
            player.swing(InteractionHand.MAIN_HAND);
        }

        if (Modules.on("Auto Tool") && free && mc.options.keyAttack.isDown()
                && mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            var state = mc.level.getBlockState(hit.getBlockPos());
            var inv = player.getInventory();
            int best = inv.getSelectedSlot();
            for (int i = 0; i < 9; i++)
                if (inv.getItem(i).getDestroySpeed(state) > inv.getItem(best).getDestroySpeed(state)) best = i;
            inv.setSelectedSlot(best);
        }

        if (Modules.on("Auto Eat") && free) autoEat(mc);
        else stopEating(mc);
    }

    private static void autoEat(Minecraft mc) {
        var inv = mc.player.getInventory();
        if (mc.player.getFoodData().getFoodLevel() > (eating ? 18 : Settings.get("Auto Eat", "Hambre"))) { stopEating(mc); return; }
        if (!inv.getItem(inv.getSelectedSlot()).has(DataComponents.FOOD)) {
            int slot = -1;
            for (int i = 0; i < 9 && slot < 0; i++)
                if (inv.getItem(i).has(DataComponents.FOOD)) slot = i;
            if (slot < 0) { stopEating(mc); return; }
            inv.setSelectedSlot(slot);
        }
        mc.options.keyUse.setDown(true);
        eating = true;
    }

    private static void stopEating(Minecraft mc) {
        if (eating) mc.options.keyUse.setDown(false);
        eating = false;
    }

    static void disabled(String name) {
        Minecraft mc = Minecraft.getInstance();
        if (name.equals("Fly") && mc.player != null && !mc.player.isCreative() && !mc.player.isSpectator()) {
            mc.player.getAbilities().mayfly = false;
            mc.player.getAbilities().flying = false;
        }
        if (name.equals("Auto Eat")) stopEating(mc);
    }
}
