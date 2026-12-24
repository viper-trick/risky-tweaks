package com.riskytweaks.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.riskytweaks.WorldLines;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.debug.DebugRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Where Minecraft draws its own debug lines. */
@Mixin(DebugRenderer.class)
public class DebugRendererMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void riskytweaks$lines(PoseStack poses, Frustum frustum, MultiBufferSource.BufferSource buffers,
                                   double x, double y, double z, boolean afterTranslucents, CallbackInfo ci) {
        if (!afterTranslucents) WorldLines.drawFrame(poses, buffers);
    }
}
