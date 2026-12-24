package com.riskytweaks;

import com.pvptweaks.api.AddonContext;
import com.pvptweaks.api.PvpTweaksAddon;
import com.pvptweaks.api.PvpTweaksApi;
import com.pvptweaks.api.Setting;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Features that some servers may not allow, kept out of PvP Tweaks itself. */
public class RiskyTweaks implements PvpTweaksAddon {
    private static Setting<Boolean> enabled;

    @Override
    public void register(AddonContext addon) {
        addon.description("Not allowed on every server. Check the rules first.");

        enabled = addon.toggle("enabled", "Enable Risky Tweaks", false)
            .tooltip("Master switch. While it is off, nothing in this add-on does anything.");

        addon.section("Explosions");
        CrystalOptimizer.register(addon);
        AnchorOptimizer.register(addon);
        CrystalDamage.register(addon);

        addon.section("Opponent Info");
        TotemCounter.register(addon);
        TargetHud.register(addon);
        ShieldTimer.register(addon);
        ArmorAlert.register(addon);
        GappleAlert.register(addon);

        addon.section("Dynamic Hitbox");
        DynamicHitbox.register(addon);

        addon.section("Pearls and Arrows");
        Trajectory.register(addon);

        ServerRules.register();
        PvpTweaksApi.onTick(CrystalOptimizer::tick);
        PvpTweaksApi.onTick(TargetHud::tick);
        PvpTweaksApi.onTick(CrystalDamage::tick);
        PvpTweaksApi.onTick(ShieldTimer::tick);
        PvpTweaksApi.onTick(ArmorAlert::tick);
        PvpTweaksApi.onTick(GappleAlert::tick);
    }

    public static boolean isEnabled() {
        return enabled != null && enabled.get();
    }

    /** Every feature must check this before it does anything. */
    public static boolean canUse(Feature feature) {
        return isEnabled() && ServerRules.allows(feature);
    }

    /** Totems, deaths and broken armor. Called on the client thread. */
    public static void onEntityEvent(Entity entity, byte event) {
        TotemCounter.onEntityEvent(entity, event);
        ArmorAlert.onEntityEvent(entity, event);
        if (event == Compat.SHIELD_DISABLED_EVENT && entity instanceof Player player) ShieldTimer.onDisabled(player);
        if (event == TotemCounter.DEATH) ShieldTimer.onDeath(entity.getUUID());
    }

    /** Forgets everything about the server that was just left. */
    static void leaveServer() {
        CrystalOptimizer.clear();
        TotemCounter.clear();
        TargetHud.clear();
        ShieldTimer.clear();
        ArmorAlert.clear();
        Trajectory.clear();
    }
}
