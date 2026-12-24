package com.riskytweaks;

/** The features a server can turn off. The ids are public: servers send them, so never change one. */
public enum Feature {
    CRYSTAL_OPTIMIZER("crystal_optimizer", "Crystal Optimizer"),
    ANCHOR_OPTIMIZER("anchor_optimizer", "Anchor Optimizer"),
    TOTEM_COUNTER("totem_counter", "Totem Counter"),
    TARGET_HUD("target_hud", "Target HUD"),
    DYNAMIC_HITBOX("dynamic_hitbox", "Dynamic Hitbox"),
    CRYSTAL_DAMAGE("crystal_damage", "Explosion Damage"),
    SHIELD_TIMER("shield_timer", "Shield Timer"),
    ARMOR_ALERT("armor_alert", "Armor Alert"),
    GAPPLE_ALERT("gapple_alert", "Gapple Alert"),
    TRAJECTORY("trajectory", "Trajectory"),
    PEARL_TRACKER("pearl_tracker", "Pearl Tracker");

    public final String id;
    public final String label;

    Feature(String id, String label) {
        this.id = id;
        this.label = label;
    }
}
