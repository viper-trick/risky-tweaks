package com.riskytweaks.mixin;

import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The packet's own method for this has another name since 26.3. */
@Mixin(ClientboundRemoveEntitiesPacket.class)
public interface RemoveEntitiesPacketAccessor {
    @Accessor("entityIds")
    IntList riskytweaks$ids();
}
