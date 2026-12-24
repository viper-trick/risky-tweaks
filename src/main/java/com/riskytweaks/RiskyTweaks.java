package com.riskytweaks;

import com.pvptweaks.api.AddonContext;
import com.pvptweaks.api.PvpTweaksAddon;
import com.pvptweaks.api.PvpTweaksApi;
import com.pvptweaks.api.Setting;

/** Features that some servers may not allow, kept out of PvP Tweaks itself. */
public class RiskyTweaks implements PvpTweaksAddon {
    private static Setting<Boolean> enabled;

    @Override
    public void register(AddonContext addon) {
        addon.description("Not allowed on every server. Check the rules first.");

        enabled = addon.toggle("enabled", "Enable Risky Tweaks", false)
            .tooltip("Master switch. While it is off, nothing in this add-on does anything.");

        addon.section("Faster Explosions");
        CrystalOptimizer.register(addon);
        AnchorOptimizer.register(addon);

        addon.section("Opponent Info");
        TotemCounter.register(addon);
        TargetHud.register(addon);

        addon.section("Dynamic Hitbox");
        DynamicHitbox.register(addon);

        ServerRules.register();
        PvpTweaksApi.onTick(CrystalOptimizer::tick);
        PvpTweaksApi.onTick(TargetHud::tick);
    }

    public static boolean isEnabled() {
        return enabled != null && enabled.get();
    }

    /** Every feature must check this before it does anything. */
    public static boolean canUse(Feature feature) {
        return isEnabled() && ServerRules.allows(feature);
    }

    /** Forgets everything about the server that was just left. */
    static void leaveServer() {
        CrystalOptimizer.clear();
        TotemCounter.clear();
        TargetHud.clear();
    }
}
