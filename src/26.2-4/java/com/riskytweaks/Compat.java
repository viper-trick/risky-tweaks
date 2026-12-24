package com.riskytweaks;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

/** The parts of Minecraft that changed between versions. Every version has its own copy of this class. */
final class Compat {
    /** Disabling a shield sends a sound to every player and no entity event. */
    static final int SHIELD_DISABLED_EVENT = -1;
    static final Holder<MobEffect> RESISTANCE = MobEffects.RESISTANCE;
    static final Holder<MobEffect> STRENGTH = MobEffects.STRENGTH;

    private Compat() {}

    static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> payloadType(String path) {
        return new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("riskytweaks", path));
    }

    static <T extends CustomPacketPayload> void registerFromServer(CustomPacketPayload.Type<T> type, StreamCodec<RegistryFriendlyByteBuf, T> codec) {
        PayloadTypeRegistry.clientboundPlay().register(type, codec);
    }

    static void chat(LocalPlayer player, Component message) {
        player.sendSystemMessage(message);
    }

    static boolean isHudHidden(Minecraft client) {
        return client.gui.hud.isHidden();
    }

    static boolean isPearl(Entity entity) {
        return entity instanceof ThrownEnderpearl;
    }

    static boolean isShield(ItemStack stack) {
        return stack.has(DataComponents.BLOCKS_ATTACKS);
    }

    /** Whether a hit from here with the item in the main hand would reach the box. */
    static boolean reaches(LocalPlayer self, AABB box) {
        return self.isWithinAttackRange(self.getMainHandItem(), box, 0);
    }

    /** {@code graphics} is what HudCanvas.graphics() returns. */
    static void drawItem(Object graphics, ItemStack stack, int x, int y) {
        GuiGraphicsExtractor target = (GuiGraphicsExtractor) graphics;
        target.item(stack, x, y);
        target.itemDecorations(Minecraft.getInstance().font, stack, x, y);
    }
}
