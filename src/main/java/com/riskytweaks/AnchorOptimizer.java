package com.riskytweaks;

import com.pvptweaks.api.AddonContext;
import com.pvptweaks.api.Setting;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Removes a charged Respawn Anchor on the client as soon as the player sets it off. This happens
 * inside Minecraft's own block prediction, which puts the block back if the server disagrees.
 */
public final class AnchorOptimizer {
    private static Setting<Boolean> setting;

    private AnchorOptimizer() {}

    static void register(AddonContext addon) {
        setting = addon.toggle("anchor_optimizer", "Anchor Optimizer", false)
            .tooltip("A charged Respawn Anchor disappears the moment you set it off, without waiting for the server. "
                + "Does nothing in the Nether, where anchors do not explode.")
            .enabledWhen(() -> RiskyTweaks.canUse(Feature.ANCHOR_OPTIMIZER));
    }

    /** After the block was used without an item, while the prediction is still open. */
    public static void afterUse(ClientLevel level, BlockPos pos) {
        if (!setting.get() || !RiskyTweaks.canUse(Feature.ANCHOR_OPTIMIZER)) return;
        if (level.dimension() == Level.NETHER) return;
        BlockState state = level.getBlockState(pos);
        if (!state.is(Blocks.RESPAWN_ANCHOR) || state.getValue(RespawnAnchorBlock.CHARGE) == 0) return;
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
    }
}
