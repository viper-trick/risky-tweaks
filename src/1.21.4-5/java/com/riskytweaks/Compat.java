package com.riskytweaks;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;

/** The parts of Minecraft that changed between versions. Every version has its own copy of this class. */
final class Compat {
    /** 1.21.4 sends this entity event when a shield is disabled; 1.21.5 sends a sound instead. */
    static final int SHIELD_DISABLED_EVENT = 30;
    static final Holder<MobEffect> RESISTANCE = MobEffects.DAMAGE_RESISTANCE;
    static final Holder<MobEffect> STRENGTH = MobEffects.DAMAGE_BOOST;

    private Compat() {}

    static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> payloadType(String path) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("riskytweaks", path));
    }

    static <T extends CustomPacketPayload> void registerFromServer(CustomPacketPayload.Type<T> type, StreamCodec<RegistryFriendlyByteBuf, T> codec) {
        PayloadTypeRegistry.playS2C().register(type, codec);
    }

    static void chat(LocalPlayer player, Component message) {
        player.displayClientMessage(message, false);
    }

    static boolean isHudHidden(Minecraft client) {
        return client.options.hideGui;
    }

    static boolean isPearl(Entity entity) {
        return entity instanceof ThrownEnderpearl;
    }

    static boolean isShield(ItemStack stack) {
        return stack.is(Items.SHIELD);
    }

    /** Whether a hit from here with the item in the main hand would reach the box. */
    static boolean reaches(LocalPlayer self, AABB box) {
        return self.canInteractWithEntity(box, 0);
    }

    /** {@code graphics} is what HudCanvas.graphics() returns. */
    static void drawItem(Object graphics, ItemStack stack, int x, int y) {
        GuiGraphics target = (GuiGraphics) graphics;
        target.renderItem(stack, x, y);
        target.renderItemDecorations(Minecraft.getInstance().font, stack, x, y);
    }
}
