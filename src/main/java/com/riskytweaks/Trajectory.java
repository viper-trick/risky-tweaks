package com.riskytweaks;

import com.pvptweaks.api.AddonContext;
import com.pvptweaks.api.Setting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Trajectory draws where your own pearl, arrow or trident will land; Pearl Tracker does the same
 * for pearls that others threw. Both follow Minecraft's own movement of these projectiles, without
 * the small random spread it adds. Blocks hide the lines as usual.
 */
public final class Trajectory {
    private static final int MAX_TICKS = 300;

    private static Setting<Boolean> own;
    private static Setting<Integer> ownColor;
    private static Setting<Boolean> pearls;
    private static Setting<Integer> pearlColor;

    /** How a projectile moves. Pearls slow down before they move, arrows after. */
    private enum Kind {
        PEARL(0.03, 0.8), ARROW(0.05, 0.6), TRIDENT(0.05, 0.99);

        final double gravity;
        final double water;

        Kind(double gravity, double water) {
            this.gravity = gravity;
            this.water = water;
        }
    }

    record Path(List<Vec3> points, boolean landed) {
        Vec3 end() {
            return points.get(points.size() - 1);
        }
    }

    private Trajectory() {}

    static void register(AddonContext addon) {
        own = addon.toggle("trajectory", "Trajectory", false)
            .tooltip("A line to where your pearl, arrow or trident will land. The game adds a small random spread, so it is not exact.")
            .enabledWhen(() -> RiskyTweaks.canUse(Feature.TRAJECTORY));
        ownColor = addon.color("trajectory_color", "Trajectory Color", 0xFF4CD964).enabledWhen(own::get);
        pearls = addon.toggle("pearl_tracker", "Pearl Tracker", false)
            .tooltip("Shows where pearls thrown by other players will land, and in how many seconds")
            .enabledWhen(() -> RiskyTweaks.canUse(Feature.PEARL_TRACKER));
        pearlColor = addon.color("pearl_tracker_color", "Pearl Color", 0xFFC050FF).enabledWhen(pearls::get);
    }

    /** Called every frame while Minecraft collects the lines and boxes it draws in the world. */
    public static void draw(float partialTick) {
        if (own == null) return;
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.level == null || client.gui.hud.isHidden()) return;
        if (own.get() && RiskyTweaks.canUse(Feature.TRAJECTORY)) {
            Path path = ownPath(client.player, client.level, partialTick);
            // the first point is at your eyes, where a line would only cover the screen
            if (path != null) draw(path, 1, ownColor.get());
        }
        if (pearls.get() && RiskyTweaks.canUse(Feature.PEARL_TRACKER)) {
            for (Entity entity : client.level.entitiesForRendering()) {
                if (!(entity instanceof ThrownEnderpearl pearl) || pearl.getOwner() == client.player) continue;
                Path path = simulate(client.level, pearl, pearl.position(), pearl.getDeltaMovement(), Kind.PEARL);
                draw(path, 0, pearlColor.get());
                if (path.landed) {
                    String who = pearl.getOwner() == null ? "Pearl" : pearl.getOwner().getScoreboardName();
                    String text = String.format(java.util.Locale.ROOT, "%s %.1fs", who, (path.points.size() - 1) / 20f);
                    Gizmos.billboardText(text, path.end().add(0, 0.8, 0), TextGizmo.Style.whiteAndCentered().withScale(0.8f));
                }
            }
        }
    }

    private static void draw(Path path, int from, int color) {
        for (int i = from + 1; i < path.points.size(); i++) {
            Gizmos.line(path.points.get(i - 1), path.points.get(i), color, 2);
        }
        if (path.landed) Gizmos.circle(path.end().add(0, 0.02, 0), 0.4f, GizmoStyle.stroke(color, 3));
    }

    /** Where the projectile in your hand would go now, or null when there is none ready. */
    static Path ownPath(LocalPlayer self, ClientLevel level, float partialTick) {
        Kind kind;
        float speed;
        ItemStack used = self.isUsingItem() ? self.getUseItem() : ItemStack.EMPTY;
        if (used.is(Items.BOW)) {
            float power = BowItem.getPowerForTime(self.getTicksUsingItem());
            if (power < 0.1f) return null;
            kind = Kind.ARROW;
            speed = power * 3;
        } else if (used.is(Items.TRIDENT)) {
            // with Riptide it is not thrown at all
            if (self.getTicksUsingItem() < 10 || EnchantmentHelper.getTridentSpinAttackStrength(used, self) > 0) return null;
            kind = Kind.TRIDENT;
            speed = 2.5f;
        } else if (loadedWithArrow(self.getMainHandItem()) || loadedWithArrow(self.getOffhandItem())) {
            kind = Kind.ARROW;
            speed = 3.15f;
        } else if (self.getMainHandItem().is(Items.ENDER_PEARL) || self.getOffhandItem().is(Items.ENDER_PEARL)) {
            kind = Kind.PEARL;
            speed = 1.5f;
        } else {
            return null;
        }
        Vec3 start = self.getEyePosition(partialTick).subtract(0, 0.1, 0);
        // the thrower's own movement is added to the projectile
        Vec3 moved = new Vec3(self.getX() - self.xo, self.onGround() ? 0 : self.getY() - self.yo, self.getZ() - self.zo);
        return simulate(level, self, start, self.getViewVector(partialTick).scale(speed).add(moved), kind);
    }

    private static boolean loadedWithArrow(ItemStack stack) {
        if (!stack.is(Items.CROSSBOW) || !CrossbowItem.isCharged(stack)) return false;
        ChargedProjectiles loaded = stack.get(DataComponents.CHARGED_PROJECTILES);
        return loaded != null && !loaded.contains(Items.FIREWORK_ROCKET);
    }

    static Path simulate(ClientLevel level, Entity shooter, Vec3 position, Vec3 velocity, Kind kind) {
        List<Vec3> points = new ArrayList<>();
        points.add(position);
        for (int i = 0; i < MAX_TICKS && position.y > level.getMinY() - 16; i++) {
            boolean water = level.getFluidState(BlockPos.containing(position)).is(FluidTags.WATER);
            double drag = water ? kind.water : 0.99;
            if (kind == Kind.PEARL) velocity = velocity.add(0, -kind.gravity, 0).scale(drag);

            Vec3 next = position.add(velocity);
            HitResult block = level.clip(new ClipContext(position, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter));
            Vec3 end = block.getType() == HitResult.Type.MISS ? next : block.getLocation();
            Vec3 body = hitBody(level, shooter, position, end);
            if (body != null || block.getType() != HitResult.Type.MISS) {
                points.add(body != null ? body : end);
                return new Path(points, true);
            }
            points.add(next);
            position = next;
            if (kind != Kind.PEARL) velocity = velocity.scale(drag).add(0, -kind.gravity, 0);
        }
        return new Path(points, false);
    }

    /** The first living thing in the way, except the one who throws. */
    private static Vec3 hitBody(ClientLevel level, Entity shooter, Vec3 from, Vec3 to) {
        Vec3 nearest = null;
        for (Entity entity : level.entitiesForRendering()) {
            if (entity == shooter || !(entity instanceof LivingEntity) || !entity.isPickable() || entity.isInvisible()) continue;
            if (shooter instanceof ThrownEnderpearl pearl && entity == pearl.getOwner()) continue;
            Vec3 hit = entity.getBoundingBox().inflate(0.3).clip(from, to).orElse(null);
            if (hit != null && (nearest == null || from.distanceToSqr(hit) < from.distanceToSqr(nearest))) nearest = hit;
        }
        return nearest;
    }
}
