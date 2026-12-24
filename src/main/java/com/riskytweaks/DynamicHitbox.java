package com.riskytweaks;

import com.pvptweaks.api.AddonContext;
import com.pvptweaks.api.ChoiceSetting;
import com.pvptweaks.api.Setting;
import com.pvptweaks.api.SliderSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/**
 * Draws the real hitbox of opponents, in another color while they are close enough to hit. Only a
 * drawing: the hitbox itself is not changed, and walls and invisibility hide it as usual.
 */
public final class DynamicHitbox {
    private static final String PLAYERS = "Players";
    private static final String ALL = "Players and Mobs";

    private static Setting<Boolean> setting;
    private static ChoiceSetting targets;
    private static Setting<Integer> inReach;
    private static Setting<Integer> outOfReach;
    private static SliderSetting width;
    private static SliderSetting distance;

    private DynamicHitbox() {}

    static void register(AddonContext addon) {
        setting = addon.toggle("dynamic_hitbox", "Dynamic Hitbox", false)
            .tooltip("Shows the hitbox of opponents. It changes color when they are close enough to hit "
                + "with the item in your hand. Hitboxes do not get bigger.")
            .enabledWhen(() -> RiskyTweaks.canUse(Feature.DYNAMIC_HITBOX));
        targets = addon.choice("dynamic_hitbox_targets", "Show On", PLAYERS, PLAYERS, ALL).enabledWhen(setting::get);
        inReach = addon.color("dynamic_hitbox_in_reach", "In Reach", 0xFFFF4040).enabledWhen(setting::get);
        outOfReach = addon.color("dynamic_hitbox_out_of_reach", "Out of Reach", 0xFFFFFFFF).enabledWhen(setting::get);
        width = addon.slider("dynamic_hitbox_width", "Line Width", 1, 8, 3).enabledWhen(setting::get);
        distance = addon.slider("dynamic_hitbox_distance", "Show Within", 4, 64, 24)
            .format(v -> v + " blocks").enabledWhen(setting::get);
    }

    /** Called every frame while Minecraft collects the lines and boxes it draws in the world. */
    public static void draw(float partialTick) {
        if (setting == null || !setting.get() || !RiskyTweaks.canUse(Feature.DYNAMIC_HITBOX)) return;
        Minecraft client = Minecraft.getInstance();
        LocalPlayer self = client.player;
        if (self == null || client.level == null || client.gui.hud.isHidden()) return;
        double max = distance.getInt() * (double) distance.getInt();
        boolean all = targets.is(ALL);
        for (Entity entity : client.level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity living) || !(all || entity instanceof Player)) continue;
            if (entity == self || entity == client.getCameraEntity() || living.isDeadOrDying()) continue;
            if (entity.isInvisibleTo(self) || entity.isSpectator() || entity.distanceToSqr(self) > max) continue;
            AABB box = entity.getBoundingBox();
            boolean reach = self.isWithinAttackRange(self.getMainHandItem(), box, 0);
            Gizmos.cuboid(box.move(entity.getPosition(partialTick).subtract(entity.position())),
                GizmoStyle.stroke(reach ? inReach.get() : outOfReach.get(), width.getInt()));
        }
    }
}
