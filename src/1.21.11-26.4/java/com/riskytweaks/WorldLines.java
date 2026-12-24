package com.riskytweaks;

import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Lines and text in the world, with the system Minecraft has for them since 1.21.11. Widths are in pixels. */
public final class WorldLines {
    private WorldLines() {}

    static void line(Vec3 from, Vec3 to, int color, float width) {
        Gizmos.line(from, to, color, width);
    }

    static void box(AABB box, int color, float width) {
        Gizmos.cuboid(box, GizmoStyle.stroke(color, width));
    }

    static void text(String text, Vec3 center) {
        Gizmos.billboardText(text, center, TextGizmo.Style.whiteAndCentered().withScale(0.8f));
    }
}
