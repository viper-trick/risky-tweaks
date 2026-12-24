package com.riskytweaks.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(GameRenderer.class)
public interface GameRendererInvoker {
    /** The field of view of this frame, with zoom and speed effects. */
    @Invoker("getFov")
    float riskytweaks$fov(Camera camera, float partialTick, boolean useSetting);
}
