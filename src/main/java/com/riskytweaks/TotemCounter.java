package com.riskytweaks;

import com.pvptweaks.api.AddonContext;
import com.pvptweaks.api.HudAnchor;
import com.pvptweaks.api.HudCanvas;
import com.pvptweaks.api.SliderSetting;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Counts the totems each opponent used since they last died. */
public final class TotemCounter {
    private static final byte DEATH = 3;
    private static final byte TOTEM = 35;
    private static final int LINE = 10;
    private static final int WIDTH = 110;

    private record Entry(String name, int count) {}

    /** Oldest first; a player who uses a totem moves to the end. */
    private static final Map<UUID, Entry> COUNTS = new LinkedHashMap<>();
    private static SliderSetting lines;

    private TotemCounter() {}

    static void register(AddonContext addon) {
        addon.hud("totem_counter", "Totem Counter", TotemCounter::render)
            .size(() -> WIDTH, () -> 18 + LINE * lines.getInt())
            .defaultPosition(HudAnchor.CENTER_LEFT, 4, 0)
            .defaultEnabled(false)
            .tooltip("How many totems each opponent used. A count starts over when that player dies.")
            .visibleWhen(() -> RiskyTweaks.canUse(Feature.TOTEM_COUNTER) && !COUNTS.isEmpty());
        lines = addon.slider("totem_counter_lines", "Players in the List", 1, 10, 5);
        lines.tooltip("The players who used a totem most recently are listed first.");
        addon.button("Clear Totem Counts", "Start every count over.", COUNTS::clear);
    }

    public static void onEntityEvent(Entity entity, byte event) {
        if (!(entity instanceof Player player) || player == Minecraft.getInstance().player) return;
        if (event == DEATH) {
            COUNTS.remove(player.getUUID());
        } else if (event == TOTEM) {
            Entry old = COUNTS.remove(player.getUUID());
            COUNTS.put(player.getUUID(), new Entry(player.getScoreboardName(), old == null ? 1 : old.count + 1));
        }
    }

    static int count(UUID player) {
        Entry entry = COUNTS.get(player);
        return entry == null ? 0 : entry.count;
    }

    static void clear() {
        COUNTS.clear();
    }

    private static void render(HudCanvas canvas, boolean preview) {
        List<Entry> entries = new ArrayList<>(COUNTS.values());
        if (preview && entries.isEmpty()) {
            for (int i = lines.getInt(); i > 0; i--) entries.add(new Entry("Player " + i, i));
        }
        canvas.item("minecraft:totem_of_undying", 0, 0);
        canvas.text("Totems used", 19, 4, canvas.accentColor());
        int y = 18;
        for (int i = entries.size() - 1; i >= 0 && y < canvas.height(); i--, y += LINE) {
            Entry entry = entries.get(i);
            String count = String.valueOf(entry.count);
            int countX = WIDTH - canvas.textWidth(count);
            canvas.text(TargetHud.fit(canvas, entry.name, countX - 4), 0, y, 0xFFFFFFFF);
            canvas.text(count, countX, y, 0xFFFFD84A);
        }
    }
}
