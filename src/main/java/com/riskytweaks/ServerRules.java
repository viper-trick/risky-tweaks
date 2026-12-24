package com.riskytweaks;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Lets a server turn features off. The server sends a plugin message on {@code riskytweaks:rules}
 * whose whole content is UTF-8 text: the ids of the blocked features separated by commas,
 * {@code *} for all of them, or nothing to allow everything. The last message counts, and
 * leaving the server clears it.
 */
public final class ServerRules {
    private static Set<Feature> blocked = Collections.emptySet();

    private ServerRules() {}

    static void register() {
        PayloadTypeRegistry.clientboundPlay().register(Payload.TYPE, Payload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(Payload.TYPE, (payload, context) -> {
            Set<Feature> rules = parse(payload.rules());
            boolean news = !rules.isEmpty() && !rules.equals(blocked);
            blocked = rules;
            if (news && RiskyTweaks.isEnabled()) {
                String names = rules.stream().map(f -> f.label).collect(Collectors.joining(", "));
                context.player().sendSystemMessage(Component.literal("[Risky Tweaks] Turned off by this server: " + names));
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> client.execute(() -> {
            blocked = Collections.emptySet();
            RiskyTweaks.leaveServer();
        }));
    }

    public static boolean allows(Feature feature) {
        return !blocked.contains(feature);
    }

    /** Ids this version does not know are ignored, so a server can list features of newer versions. */
    static Set<Feature> parse(String rules) {
        Set<Feature> result = EnumSet.noneOf(Feature.class);
        for (String part : rules.split(",")) {
            String id = part.trim().toLowerCase(Locale.ROOT);
            for (Feature feature : Feature.values()) {
                if (id.equals("*") || id.equals(feature.id)) result.add(feature);
            }
        }
        return result;
    }

    public record Payload(String rules) implements CustomPacketPayload {
        static final Type<Payload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("riskytweaks", "rules"));
        static final StreamCodec<RegistryFriendlyByteBuf, Payload> CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeBytes(payload.rules.getBytes(StandardCharsets.UTF_8)),
            buf -> {
                byte[] bytes = new byte[buf.readableBytes()];
                buf.readBytes(bytes);
                return new Payload(new String(bytes, StandardCharsets.UTF_8));
            });

        @Override
        public Type<Payload> type() {
            return TYPE;
        }
    }
}
