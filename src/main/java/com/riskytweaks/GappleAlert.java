package com.riskytweaks;

import com.pvptweaks.api.AddonContext;
import com.pvptweaks.api.HudAnchor;
import com.pvptweaks.api.HudCanvas;
import com.pvptweaks.api.SliderSetting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Shows opponents in sight who are eating a golden apple, and how far they are. */
public final class GappleAlert {
    private static final int LINES = 3;
    private static final int WIDTH = 110;
    private static final int LINE = 17;

    private record Eater(String name, String item, float progress) {}

    private static SliderSetting distance;
    private static List<Eater> eaters = List.of();

    private GappleAlert() {}

    static void register(AddonContext addon) {
        addon.hud("gapple_alert", "Gapple Alert", GappleAlert::render)
            .size(() -> WIDTH, () -> LINE * Math.max(1, eaters.size()))
            .defaultPosition(HudAnchor.CENTER, -120, -20)
            .defaultEnabled(false)
            .tooltip("When an opponent you can see eats a golden apple, and how soon they finish it")
            .visibleWhen(() -> RiskyTweaks.canUse(Feature.GAPPLE_ALERT) && !eaters.isEmpty());
        distance = addon.slider("gapple_alert_distance", "Alert Within", 4, 64, 24).format(v -> v + " blocks");
    }

    static void tick() {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer self = client.player;
        if (self == null || client.level == null) {
            eaters = List.of();
            return;
        }
        double max = distance.getInt() * (double) distance.getInt();
        List<Eater> now = new ArrayList<>();
        for (AbstractClientPlayer player : client.level.players()) {
            if (player == self || !player.isUsingItem() || now.size() == LINES) continue;
            if (player.distanceToSqr(self) > max) continue;
            ItemStack stack = player.getUseItem();
            boolean enchanted = stack.is(Items.ENCHANTED_GOLDEN_APPLE);
            if (!enchanted && !stack.is(Items.GOLDEN_APPLE) || !Sight.sees(player)) continue;
            float progress = Math.clamp(player.getTicksUsingItem() / (float) Math.max(1, stack.getUseDuration(player)), 0f, 1f);
            now.add(new Eater(player.getScoreboardName(), enchanted ? "minecraft:enchanted_golden_apple" : "minecraft:golden_apple", progress));
        }
        eaters = now;
    }

    private static void render(HudCanvas canvas, boolean preview) {
        List<Eater> shown = eaters.isEmpty() && preview ? List.of(new Eater("Opponent", "minecraft:golden_apple", 0.6f)) : eaters;
        int y = 0;
        for (Eater eater : shown) {
            canvas.item(eater.item, 0, y);
            canvas.text(TargetHud.fit(canvas, eater.name, WIDTH - 19), 19, y + 1, 0xFFFFFFFF);
            canvas.fill(19, y + 12, WIDTH, y + 14, 0xA0101014);
            canvas.fill(19, y + 12, 19 + Math.round((WIDTH - 19) * eater.progress), y + 14, 0xFFFFD84A);
            y += LINE;
        }
    }
}
