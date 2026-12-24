package com.riskytweaks;

import com.pvptweaks.api.AddonContext;
import com.pvptweaks.api.HudAnchor;
import com.pvptweaks.api.HudCanvas;
import com.pvptweaks.api.SliderSetting;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Shows the player you hit last, while you can see them. */
public final class TargetHud {
    private static final int WIDTH = 124;
    private static final int HEIGHT = 48;
    /** So the HUD does not flicker when an opponent passes behind something. */
    private static final int UNSEEN_TICKS = 10;
    private static final EquipmentSlot[] SLOTS = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
        EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND
    };

    private static SliderSetting seconds;
    private static Player target;
    private static int ticksLeft;
    private static int unseenTicks;

    private TargetHud() {}

    static void register(AddonContext addon) {
        addon.hud("target_hud", "Target HUD", TargetHud::render)
            .size(WIDTH, HEIGHT)
            .defaultPosition(HudAnchor.CENTER, 100, 40)
            .defaultEnabled(false)
            .tooltip("Health, armor, held items and used totems of the player you hit last, while you can see them. "
                + "Servers that hide health will show a wrong number here.")
            .visibleWhen(() -> RiskyTweaks.canUse(Feature.TARGET_HUD) && visibleTarget() != null);
        seconds = addon.slider("target_hud_seconds", "Keep Target For", 2, 30, 8)
            .format(v -> v + " s")
            .tooltip("How long the target stays on screen after your last hit.");
    }

    public static void afterAttack(Entity entity) {
        if (!(entity instanceof Player player)) return;
        target = player;
        ticksLeft = seconds.getInt() * 20;
        unseenTicks = 0;
    }

    static void tick() {
        if (target == null) return;
        if (--ticksLeft <= 0 || target.isRemoved() || target.level() != Minecraft.getInstance().level) {
            target = null;
            return;
        }
        unseenTicks = Sight.sees(target) ? 0 : unseenTicks + 1;
    }

    /** The player you hit last, or null when that was too long ago. */
    static Player target() {
        return target;
    }

    static void clear() {
        target = null;
    }

    /** The same, but null while that player is invisible or behind blocks. */
    static Player visibleTarget() {
        Player self = Minecraft.getInstance().player;
        if (target == null || self == null || target.isInvisibleTo(self) || unseenTicks >= UNSEEN_TICKS) return null;
        return target;
    }

    private static void render(HudCanvas canvas, boolean preview) {
        Player player = visibleTarget();
        if (player == null && !preview) return;

        String name = player == null ? "Opponent" : player.getScoreboardName();
        float health = player == null ? 13 : player.getHealth();
        float max = player == null ? 20 : Math.max(1, player.getMaxHealth());
        float extra = player == null ? 4 : player.getAbsorptionAmount();
        int totems = player == null ? 2 : TotemCounter.count(player.getUUID());

        canvas.fill(0, 0, WIDTH, HEIGHT, 0xA0101014);
        canvas.outline(0, 0, WIDTH, HEIGHT, canvas.accentColor());

        int right = WIDTH - 5;
        if (totems > 0 && RiskyTweaks.canUse(Feature.TOTEM_COUNTER) || preview) {
            String text = totems + (totems == 1 ? " totem" : " totems");
            right -= canvas.textWidth(text);
            canvas.text(text, right, 5, 0xFFFFD84A);
            right -= 4;
        }
        canvas.text(fit(canvas, name, right - 5), 5, 5, 0xFFFFFFFF);

        float part = Math.clamp(health / max, 0f, 1f);
        int color = part > 0.6f ? 0xFF4CD964 : part > 0.3f ? 0xFFFFC93C : 0xFFFF4B4B;
        String text = String.format(Locale.ROOT, extra > 0 ? "%.1f +%.0f" : "%.1f", health, extra);
        int barEnd = WIDTH - 9 - canvas.textWidth(text);
        canvas.fill(5, 18, barEnd, 23, 0xFF2A2A30);
        canvas.fill(5, 18, 5 + Math.round((barEnd - 5) * part), 23, color);
        canvas.text(text, barEnd + 4, 17, color);

        GuiGraphicsExtractor graphics = (GuiGraphicsExtractor) canvas.graphics();
        int x = 5;
        for (EquipmentSlot slot : SLOTS) {
            if (player == null) canvas.item(sample(slot), x, 28); // there may be no world, so no real items
            ItemStack stack = player == null ? ItemStack.EMPTY : player.getItemBySlot(slot);
            if (!stack.isEmpty()) {
                graphics.item(stack, x, 28);
                graphics.itemDecorations(Minecraft.getInstance().font, stack, x, 28);
            }
            x += slot == EquipmentSlot.FEET ? 24 : 18;
        }
    }

    private static String sample(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> "minecraft:netherite_helmet";
            case CHEST -> "minecraft:netherite_chestplate";
            case LEGS -> "minecraft:netherite_leggings";
            case FEET -> "minecraft:netherite_boots";
            case MAINHAND -> "minecraft:netherite_sword";
            default -> "minecraft:totem_of_undying";
        };
    }

    /** Shortens a name that is wider than {@code width}. */
    static String fit(HudCanvas canvas, String text, int width) {
        if (canvas.textWidth(text) <= width) return text;
        while (!text.isEmpty() && canvas.textWidth(text + "..") > width) text = text.substring(0, text.length() - 1);
        return text + "..";
    }
}
