package com.riskytweaks;

import com.pvptweaks.api.AddonContext;
import com.pvptweaks.api.HudAnchor;
import com.pvptweaks.api.HudCanvas;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * How much the crystal or anchor you look at would hurt you, worked out the way the server does:
 * distance, cover, difficulty, armor, enchantments and Resistance. A raised shield is not counted.
 */
public final class CrystalDamage {
    private static final float CRYSTAL_POWER = 6;
    private static final float ANCHOR_POWER = 5;

    /** Zero when there is nothing to show. */
    private static float damage;
    private static float left;

    private CrystalDamage() {}

    static void register(AddonContext addon) {
        addon.hud("crystal_damage", "Explosion Damage", CrystalDamage::render)
            .size(90, 20)
            .defaultPosition(HudAnchor.CENTER, 0, -30)
            .defaultEnabled(false)
            .tooltip("How much the crystal or charged anchor you look at would hurt you. "
                + "With crystals in your hand, also for the spot you would place one on.")
            .visibleWhen(() -> RiskyTweaks.canUse(Feature.CRYSTAL_DAMAGE) && damage > 0);
    }

    static void tick() {
        damage = 0;
        Minecraft client = Minecraft.getInstance();
        LocalPlayer self = client.player;
        ClientLevel level = client.level;
        HitResult hit = client.hitResult;
        if (self == null || level == null || hit == null || self.getAbilities().invulnerable) return;

        if (hit instanceof EntityHitResult entity && entity.getEntity() instanceof EndCrystal crystal) {
            damage = damage(self, level, crystal.position(), CRYSTAL_POWER, null);
        } else if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = block.getBlockPos();
            BlockState state = level.getBlockState(pos);
            if (state.is(Blocks.RESPAWN_ANCHOR)) {
                if (state.getValue(RespawnAnchorBlock.CHARGE) > 0 && level.dimension() != Level.NETHER) {
                    damage = damage(self, level, Vec3.atCenterOf(pos), ANCHOR_POWER, pos);
                }
            } else if ((state.is(Blocks.OBSIDIAN) || state.is(Blocks.BEDROCK)) && level.isEmptyBlock(pos.above())
                    && (self.getMainHandItem().is(Items.END_CRYSTAL) || self.getOffhandItem().is(Items.END_CRYSTAL))) {
                damage = damage(self, level, Vec3.atBottomCenterOf(pos.above()), CRYSTAL_POWER, null);
            }
        }
        left = self.getHealth() + self.getAbsorptionAmount() - damage;
    }

    /** {@code ignored} is the exploding block itself, which is gone when the server measures cover. */
    static float damage(LocalPlayer self, ClientLevel level, Vec3 center, float power, BlockPos ignored) {
        double distance = Math.sqrt(self.distanceToSqr(center)) / (power * 2);
        if (distance > 1) return 0;
        double impact = (1 - distance) * seen(self, level, center, ignored);
        // behind full cover this is still 1, as on the server
        float amount = (float) ((impact * impact + impact) / 2 * 7 * power * 2 + 1);

        switch (level.getDifficulty()) {
            case PEACEFUL -> { return 0; }
            case EASY -> amount = Math.min(amount / 2 + 1, amount);
            case HARD -> amount = amount * 3 / 2;
            default -> {}
        }

        float armor = self.getArmorValue();
        float toughness = (float) self.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
        amount *= 1 - Math.clamp(armor - amount / (2 + toughness / 4), armor * 0.2f, 20f) / 25;

        MobEffectInstance resistance = self.getEffect(MobEffects.RESISTANCE);
        if (resistance != null) amount *= Math.max(0, 25 - (resistance.getAmplifier() + 1) * 5) / 25f;
        return amount * (1 - Math.min(20, protection(self)) / 25f);
    }

    /** One point for each level of Protection, two for Blast Protection. */
    private static int protection(LocalPlayer self) {
        int points = 0;
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            for (var enchantment : self.getItemBySlot(slot).getEnchantments().entrySet()) {
                if (enchantment.getKey().is(Enchantments.PROTECTION)) points += enchantment.getIntValue();
                if (enchantment.getKey().is(Enchantments.BLAST_PROTECTION)) points += 2 * enchantment.getIntValue();
            }
        }
        return points;
    }

    /** The part of the player's body the explosion can reach, as in ServerExplosion.getSeenPercent. */
    private static double seen(LocalPlayer self, ClientLevel level, Vec3 center, BlockPos ignored) {
        AABB box = self.getBoundingBox();
        double stepX = 1 / ((box.maxX - box.minX) * 2 + 1);
        double stepY = 1 / ((box.maxY - box.minY) * 2 + 1);
        double stepZ = 1 / ((box.maxZ - box.minZ) * 2 + 1);
        double offsetX = (1 - Math.floor(1 / stepX) * stepX) / 2;
        double offsetZ = (1 - Math.floor(1 / stepZ) * stepZ) / 2;
        int free = 0;
        int all = 0;
        for (double x = 0; x <= 1; x += stepX) {
            for (double y = 0; y <= 1; y += stepY) {
                for (double z = 0; z <= 1; z += stepZ) {
                    Vec3 from = new Vec3(box.minX + (box.maxX - box.minX) * x + offsetX,
                        box.minY + (box.maxY - box.minY) * y, box.minZ + (box.maxZ - box.minZ) * z + offsetZ);
                    BlockHitResult hit = level.clip(new ClipContext(from, center, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, self));
                    if (hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(ignored)) free++;
                    all++;
                }
            }
        }
        return all == 0 ? 0 : (double) free / all;
    }

    private static void render(HudCanvas canvas, boolean preview) {
        float shown = damage > 0 ? damage : 12.4f;
        float health = damage > 0 ? left : 7.6f;
        boolean deadly = health <= 0;
        int color = deadly ? 0xFFFF4B4B : health <= 6 ? 0xFFFFC93C : 0xFF4CD964;
        canvas.centeredText(String.format(Locale.ROOT, "%.1f damage", shown), canvas.width() / 2, 1, color);
        canvas.centeredText(deadly ? "\u00a7lWOULD KILL YOU" : String.format(Locale.ROOT, "%.1f HP left", health), canvas.width() / 2, 11, color);
    }
}
