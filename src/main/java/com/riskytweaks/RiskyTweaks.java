package com.riskytweaks;

import com.pvptweaks.api.AddonContext;
import com.pvptweaks.api.PvpTweaksAddon;
import com.pvptweaks.api.Setting;

/** Features that some servers may not allow, kept out of PvP Tweaks itself. */
public class RiskyTweaks implements PvpTweaksAddon {
    private static Setting<Boolean> enabled;

    @Override
    public void register(AddonContext addon) {
        addon.description("Not allowed on every server. Check the rules first.");

        enabled = addon.toggle("enabled", "Enable Risky Tweaks", false)
            .tooltip("Master switch. While it is off, nothing in this add-on does anything.");
    }

    /** Every feature must check this before it does anything. */
    public static boolean isEnabled() {
        return enabled != null && enabled.get();
    }
}
