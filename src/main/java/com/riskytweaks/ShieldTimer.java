package com.riskytweaks;

import com.pvptweaks.api.AddonContext;
import com.pvptweaks.api.HudAnchor;
import com.pvptweaks.api.HudCanvas;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Counts down until an opponent can use a shield again after an axe disabled it. The server does
 * not send that time, so this goes by the sound of the shield and Minecraft's five seconds.
 */
public final class ShieldTimer {
    private static final int TICKS = 100;
    private static final int LINES = 3;
    private static final int WIDTH = 110;
    private static final int LINE = 17;

    private static final class Entry {
        final String name;
        int ticks = TICKS;

        Entry(String name) {
            this.name = name;
        }
    }

    private static final Map<UUID, Entry> DISABLED = new LinkedHashMap<>();

    private ShieldTimer() {}

    static void register(AddonContext addon) {
        addon.hud("shield_timer", "Shield Timer", ShieldTimer::render)
            .size(() -> WIDTH, () -> LINE * Math.clamp(DISABLED.size(), 1, LINES))
            .defaultPosition(HudAnchor.CENTER, -120, 40)
            .defaultEnabled(false)
            .tooltip("After an axe disables an opponent's shield: how long until they can block again. An estimate.")
            .visibleWhen(() -> RiskyTweaks.canUse(Feature.SHIELD_TIMER) && !DISABLED.isEmpty());
    }

    /** The disabled shield makes this sound where its owner stands. */
    public static void onSound(ClientboundSoundPacket packet) {
        if (!packet.getSound().value().location().equals(SoundEvents.SHIELD_BREAK.value().location())) return;
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) return;
        Vec3 at = new Vec3(packet.getX(), packet.getY(), packet.getZ());
        Player owner = null;
        double best = 2.25;
        for (AbstractClientPlayer player : client.level.players()) {
            double distance = player.position().distanceToSqr(at);
            if (distance < best && holdsShield(player)) {
                best = distance;
                owner = player;
            }
        }
        if (owner == null || owner == client.player || !Sight.sees(owner)) return; // your own cooldown is on the hotbar
        DISABLED.remove(owner.getUUID());
        DISABLED.put(owner.getUUID(), new Entry(owner.getScoreboardName()));
    }

    private static boolean holdsShield(Player player) {
        return player.getMainHandItem().has(DataComponents.BLOCKS_ATTACKS) || player.getOffhandItem().has(DataComponents.BLOCKS_ATTACKS);
    }

    static void onDeath(UUID player) {
        DISABLED.remove(player);
    }

    static void tick() {
        DISABLED.values().removeIf(entry -> --entry.ticks <= 0);
    }

    static void clear() {
        DISABLED.clear();
    }

    private static void render(HudCanvas canvas, boolean preview) {
        if (DISABLED.isEmpty()) {
            if (preview) line(canvas, 0, "Opponent", 64);
            return;
        }
        int skip = DISABLED.size() - LINES;
        int y = 0;
        for (Entry entry : DISABLED.values()) {
            if (skip-- > 0) continue;
            line(canvas, y, entry.name, entry.ticks);
            y += LINE;
        }
    }

    private static void line(HudCanvas canvas, int y, String name, int ticks) {
        canvas.item("minecraft:shield", 0, y);
        String time = String.format(Locale.ROOT, "%.1f", ticks / 20f);
        int x = WIDTH - canvas.textWidth(time);
        canvas.text(TargetHud.fit(canvas, name, x - 23), 19, y + 1, 0xFFFFFFFF);
        canvas.text(time, x, y + 1, ticks > 40 ? 0xFF4CD964 : 0xFFFF4B4B);
        canvas.fill(19, y + 12, WIDTH, y + 14, 0xA0101014);
        canvas.fill(19, y + 12, 19 + (WIDTH - 19) * ticks / TICKS, y + 14, ticks > 40 ? 0xFF4CD964 : 0xFFFF4B4B);
    }
}
