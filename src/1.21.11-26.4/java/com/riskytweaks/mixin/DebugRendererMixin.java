package com.riskytweaks.mixin;

import com.riskytweaks.DynamicHitbox;
import com.riskytweaks.Trajectory;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.debug.DebugRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Where Minecraft draws its own F3+B hitboxes. */
@Mixin(DebugRenderer.class)
public class DebugRendererMixin {
    @Inject(method = "emitGizmos", at = @At("TAIL"))
    private void riskytweaks$hitboxes(Frustum frustum, double x, double y, double z, float partialTick, CallbackInfo ci) {
        DynamicHitbox.draw(partialTick);
        Trajectory.draw(partialTick);
    }
}
