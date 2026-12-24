package com.riskytweaks;

import com.pvptweaks.api.AddonContext;
import com.pvptweaks.api.Setting;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Trajectory draws where your own pearl, arrow or trident will land; Pearl Tracker does the same
 * for pearls that others threw. Both follow Minecraft's own movement of these projectiles, without
 * the small random spread it adds. Blocks hide the lines as usual.
 */
public final class Trajectory {
    private static final int MAX_TICKS = 300;
    private static final int RING_PARTS = 28;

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

    /** {@code normal} points away from what the projectile hits; null when it hits nothing in time. */
    record Path(List<Vec3> points, Vec3 normal) {
        boolean landed() {
            return normal != null;
        }

        Vec3 end() {
            return points.get(points.size() - 1);
        }
    }

    /** Who threw each pearl, or just "Pearl" when you could not see them throw it. */
    private static final Map<ThrownEnderpearl, String> THROWERS = new WeakHashMap<>();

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
            if (path != null) draw(client, fromHand(client, path, partialTick), path, ownColor.get());
        }
        if (pearls.get() && RiskyTweaks.canUse(Feature.PEARL_TRACKER)) {
            for (Entity entity : client.level.entitiesForRendering()) {
                if (!(entity instanceof ThrownEnderpearl pearl) || pearl.getOwner() == client.player) continue;
                Path path = simulate(client.level, pearl, pearl.position(), pearl.getDeltaMovement(), Kind.PEARL);
                String who = THROWERS.computeIfAbsent(pearl, Trajectory::thrower);
                draw(client, path.points, path, pearlColor.get());
                if (path.landed()) {
                    String text = String.format(java.util.Locale.ROOT, "%s %.1fs", who, (path.points.size() - 1) / 20f);
                    Gizmos.billboardText(text, path.end().add(0, 0.8, 0), TextGizmo.Style.whiteAndCentered().withScale(0.8f));
                }
            }
        }
    }

    /** Pearls of the next server could have the same ids. */
    static void clear() {
        THROWERS.clear();
    }

    private static String thrower(ThrownEnderpearl pearl) {
        Entity owner = pearl.getOwner();
        return owner != null && Sight.sees(owner) ? owner.getScoreboardName() : "Pearl";
    }

    private static void draw(Minecraft client, List<Vec3> line, Path path, int color) {
        Vec3 mark = path.landed() ? onSurface(client, path.end(), path.normal) : path.end();
        for (int i = 1; i < line.size(); i++) {
            Gizmos.line(line.get(i - 1), i == line.size() - 1 ? mark : line.get(i), color, 3);
        }
        if (path.landed()) drawRing(client, mark, path.normal, color);
    }

    /**
     * The real path starts at your eyes, so you would see the line only from its end. This one
     * starts at the hand that throws and joins the real path on the way.
     */
    private static List<Vec3> fromHand(Minecraft client, Path path, float partialTick) {
        LocalPlayer self = client.player;
        float pitch = self.getViewXRot(partialTick);
        float yaw = self.getViewYRot(partialTick);
        boolean right = (throwingHand(self) == InteractionHand.MAIN_HAND) == (self.getMainArm() == HumanoidArm.RIGHT);
        Vec3 hand = Vec3.directionFromRotation(0, yaw + (right ? 90 : -90)).scale(0.4)
            .add(Vec3.directionFromRotation(pitch + 90, yaw).scale(0.3));

        List<Vec3> line = new ArrayList<>(path.points);
        int last = line.size() - 1;
        for (int i = 1; i < last; i++) {
            Vec3 real = line.get(i);
            // stops at blocks, so the line does not dip into the ground
            line.set(i, clipSeen(client, real, real.add(hand.scale(1 - (double) i / last))).getLocation());
        }
        // not at the eyes themselves, where a line cannot be drawn
        Vec3 first = line.get(0).add(hand);
        line.set(0, first.lerp(line.get(1), Math.min(0.5, 0.7 / Math.max(0.1, first.distanceTo(line.get(1))))));
        return line;
    }

    /** Projectiles sink into the top layer of snow, but what you see is the snow. */
    private static Vec3 onSurface(Minecraft client, Vec3 end, Vec3 normal) {
        BlockHitResult seen = clipSeen(client, end.add(normal.scale(0.2)), end);
        return seen.getType() == HitResult.Type.MISS || seen.isInside() ? end : seen.getLocation();
    }

    private static BlockHitResult clipSeen(Minecraft client, Vec3 from, Vec3 to) {
        return client.level.clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, client.player));
    }

    /** A ring that lies on the surface, larger when far away, and moved aside where a block would cut it. */
    private static void drawRing(Minecraft client, Vec3 mark, Vec3 normal, int color) {
        Vec3 a = Math.abs(normal.y) > 0.9 ? new Vec3(1, 0, 0) : normal.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 b = normal.cross(a);
        double radius = Math.clamp(client.player.getEyePosition().distanceTo(mark) * 0.02, 0.4, 0.8);
        Vec3 center = mark.add(normal.scale(0.03));
        Vec3 shift = Vec3.ZERO;
        for (Vec3 side : new Vec3[] {a, a.reverse(), b, b.reverse()}) {
            BlockHitResult hit = clipSeen(client, center, center.add(side.scale(radius)));
            if (hit.getType() != HitResult.Type.MISS && !hit.isInside()) {
                shift = shift.subtract(side.scale(radius - center.distanceTo(hit.getLocation())));
            }
        }
        center = center.add(shift);
        Vec3 previous = center.add(a.scale(radius));
        for (int i = 1; i <= RING_PARTS; i++) {
            double angle = 2 * Math.PI * i / RING_PARTS;
            Vec3 next = center.add(a.scale(radius * Math.cos(angle))).add(b.scale(radius * Math.sin(angle)));
            Gizmos.line(previous, next, color, 3);
            previous = next;
        }
    }

    /** The hand whose item a right click would throw or shoot, or null. */
    private static InteractionHand throwingHand(LocalPlayer self) {
        if (self.isUsingItem()) return self.getUsedItemHand();
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = self.getItemInHand(hand);
            if (stack.is(Items.ENDER_PEARL) || loadedWithArrow(stack)) return hand;
        }
        return null;
    }

    /** Where the projectile in your hand would go now, or null when there is none ready. */
    static Path ownPath(LocalPlayer self, ClientLevel level, float partialTick) {
        Kind kind;
        float speed;
        InteractionHand hand = throwingHand(self);
        if (hand == null) return null;
        ItemStack used = self.getItemInHand(hand);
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
        } else if (loadedWithArrow(used)) {
            kind = Kind.ARROW;
            speed = 3.15f;
        } else if (used.is(Items.ENDER_PEARL)) {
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
            BlockHitResult block = level.clip(new ClipContext(position, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter));
            Vec3 end = block.getType() == HitResult.Type.MISS ? next : block.getLocation();
            Vec3 body = hitBody(level, shooter, position, end);
            if (body != null || block.getType() != HitResult.Type.MISS) {
                points.add(body != null ? body : end);
                return new Path(points, body != null ? velocity.normalize().reverse() : block.getDirection().getUnitVec3());
            }
            points.add(next);
            position = next;
            if (kind != Kind.PEARL) velocity = velocity.scale(drag).add(0, -kind.gravity, 0);
        }
        return new Path(points, null);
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
