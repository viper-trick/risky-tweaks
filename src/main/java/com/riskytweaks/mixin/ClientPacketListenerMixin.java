package com.riskytweaks.mixin;

import com.riskytweaks.CrystalOptimizer;
import com.riskytweaks.RiskyTweaks;
import com.riskytweaks.ShieldTimer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The hooks are at the end, which is only reached on the client thread. */
@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {
    @Shadow private ClientLevel level;

    @Inject(method = "handleEntityEvent", at = @At("TAIL"))
    private void riskytweaks$entityEvent(ClientboundEntityEventPacket packet, CallbackInfo ci) {
        Entity entity = packet.getEntity(level);
        if (entity != null) RiskyTweaks.onEntityEvent(entity, packet.getEventId());
    }

    @Inject(method = "handleSoundEvent", at = @At("TAIL"))
    private void riskytweaks$sound(ClientboundSoundPacket packet, CallbackInfo ci) {
        ShieldTimer.onSound(packet);
    }

    @Inject(method = "handleRemoveEntities", at = @At("TAIL"))
    private void riskytweaks$entitiesRemoved(ClientboundRemoveEntitiesPacket packet, CallbackInfo ci) {
        CrystalOptimizer.onServerRemoved(((RemoveEntitiesPacketAccessor) (Object) packet).riskytweaks$ids());
    }
}
