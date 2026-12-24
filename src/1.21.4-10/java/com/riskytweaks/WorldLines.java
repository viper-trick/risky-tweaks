package com.riskytweaks;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.riskytweaks.mixin.GameRendererInvoker;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.debug.DebugRenderer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Lines and text in the world. Before 1.21.11 Minecraft has no lines with a chosen width that work
 * the same in every version, so these are thin rectangles that face the camera. Widths are in pixels.
 */
public final class WorldLines {
    /** Nothing closer to the camera than this is drawn. */
    private static final double NEAR = 0.06;
    /** Pulls lines a little towards the camera, so the surface they lie on does not cut them. */
    private static final double PULL = 1 - 1 / 4096.0;

    private static PoseStack poses;
    private static MultiBufferSource.BufferSource buffers;
    private static Vec3 camera;
    private static Vec3 look;
    /** The size of a pixel one block away. */
    private static double pixel;

    private WorldLines() {}

    /** Draws everything for one frame, at the point where Minecraft draws its own debug lines. */
    public static void drawFrame(PoseStack poseStack, MultiBufferSource.BufferSource bufferSource) {
        Minecraft client = Minecraft.getInstance();
        Camera view = client.gameRenderer.getMainCamera();
        float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        poses = poseStack;
        buffers = bufferSource;
        camera = view.getPosition();
        look = new Vec3(view.getLookVector());
        double fov = Math.toRadians(((GameRendererInvoker) client.gameRenderer).riskytweaks$fov(view, partialTick, true));
        pixel = 2 * Math.tan(fov / 2) / Math.max(1, client.getWindow().getHeight());
        DynamicHitbox.draw(partialTick);
        Trajectory.draw(partialTick);
        buffers.endLastBatch();
    }

    static void line(Vec3 from, Vec3 to, int color, float width) {
        Vec3 a = from.subtract(camera).scale(PULL);
        Vec3 b = to.subtract(camera).scale(PULL);
        double depthA = a.dot(look);
        double depthB = b.dot(look);
        if (depthA < NEAR && depthB < NEAR) return;
        if (depthA < NEAR) {
            a = a.lerp(b, (NEAR - depthA) / (depthB - depthA));
            depthA = NEAR;
        } else if (depthB < NEAR) {
            b = b.lerp(a, (NEAR - depthB) / (depthA - depthB));
            depthB = NEAR;
        }
        Vec3 side = b.subtract(a).cross(a);
        if (side.lengthSqr() < 1.0E-12) return; // seen exactly from its end
        side = side.normalize().scale(pixel * width / 2);
        Vec3 sideA = side.scale(depthA);
        Vec3 sideB = side.scale(depthB);
        VertexConsumer buffer = buffers.getBuffer(RenderType.debugQuads());
        Matrix4f pose = poses.last().pose();
        vertex(buffer, pose, a.add(sideA), color);
        vertex(buffer, pose, b.add(sideB), color);
        vertex(buffer, pose, b.subtract(sideB), color);
        vertex(buffer, pose, a.subtract(sideA), color);
    }

    private static void vertex(VertexConsumer buffer, Matrix4f pose, Vec3 at, int color) {
        buffer.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(color);
    }

    static void box(AABB box, int color, float width) {
        // each corner is a number whose bits choose the lower or upper side on x, y and z
        for (int corner = 0; corner < 8; corner++) {
            for (int axis = 1; axis < 8; axis <<= 1) {
                if ((corner & axis) == 0) line(corner(box, corner), corner(box, corner | axis), color, width);
            }
        }
    }

    private static Vec3 corner(AABB box, int bits) {
        return new Vec3((bits & 1) == 0 ? box.minX : box.maxX, (bits & 2) == 0 ? box.minY : box.maxY, (bits & 4) == 0 ? box.minZ : box.maxZ);
    }

    static void text(String text, Vec3 center) {
        DebugRenderer.renderFloatingText(poses, buffers, text, center.x, center.y, center.z, 0xFFFFFFFF, 0.05f, true, 0, false);
    }
}
