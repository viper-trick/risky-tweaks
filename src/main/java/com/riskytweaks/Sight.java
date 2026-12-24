package com.riskytweaks;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Keeps the features from telling you about opponents that you could not see yourself. */
final class Sight {
    private static final double[] HEIGHTS = {0.95, 0.5, 0.05};
    private static final double[] SIDES = {0, -0.45, 0.45};

    private Sight() {}

    /** Whether any part of {@code other} is in the open: not invisible, and not fully behind blocks. Glass does not hide. */
    static boolean sees(Entity other) {
        LocalPlayer self = Minecraft.getInstance().player;
        if (self == null || other.level() != self.level() || other.isInvisibleTo(self)) return false;
        Vec3 eyes = self.getEyePosition();
        Vec3 across = other.position().subtract(eyes).cross(new Vec3(0, 1, 0)).normalize().scale(other.getBbWidth());
        for (double height : HEIGHTS) {
            for (double side : SIDES) {
                Vec3 point = other.position().add(across.scale(side)).add(0, other.getBbHeight() * height, 0);
                ClipContext line = new ClipContext(eyes, point, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, self);
                if (self.level().clip(line).getType() == HitResult.Type.MISS) return true;
            }
        }
        return false;
    }
}
