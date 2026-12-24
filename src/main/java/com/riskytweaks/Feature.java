package com.riskytweaks;

/** The features a server can turn off. The ids are public: servers send them, so never change one. */
public enum Feature {
    CRYSTAL_OPTIMIZER("crystal_optimizer", "Crystal Optimizer"),
    ANCHOR_OPTIMIZER("anchor_optimizer", "Anchor Optimizer"),
    TOTEM_COUNTER("totem_counter", "Totem Counter"),
    TARGET_HUD("target_hud", "Target HUD"),
    DYNAMIC_HITBOX("dynamic_hitbox", "Dynamic Hitbox");

    public final String id;
    public final String label;

    Feature(String id, String label) {
        this.id = id;
        this.label = label;
    }
}
