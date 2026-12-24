package com.riskytweaks;

import com.pvptweaks.api.AddonContext;
import com.pvptweaks.api.HudAnchor;
import com.pvptweaks.api.HudCanvas;
import com.pvptweaks.api.SliderSetting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Tells when armor of the player you hit last is about to break, or just broke, while you can see them. */
public final class ArmorAlert {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final String[] NAMES = {"Helmet", "Chestplate", "Leggings", "Boots"};
    private static final byte HEAD_BREAK = 49; // chest, legs and feet follow
    private static final int BROKE_TICKS = 60;

    private static SliderSetting percent;
    private static List<String> lines = List.of();
    private static final int[] broke = new int[4];
    private static Player brokeOwner;

    private ArmorAlert() {}

    static void register(AddonContext addon) {
        addon.hud("armor_alert", "Armor Alert", ArmorAlert::render)
            .size(() -> 96, () -> 10 * Math.max(1, lines.size()))
            .defaultPosition(HudAnchor.CENTER, 100, 78)
            .defaultEnabled(false)
            .tooltip("When armor of the player you hit last is about to break, or just broke")
            .visibleWhen(() -> RiskyTweaks.canUse(Feature.ARMOR_ALERT) && !lines.isEmpty());
        percent = addon.slider("armor_alert_percent", "Alert Below", 5, 50, 15).format(v -> v + "%");
    }

    static void onEntityEvent(Entity entity, byte event) {
        int slot = event - HEAD_BREAK;
        if (slot < 0 || slot >= SLOTS.length || entity != TargetHud.visibleTarget()) return;
        if (brokeOwner != entity) clear();
        brokeOwner = (Player) entity;
        broke[slot] = BROKE_TICKS;
    }

    static void tick() {
        Player target = TargetHud.target();
        if (target == null || target != brokeOwner) clear();
        for (int i = 0; i < broke.length; i++) {
            if (broke[i] > 0) broke[i]--;
        }
        if (TargetHud.visibleTarget() == null) {
            lines = List.of();
            return;
        }
        List<String> now = new ArrayList<>();
        for (int i = 0; i < SLOTS.length; i++) {
            ItemStack stack = target.getItemBySlot(SLOTS[i]);
            if (stack.isEmpty()) {
                if (broke[i] > 0) now.add("\u00a7c" + NAMES[i] + " broke!");
            } else if (stack.isDamageableItem()) {
                int left = 100 * (stack.getMaxDamage() - stack.getDamageValue()) / stack.getMaxDamage();
                if (left < percent.getInt()) now.add("\u00a7e" + NAMES[i] + " " + left + "%");
            }
        }
        lines = now;
    }

    static void clear() {
        java.util.Arrays.fill(broke, 0);
        brokeOwner = null;
    }

    private static void render(HudCanvas canvas, boolean preview) {
        if (lines.isEmpty() && preview) canvas.text("\u00a7eChestplate 12%", 0, 1, 0xFFFFFFFF);
        for (int i = 0; i < lines.size(); i++) canvas.text(lines.get(i), 0, 1 + i * 10, 0xFFFFFFFF);
    }
}
